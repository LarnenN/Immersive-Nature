package com.immersive_nature.events;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.blocks.stone.Moss;
import com.immersive_nature.blocks.charred.Charred;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.items.CeilingAndWallBlockItem;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.snow.block.SnowFenceGateBlock;
import com.immersive_nature.snow.block.SnowVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/**
 * What players do to blocks: right clicks on blocks (charred Dynamic Trees branches, Immersive Nature's block
 * interactions) and axe stripping (bark), plus the vanilla hanging roots item placing wall roots too.
 */
public final class InteractionEvents {

    /** Asked for by the enchanted golden moss clump of the addon Immersive Nature: Ethereal (deco): the mossy form of a block. */
    private static final net.minecraftforge.common.ToolAction GROW_MOSS = net.minecraftforge.common.ToolAction.get("immersive_nature:grow_moss");

    private InteractionEvents() {
    }

    public static void init(IEventBus modBus) {
        // bark drops when an axe really strips a log: lowest priority and never for a canceled event, so a click that
        // strips nothing (claim protection, adventure mode) gives no bark (Dynamic Trees branches: DTBranchBlockMixin)
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, InteractionEvents::onToolModification);
        modBus.addListener(InteractionEvents::registerOverrides);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, InteractionEvents::onRightClickBlock);
    }

    /** the vanilla hanging roots item also places the wall version of hanging roots */
    private static void registerOverrides(RegisterEvent event) {
        //override
        if (event.getRegistryKey() == ForgeRegistries.ITEMS.getRegistryKey())
            event.getForgeRegistry().register(new ResourceLocation("minecraft:hanging_roots"),
                    new CeilingAndWallBlockItem(Blocks.HANGING_ROOTS, ModBlocks.HANGING_ROOTS_WALL.get(),
                            new Item.Properties()));
    }


    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        // like vanilla tools (axe stripping, hoe tilling...), these block changes need a player who may build:
        // not in adventure mode
        if (!event.getEntity().getAbilities().mayBuild) {
            // nor do tools change our own blocks then (sand and snow brushed off, ivy cut, fences set into snow...)
            var block = event.getLevel().getBlockState(event.getPos()).getBlock();
            if ((block instanceof SnowVariant || BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(ImmersiveNature.MOD_ID)) && !(block instanceof SnowFenceGateBlock)) {
                event.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY);
            }
            return;
        }
        // flint and steel or a fire charge lights a charred Dynamic Trees branch
        var clicked = event.getLevel().getBlockState(event.getPos());
        if (com.immersive_nature.integrations.DynamicTreesCompat.isCharredBranch(clicked.getBlock())) {
            if (!com.immersive_nature.integrations.DynamicTreesCompat.isSmolderingBranch(clicked.getBlock())) {
                var lit = com.immersive_nature.integrations.DynamicTreesCompat.withSmoldering(clicked, true);
                if (lit != null && Charred.light(event.getLevel(), event.getPos(), lit, event.getEntity(), event.getHand())) {
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
                    return;
                }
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
        if (event.getToolAction() == net.minecraftforge.common.ToolActions.HOE_TILL) {
            com.immersive_nature.blocks.soil_types.SoilTilling.till(event);
            return;
        }
        if (event.getToolAction() == net.minecraftforge.common.ToolActions.SHOVEL_FLATTEN) {
            flattenSoil(event);
            return;
        }
        if (event.getToolAction() == GROW_MOSS) {
            if (CommonConfigs.MOSS_SHEARING.get()) event.setFinalState(Moss.mossy(event.getState()));
            return;
        }
        if (event.isSimulated() || event.getToolAction() != net.minecraftforge.common.ToolActions.AXE_STRIP) return;
        // the final state stays the log itself when no mod changes it (the axe strips it right after the event);
        // null means a mod stopped the stripping
        if (event.getFinalState() == null || !(event.getLevel() instanceof net.minecraft.world.level.Level level)) return;
        var face = event.getContext() != null ? event.getContext().getClickedFace() : net.minecraft.core.Direction.UP;
        com.immersive_nature.events.ModEvents.onLogStripped(level, event.getPos(), event.getState(), event.getPlayer(), face);
    }

    // a shovel turns our soils (tag flattens_to_dirt_path) into a dirt path, like dirt and grass; the shovel itself
    // checks that the block above is free, plays the sound and wears down
    private static void flattenSoil(net.minecraftforge.event.level.BlockEvent.BlockToolModificationEvent event) {
        var state = event.getState();
        if (event.getFinalState() != state || !state.is(com.immersive_nature.reg.ModTags.FLATTENS_TO_DIRT_PATH)) return;
        var waterlogged = net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;
        if (state.hasProperty(waterlogged) && state.getValue(waterlogged)) return;
        event.setFinalState(net.minecraft.world.level.block.Blocks.DIRT_PATH.defaultBlockState());
    }
}
