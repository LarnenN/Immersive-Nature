package com.immersive_nature.mixin.plants;

import com.immersive_nature.fluids.FFFluidUtils;
import net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacer;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Predicate;

/** Mangrove roots take water in only from full blocks of it: they hold all 8 levels. */
@Mixin(RootPlacer.class)
public abstract class RootPlacerMixin {
    @ModifyArg(method = "getPotentiallyWaterloggedState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelSimulatedReader;isFluidAtPosition(Lnet/minecraft/core/BlockPos;Ljava/util/function/Predicate;)Z"))
    private Predicate<FluidState> immersiveNature$fullWater(Predicate<FluidState> water) {
        return fluid -> water.test(fluid) && FFFluidUtils.holdsPlant(fluid);
    }
}
