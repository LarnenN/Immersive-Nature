package com.immersive_nature;

import dev.architectury.injectables.annotations.ExpectPlatform;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.mehvahdjukaar.moonlight.api.platform.configs.ConfigBuilder;

public class NaturePlatform {

    @ExpectPlatform
    public static void addFeatureToBiome(GenerationStep.Decoration step, TagKey<Biome> tagKey, ResourceKey<PlacedFeature> feature) {
        throw new AssertionError();
    }

    // config sections of the platform-only parts (overgrowth, snow, fluids) in the one Immersive Nature config
    @ExpectPlatform
    public static void addCommonConfigs(ConfigBuilder builder) {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static void applyCommonConfigs() {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static void addClientConfigs(ConfigBuilder builder) {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static void applyClientConfigs() {
        throw new AssertionError();
    }
}
