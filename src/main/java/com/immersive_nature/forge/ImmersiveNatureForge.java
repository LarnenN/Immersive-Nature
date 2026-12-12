package com.immersive_nature.forge;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.reg.ModBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Authors: MehVahdJukaar, Ordana, Keybounce,
 */
@Mod(ImmersiveNature.MOD_ID)
public class ImmersiveNatureForge {
    public static final String MOD_ID = ImmersiveNature.MOD_ID;

    public ImmersiveNatureForge() {

        ImmersiveNature.commonInit();
        // snow (based on Snow! Real Magic) and fluids (based on Flowing Fluids)
        com.immersive_nature.snow.CoreModule.register(FMLJavaModLoadingContext.get().getModEventBus());
        new com.immersive_nature.snow.util.CommonProxy();
        com.immersive_nature.snow.memory.SnowMemory.init(FMLJavaModLoadingContext.get().getModEventBus());
        new com.immersive_nature.fluids.FlowingFluidsInit();
        com.immersive_nature.integrations.forge.Weather2Compat.init();
        com.immersive_nature.forge.desirepaths.DesirePaths.init();

        // Dynamic Trees: seeds from leaf piles, soils, bark from stripped branches
        net.minecraftforge.registries.DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier>> lootModifiers =
                net.minecraftforge.registries.DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MOD_ID);
        lootModifiers.register("dynamic_tree_seeds", DynamicSeedLootModifier.CODEC);
        lootModifiers.register(FMLJavaModLoadingContext.get().getModEventBus());
        // bark drops when an axe really strips a log: lowest priority and never for a canceled event, so a click that
        // strips nothing (claim protection, adventure mode) gives no bark (Dynamic Trees branches: DTBranchBarkMixin)
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ImmersiveNatureForge::onToolModification);
        if (net.minecraftforge.fml.ModList.get().isLoaded("dynamictrees")) {
            try {
                Class.forName("com.ferreusveritas.dynamictrees.api.registry.RegistryHandler").getMethod("setup", String.class).invoke(null, MOD_ID);
            } catch (Throwable e) {
                ImmersiveNature.LOGGER.error("Failed to register Immersive Nature soils with Dynamic Trees", e);
            }
        }

        com.immersive_nature.seasons.SeasonalAnimals.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TagsUpdatedEvent e) -> com.immersive_nature.seasons.Climate.clearBiomeCaches());
        com.immersive_nature.forge.rainwater.RainWater.init();
        // water bottles put fire out, punching fire hurts, burning arrows light fires
        com.immersive_nature.events.FireEvents.init();
        // the season follows the time of the world (Serene Seasons)
        com.immersive_nature.seasons.SeasonClock.init();
        // /immersive_nature config: every option of the config file, changed in game
        ConfigCommand.init();

        // water puts out smoldering wood and fire it touches when it arrives: LevelWaterArrivalMixin

        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::registerOverrides);
        MinecraftForge.EVENT_BUS.register(this);

    }

    public void registerOverrides(RegisterEvent event) {
        //override
        if (event.getRegistryKey() == ForgeRegistries.ITEMS.getRegistryKey())
            event.getForgeRegistry().register(new ResourceLocation("minecraft:hanging_roots"),
                    new CeilingAndWallBlockItem(Blocks.HANGING_ROOTS, ModBlocks.HANGING_ROOTS_WALL.get(),
                            new Item.Properties()));
    }


    @SubscribeEvent(priority = EventPriority.LOW)
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        // like vanilla tools (axe stripping, hoe tilling...), these block changes need a player who may build:
        // not in adventure mode
        if (!event.getEntity().getAbilities().mayBuild) return;
        // flint and steel / fire charge light a charred Dynamic Trees branch, extinguishing items put it out
        var clicked = event.getLevel().getBlockState(event.getPos());
        if (com.immersive_nature.integrations.DynamicTreesCompat.isCharredBranch(clicked.getBlock())) {
            var lit = com.immersive_nature.integrations.DynamicTreesCompat.CHARRED_BRANCH_LIGHT.interactWithPlayer(clicked, event.getLevel(), event.getPos(), event.getEntity(), event.getHand());
            if (lit != InteractionResult.PASS) {
                event.setCanceled(true);
                event.setCancellationResult(lit);
                return;
            }
            // a plain right click (anything but a block to place or something that lights fire) puts a smoldering
            // branch out
            var held = event.getItemStack().getItem();
            if (com.immersive_nature.integrations.DynamicTreesCompat.isSmolderingBranch(clicked.getBlock())
                    && !(held instanceof net.minecraft.world.item.BlockItem)
                    && !(held instanceof net.minecraft.world.item.FlintAndSteelItem)
                    && !(held instanceof net.minecraft.world.item.FireChargeItem)) {
                var out = com.immersive_nature.integrations.DynamicTreesCompat.withSmoldering(clicked, false);
                if (out != null) {
                    if (!event.getLevel().isClientSide()) {
                        event.getLevel().setBlock(event.getPos(), out, 3);
                        event.getLevel().levelEvent(1501, event.getPos(), 0);
                    }
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
                    return;
                }
            }
        }
        var ret = com.immersive_nature.events.ModEvents.onBlockCLicked(event.getItemStack(),
                event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
        if (ret != InteractionResult.PASS) {
            event.setCanceled(true);
            event.setCancellationResult(ret);
        }
    }

    private static void onToolModification(net.minecraftforge.event.level.BlockEvent.BlockToolModificationEvent event) {
        if (event.isSimulated() || event.getToolAction() != net.minecraftforge.common.ToolActions.AXE_STRIP) return;
        // the final state stays the log itself when no mod changes it (the axe strips it right after the event);
        // null means a mod stopped the stripping
        if (event.getFinalState() == null || !(event.getLevel() instanceof net.minecraft.world.level.Level level)) return;
        var face = event.getContext() != null ? event.getContext().getClickedFace() : net.minecraft.core.Direction.UP;
        com.immersive_nature.events.ModEvents.onLogStripped(level, event.getPos(), event.getState(), event.getPlayer(), face);
    }
}
