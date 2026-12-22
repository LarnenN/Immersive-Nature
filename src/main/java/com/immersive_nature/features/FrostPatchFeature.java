package com.immersive_nature.features;

import com.mojang.serialization.Codec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.MultifaceGrowthFeature;
import net.minecraft.world.level.levelgen.feature.configurations.MultifaceGrowthConfiguration;

/**
 * Vanilla's multiface_growth with the same results, only faster. Frost is tried at random heights up to 256, mostly in
 * the open air, where vanilla looks at every block around 20 times and places nothing. When all of the area is air,
 * this only uses up the same random numbers.
 */
public class FrostPatchFeature extends MultifaceGrowthFeature {
    public FrostPatchFeature(Codec<MultifaceGrowthConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<MultifaceGrowthConfiguration> context) {
        // (vanilla looks at most 2 blocks away)
        if (!IcicleClusterFeature.onlyAir(context.level(), context.origin(), 2, 2, 2)) return super.place(context);
        MultifaceGrowthConfiguration config = context.config();
        for (Direction direction : config.getShuffledDirections(context.random())) {
            config.getShuffledDirectionsExcept(context.random(), direction.getOpposite());
        }
        return false;
    }
}
