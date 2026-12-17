package com.immersive_nature.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Particles on the faces of a block with a chosen speed (Minecraft's ParticleUtils has no speed). From Moonlight Lib (GPL-3.0). */
public final class ParticleUtil {

    private ParticleUtil() {
    }

    public static void spawnParticlesOnBlockFaces(Level level, BlockPos pos, ParticleOptions particleOptions,
                                                  UniformInt uniformInt, float minSpeed, float maxSpeed, boolean perpendicular) {
        for (Direction direction : Direction.values()) {
            int i = uniformInt.sample(level.random);
            for (int j = 0; j < i; ++j) {
                spawnParticleOnFace(level, pos, direction, particleOptions, minSpeed, maxSpeed, perpendicular);
            }
        }
    }

    public static void spawnParticleOnFace(Level level, BlockPos pos, Direction direction, ParticleOptions particleOptions,
                                           float minSpeed, float maxSpeed, boolean perpendicular) {
        Vec3 vec3 = Vec3.atCenterOf(pos);
        int i = direction.getStepX();
        int j = direction.getStepY();
        int k = direction.getStepZ();
        double d0 = vec3.x + (i == 0 ? Mth.nextDouble(level.random, -0.5D, 0.5D) : i * 0.6D);
        double d1 = vec3.y + (j == 0 ? Mth.nextDouble(level.random, -0.5D, 0.5D) : j * 0.6D);
        double d2 = vec3.z + (k == 0 ? Mth.nextDouble(level.random, -0.5D, 0.5D) : k * 0.6D);
        double dx;
        double dy;
        double dz;
        if (perpendicular) {
            dx = i * Mth.nextFloat(level.random, minSpeed, maxSpeed);
            dy = j * Mth.nextFloat(level.random, minSpeed, maxSpeed);
            dz = k * Mth.nextFloat(level.random, minSpeed, maxSpeed);
        } else {
            float d = maxSpeed - minSpeed;
            dx = (i == 0) ? (minSpeed + d * level.random.nextDouble()) : 0.0D;
            dy = (j == 0) ? (minSpeed + d * level.random.nextDouble()) : 0.0D;
            dz = (k == 0) ? (minSpeed + d * level.random.nextDouble()) : 0.0D;
        }
        level.addParticle(particleOptions, d0, d1, d2, dx, dy, dz);
    }

    /** A drop of water falling from under the block (melting ice and permafrost, wet clay and mulch), unless a full block is right under it. */
    public static void dripFromBelow(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        net.minecraft.core.BlockPos below = pos.below();
        net.minecraft.world.level.block.state.BlockState under = level.getBlockState(below);
        if (!under.canOcclude() || !under.isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) {
            level.addParticle(net.minecraft.core.particles.ParticleTypes.DRIPPING_WATER,
                    pos.getX() + random.nextDouble(), pos.getY() - 0.05D, pos.getZ() + random.nextDouble(), 0.0D, 0.0D, 0.0D);
        }
    }
}
