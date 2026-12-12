package com.immersive_nature.mixin.compat.dynamictrees;

import com.immersive_nature.integrations.DynamicTreesCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.ferreusveritas.dynamictrees.block.rooty.RootyBlock", remap = false)
public abstract class DTRootyBlockMixin {

    // thin aerial roots let light through
    // getLightBlock
    @Inject(method = "m_7753_(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void immersiveNature$thinRootsLetLightIn(BlockState state, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (DynamicTreesCompat.isThinAerialRoot(state)) cir.setReturnValue(1);
    }

    // charred roots color
    @Inject(method = "rootColor(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void immersiveNature$charredRootColor(BlockState state, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        Integer color = DynamicTreesCompat.charredRootColor(this, state, level, pos);
        if (color != null) cir.setReturnValue(color);
    }
}
