// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.mixin.compat.create;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.immersive_nature.fluids.ConnectedFluid;
import com.immersive_nature.fluids.FFFluidUtils;
import com.simibubi.create.content.fluids.OpenEndedPipe;
import com.simibubi.create.foundation.advancement.AdvancementBehaviour;
import com.simibubi.create.foundation.advancement.AllAdvancements;
import com.simibubi.create.infrastructure.config.AllConfigs;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The open ends of Create's pipes move finite fluid, always a full block's worth of it (8 levels = 1 bucket) at a time.
 * Create itself only pulls from full blocks and puts full blocks over whatever is there. The block in front of a pipe is
 * hardly ever full again once it was drained (the fluid around it levels out below 8), so the pipe stopped for good, and
 * what lay in front of an outlet was deleted. Here 8 levels are gathered from the fluid connected to that block, or
 * spread into the fluid and the air connected to it. Everything else (cauldrons, other fluids, the infinite pipes of the
 * config) is left to Create.
 */
@Pseudo
@Mixin({OpenEndedPipe.class})
public abstract class MixinPipe {
   @Shadow(remap = false)
   private Level world;
   @Shadow(remap = false)
   private BlockPos pos;
   @Shadow(remap = false)
   private BlockPos outputPos;

   @Inject(method = {"removeFluidFromSpace"}, at = {@At("HEAD")}, cancellable = true, remap = false, require = 0)
   private void ff$pull(boolean simulate, CallbackInfoReturnable<FluidStack> cir) {
      if (this.world == null || !this.world.isLoaded(this.outputPos) || !FiniteFluids.enableMod || FiniteFluids.create_infinitePipes) {
         return;
      }
      BlockState state = this.world.getBlockState(this.outputPos);
      FluidState fluidState = state.getFluidState();
      if (!(fluidState.getType() instanceof FlowingFluid flowing) || !FiniteFluids.isFluidAllowed(fluidState)
         || !(state.getBlock() instanceof LiquidBlock) && !state.hasProperty(BlockStateProperties.WATERLOGGED)) {
         return;
      }
      Pair<Integer, Runnable> bucket = FFFluidUtils.collectConnectedFluidAmountAndRemoveAction(this.world, this.outputPos, 8, 8, flowing);
      if (bucket.first() != 8) {
         cir.setReturnValue(FluidStack.EMPTY); // less than a bucket is left here
         return;
      }
      if (!simulate) {
         bucket.second().run();
         if (flowing.isSame(Fluids.WATER)) {
            AdvancementBehaviour.tryAward(this.world, this.pos, AllAdvancements.WATER_SUPPLY);
         }
      }
      cir.setReturnValue(new FluidStack(flowing.getSource(), 1000));
   }

   @Inject(method = {"provideFluidToSpace"}, at = {@At("HEAD")}, cancellable = true, remap = false, require = 0)
   private void ff$pour(FluidStack fluid, boolean simulate, CallbackInfoReturnable<Boolean> cir) {
      if (fluid.isEmpty()) {
         return;
      }
      Pair<Integer, Runnable> room = this.ff$roomFor(fluid.getFluid());
      if (room == null) {
         return;
      }
      if (room.first() != 0) {
         cir.setReturnValue(false); // no room for a whole bucket
         return;
      }
      if (!simulate) {
         room.second().run();
      }
      cir.setReturnValue(true);
   }

   /** Room for a bucket of this fluid in front of the pipe, or null: Create does it its own way. */
   @Unique
   private @Nullable Pair<Integer, Runnable> ff$roomFor(Fluid fluid) {
      if (this.world == null || !this.world.isLoaded(this.outputPos) || !FiniteFluids.enableMod || FiniteFluids.create_infinitePipes
         || !(fluid instanceof FlowingFluid flowing) || !FiniteFluids.isFluidAllowed(fluid)) {
         return null;
      }
      // here Create gets rid of the fluid
      if (!AllConfigs.server().fluids.pipesPlaceFluidSourceBlocks.get() || flowing.isSame(Fluids.WATER) && this.world.dimensionType().ultraWarm()) {
         return null;
      }
      // only into air or the same fluid: what fluids do to each other, and blocks that hold water, are Create's
      BlockState state = this.world.getBlockState(this.outputPos);
      if (!state.isAir() && !(state.getBlock() instanceof LiquidBlock && state.getFluidState().getType().isSame(fluid))) {
         return null;
      }
      return ConnectedFluid.findRoom(this.world, this.outputPos, 8, flowing, 80, true, true, null, false);
   }
}
