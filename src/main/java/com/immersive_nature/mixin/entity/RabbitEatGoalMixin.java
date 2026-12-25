package com.immersive_nature.mixin.entity;

import net.minecraft.world.level.block.Block;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.blocks.WeedsBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net/minecraft/world/entity/animal/Rabbit$RaidGardenGoal")
public abstract class RabbitEatGoalMixin extends MoveToBlockGoal {

    @Shadow
    private boolean canRaid;

    protected RabbitEatGoalMixin(PathfinderMob pathfinderMob, double v, int i) {
        super(pathfinderMob, v, i);
    }

    /** Rabbits also raid gardens on the farmlands of the mod. */
    @WrapOperation(method = "isValidTarget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean immersiveNature$allFarmland(BlockState state, Block farmland, Operation<Boolean> original) {
        return original.call(state, farmland) || state.is(ModTags.FERTILE_BLOCKS);
    }

    @Inject(method = "isValidTarget", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/LevelReader;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
            ordinal = 1),
            cancellable = true)
    private void isTempting(LevelReader levelReader, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BlockState blockstate = levelReader.getBlockState(pos.above());
        if (blockstate.getBlock() instanceof WeedsBlock weedsBlock && weedsBlock.isMaxAge(blockstate)) {
            this.canRaid = true;
            cir.setReturnValue(true);
        }
    }
}