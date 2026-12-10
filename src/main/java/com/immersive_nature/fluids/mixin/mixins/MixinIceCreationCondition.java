// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.fluids.mixin.mixins;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.immersive_nature.fluids.FlowingFluids;

@Mixin({Biome.class})
public class MixinIceCreationCondition {
   @WrapOperation(
      method = {"shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/material/FluidState;getType()Lnet/minecraft/world/level/material/Fluid;"
      )}
   )
   private Fluid ff$freeze(FluidState instance, Operation<Fluid> original) {
      return (Fluid)(instance != null
            && FiniteFluids.enableMod
            && FiniteFluids.isWaterAllowed()
            && instance.getType() == Fluids.FLOWING_WATER
            && instance.getAmount() >= FiniteFluids.minWaterLevelForIce
         ? Fluids.WATER
         : (Fluid)original.call(new Object[]{instance}));
   }
}
