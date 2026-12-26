package com.immersive_nature.mixin.compat.biomesoplenty;

import com.immersive_nature.fluids.FFFluidUtils;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** The waterlilies and huge lily pads of Biomes O' Plenty float on water of any level, as the lily pads of the game do. */
@Pseudo
@Mixin(targets = {"biomesoplenty.block.WaterlilyBlockBOP", "biomesoplenty.block.HugeLilyPadBlock"}, remap = false)
public abstract class BopLilyMixin {
    // mayPlaceOn: FluidState.getType of the water
    @ModifyExpressionValue(method = "m_6266_", remap = false, require = 0, at = @At(value = "INVOKE", ordinal = 0, remap = false,
            target = "Lnet/minecraft/world/level/material/FluidState;m_76152_()Lnet/minecraft/world/level/material/Fluid;"))
    private Fluid immersiveNature$anyLevel(Fluid fluid) {
        return FFFluidUtils.still(fluid);
    }
}
