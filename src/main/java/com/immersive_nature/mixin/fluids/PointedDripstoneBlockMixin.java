package com.immersive_nature.mixin.fluids;

import com.immersive_nature.fluids.FFFluidUtils;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Dripstone drips and grows under water and lava of any level. */
@Mixin(PointedDripstoneBlock.class)
public abstract class PointedDripstoneBlockMixin {
    // what is above the stalactite (a lambda in getFluidAboveStalactite)
    @ModifyArg(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/PointedDripstoneBlock$FluidInfo;<init>(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private static Fluid immersiveNature$anyLevel(Fluid fluid) {
        return FFFluidUtils.still(fluid);
    }

    @WrapOperation(method = "canGrow", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;isSource()Z"))
    private static boolean immersiveNature$anyLevel(FluidState state, Operation<Boolean> original) {
        return original.call(state) || FFFluidUtils.still(state.getType()) != state.getType();
    }
}
