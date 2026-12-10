package com.immersive_nature.forge.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fire burns a block either by removing it (fireConsume below, see ModEvents.onFireConsume) or by
 * replacing it with fire. The second way had no charring: logs, planks and Dynamic Trees branches only charred
 * when fire removed them (and a DT branch replaced by fire drops the whole tree above it). Here wood that would
 * turn into fire can char instead, with the same chances.
 */
@Mixin(FireBlock.class)
public abstract class FireCharBranchMixin {

    @WrapOperation(method = "tryCatchFire", remap = false, require = 0,
            at = @At(value = "INVOKE", remap = true,
                    target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean immersiveNature$charBranchInsteadOfFire(Level level, BlockPos pos, BlockState fire, int flags, Operation<Boolean> original) {
        if (level instanceof ServerLevel serverLevel) {
            BlockState old = level.getBlockState(pos);
            BlockState charred = com.immersive_nature.events.ModEvents.charInsteadOfFire(serverLevel, pos, old);
            boolean done = original.call(level, pos, charred != null ? charred : fire, flags);
            if (done) com.immersive_nature.events.ModEvents.afterBurn(serverLevel, pos, old, charred != null ? charred : fire);
            return done;
        }
        return original.call(level, pos, fire, flags);
    }

    /** fire burnt the block away: ModEvents.onFireConsume may leave charred wood or ash instead of air */
    @WrapOperation(method = "tryCatchFire", remap = false, require = 0,
            at = @At(value = "INVOKE", remap = true,
                    target = "Lnet/minecraft/world/level/Level;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean immersiveNature$fireConsume(Level level, BlockPos pos, boolean isMoving, Operation<Boolean> original,
                                                @Local BlockState oldState, @Local(argsOnly = true) net.minecraft.core.Direction face) {
        var event = new com.immersive_nature.events.FireConsumeEvent(pos, level, oldState, face);
        com.immersive_nature.events.ModEvents.onFireConsume(event);
        BlockState newState = event.getFinalState();
        if (newState != null) return level.setBlockAndUpdate(pos, newState);
        return original.call(level, pos, isMoving);
    }
}
