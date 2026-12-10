package com.immersive_nature.forge.mixins;

import com.immersive_nature.forge.FluidTriggers;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A block next to a fluid changed: the full interaction check (Forge's rules and Immersive Nature's fluid generators)
 * is only needed when the new block can take part in one of that fluid's rules (see FluidTriggers). Otherwise the
 * answer is "no interaction" and the fluid gets its tick scheduled as before.
 */
@Mixin(LiquidBlock.class)
public abstract class LiquidBlockNeighborMixin {

    @WrapOperation(method = "neighborChanged", require = 0,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraftforge/fluids/FluidInteractionRegistry;canInteract(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean immersiveNature$onlyCheckWhatChanged(Level level, BlockPos pos, Operation<Boolean> original,
                                                        @Local(argsOnly = true) BlockState state,
                                                        @Local(argsOnly = true, ordinal = 1) BlockPos fromPos) {
        if (!FluidTriggers.mayInteract(state.getFluidState(), level.getBlockState(fromPos))) return false;
        return original.call(level, pos);
    }
}
