package com.immersive_nature.mixin.entity;

import com.immersive_nature.reg.ModTags;
import com.immersive_nature.util.WeatheringHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.EatBlockGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Sheep eat the grass of all grassy soils, the bare soil under it stays. */
@Mixin(EatBlockGoal.class)
public abstract class EatBlockGoalMixin {

    @WrapOperation(method = {"canUse", "tick"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean immersiveNature$allGrass(BlockState state, Block grass, Operation<Boolean> original) {
        return original.call(state, grass) || state.is(ModTags.GRASSY_BLOCKS);
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean immersiveNature$soilStays(Level level, BlockPos pos, BlockState dirt, int flags, Operation<Boolean> original) {
        return original.call(level, pos, WeatheringHelper.SOILS.previous(level.getBlockState(pos)).orElse(dirt), flags);
    }
}
