package com.immersive_nature.reg;

import com.immersive_nature.features.FrostPatchFeature;
import com.immersive_nature.features.LayeredCountPlacement;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

import com.immersive_nature.features.IcicleClusterFeature;
import com.immersive_nature.features.IcicleClusterFeatureConfig;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.MultifaceGrowthConfiguration;

import java.util.function.Supplier;

public class ModFeatures {

    public static final Supplier<Feature<IcicleClusterFeatureConfig>> ICICLE_FEATURE = Registration.register("icicle_cluster", () ->
                    new IcicleClusterFeature(IcicleClusterFeatureConfig.CODEC), net.minecraft.core.registries.Registries.FEATURE);

    public static final Supplier<Feature<MultifaceGrowthConfiguration>> FROST_PATCH = Registration.register("frost_patch", () ->
                    new FrostPatchFeature(MultifaceGrowthConfiguration.CODEC), net.minecraft.core.registries.Registries.FEATURE);

    // vanilla's count_on_every_layer with the same results, faster (see LayeredCountPlacement)
    public static final Supplier<PlacementModifierType<LayeredCountPlacement>> COUNT_ON_EVERY_LAYER = Registration.register("count_on_every_layer",
            () -> (PlacementModifierType<LayeredCountPlacement>) () -> LayeredCountPlacement.CODEC, net.minecraft.core.registries.Registries.PLACEMENT_MODIFIER_TYPE);

    public static void init() {
    }
}
