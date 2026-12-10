package com.immersive_nature.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = IceBlock.class, priority = 500)
public abstract class IceBlockMixin extends Block {

    // dripping ice where it can melt
    protected IceBlockMixin(Properties settings) {
        super(settings);
    }

    @Unique
    private boolean canMelt(BlockState state, Level level, BlockPos pos) {
        return level.dimensionType().ultraWarm() || (!com.immersive_nature.util.TickingChunk.biome(level, pos).value().coldEnoughToSnow(pos) && level.isDay()) ||
                (level.getBrightness(LightLayer.BLOCK, pos) > 11 - state.getLightBlock(level, pos));

    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(25) == 1) {
            if (this.canMelt(state, level, pos)) {

                BlockPos blockpos = pos.below();
                BlockState blockstate = level.getBlockState(blockpos);
                if (!blockstate.canOcclude() || !blockstate.isFaceSturdy(level, blockpos, Direction.UP)) {
                    double d0 = pos.getX() + random.nextDouble();
                    double d1 = pos.getY() - 0.05D;
                    double d2 = pos.getZ() + random.nextDouble();
                    level.addParticle(ParticleTypes.DRIPPING_WATER, d0, d1, d2, 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    // snow: ice under thin snow melts the snow first; under thick snow it stays
    @Inject(method = "melt", at = @At("HEAD"), cancellable = true)
    private void srm_melt(BlockState blockState, Level level, BlockPos blockPos, CallbackInfo ci) {
        BlockPos above = blockPos.above();
        BlockState stateAbove = level.getBlockState(above);
        if (stateAbove.getBlock() instanceof SnowLayerBlock) {
            if (stateAbove.getValue(BlockStateProperties.LAYERS) < 5) {
                level.removeBlock(above, false);
            } else {
                ci.cancel();
            }
        }
    }
}
