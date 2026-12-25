package com.immersive_nature.mixin.compat.create;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.simibubi.create.content.fluids.pipes.VanillaFluidTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A pipe of Create that empties a full cauldron gets the 3 levels of water in it (8 levels = 1000 mB), not a whole bucket. */
@Pseudo
@Mixin({VanillaFluidTargets.class})
public abstract class MixinCauldronTarget {
   @Inject(method = {"drainBlock"}, at = {@At("RETURN")}, cancellable = true, remap = false, require = 0)
   private static void immersiveNature$waterOfTheCauldron(Level level, BlockPos pos, BlockState state, boolean simulate, CallbackInfoReturnable<FluidStack> cir) {
      if (state.is(Blocks.WATER_CAULDRON) && !cir.getReturnValue().isEmpty()
         && FiniteFluids.enableMod && !FiniteFluids.create_infinitePipes && FiniteFluids.isFluidAllowed(Fluids.WATER)) {
         cir.setReturnValue(new FluidStack(Fluids.WATER, 3 * 1000 / 8));
      }
   }
}
