package com.immersive_nature.mixin.fluids;

import com.immersive_nature.fluids.FastFluidInteractions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.FluidInteractionRegistry;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

/**
 * Remembers which fluid interactions only check the type of the neighbouring fluid: Forge makes exactly that check
 * (level.getFluidState(neighbour).getFluidType() == type) in this constructor. See FastFluidInteractions.
 */
@Mixin(value = FluidInteractionRegistry.InteractionInformation.class, remap = false)
public abstract class FluidInteractionInfoMixin {

    @Inject(method = "<init>(Lnet/minecraftforge/fluids/FluidType;Ljava/util/function/Function;)V", at = @At("RETURN"))
    private void immersiveNature$rememberTypeCheck(FluidType type, Function<FluidState, BlockState> getState, CallbackInfo ci) {
        FastFluidInteractions.rememberTypeCheck(((FluidInteractionRegistry.InteractionInformation) (Object) this).predicate(), type);
    }
}
