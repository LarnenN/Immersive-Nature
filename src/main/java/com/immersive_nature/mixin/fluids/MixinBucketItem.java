// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.mixin.fluids;

import com.immersive_nature.blocks.KeepsFluid;
import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.immersive_nature.fluids.FFBucketItem;
import com.immersive_nature.fluids.FFFluidUtils;

@Mixin({BucketItem.class})
public abstract class MixinBucketItem extends Item implements FFBucketItem {
   public MixinBucketItem(Properties properties) {
      super(properties);
   }

   @Shadow
   public static ItemStack getEmptySuccessItem(ItemStack itemStack, Player player) {
      return null;
   }

   /** What is in it: the field "content" is not set in the buckets of fish and in some of other mods. */
   @Shadow(remap = false)
   public abstract Fluid getFluid();

   @Shadow
   public abstract void checkExtraContent(@Nullable Player var1, Level var2, ItemStack var3, BlockPos var4);

   @Shadow
   protected abstract void playEmptySound(@Nullable Player var1, LevelAccessor var2, BlockPos var3);

   @ModifyArg(
      method = {"use"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/BucketItem;getPlayerPOVHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/ClipContext$Fluid;)Lnet/minecraft/world/phys/BlockHitResult;"
      ),
      index = 2
   )
   private net.minecraft.world.level.ClipContext.Fluid flowing_fluids$allowAnyFluid(net.minecraft.world.level.ClipContext.Fluid par3) {
      return FiniteFluids.enableMod && par3 == net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY
         ? net.minecraft.world.level.ClipContext.Fluid.ANY
         : par3;
   }

   @Inject(
      method = {"use"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void flowing_fluids$alterBehaviourIfPartial(
      Level level, Player player, InteractionHand interactionHand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir
   ) {
      if (FiniteFluids.enableMod && this.getFluid() instanceof FlowingFluid && FiniteFluids.isFluidAllowed(this.getFluid())) {
         ItemStack heldBucket = player.getItemInHand(interactionHand);
         BlockHitResult blockHitResult = getPlayerPOVHitResult(level, player, net.minecraft.world.level.ClipContext.Fluid.ANY);
         // mods that protect land may forbid it, as with any bucket
         InteractionResultHolder<ItemStack> decided = ForgeEventFactory.onBucketUse(player, level, heldBucket, blockHitResult);
         if (decided != null) {
            cir.setReturnValue(decided);
            return;
         }
         if (blockHitResult.getType() != Type.MISS && blockHitResult.getType() == Type.BLOCK) {
            BlockPos blockPos = blockHitResult.getBlockPos();
            Direction direction = blockHitResult.getDirection();
            BlockPos blockPos2 = blockPos.relative(direction);
            if (level.mayInteract(player, blockPos) && player.mayUseItemAt(blockPos2, direction, heldBucket)) {
               BlockState blockState = level.getBlockState(blockPos);
               FluidState fluidState = level.getFluidState(blockPos);
               BlockPos blockPos3 = (!(blockState.getBlock() instanceof LiquidBlockContainer) || this.getFluid() != Fluids.WATER)
                     && (!this.getFluid().isSame(fluidState.getType()) || fluidState.getAmount() >= 8)
                  ? blockPos2
                  : blockPos;
               int amount = 8 - heldBucket.getDamageValue();
               int remainder = this.ff$emptyContents_AndGetRemainder(player, level, blockPos3, blockHitResult, amount, false);
               if (remainder != amount) {
                  this.checkExtraContent(player, level, heldBucket, blockPos3);
                  if (player instanceof ServerPlayer) {
                     CriteriaTriggers.PLACED_BLOCK.trigger((ServerPlayer)player, blockPos3, heldBucket);
                  }

                  player.awardStat(Stats.ITEM_USED.get(this));
                  ItemStack resultBucket;
                  if (remainder == 0) {
                     resultBucket = getEmptySuccessItem(heldBucket, player);
                  } else {
                     resultBucket = this.ff$bucketOfAmount(heldBucket, remainder);
                  }

                  ItemStack itemStack2 = ItemUtils.createFilledResult(heldBucket, player, resultBucket);
                  cir.setReturnValue(InteractionResultHolder.sidedSuccess(itemStack2, level.isClientSide()));
               } else {
                  cir.setReturnValue(InteractionResultHolder.fail(heldBucket));
               }
            } else {
               cir.setReturnValue(InteractionResultHolder.fail(heldBucket));
            }
         } else {
            cir.setReturnValue(InteractionResultHolder.pass(heldBucket));
         }
      }
   }

   @Override
   public int ff$emptyContents_AndGetRemainder(
      @Nullable Player player, Level level, BlockPos blockPos, @Nullable BlockHitResult blockHitResult, int amount, boolean onlyModifyThatBlock
   ) {
      if (this.getFluid() instanceof FlowingFluid flowingFluid && FiniteFluids.isFluidAllowed(this.getFluid())) {
         BlockState state = level.getBlockState(blockPos);
         FluidState fluidState = level.getFluidState(blockPos);
         boolean fluidIsSameAsContent = this.getFluid().isSame(fluidState.getType());
         boolean canPlaceLiquidInPos = state.canBeReplaced(this.getFluid()) || state.isAir() || fluidIsSameAsContent;
         // A block that can hold liquid (a Dynamic Trees branch, a slab, a fence...) is never replaced by the water:
         // a full bucket waterlogs it if it can, otherwise the water goes in front of it, as in vanilla
         if (!state.isAir() && state.getBlock() instanceof LiquidBlockContainer container) {
            int holds = container instanceof KeepsFluid clay ? Math.max(1, clay.levelsInside()) : 8;
            if (amount >= holds && !fluidIsSameAsContent && container.canPlaceLiquid(level, blockPos, state, this.getFluid())) {
               container.placeLiquid(level, blockPos, state, flowingFluid.getSource(false));
               this.playEmptySound(player, level, blockPos);
               return amount - holds;
            }
            canPlaceLiquidInPos = false;
         }

         if (!canPlaceLiquidInPos) {
            if (blockHitResult == null) {
               return amount;
            }

            return this.ff$emptyContents_AndGetRemainder(
               player, level, blockHitResult.getBlockPos().relative(blockHitResult.getDirection()), null, amount, onlyModifyThatBlock
            );
         }

         if (FFFluidUtils.dimensionEvaporatesWaterVanilla(level) && this.getFluid().isSame(Fluids.WATER)) {
            int i = blockPos.getX();
            int j = blockPos.getY();
            int k = blockPos.getZ();
            level.playSound(
               player, blockPos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F
            );

            for (int l = 0; l < 8; l++) {
               level.addParticle(ParticleTypes.LARGE_SMOKE, (double)i + Math.random(), (double)j + Math.random(), (double)k + Math.random(), 0.0, 0.0, 0.0);
            }

            return 0;
         }

         if (!level.isClientSide() && level.getBlockState(blockPos).canBeReplaced(this.getFluid()) && !level.getBlockState(blockPos).liquid()) {
            level.destroyBlock(blockPos, true);
         }

         boolean success;
         int remainder;
         if (fluidIsSameAsContent) {
            int levelAtBlock = fluidState.getAmount();
            int total = levelAtBlock + amount;
            if (total > 8) {
               if (onlyModifyThatBlock) {
                  success = level.setBlock(blockPos, FFFluidUtils.getBlockForFluidByAmount(this.getFluid(), 8), 11);
                  remainder = total - 8;
               } else {
                  remainder = FFFluidUtils.addAmountToFluidAtPosWithRemainderAndTrySpreadIfFull(level, blockPos, flowingFluid, amount);
                  success = remainder != amount;
               }
            } else {
               success = level.setBlock(blockPos, FFFluidUtils.getBlockForFluidByAmount(this.getFluid(), total), 11);
               remainder = 0;
            }
         } else {
            success = level.setBlock(blockPos, FFFluidUtils.getBlockForFluidByAmount(this.getFluid(), amount), 11);
            remainder = 0;
         }

         if (success) {
            this.playEmptySound(player, level, blockPos);
         }

         return success ? remainder : amount;
      }

      return amount;
   }

   @Override
   public ItemStack ff$bucketOfAmount(ItemStack originalItemData, int amount) {
      if (amount == 0) {
         return Items.BUCKET.getDefaultInstance();
      } else if (!FiniteFluids.isFluidAllowed(this.getFluid())) {
         return originalItemData;
      } else {
         // Immersive Nature: a fish is out of its bucket with the first of the water, only water is left (it was still in it: two fish)
         ItemStack resultBucket = (Object)this instanceof MobBucketItem ? new ItemStack(this.getFluid().getBucket()) : originalItemData.copy();
         resultBucket.setDamageValue(8 - amount);
         return resultBucket;
      }
   }

   @Inject(
      method = {"<init>*"},
      at = {@At("TAIL")}
   )
   public void getMaxDamage(CallbackInfo ci) {
      this.maxDamage = 8;
   }

   /**
    * Immersive Nature: the damage of a bucket only says how full it is. The game took it for a worn out tool: two buckets
    * in the crafting grid were repaired into one, and both came back empty as well (iron out of nothing).
    */
   @Override
   public boolean isRepairable(ItemStack stack) {
      return false;
   }

   /** ...and no books on it: mending filled a bucket of lava with experience. */
   @Override
   public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
      return false;
   }

   public int getBarColor(ItemStack itemStack) {
      return FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(this.getFluid())
         ? this.getFluid().defaultFluidState().createLegacyBlock().getMapColor(null, null).col
         : super.getBarColor(itemStack);
   }

   @Override
   public Fluid ff$getFluid() {
      return this.getFluid();
   }
}
