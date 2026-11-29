package com.immersive_nature;

import com.immersive_nature.configs.ClientConfigs;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.data.block_growths.BlockGrowthHandler;
import com.immersive_nature.data.fluid_generators.FluidGeneratorsHandler;
import com.immersive_nature.data.fluid_generators.ModFluidGenerators;
import com.immersive_nature.data.position_tests.ModPositionRuleTests;
import com.immersive_nature.dynamicpack.ServerDynamicResourcesHandler;
import com.immersive_nature.events.ModEvents;
import com.immersive_nature.events.ModLootInjects;
import com.immersive_nature.network.NetworkHandler;
import com.immersive_nature.reg.*;
import net.mehvahdjukaar.moonlight.api.events.IFireConsumeBlockEvent;
import net.mehvahdjukaar.moonlight.api.events.ILightningStruckBlockEvent;
import net.mehvahdjukaar.moonlight.api.events.MoonlightEventsHelper;
import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.moonlight.api.platform.RegHelper;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ImmersiveNature {

    public static final String MOD_ID = "immersive_nature";

    public static final Logger LOGGER = LogManager.getLogger();

    public static ResourceLocation res(String name) {
        return new ResourceLocation(MOD_ID, name);
    }

    public static void commonInit() {
        //"SelfMulchMixin",
        //"SelfNulchMixin",?

        CommonConfigs.init();
        if (PlatHelper.getPhysicalSide().isClient()) {
            ClientConfigs.init();
            ImmersiveNatureClient.init();
        }

        PlatHelper.addCommonSetup(ImmersiveNature::setup);

        ServerDynamicResourcesHandler.INSTANCE.register();


        MoonlightEventsHelper.addListener(ModEvents::onFireConsume, IFireConsumeBlockEvent.class);
        MoonlightEventsHelper.addListener(ModEvents::onLightningHit, ILightningStruckBlockEvent.class);

        RegHelper.addLootTableInjects(ModLootInjects::onLootInject);

        ModCreativeTab.init();

        NetworkHandler.init();

        ModBlocks.init();
        ModItems.init();
        ModEntities.init();
        ModParticles.init();
        ModRuleTests.init();
        ModFeatures.init();
        ModSoundEvents.init();

        PlatHelper.addServerReloadListener(BlockGrowthHandler.RELOAD_INSTANCE, res("block_growths"));
        PlatHelper.addServerReloadListener(FluidGeneratorsHandler.RELOAD_INSTANCE, res("fluid_generators"));
    }

    public static void setup() {
        ModPositionRuleTests.register();
        ModFluidGenerators.register();
        ModCompostable.register();
        ModWaxables.register();
    }

}
