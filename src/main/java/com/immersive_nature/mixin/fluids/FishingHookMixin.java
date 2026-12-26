package com.immersive_nature.mixin.fluids;

import com.immersive_nature.fluids.FFFluidUtils;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Treasure can be fished out of any big enough water, also when its surface is not full. */
@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
    @WrapOperation(method = "getOpenWaterTypeForBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;isSource()Z"))
    private boolean immersiveNature$anyLevel(FluidState state, Operation<Boolean> original) {
        return original.call(state) || FFFluidUtils.still(state.getType()) != state.getType();
    }
}
