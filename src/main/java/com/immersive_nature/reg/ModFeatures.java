package com.immersive_nature.reg;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.features.IcicleClusterFeature;
import com.immersive_nature.features.IcicleClusterFeatureConfig;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.function.Supplier;

public class ModFeatures {

    public static final Supplier<Feature<IcicleClusterFeatureConfig>> ICICLE_FEATURE = Registration.register("icicle_cluster", () ->
                    new IcicleClusterFeature(IcicleClusterFeatureConfig.CODEC), net.minecraft.core.registries.Registries.FEATURE);

    public static void init() {
    }
}
