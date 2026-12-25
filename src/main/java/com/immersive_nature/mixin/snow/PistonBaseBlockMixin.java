package com.immersive_nature.mixin.snow;

import com.immersive_nature.snow.block.WaterLoggableSnowVariant;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Pistons move stairs, slabs, fences, walls and gates that are covered with snow like bare ones. A covered block has a
 * block entity, and pistons don't move those: so it counts as the block inside, and just before it moves the snow is
 * shaken off.
 */
@Mixin(PistonBaseBlock.class)
public abstract class PistonBaseBlockMixin {

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private static void immersiveNature$pushUnderSnow(BlockState state, Level level, BlockPos pos, Direction movement, boolean allowDestroy,
                                                      Direction pistonFacing, CallbackInfoReturnable<Boolean> cir) {
        if (state.getBlock() instanceof WaterLoggableSnowVariant covered) {
            cir.setReturnValue(PistonBaseBlock.isPushable(covered.getRaw(state, level, pos), level, pos, movement, allowDestroy, pistonFacing));
        }
    }

    @ModifyExpressionValue(method = "moveBlocks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;getToPush()Ljava/util/List;"))
    private List<BlockPos> immersiveNature$shakeSnowOff(List<BlockPos> toPush, @Local(argsOnly = true) Level level) {
        for (BlockPos pos : toPush) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof WaterLoggableSnowVariant covered)) continue;
            level.setBlock(pos, covered.getRaw(state, level, pos), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (!level.isClientSide) level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(Blocks.SNOW.defaultBlockState()));
        }
        return toPush;
    }
}
