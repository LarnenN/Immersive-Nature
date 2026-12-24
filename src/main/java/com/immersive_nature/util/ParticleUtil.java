package com.immersive_nature.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class ParticleUtil {

    private static final double DRIFT = 0.05;

    private ParticleUtil() {
    }

    /** A few particles on every face of a block that drift slowly along it: snowflakes, smoke, small flames. */
    public static void drift(Level level, BlockPos pos, ParticleOptions particle) {
        for (Direction face : Direction.values()) {
            ParticleUtils.spawnParticlesOnBlockFace(level, pos, particle, UniformInt.of(3, 5), face,
                    () -> new Vec3(speed(level.random), speed(level.random), speed(level.random)), 0.6);
        }
    }

    private static double speed(RandomSource random) {
        return random.nextDouble() * 2 * DRIFT - DRIFT;
    }

    /** A drop of water falling from under the block (melting ice and permafrost, wet clay and mulch), unless a full block is right under it. */
    public static void dripFromBelow(Level level, BlockPos pos, RandomSource random) {
        BlockPos below = pos.below();
        BlockState under = level.getBlockState(below);
        if (!under.canOcclude() || !under.isFaceSturdy(level, below, Direction.UP)) {
            level.addParticle(ParticleTypes.DRIPPING_WATER,
                    pos.getX() + random.nextDouble(), pos.getY() - 0.05D, pos.getZ() + random.nextDouble(), 0.0D, 0.0D, 0.0D);
        }
    }
}
