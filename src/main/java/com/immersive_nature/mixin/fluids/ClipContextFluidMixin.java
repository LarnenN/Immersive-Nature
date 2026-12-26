package com.immersive_nature.mixin.fluids;

import com.immersive_nature.fluids.FFFluidUtils;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lily pads, frogspawn and spawn eggs can be put on water of any level (they look for a full block of it). */
@Mixin(ClipContext.Fluid.class)
public abstract class ClipContextFluidMixin {
    @ModifyReturnValue(method = "canPick", at = @At("RETURN"))
    private boolean immersiveNature$anyLevel(boolean picks, FluidState state) {
        return picks || (Object) this == ClipContext.Fluid.SOURCE_ONLY && FFFluidUtils.still(state.getType()) != state.getType();
    }
}
