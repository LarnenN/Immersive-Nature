// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.mixin.fluids;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.immersive_nature.fluids.FFFluidUtils;
import com.immersive_nature.fluids.FlowingFluids;

@Mixin({WaterFluid.class})
public abstract class MixinWaterFluid extends FlowingFluid {
   @Unique
   private static Random random = new Random();

   @Shadow
   public abstract int getDropOff(LevelReader var1);

   @Shadow
   public abstract boolean isSame(Fluid var1);

   protected void randomTick(Level level, BlockPos blockPos, FluidState fluidState, RandomSource randomSource) {
      super.randomTick(level, blockPos, fluidState, randomSource);
      if (!level.isClientSide() && !fluidState.isEmpty() && FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(fluidState)) {
         if (!FiniteFluids.dontTickAtLocation(blockPos, level)) {
            int amount = fluidState.getAmount();
            // Immersive Nature: a full water block with water above it (inside a lake, river or ocean) cannot
            // evaporate, so skip the biome and weather lookups for it (most water random ticks)
            if (amount == 8 && !com.immersive_nature.util.TickingChunk.fluid(level, blockPos.above()).isEmpty()) return;
            // Immersive Nature: in the cold (Serene Seasons) the top layer of water freezes, also under roofs, leaves
            // and in caves; ice doesn't grow down through the water below it
            if (this.ff$tryFreeze(level, blockPos, amount)) return;
            if (!FlowingFluids.TWILIGHT_FOREST
               || amount != 1
               || !"twilightforest:twilight_portal".equals(BuiltInRegistries.BLOCK.getKey(level.getBlockState(blockPos).getBlock()).toString())) {
               boolean isWithinInfBiomeHeights = FiniteFluids.fastBiomeRefillAtSeaLevelOnly
                  ? FFFluidUtils.seaLevel(level) == blockPos.getY() || FFFluidUtils.seaLevel(level) - 1 == blockPos.getY()
                  : FFFluidUtils.seaLevel(level) == blockPos.getY() && blockPos.getY() > 0;
               // Immersive Nature: the biome (an expensive lookup) and the sky light are only worked out when a check
               // gets that far; most ticks fail their random chance first and never need them. Same results.
               com.immersive_nature.fluids.FFLazyLookup at = new com.immersive_nature.fluids.FFLazyLookup(level, blockPos);
               if (amount < 8) {
                  if (this.ff$tryBiomeFillOrDrain(level, blockPos, amount, level.random.nextFloat(), at, isWithinInfBiomeHeights)) {
                     return;
                  }

                  if (this.ff$tryEvaporateNether(level, blockPos, amount, level.random.nextFloat())) {
                     return;
                  }
               }
               // Immersive Nature: no Flowing Fluids rain refill here. Rain adds water only through rain water
               // (RainWater): it falls into the world as new water and then flows like any other water.

               this.ff$tryEvaporate(level, blockPos, amount, level.random.nextFloat(), at);
            }
         }
      }
   }

   @Unique
   private static final float ff$RAIN_SEA_LEVEL_DRAIN_CHANCE = 0.3F;

   @Unique
   private boolean ff$tryBiomeFillOrDrain(
      Level level, BlockPos blockPos, int amount, float chance, com.immersive_nature.fluids.FFLazyLookup at, boolean isWithinInfBiomeHeights
   ) {
      if (FFFluidUtils.seaLevel(level) == blockPos.getY()) {
         if (chance < FiniteFluids.infiniteWaterBiomeNonConsumeChance
            || chance < FiniteFluids.oceanRiverSwampRefillChance
            // in rain, extra water above sea level drains away faster (0.3 = the old rain_refill_chance default)
            || (level.isRaining() || level.isRainingAt(blockPos.above())) && chance < ff$RAIN_SEA_LEVEL_DRAIN_CHANCE) {
            FluidState below = level.getFluidState(blockPos.below());
            if (below.getAmount() == 8 && below.is(FluidTags.WATER) && at.hasSkyLight() && at.isInfBiome()) {
               level.setBlockAndUpdate(blockPos, FFFluidUtils.getBlockForFluidByAmount(this, amount - 2));
               return true;
            }
         }
      } else if (isWithinInfBiomeHeights && amount < 8 && chance < FiniteFluids.oceanRiverSwampRefillChance && at.isInfBiome() && at.hasSkyLight()) {
         level.setBlockAndUpdate(blockPos, FFFluidUtils.getBlockForFluidByAmount(this, amount + 2));
         return true;
      }

      return false;
   }

   @Unique
   /**
    * Immersive Nature: water evaporates one level at a time, puddles faster than ponds and lakes, but only where
    * nothing is above its surface (no roof, glass or leaves) and no rain falls on it. Water in oceans, rivers and swamps doesn't evaporate, and
    * neither does water inside waterlogged blocks.
    */
   private boolean ff$tryEvaporate(Level level, BlockPos blockPos, int amount, float chance, com.immersive_nature.fluids.FFLazyLookup at) {
      // Immersive Nature: water evaporates faster in summer and slower in winter (Climate, config seasons): the roll
      // is first checked against the fastest speed, the season is only looked up when it could pass
      if (chance >= FiniteFluids.evaporationChanceV2 * com.immersive_nature.seasons.Climate.maxEvaporation() || at.isInfBiome()) return false;
      if (!(level.getBlockState(blockPos).getBlock() instanceof net.minecraft.world.level.block.LiquidBlock)) return false;
      BlockPos above = blockPos.above();
      // nothing at all above it (no roof, glass or leaves) and no rain falling on it
      if (!level.getBlockState(above).isAir()
         || level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, above.getX(), above.getZ()) > above.getY()
         || level.isRainingAt(above)) return false;
      // ponds and lakes (a full block, or water with water below it) evaporate slower than puddles (config lake_evaporation)
      float lake = amount >= 8 || level.getFluidState(blockPos.below()).is(FluidTags.WATER) ? FiniteFluids.lakeEvaporation : 1;
      if (chance >= FiniteFluids.evaporationChanceV2 * lake * com.immersive_nature.seasons.Climate.evaporation(level, blockPos)) return false;
      level.setBlockAndUpdate(blockPos, amount <= 1 ? Blocks.AIR.defaultBlockState() : FFFluidUtils.getBlockForFluidByAmount(this, amount - 1));
      return true;
   }
   private boolean ff$tryFreeze(Level level, BlockPos blockPos, int amount) {
      if (amount < FiniteFluids.minWaterLevelForIce || level.random.nextInt(4) != 0) return false;
      if (!(level.getBlockState(blockPos).getBlock() instanceof net.minecraft.world.level.block.LiquidBlock)) return false;
      BlockPos above = blockPos.above();
      net.minecraft.world.level.block.state.BlockState up = level.getBlockState(above);
      if (!up.getFluidState().isEmpty() || up.getBlock() instanceof net.minecraft.world.level.block.IceBlock) return false;
      if (level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, blockPos) >= 10) return false;
      var biome = com.immersive_nature.util.TickingChunk.biome(level, blockPos);
      if (!com.immersive_nature.seasons.Climate.isCold(level, blockPos, biome)) return false;
      // oceans and rivers freeze only along their edges
      if (!com.immersive_nature.seasons.Climate.mayFreezeHere(level, blockPos, biome)) return false;
      level.setBlockAndUpdate(blockPos, Blocks.ICE.defaultBlockState());
      if (level instanceof net.minecraft.server.level.ServerLevel sl) {
         com.immersive_nature.snow.memory.SnowMemory.trackIce(sl, blockPos);
      }
      return true;
   }

   private boolean ff$tryEvaporateNether(Level level, BlockPos blockPos, int amount, float chance) {
      if (chance < FiniteFluids.evaporationNetherChance && com.immersive_nature.util.TickingChunk.biome(level, blockPos).is(BiomeTags.IS_NETHER)) {
         if (amount == 1) {
            level.setBlockAndUpdate(blockPos, Blocks.AIR.defaultBlockState());
         } else {
            level.setBlockAndUpdate(blockPos, FFFluidUtils.getBlockForFluidByAmount(this, amount - 3));
         }

         return true;
      } else {
         return false;
      }
   }

   @Inject(
      method = {"getSlopeFindDistance"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void ff$modifySlopeDistance(LevelReader level, CallbackInfoReturnable<Integer> cir) {
      if (FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(this)) {
         cir.setReturnValue(Mth.clamp(FiniteFluids.waterFlowDistance, 1, 64));
      }
   }

   @Inject(
      method = {"getTickDelay"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void ff$modifyTickDelay(LevelReader level, CallbackInfoReturnable<Integer> cir) {
      if (FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(this)) {
         int value = Mth.clamp(FiniteFluids.waterTickDelay, 1, 255);
         if (FiniteFluids.tickDelaySpread > 0) {
            value -= random.nextInt(FiniteFluids.tickDelaySpread + 1);
         }

         cir.setReturnValue(value);
      }
   }

   @WrapWithCondition(
      method = {"animateTick"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"
      )}
   )
   private boolean ff$cancelWaterSounds(Level instance, double d, double e, double f, SoundEvent arg, SoundSource arg2, float g, float h, boolean bl) {
      return !FiniteFluids.enableMod;
   }
}
