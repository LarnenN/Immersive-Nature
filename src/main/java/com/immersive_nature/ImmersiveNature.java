package com.immersive_nature;

import com.immersive_nature.configs.ClientConfigs;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.data.block_growths.BlockGrowthHandler;
import com.immersive_nature.data.fluid_generators.FluidGeneratorsHandler;
import com.immersive_nature.data.fluid_generators.ModFluidGenerators;
import com.immersive_nature.data.position_tests.ModPositionRuleTests;
import com.immersive_nature.dynamicpack.ServerDynamicResourcesHandler;
import com.immersive_nature.events.ModLootInjects;
import com.immersive_nature.network.ModNetwork;
import com.immersive_nature.reg.*;
import com.immersive_nature.lib.BlockTypes;
import com.immersive_nature.lib.RegistryJsonReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ImmersiveNature {

    public static final String MOD_ID = "immersive_nature";

    public static final Logger LOGGER = LogManager.getLogger();

    public static ResourceLocation res(String name) {
        return new ResourceLocation(MOD_ID, name);
    }

    public static void commonInit() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        CommonConfigs.init();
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

        ModBlocks.init();
        ModItems.init();
        ModEntities.init();
        ModParticles.init();
        ModRuleTests.init();
        ModFeatures.init();
        ModSoundEvents.init();
        Registration.register(modBus);
        BlockTypes.init(modBus);

        // block_growths and fluid_generators data files
        BlockGrowthHandler.RELOAD_INSTANCE.getClass();
        FluidGeneratorsHandler.RELOAD_INSTANCE.getClass();
        RegistryJsonReloadListener.init();
    }

    public static void setup() {
        ModPositionRuleTests.register();
        ModFluidGenerators.register();
        ModCompostable.register();
        ModWaxables.register();
    }

}
