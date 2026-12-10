// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.fluids.mixin.mixins;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.At.Shift;
import com.immersive_nature.fluids.FlowingFluids;

@Mixin(
   value = {LiquidBlockRenderer.class},
   priority = 1001
)
public abstract class MixinLiquidBlockRenderer {
   @ModifyVariable(
      method = {"tesselate"},
      at = @At(
         value = "INVOKE_ASSIGN",
         target = "Lnet/minecraft/world/level/material/FluidState;getFlow(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/Vec3;",
         shift = Shift.AFTER
      ),
      ordinal = 0
   )
   private Vec3 ff$alterFlowDir(Vec3 value) {
      return FiniteFluids.enableMod && FiniteFluids.hideFlowingTexture ? Vec3.ZERO : value;
   }
}
