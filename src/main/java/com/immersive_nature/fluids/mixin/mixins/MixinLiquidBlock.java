// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.fluids.mixin.mixins;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.immersive_nature.fluids.FFFluidUtils;
import com.immersive_nature.fluids.FlowingFluids;

@Mixin({LiquidBlock.class})
public abstract class MixinLiquidBlock extends Block implements BucketPickup {
   @Shadow
   @Final
   protected FlowingFluid fluid;

   public MixinLiquidBlock() {
      super(null);
   }

   // Immersive Nature: Forge never calls LiquidBlock#shouldSpreadLiquid (it asks FluidInteractionRegistry instead), so
   // the lava-meets-water rules live in FluidInteractionRegistryMixin and LavaMeetsWater.

   @Inject(
      method = {"pickupBlock"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void ff$modifyBucket(
      CallbackInfoReturnable<ItemStack> cir,
      @Local(argsOnly = true,ordinal = 0) LevelAccessor levelAccessor,
      @Local(argsOnly = true,ordinal = 0) BlockPos blockPos
   ) {
      if (((ItemStack)cir.getReturnValue()).isEmpty() && FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(this.fluid)) {
         int level = FFFluidUtils.collectConnectedFluidAmountAndRemove(levelAccessor, blockPos, 1, 8, this.fluid);
         if (level > 0) {
            if (level >= 8) {
               cir.setReturnValue(new ItemStack(this.fluid.getBucket()));
            } else {
               ItemStack stack = new ItemStack(this.fluid.getBucket());
               stack.setDamageValue(8 - level);
               cir.setReturnValue(stack);
            }
         }
      }
   }
}
