package com.immersive_nature;

import com.immersive_nature.configs.ClientConfigs;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.configs.ConfigCommand;
import com.immersive_nature.data.block_growths.BlockGrowthHandler;
import com.immersive_nature.data.fluid_generators.FluidGeneratorsHandler;
import com.immersive_nature.data.fluid_generators.ModFluidGenerators;
import com.immersive_nature.data.position_tests.ModPositionRuleTests;
import com.immersive_nature.desirepaths.DesirePaths;
import com.immersive_nature.dynamicpack.ServerDynamicResourcesHandler;
import com.immersive_nature.events.FireEvents;
import com.immersive_nature.events.InteractionEvents;
import com.immersive_nature.events.ModLootInjects;
import com.immersive_nature.fluids.FlowingFluids;
import com.immersive_nature.integrations.DynamicSeedLootModifier;
import com.immersive_nature.integrations.Weather2Compat;
import com.immersive_nature.network.ModNetwork;
import com.immersive_nature.reg.*;
import com.immersive_nature.seasons.Climate;
import com.immersive_nature.seasons.SeasonalAnimals;
import com.immersive_nature.snow.SnowRules;
import com.immersive_nature.snow.memory.SnowMemory;
import com.immersive_nature.trees.Trees;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Set;

/**
 * Immersive Nature: the one place everything starts from. Authors of the mods it grew from: MehVahdJukaar, Ordana,
 * Keybounce (Immersive Weathering), Snownee (Snow! Real Magic), Traben (Flowing Fluids) and the others in LICENSE.
 */
@Mod(ImmersiveNature.MOD_ID)
public class ImmersiveNature {

    public static final String MOD_ID = "immersive_nature";

    public static final Logger LOGGER = LogManager.getLogger();

    public static ResourceLocation res(String name) {
        return new ResourceLocation(MOD_ID, name);
    }

    public ImmersiveNature() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        try {
            CommonConfigs.init();
        } catch (ExceptionInInitializerError e) {
            // so that the game says what is wrong with the config file, not only "ExceptionInInitializerError: null"
            if (e.getCause() instanceof RuntimeException reason) throw reason;
            throw e;
        }
        if (FMLEnvironment.dist.isClient()) {
            ClientConfigs.init();
            ImmersiveNatureClient.init();
        }

        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ImmersiveNature::setup));

        // loot tables, recipes and tags of the leaf piles and barks made for other mods' trees
        ServerDynamicResourcesHandler.INSTANCE.register(modBus);

        MinecraftForge.EVENT_BUS.addListener(ModLootInjects::onLootInject);

        ModCreativeTab.init(modBus);

        ModNetwork.init();

        // everything registered goes through Registration: these classes queue their entries when they load
        ModBlocks.init();
        ModItems.init();
        ModEntities.init();
        ModParticles.init();
        ModRuleTests.init();
        ModFeatures.init();
        ModSoundEvents.init();
        ModSnow.init();
        // Dynamic Trees: seeds from leaf piles
        Registration.<com.mojang.serialization.Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier>,
                com.mojang.serialization.Codec<DynamicSeedLootModifier>>register(
                "dynamic_tree_seeds", DynamicSeedLootModifier.CODEC, ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS);
        Registration.register(modBus);
        Trees.init(modBus);

        // block_growths and fluid_generators data files: these classes start to listen when they load
        BlockGrowthHandler.RELOAD_INSTANCE.getClass();
        FluidGeneratorsHandler.RELOAD_INSTANCE.getClass();

        // snow (based on Snow! Real Magic) and fluids (based on Flowing Fluids)
        SnowRules.init();
        SnowMemory.init(modBus);
        FlowingFluids.start();
        Weather2Compat.init();
        DesirePaths.init();

        // right clicks on blocks, axe stripping (bark), the hanging roots item
        InteractionEvents.init(modBus);
        // Dynamic Trees: our soils and charred trees
        if (ModList.get().isLoaded("dynamictrees")) {
            try {
                Class.forName("com.ferreusveritas.dynamictrees.api.registry.RegistryHandler").getMethod("setup", String.class).invoke(null, MOD_ID);
            } catch (Throwable e) {
                LOGGER.error("Failed to register Immersive Nature soils with Dynamic Trees", e);
            }
        }

        SeasonalAnimals.init();
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> {
            Climate.clearBiomeCaches();
            com.immersive_nature.util.WeatherAgents.forget();
            com.immersive_nature.util.RandomTicks.forget();
        });
        // water bottles put fire out, punching fire hurts, burning arrows light fires
        FireEvents.init();
        // /immersive config: every option of the config file, changed in game
        ConfigCommand.init();
        // what the mod does in every tick of the server and of each world: snow memory, rain water, the season
        // clock (the season follows the time of the world), the /immersive stats clock
        com.immersive_nature.events.NatureTick.init();
        // chunks in which only nature changed something are written to the disk less often
        com.immersive_nature.util.NatureSaves.init();
        MinecraftForge.EVENT_BUS.addListener(ImmersiveNature::onMissingItems);
        MinecraftForge.EVENT_BUS.addListener(ImmersiveNature::onMissingBlocks);
    }

    /** Charred branches of Dynamic Trees that were peeled with an axe: they looked like the others and are the others now. */
    private static void onMissingBlocks(MissingMappingsEvent event) {
        for (var block : event.getMappings(Registries.BLOCK, MOD_ID)) {
            ResourceLocation id = block.getKey().withPath(path -> path.replace("stripped_", ""));
            if (block.getKey().getPath().endsWith("charred_branch") && ForgeRegistries.BLOCKS.containsKey(id)) block.remap(ForgeRegistries.BLOCKS.getValue(id));
        }
    }

    private static final Set<String> IN_ADDON = Set.of("flower_crown", "ice_sickle", "golden_moss_clump", "enchanted_golden_moss_clump");

    /**
     * The flower crown, the ice sickle and the golden moss clumps are in the addon Immersive Nature: Ethereal (deco)
     * since 2.5.0, it takes them over in worlds from before. Without the addon (or with one that does not have the item
     * yet) they are gone, but the world opens: Forge would stop and ask first.
     */
    private static void onMissingItems(MissingMappingsEvent event) {
        for (var item : event.getMappings(Registries.ITEM, MOD_ID)) {
            String name = item.getKey().getPath();
            if (!IN_ADDON.contains(name) || ForgeRegistries.ITEMS.containsKey(new ResourceLocation("immersive_nature_ethereal", name))) continue;
            LOGGER.warn("{} is now in the addon Immersive Nature: Ethereal (deco). Without it this item disappears from the world", item.getKey());
            item.ignore();
        }
    }

    private static void setup() {
        ModPositionRuleTests.register();
        ModFluidGenerators.register();
        ModCompostable.register();
        ModWaxables.register();
        ModSnow.setup();
        // they burn like the vines, roots and grass of the game
        FireBlock fire = (FireBlock) Blocks.FIRE;
        fire.setFlammable(ModBlocks.IVY.get(), 15, 100);
        fire.setFlammable(ModBlocks.HANGING_ROOTS_WALL.get(), 30, 60);
        fire.setFlammable(ModBlocks.DUNE_GRASS.get(), 60, 100);
    }
}
