package com.immersive_nature.reg;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.features.IcicleClusterFeature;
import com.immersive_nature.features.IcicleClusterFeatureConfig;
import net.mehvahdjukaar.moonlight.api.platform.RegHelper;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.function.Supplier;

public class ModFeatures {

    public static final Supplier<Feature<IcicleClusterFeatureConfig>> ICICLE_FEATURE = RegHelper.registerFeature(
            ImmersiveNature.res("icicle_cluster"), () ->
                    new IcicleClusterFeature(IcicleClusterFeatureConfig.CODEC));

    public static void init() {
    }
}
