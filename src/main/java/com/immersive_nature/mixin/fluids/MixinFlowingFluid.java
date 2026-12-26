// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.mixin.fluids;

import com.immersive_nature.blocks.KeepsFluid;
import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.immersive_nature.fluids.FFFlowListenerLevel;
import com.immersive_nature.fluids.FFFluidUtils;
import com.immersive_nature.fluids.FlowingFluids;

@Mixin({FlowingFluid.class})
public abstract class MixinFlowingFluid extends Fluid {
   @Unique
   private static boolean ff$handleWaterLoggedFlowAndReturnIfHandled(
      Level level, BlockPos posFrom, FluidState fluidState, int amount, BlockState thisState, BlockPos posTo, BlockState stateTo, int destFluidAmount,
      boolean flowingDown
   ) {
      boolean fromIsWaterloggable = thisState.getBlock() instanceof LiquidBlockContainer && thisState.getBlock() instanceof BucketPickup;
      if (!fromIsWaterloggable
         || (flowingDown ? !FiniteFluids.waterLogFlowMode.blocksFlowOutDown() : !FiniteFluids.waterLogFlowMode.blocksFlowOutSides())) {
         // Immersive Nature: the caller read posTo just before (nothing changed since), no need to read it again
         Block blockTo = stateTo.getBlock();
         boolean toIsWaterloggable = blockTo instanceof LiquidBlockContainer && blockTo instanceof BucketPickup;
         if (toIsWaterloggable && FiniteFluids.waterLogFlowMode.blocksFlowIn(flowingDown)) {
            return true;
         } else if (!fromIsWaterloggable && !toIsWaterloggable) {
            return false;
         } else {
            int totalAmount = destFluidAmount + amount;
            if (totalAmount < 8) {
               return true;
            } else {
               if (toIsWaterloggable && fromIsWaterloggable) {
                  FFFluidUtils.setFluidStateAtPosToNewAmount(level, posFrom, fluidState.getType(), 0);
                  FFFluidUtils.setFluidStateAtPosToNewAmount(level, posTo, fluidState.getType(), 8);
               } else if (toIsWaterloggable) {
                  FFFluidUtils.setFluidStateAtPosToNewAmount(level, posFrom, fluidState.getType(), totalAmount - 8);
                  FFFluidUtils.setFluidStateAtPosToNewAmount(level, posTo, fluidState.getType(), 8);
               } else {
                  if (destFluidAmount > 0) {
                     return true;
                  }

                  FFFluidUtils.setFluidStateAtPosToNewAmount(level, posFrom, fluidState.getType(), 0);
                  FFFluidUtils.setFluidStateAtPosToNewAmount(level, posTo, fluidState.getType(), 8);
               }

               return true;
            }
         }
      } else {
         return true;
      }
   }

   protected boolean isRandomlyTicking() {
      return FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(this) ? true : super.isRandomlyTicking();
   }

   protected void randomTick(Level level, BlockPos pos, FluidState state, RandomSource random) {
      super.randomTick(level, pos, state, random);
      if (FiniteFluids.enableMod
         && FiniteFluids.randomTickLevelingDistance > 0
         // Immersive Nature: reads inside the chunk being ticked go straight to that chunk (TickingChunk), same blocks
         && com.immersive_nature.util.TickingChunk.chunkAt(level, pos).getFluidTicks().count() < 16
         && FiniteFluids.isFluidAllowed(this)
         && !com.immersive_nature.util.TickingChunk.fluid(level, pos.above()).getType().isSame(this)) {
         int amount = state.getAmount();
         if (amount <= this.getDropOff(level)) {
            return;
         }

         // the game gives water its random tick twice, through its block and as a fluid, the second time still with the level
         // it had before the first: if a level was moved away then, moving it once more would make water out of nothing
         if (com.immersive_nature.util.TickingChunk.fluid(level, pos) != state) {
            return;
         }

         // water in slabs, stairs, chests, plants... is all 8 levels or none: taking one level emptied the whole block
         if (!(com.immersive_nature.util.TickingChunk.state(level, pos).getBlock() instanceof LiquidBlock)) {
            return;
         }

         int amountLess = amount - 1;
         Direction randomDirection = Plane.HORIZONTAL.getRandomDirection(level.getRandom());
         BiConsumer<MutableBlockPos, MutableBlockPos> move;
         if (level.getRandom().nextBoolean()) {
            move = (mbp, up) -> {
               mbp.move(randomDirection);
               up.move(randomDirection);
            };
         } else {
            Direction offStep = level.getRandom().nextBoolean() ? randomDirection.getClockWise() : randomDirection.getCounterClockWise();
            RandomSource rand = level.getRandom();
            move = (mbp, up) -> {
               Direction dir = rand.nextBoolean() ? randomDirection : offStep;
               mbp.move(dir);
               up.move(dir);
            };
         }

         MutableBlockPos movingDir = pos.mutable();
         MutableBlockPos movingDirAbove = pos.above().mutable();

         for (int i = 0; i < FiniteFluids.randomTickLevelingDistance; i++) {
            move.accept(movingDir, movingDirAbove);
            // Immersive Nature: up to 32 blocks is further than the next chunk: stop where the loaded chunks end instead
            // of waiting for the next one to be loaded or made
            if (!com.immersive_nature.util.TickingChunk.loadedAround(level, movingDir)) {
               return;
            }

            BlockState stateDir = com.immersive_nature.util.TickingChunk.state(level, movingDir);
            if (!(stateDir.getBlock() instanceof LiquidBlock)) {
               return;
            }

            FluidState fluidStateDir = stateDir.getFluidState();
            if (!fluidStateDir.getType().isSame(this)) {
               return;
            }

            if (com.immersive_nature.util.TickingChunk.fluid(level, movingDirAbove).getType().isSame(this)) {
               return;
            }

            int amountDir = fluidStateDir.getAmount();
            if (amountDir > amount) {
               return;
            }

            if (amountDir < amountLess) {
               FFFluidUtils.setFluidStateAtPosToNewAmount(level, movingDir, this, amountDir + 1);
               FFFluidUtils.setFluidStateAtPosToNewAmount(level, pos, this, amountLess);
               return;
            }
         }
      }
   }

   @Shadow
   protected abstract int getDropOff(LevelReader var1);

   @Shadow
   protected abstract void spreadTo(LevelAccessor var1, BlockPos var2, BlockState var3, Direction var4, FluidState var5);

   @Shadow
   protected abstract int getSlopeFindDistance(LevelReader var1);

   @Shadow
   public abstract int getAmount(FluidState var1);

   @Shadow
   public abstract Fluid getFlowing();

   @Inject(
      method = {"getOwnHeight"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ff$differentRenderHeight(FluidState state, CallbackInfoReturnable<Float> cir) {
      if (FiniteFluids.enableMod
         && FiniteFluids.isFluidAllowed(state)
         && FiniteFluids.fullLiquidHeight != FiniteFluids.LiquidHeight.REGULAR) {
         cir.setReturnValue(switch (FiniteFluids.fullLiquidHeight) {
            case BLOCK -> (float)state.getAmount() / 8.0F;
            case SLAB -> (float)state.getAmount() / 16.0F;
            case CARPET -> 0.0625F;
            case REGULAR_LOWER_BOUND -> ((float)state.getAmount() - 0.9F) * 0.8888889F / 7.0F;
            case BLOCK_LOWER_BOUND -> ((float)state.getAmount() - 0.9F) / 7.0F;
            default -> (float)state.getAmount() / 9.0F;
         });
      }
   }

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ff$tickMixin(Level level, BlockPos blockPos, FluidState fluidState, CallbackInfo ci) {
      if (FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(fluidState)) {
         ci.cancel();
         long statsStart = com.immersive_nature.util.Stats.start();
         try {
            ff$flowTick(level, blockPos, fluidState);
         } finally {
            com.immersive_nature.util.Stats.end(com.immersive_nature.util.Stats.Part.FLUID_FLOW, statsStart);
         }
      }
   }

   /** The Flowing Fluids flow step (was the body of ff$tickMixin; split out so /immersive_nature stats can time it). */
   @Unique
   private void ff$flowTick(Level level, BlockPos blockPos, FluidState fluidState) {
      {
         BlockState thisState = level.getBlockState(blockPos);
         if (thisState.getBlock() instanceof KeepsFluid || ff$isWaterPlant(thisState.getBlock()) && FFFluidUtils.waterBeside(level, blockPos)) return;
         FlowingFluids.isManeuveringFluids = true;
         int seaLevel = FFFluidUtils.seaLevel(level);
         boolean withinInfBiomeHeights = seaLevel == blockPos.getY() && blockPos.getY() > 0;
         boolean isWaterAndInfiniteBiome = fluidState.is(FluidTags.WATER)
            && withinInfBiomeHeights
            && FFFluidUtils.matchInfiniteBiomes(com.immersive_nature.util.TickingChunk.biome(level, blockPos))
            && level.getBrightness(LightLayer.SKY, blockPos) > 0;
         boolean haveListeners = !((FFFlowListenerLevel)level).ff$getFlowListenerPositions().isEmpty();
         List<Pair<BlockPos, Direction>> forListeners = haveListeners ? new ArrayList<>() : null;
         boolean wentDown = false;
         int initAmount = fluidState.getAmount();

         try {
            BlockPos posDown = blockPos.below();
            int remainingAmount = this.flowing_fluids$checkAndFlowDown(level, blockPos, fluidState, thisState, posDown, level.getBlockState(posDown), initAmount);
            if (remainingAmount != initAmount) {
               if (haveListeners) {
                  forListeners.add(Pair.of(blockPos, Direction.DOWN));
               }

               wentDown = true;
            }

            if (remainingAmount <= 0) {
               return;
            }

            // (what is left here now, not what was here before the step: else the water added here would be overwritten below)
            if (remainingAmount == 8 && thisState.liquid()) {
               BlockPos abovePos = blockPos.above();
               BlockState above = level.getBlockState(abovePos);
               if (above.liquid()) {
                  FluidState aboveF = above.getFluidState();
                  int aboveAmount = aboveF.getAmount();
                  if (aboveAmount > 0) {
                     FlowingFluid flow = (FlowingFluid)aboveF.getType();
                     if (FFFluidUtils.canFluidFlowFromPosToDirectionFitOverride(flow, level, abovePos, above, Direction.DOWN, blockPos, thisState)) {
                        Pair<Integer, Runnable> remainder = FFFluidUtils.placeConnectedFluidAmountAndPlaceActionAndNotify(
                           level, blockPos, aboveAmount, flow, 40, false, !FlowingFluids.pistonTick, haveListeners
                        );
                        if ((Integer)remainder.first() < aboveAmount) {
                           ((Runnable)remainder.second()).run();
                           FFFluidUtils.setFluidStateAtPosToNewAmount(level, abovePos, flow, (Integer)remainder.first());
                        }
                     }
                  }
               }
            }

            if (remainingAmount > this.getDropOff(level)) {
               Direction directionFinal = this.ff$flowToSides(level, blockPos, fluidState, remainingAmount, thisState);
               if (directionFinal != null && haveListeners) {
                  forListeners.add(Pair.of(blockPos, directionFinal));
               }
            } else if (FiniteFluids.flowToEdges) {
               Direction dir = this.flowing_fluids$getLowestSpreadableLookingFor4BlockDrops(level, blockPos, fluidState, 1, true);
               if (dir != null) {
                  BlockPos pos = blockPos.relative(dir);
                  this.flowing_fluids$setOrRemoveWaterAmountAt(level, blockPos, 0, thisState, dir);
                  this.flowing_fluids$spreadTo2(level, pos, level.getBlockState(pos), dir, remainingAmount);
                  if (haveListeners) {
                     forListeners.add(Pair.of(blockPos, dir));
                  }
               }
            }
         } finally {
            if (isWaterAndInfiniteBiome && seaLevel == blockPos.getY()) {
               BlockState now = level.getBlockState(blockPos);
               // (the water in slabs, stairs, chests... stays: the block itself would go)
               int amount = now.getBlock() instanceof LiquidBlock ? now.getFluidState().getAmount() : 0;
               if (amount > 0
                  && (amount <= this.getDropOff(level) || level.getRandom().nextFloat() < FiniteFluids.infiniteWaterBiomeDrainSurfaceChance)) {
                  FluidState below = level.getFluidState(blockPos.below());
                  if (below.getAmount() == 8 && below.is(FluidTags.WATER)) {
                     level.setBlockAndUpdate(blockPos, FFFluidUtils.getBlockForFluidByAmount(this, amount - 1));
                  }
               }
            }

            FlowingFluids.isManeuveringFluids = false;
            FlowingFluids.pistonTick = false;
            boolean hasListeners = haveListeners && !forListeners.isEmpty();
            if (initAmount > 4 && (hasListeners || level.getFluidState(blockPos).getAmount() != initAmount)) {
               FFFluidUtils.playFlowSound(level, blockPos, this);
            }

            if (hasListeners) {
               for (Pair<BlockPos, Direction> flow : forListeners) {
                  FFFluidUtils.notifyListeners(
                     level, (BlockPos)flow.left(), (Direction)flow.right(), this, wentDown && ((BlockPos)flow.left()).equals(blockPos)
                  );
               }
            }
         }
      }
   }

   /** Seagrass, kelp, reeds...: they hold water, but nothing takes it out of them. */
   @Unique
   private static boolean ff$isWaterPlant(Block block) {
      return block instanceof LiquidBlockContainer && !(block instanceof BucketPickup);
   }

   @Unique
   private Direction ff$flowToSides(Level level, BlockPos blockPos, FluidState fluidState, int amount, BlockState thisState) {
      Direction dir = this.flowing_fluids$getLowestSpreadableLookingFor4BlockDrops(level, blockPos, fluidState, amount, false);
      if (dir == null) {
         return null;
      } else {
         BlockPos posDir = blockPos.relative(dir);
         // Immersive Nature: the search just read this block (nothing changed since), no need to read it again
         BlockState stateDir = com.immersive_nature.fluids.FFSearch.get().around[dir.get2DDataValue()];
         int destFluidAmount = stateDir.getFluidState().getAmount();
         if (ff$handleWaterLoggedFlowAndReturnIfHandled(level, blockPos, fluidState, amount, thisState, posDir, stateDir, destFluidAmount, false)) {
            return dir;
         } else {
            int difference = amount - destFluidAmount;
            int averageLevel = destFluidAmount + difference / 2;
            boolean hasRemainder = difference % 2 != 0;
            int toAmount;
            if (hasRemainder) {
               toAmount = averageLevel + 1;
            } else {
               toAmount = averageLevel;
            }

            FFFluidUtils.setFluidStateAtPosToNewAmount(level, blockPos, fluidState.getType(), averageLevel);
            FFFluidUtils.setFluidStateAtPosToNewAmount(level, posDir, fluidState.getType(), toAmount);
            return dir;
         }
      }
   }

   @Unique
   private int flowing_fluids$checkAndFlowDown(
      Level level, BlockPos blockPos, FluidState fluidState, BlockState thisState, BlockPos posDown, BlockState stateDown, int amount
   ) {
      // Immersive Nature: the fluid of the block below, which the caller read just before
      FluidState downFState = stateDown.getFluidState();
      if (this.flowing_fluids$canSpreadTo(
         fluidState.getType(), fluidState.getAmount(), level, blockPos, thisState, Direction.DOWN, posDown, stateDown, downFState
      ) && !(amount == 1 && this.isSame(Fluids.WATER) && FFFluidUtils.withstandsOneLevel(stateDown))) {
         if (!downFState.isEmpty() && !downFState.getType().isSame(fluidState.getType())) {
            this.flowing_fluids$setOrRemoveWaterAmountAt(level, blockPos, amount - 1, thisState, Direction.DOWN);
            this.flowing_fluids$spreadTo2(level, posDown, stateDown, Direction.DOWN, 1);
            return amount - 1;
         }

         if (FiniteFluids.easyPistonPump && FiniteFluids.enablePistonPushing) {
            BlockState block = level.getBlockState(posDown.below());
            if (block.is(Blocks.MOVING_PISTON) && block.getValue(DirectionalBlock.FACING) == Direction.UP) {
               level.scheduleTick(blockPos, this, 10);
               FlowingFluids.pistonTick = true;
               return amount;
            }
         }

         int fluidDownAmount = downFState.getAmount();
         if (ff$handleWaterLoggedFlowAndReturnIfHandled(level, blockPos, fluidState, amount, thisState, posDown, stateDown, fluidDownAmount, true)) {
            return level.getFluidState(blockPos).getAmount();
         }

         int amountDestCanAccept = Math.min(8 - fluidDownAmount, amount);
         if (amountDestCanAccept > 0) {
            int destNewAmount = fluidDownAmount + amountDestCanAccept;
            int sourceNewAmount = amount - amountDestCanAccept;
            this.flowing_fluids$setOrRemoveWaterAmountAt(level, blockPos, sourceNewAmount, thisState, Direction.DOWN);
            this.flowing_fluids$spreadTo2(level, posDown, stateDown, Direction.DOWN, destNewAmount);
            return sourceNewAmount;
         }
      }

      return amount;
   }

   @Unique
   private void flowing_fluids$setOrRemoveWaterAmountAt(Level level, BlockPos blockPos, int amount, BlockState thisState, Direction direction) {
      if (amount > 0) {
         this.flowing_fluids$spreadTo2(level, blockPos, thisState, direction, amount);
      } else {
         FFFluidUtils.removeAllFluidAtPos(level, blockPos, this);
      }
   }

   @Inject(
      method = {"getNewLiquid"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void flowing_fluids$validateLiquidMixin(Level level, BlockPos blockPos, BlockState blockState, CallbackInfoReturnable<FluidState> cir) {
      if (FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(this)) {
         FluidState state = level.getFluidState(blockPos);
         cir.setReturnValue(FFFluidUtils.getStateForFluidByAmount(state.getType(), state.getAmount()));
      }
   }

   @Unique
   private static final Direction[] FF$HORIZONTAL = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

   /**
    * Immersive Nature: the same decision as Flowing Fluids' original (which neighbour the fluid flows to), made with
    * reusable arrays (FFSearch) instead of new maps, lists and pairs on every tick, and reading each block only once.
    */
   @Unique
   @Nullable
   private Direction flowing_fluids$getLowestSpreadableLookingFor4BlockDrops(
      Level level, BlockPos blockPos, FluidState fluidState, int amount, boolean requiresSlope
   ) {
      return this.ff$lowestSpreadable(level, blockPos, fluidState, amount, requiresSlope, FFFluidUtils.getCardinalsShuffle(level.random));
   }

   @Unique
   @Nullable
   private Direction ff$lowestSpreadable(Level level, BlockPos blockPos, FluidState fluidState, int amount, boolean requiresSlope, List<Direction> shuffled) {
      com.immersive_nature.fluids.FFSearch search = com.immersive_nature.fluids.FFSearch.get();
      search.begin();
      // (of two levels one flows on)
      search.oneLevel = amount <= 2 && this.isSame(Fluids.WATER);
      // the four blocks around, each read once; sorted by their fluid amount, lowest first (equal ones keep the shuffled order)
      Direction[] sorted = search.sorted;
      int[] sortedAmount = search.sortedAmount;
      int n = 0;
      for (Direction dir : shuffled) {
         BlockState stateDir = search.state(level, search.index(dir.getStepX(), dir.getStepZ()), blockPos.relative(dir));
         search.around[dir.get2DDataValue()] = stateDir;
         int amountDir = stateDir.getFluidState().getAmount();
         int j = n++;
         while (j > 0 && sortedAmount[j - 1] > amountDir) {
            sorted[j] = sorted[j - 1];
            sortedAmount[j] = sortedAmount[j - 1];
            j--;
         }
         sorted[j] = dir;
         sortedAmount[j] = amountDir;
      }

      Direction[] canSpread = search.canSpread;
      int count = 0;
      boolean anyFlowableNeighbours2LevelsLowerOrMore = requiresSlope;
      int amountMinusOne = amount - 1;
      BlockState blockState = level.getBlockState(blockPos);
      Fluid type = fluidState.getType();
      for (int k = 0; k < n; k++) {
         Direction direction = sorted[k];
         BlockPos posDir = blockPos.relative(direction);
         BlockState stateDir = search.around[direction.get2DDataValue()];
         FluidState fluidStateDir = stateDir.getFluidState();
         if (this.flowing_fluids$canSpreadToOptionallySameOrEmpty(
            type, amount, level, blockPos, blockState, direction, posDir, stateDir, fluidStateDir, requiresSlope
         )) {
            // (nor over the edge above such a block: it would stay in the air there)
            if (search.oneLevel && (FFFluidUtils.withstandsOneLevel(stateDir)
               || !requiresSlope && stateDir.isAir() && FFFluidUtils.withstandsOneLevel(level.getBlockState(posDir.below())))) {
               continue;
            }
            if (!anyFlowableNeighbours2LevelsLowerOrMore) {
               anyFlowableNeighbours2LevelsLowerOrMore = fluidStateDir.getAmount() < amountMinusOne;
            }
            canSpread[count++] = direction;
         }
      }

      if (count == 0) {
         return null;
      }
      boolean requiresSlopeWithOverride = requiresSlope || !anyFlowableNeighbours2LevelsLowerOrMore;
      Direction spreadDirection = this.ff$deepSearch(level, blockPos, fluidState, amount, requiresSlopeWithOverride, canSpread, count, search);
      return spreadDirection == null && !requiresSlopeWithOverride ? canSpread[0] : spreadDirection;
   }

   /**
    * Immersive Nature: the slope search as one breadth-first search over all start directions at once: every block is
    * looked at once and the search stops at the first drop found. It gives the direction of the original search (the
    * first direction, in the given order, of a shortest way to a drop).
    */
   @Unique
   @Nullable
   private Direction ff$deepSearch(
      Level level, BlockPos blockPos, FluidState fluidState, int amount, boolean requiresSlope, Direction[] dirs, int n,
      com.immersive_nature.fluids.FFSearch search
   ) {
      int slopeFindDistance = this.getSlopeFindDistance(level);
      if (slopeFindDistance < 1) {
         return null;
      }
      search.ensureRadius(slopeFindDistance + 2);
      Fluid fluid = fluidState.getType();
      search.setDown(search.index(0, 0), false);
      int sourceAmount = amount + 1;
      // a direction whose next block is already lower or can flow down wins right away (distance 0)
      for (int i = 0; i < n; i++) {
         Direction dir = dirs[i];
         int cell = search.index(dir.getStepX(), dir.getStepZ());
         BlockPos posDir = blockPos.relative(dir);
         if (!(search.state(level, cell, posDir).getFluidState().getAmount() >= amount - 1
            && !this.ff$canFlowDown(search, level, cell, posDir, fluid, requiresSlope))) {
            return dir;
         }
      }
      int size = 0;
      for (int i = 0; i < n; i++) {
         Direction dir = dirs[i];
         int cell = search.index(dir.getStepX(), dir.getStepZ());
         if (!search.visited(cell)) {
            search.visit(cell);
            search.layer[size] = cell;
            search.layerLabel[size] = (byte)i;
            size++;
         }
      }
      int ox = blockPos.getX();
      int y = blockPos.getY();
      int oz = blockPos.getZ();
      for (int distance = 1; size > 0 && (distance == 1 || distance < slopeFindDistance); distance++) {
         int found = distance + 1;
         int nextSize = 0;
         for (int k = 0; k < size; k++) {
            int cell = search.layer[k];
            int dx = search.dx(cell);
            int dz = search.dz(cell);
            BlockPos nodePos = new BlockPos(ox + dx, y, oz + dz);
            BlockState state = search.state(level, cell, nodePos);
            for (Direction searchDir : FF$HORIZONTAL) {
               int ndx = dx + searchDir.getStepX();
               int ndz = dz + searchDir.getStepZ();
               // like the original: the first step never turns straight back into the start block
               if (distance == 1 && ndx == 0 && ndz == 0) {
                  continue;
               }
               int searchCell = search.index(ndx, ndz);
               if (search.visited(searchCell)) {
                  continue;
               }
               BlockPos searchPos = nodePos.relative(searchDir);
               BlockState searchState = search.state(level, searchCell, searchPos);
               FluidState searchFluid = searchState.getFluidState();
               if (!this.flowing_fluids$canSpreadToOptionallySameOrEmpty(
                  fluid, sourceAmount, level, nodePos, state, searchDir, searchPos, searchState, searchFluid, requiresSlope
               ) || search.oneLevel && FFFluidUtils.withstandsOneLevel(searchState)) {
                  continue;
               }
               if (searchFluid.getAmount() < sourceAmount - 2 || this.ff$canFlowDown(search, level, searchCell, searchPos, fluid, requiresSlope)) {
                  // the first drop found in the nearest layer, from the earliest direction
                  return requiresSlope && found > slopeFindDistance ? null : dirs[search.layerLabel[k]];
               }
               search.visit(searchCell);
               search.next[nextSize] = searchCell;
               search.nextLabel[nextSize] = search.layerLabel[k];
               nextSize++;
            }
         }
         search.swapLayers();
         size = nextSize;
      }
      // no drop in reach: like the original search, any direction is fine only when a slope is not required
      return requiresSlope ? null : dirs[0];
   }

   /** Can the fluid flow down from this block (remembered per block for the current search). */
   @Unique
   private boolean ff$canFlowDown(com.immersive_nature.fluids.FFSearch search, Level level, int cell, BlockPos pos, Fluid fluid, boolean force) {
      if (search.downKnown(cell)) {
         return search.down(cell);
      }
      BlockState state = search.state(level, cell, pos);
      BlockPos posDown = pos.below();
      BlockState stateDown = level.getBlockState(posDown);
      boolean result = this.flowing_fluids$canSpreadToOptionallySameOrEmpty(
         fluid, 8, level, pos, state, Direction.DOWN, posDown, stateDown, stateDown.getFluidState(), force
      ) && !(search.oneLevel && FFFluidUtils.withstandsOneLevel(stateDown));
      search.setDown(cell, result);
      return result;
   }

   @Unique
   protected void flowing_fluids$spreadTo2(LevelAccessor levelAccessor, BlockPos blockPos, BlockState blockState, Direction direction, int amount) {
      this.spreadTo(levelAccessor, blockPos, blockState, direction, FFFluidUtils.getStateForFluidByAmount(this, amount));
   }

   /** Immersive Nature: spreading into air or into the same fluid only changes the level there (FFFluidUtils.changeLevel). */
   @WrapOperation(
      method = {"spreadTo"},
      require = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"
      )
   )
   private boolean immersiveNature$changeLevel(
      LevelAccessor level, BlockPos pos, BlockState now, int flags, Operation<Boolean> original, @Local(argsOnly = true) BlockState was
   ) {
      return flags == 3 && FFFluidUtils.isLevelChange(level, was, this)
         ? FFFluidUtils.changeLevel((ServerLevel)level, pos, was, now)
         : original.call(level, pos, now, flags);
   }

   @Unique
   private boolean flowing_fluids$canSpreadToOptionallySameOrEmpty(
      Fluid sourceFluid,
      int sourceAmount,
      BlockGetter blockGetter,
      BlockPos blockPos,
      BlockState blockState,
      Direction direction,
      BlockPos blockPos2,
      BlockState blockState2,
      FluidState fluidState2,
      boolean enforceSameFluidOrEmpty
   ) {
      return enforceSameFluidOrEmpty && !fluidState2.isEmpty() && !fluidState2.getType().isSame(sourceFluid)
         ? false
         : this.flowing_fluids$canSpreadTo(sourceFluid, sourceAmount, blockGetter, blockPos, blockState, direction, blockPos2, blockState2, fluidState2);
   }

   @Unique
   private boolean flowing_fluids$canSpreadTo(
      Fluid sourceFluid,
      int sourceAmount,
      BlockGetter blockGetter,
      BlockPos blockPos,
      BlockState blockState,
      Direction direction,
      BlockPos blockPos2,
      BlockState blockState2,
      FluidState fluidState2
   ) {
      return FFFluidUtils.canFluidFlowFromPosToDirection(
         (FlowingFluid)sourceFluid, sourceAmount, blockGetter, blockPos, blockState, direction, blockPos2, blockState2, fluidState2
      );
   }
}
