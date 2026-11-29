package com.immersive_nature.forge;

import net.mehvahdjukaar.moonlight.api.platform.configs.ConfigBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.FlowingFluid;

public class NaturePlatformImpl {

    public static FlowingFluid getFlowingFluid(LiquidBlock block) {
        return block.getFluid();
    }


    public static void addFeatureToBiome(GenerationStep.Decoration step, TagKey<Biome> tagKey, ResourceKey<PlacedFeature> feature) {
    }

    public static void addCommonConfigs(ConfigBuilder builder) {
        PlatformConfigs.addCommon(builder);
    }

    public static void applyCommonConfigs() {
        PlatformConfigs.applyCommon();
    }

    public static void addClientConfigs(ConfigBuilder builder) {
        PlatformConfigs.addClient(builder);
    }

    public static void applyClientConfigs() {
        PlatformConfigs.applyClient();
    }
}
