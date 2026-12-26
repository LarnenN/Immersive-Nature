package com.immersive_nature.mixin.plants;

import com.immersive_nature.fluids.FFFluidUtils;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.FrogspawnBlock;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Frogspawn floats on water of any level. */
@Mixin(FrogspawnBlock.class)
public abstract class FrogspawnBlockMixin {
    @ModifyExpressionValue(method = "mayPlaceOn", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/material/FluidState;getType()Lnet/minecraft/world/level/material/Fluid;"))
    private static Fluid immersiveNature$anyLevel(Fluid fluid) {
        return FFFluidUtils.still(fluid);
    }
}
