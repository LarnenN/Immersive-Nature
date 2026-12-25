// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.mixin.fluids;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.immersive_nature.fluids.FFBucketItem;

@Mixin({Bootstrap.class})
public abstract class MixinCauldronInteraction {
   @Inject(
      method = {"bootStrap"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/core/cauldron/CauldronInteraction;bootStrap()V",
         shift = Shift.AFTER
      )}
   )
   private static void ff$bootStrap(CallbackInfo ci) {
      CauldronInteraction.EMPTY.compute(Items.LAVA_BUCKET, (k, prev) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            if (!allow(Fluids.LAVA)) {
               return prev.interact(blockState, level, blockPos, player, interactionHand, itemStack);
            } else if (!level.isClientSide()) {
               if (!isUnderWater(level, blockPos) && itemStack.getDamageValue() == 0) {
                  player.awardStat(Stats.FILL_CAULDRON);
                  player.awardStat(Stats.ITEM_USED.get(itemStack.getItem()));
                  player.setItemInHand(interactionHand, ItemUtils.createFilledResult(itemStack, player, Items.BUCKET.getDefaultInstance()));
                  level.setBlockAndUpdate(blockPos, Blocks.LAVA_CAULDRON.defaultBlockState());
                  level.playSound(null, blockPos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
                  level.gameEvent(null, GameEvent.FLUID_PLACE, blockPos);
                  return result(true);
               } else {
                  return result(false);
               }
            } else {
               return result(true);
            }
         });
      CauldronInteraction.EMPTY
         .compute(
            Items.WATER_BUCKET,
            (k, prev) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> {
                  if (!allow(Fluids.WATER)) {
                     return prev.interact(blockState, level, blockPos, player, interactionHand, itemStack);
                  } else {
                     return !level.isClientSide()
                        ? pour(blockState, level, blockPos, player, interactionHand, itemStack, true)
                        : result(true);
                  }
               }
         );
      CauldronInteraction.WATER
         .compute(
            Items.WATER_BUCKET,
            (k, prev) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> {
                  if (!allow(Fluids.WATER)) {
                     return prev.interact(blockState, level, blockPos, player, interactionHand, itemStack);
                  } else {
                     return !level.isClientSide()
                           && pour(blockState, level, blockPos, player, interactionHand, itemStack, true) != result(true)
                        ? pour(blockState, level, blockPos, player, interactionHand, itemStack, false)
                        : result(true);
                  }
               }
         );
      CauldronInteraction.WATER
         .compute(
            Items.LAVA_BUCKET,
            (k, prev) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> !allow(Fluids.LAVA)
                     ? prev.interact(blockState, level, blockPos, player, interactionHand, itemStack)
                     : result(false)
         );
      CauldronInteraction.WATER
         .compute(
            Items.POWDER_SNOW_BUCKET,
            (k, prev) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> !allow()
                     ? prev.interact(blockState, level, blockPos, player, interactionHand, itemStack)
                     : result(false)
         );
      CauldronInteraction.WATER
         .compute(
            Items.BUCKET,
            (k, prev) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> {
                  if (!allow(Fluids.WATER)) {
                     return prev.interact(blockState, level, blockPos, player, interactionHand, itemStack);
                  } else {
                     return !level.isClientSide()
                        ? pour(blockState, level, blockPos, player, interactionHand, itemStack, false)
                        : result(true);
                  }
               }
         );
      CauldronInteraction.LAVA
         .compute(
            Items.WATER_BUCKET,
            (k, prev) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> !allow(Fluids.WATER)
                     ? prev.interact(blockState, level, blockPos, player, interactionHand, itemStack)
                     : result(false)
         );
      CauldronInteraction.LAVA
         .compute(
            Items.POWDER_SNOW_BUCKET,
            (k, prev) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> !allow()
                     ? prev.interact(blockState, level, blockPos, player, interactionHand, itemStack)
                     : result(false)
         );
      CauldronInteraction.POWDER_SNOW
         .compute(
            Items.LAVA_BUCKET,
            (k, prev) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> !allow(Fluids.LAVA)
                     ? prev.interact(blockState, level, blockPos, player, interactionHand, itemStack)
                     : result(false)
         );
      CauldronInteraction.POWDER_SNOW
         .compute(
            Items.WATER_BUCKET,
            (k, prev) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> !allow(Fluids.WATER)
                     ? prev.interact(blockState, level, blockPos, player, interactionHand, itemStack)
                     : result(false)
         );
   }

   @Unique
   private static boolean isUnderWater(Level arg, BlockPos arg2) {
      FluidState fluidState = arg.getFluidState(arg2.above());
      return fluidState.is(FluidTags.WATER);
   }

   @Unique
   private static boolean allow(Fluid fluid) {
      return allow() && FiniteFluids.isFluidAllowed(fluid);
   }

   @Unique
   private static boolean allow() {
      return FiniteFluids.enableMod;
   }

   @Unique
   private static InteractionResult result(boolean pass) {
      return pass ? InteractionResult.SUCCESS : InteractionResult.FAIL;
   }

   /**
    * Immersive Nature: pours from the bucket into the cauldron or back. A cauldron holds 3 levels of water, one at each
    * of its marks, just as a bottle holds one: no water comes from nowhere and none is lost.
    */
   @Unique
   private static InteractionResult pour(
      BlockState cauldron, Level level, BlockPos blockPos, Player player, InteractionHand interactionHand, ItemStack bucket, boolean in
   ) {
      int held = bucket.is(Items.BUCKET) ? 0 : 8 - bucket.getDamageValue();
      int mark = cauldron.is(Blocks.CAULDRON) ? 0 : cauldron.getValue(LayeredCauldronBlock.LEVEL);
      int moved = in ? Math.min(held, 3 - mark) : -Math.min(mark, 8 - held);
      if (moved == 0) return result(false);
      mark += moved;
      level.setBlockAndUpdate(blockPos, mark == 0 ? Blocks.CAULDRON.defaultBlockState()
         : Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, mark));
      player.awardStat(in ? Stats.FILL_CAULDRON : Stats.USE_CAULDRON);
      player.awardStat(Stats.ITEM_USED.get(bucket.getItem()));
      // one bucket of a stack of empty ones is filled, the others stay in the hand
      ItemStack water = bucket.is(Items.BUCKET) ? Items.WATER_BUCKET.getDefaultInstance() : bucket;
      player.setItemInHand(interactionHand, ItemUtils.createFilledResult(
         bucket, player, ((FFBucketItem) water.getItem()).ff$bucketOfAmount(water, held - moved)
      ));
      level.playSound(null, blockPos, in ? SoundEvents.BUCKET_EMPTY : SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
      level.gameEvent(null, in ? GameEvent.FLUID_PLACE : GameEvent.FLUID_PICKUP, blockPos);
      return result(true);
   }
}
