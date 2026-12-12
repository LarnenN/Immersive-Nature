package com.immersive_nature.mixin.compat.dynamictrees;

import com.immersive_nature.integrations.DynamicTreesCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The shell blocks around a thick Dynamic Trees trunk burn like the trunk (Dynamic Trees makes them fireproof, so fire
 * never reached thick trunks). When fire burns a shell, the trunk chars and the shell stays (see
 * DynamicTreesCompat.burnShell).
 */
@Pseudo
@Mixin(targets = "com.ferreusveritas.dynamictrees.block.branch.TrunkShellBlock", remap = false)
public abstract class DTTrunkShellMixin {

    @Inject(method = "isFlammable(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void immersiveNature$burnsLikeTrunk(BlockState state, BlockGetter level, BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(DynamicTreesCompat.shellFlammability(level, pos, state, face, false) > 0);
    }

    @Inject(method = "getFlammability(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)I",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void immersiveNature$flammabilityOfTrunk(BlockState state, BlockGetter level, BlockPos pos, Direction face, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(DynamicTreesCompat.shellFlammability(level, pos, state, face, false));
    }

    /** How eagerly fire spreads to the shell: as to the trunk. */
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return DynamicTreesCompat.shellFlammability(level, pos, state, face, true);
    }
}
