// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.fluids;

import com.immersive_nature.blocks.KeepsFluid;
import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.immersive_nature.util.Bundles;
import com.google.common.collect.Collections2;
import it.unimi.dsi.fastutil.Pair;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.LavaFluid;
import net.minecraft.world.level.material.WaterFluid;
import net.minecraft.world.level.redstone.NeighborUpdater;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

public class FFFluidUtils {
   private static final List<List<Direction>> HORIZONTAL_PERMUTATIONS = new ArrayList<>(Collections2.permutations(Plane.HORIZONTAL.stream().toList()));
   private static long lastFlowSoundTime = 0L;

   public static int seaLevel(LevelReader level) {
      // Immersive Nature: overrides are by dimension id (config fluids.refill_and_evaporation.dimension_sea_level_overrides),
      // looked up only when there are any (normally none)
      var overrides = FiniteFluids.dimensionSeaLevelOverrides;
      return overrides.isEmpty() ? level.getSeaLevel() : overrides.getOrDefault(dimensionId(level), level.getSeaLevel());
   }

   /** The dimension id of a level ("minecraft:overworld"), or "" if it can't be known (e.g. a client-only reader). */
   private static String dimensionId(LevelReader level) {
      if (level instanceof net.minecraft.world.level.Level l) return l.dimension().location().toString();
      if (level instanceof net.minecraft.world.level.ServerLevelAccessor a) return a.getLevel().dimension().location().toString();
      return "";
   }

   public static boolean dimensionEvaporatesWaterVanilla(LevelReader level) {
      return level.dimensionType().ultraWarm();
   }

   /**
    * Immersive Nature: plants that grow in water (seagrass, kelp, reeds...) hold all 8 levels of it, and die when it runs off.
    * In a pond that only gets lower they keep it as long as there is still water beside them, and die when it has dried up.
    */
   public static boolean waterBeside(LevelReader level, BlockPos pos) {
      for (Direction side : Plane.HORIZONTAL) {
         BlockState beside = level.getBlockState(pos.relative(side));
         if (beside.getBlock() instanceof LiquidBlock && beside.getFluidState().is(FluidTags.WATER)) {
            return true;
         }
      }
      return false;
   }

   /** What grows with water inside it (seagrass, sea pickles, mangrove roots) holds all 8 levels: in less water it would make the rest out of nothing. */
   public static boolean holdsPlant(FluidState water) {
      return water.getAmount() == 8 || !FiniteFluids.enableMod || !FiniteFluids.isWaterAllowed();
   }

   public static boolean canFluidFlowToNeighbourFromPos(LevelAccessor accessor, BlockPos pos, FlowingFluid fluid, int amount) {
      for (Direction direction : Plane.HORIZONTAL) {
         if (canFluidFlowFromPosToDirection(fluid, amount, accessor, pos, direction)) {
            return true;
         }
      }

      return false;
   }

   public static FluidState getStateForFluidByAmount(Fluid fluid, int amount) {
      if (amount < 1) {
         return Fluids.EMPTY.defaultFluidState();
      } else if (fluid instanceof FlowingFluid flowing) {
         return amount >= 8 ? flowing.getSource(false) : flowing.getFlowing(amount, false);
      } else {
         return amount >= 8 ? fluid.defaultFluidState() : (FluidState)fluid.defaultFluidState().trySetValue(FlowingFluid.LEVEL, amount);
      }
   }

   public static BlockState getBlockForFluidByAmount(Fluid fluid, int amount) {
      return getStateForFluidByAmount(fluid, amount).createLegacyBlock();
   }

   private static final Direction[] SHAPE_ORDER = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP};

   /**
    * Immersive Nature: one level of water washes nothing away: rails, redstone, torches, carpets and plants stay where they
    * are, and the water goes another way. Only fire it puts out, and snow it melts. (What can hold water in itself is
    * never washed away.)
    */
   public static boolean withstandsOneLevel(BlockState state) {
      Block block = state.getBlock();
      return !state.isAir() && !state.blocksMotion() && block != Blocks.SNOW
         && !(block instanceof LiquidBlock || block instanceof LiquidBlockContainer || block instanceof BaseFireBlock);
   }

   /**
    * Immersive Nature: only the level of water or lava changes here (it comes into air, gets higher or lower, or is
    * gone), on the server. Blocks that only hold a fluid and blocks it washes away are not meant.
    */
   public static boolean isLevelChange(LevelAccessor level, BlockState was, Fluid fluid) {
      return level instanceof ServerLevel server
         && !server.captureBlockSnapshots
         && (fluid instanceof WaterFluid || fluid instanceof LavaFluid)
         && (was.isAir() || was.getBlock() instanceof LiquidBlock && was.getFluidState().getType().isSame(fluid));
   }

   /**
    * Immersive Nature: does what level.setBlock(pos, now, 3) does, for a change of the level only (isLevelChange). These
    * are half the price of a water step, most of it telling the blocks around. The same fluid around is told to flow on
    * once and directly here: Minecraft tells it twice through its block, and the second time changes nothing. Every
    * other block around hears of the change as always.
    */
   public static boolean changeLevel(ServerLevel level, BlockPos changed, BlockState was, BlockState now) {
      BlockPos pos = changed.immutable();
      if (!higherOrLower(level, pos, was, now)) {
         // these flags are what a piston uses too: without the mark the fluid taken away here would be pushed aside
         boolean maneuvering = FlowingFluids.isManeuveringFluids;
         FlowingFluids.isManeuveringFluids = true;
         Bundles.flows = true;
         try {
            if (!level.setBlock(pos, now, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) {
               return false;
            }
         } finally {
            FlowingFluids.isManeuveringFluids = maneuvering;
            Bundles.flows = false;
         }
         if (level.getBlockState(pos) != now) {
            return true; // it turned into something else at once (lava into stone...), which told the blocks around itself
         }
      }

      BlockState wet = now.isAir() ? was : now;
      Block liquid = wet.getBlock();
      // (a rule of a mod or data pack could let the fluid react to itself or to air: then it is told as always, too)
      boolean onlyFlows = !FluidTriggers.mayInteract(wet.getFluidState(), now);
      ForgeEventFactory.onNeighborNotify(level, pos, now, EnumSet.allOf(Direction.class), false);
      // most of the blocks around are in the same section of the same chunk: they are read there
      LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
      LevelChunkSection section = chunk == null ? null : chunk.getSection(chunk.getSectionIndex(pos.getY()));
      MutableBlockPos side = new MutableBlockPos();
      int others = 0;
      for (Direction direction : NeighborUpdater.UPDATE_ORDER) {
         side.setWithOffset(pos, direction);
         boolean here = section != null && side.getX() >> 4 == pos.getX() >> 4 && side.getY() >> 4 == pos.getY() >> 4 && side.getZ() >> 4 == pos.getZ() >> 4;
         BlockState state = here ? section.getBlockState(side.getX() & 15, side.getY() & 15, side.getZ() & 15) : level.getBlockState(side);
         if (onlyFlows && state.getBlock() == liquid) {
            FlowSteps.wake(level, here ? section : null, side, state.getFluidState().getType());
         } else if (!state.isAir()) {
            others |= 1 << direction.ordinal();
            level.neighborChanged(side.immutable(), was.getBlock(), pos);
         }
      }
      if (others != 0) {
         for (Direction direction : SHAPE_ORDER) {
            if ((others & 1 << direction.ordinal()) != 0) {
               level.neighborShapeChanged(direction.getOpposite(), now, pos.relative(direction), pos, Block.UPDATE_CLIENTS, 511);
            }
         }
      }
      return true;
   }

   /**
    * Immersive Nature: the same water (or lava) gets higher or lower. For Minecraft that is a new block, and it works out
    * its light, the height of the ground, places for villagers, ways of the mobs and what the fluid reacts with, though
    * none of it can be different. Here the new level goes straight into the chunk and to the players, and the fluid flows
    * on from it. False (nothing done) for any other change; to and from a full block lava and water can react anew.
    */
   private static boolean higherOrLower(ServerLevel level, BlockPos pos, BlockState was, BlockState now) {
      Block block = now.getBlock();
      if (was.getBlock() != block || block != Blocks.WATER && block != Blocks.LAVA || was.getFluidState().isSource() != now.getFluidState().isSource()) {
         return false;
      }
      LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
      if (chunk == null) {
         return false;
      }
      LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(pos.getY()));
      section.setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, now);
      chunk.setUnsaved(true);
      Bundles.flows = true;
      level.getChunkSource().blockChanged(pos);
      Bundles.flows = false;
      FlowSteps.wake(level, section, pos, now.getFluidState().getType());
      return true;
   }

   /** Immersive Nature: the blocks of 1 to 8 levels of water and lava, ready-made: every step asks for two of them. */
   private static final class Levels {
      static final BlockState[] WATER = of(Fluids.WATER), LAVA = of(Fluids.LAVA);

      private static BlockState[] of(Fluid fluid) {
         BlockState[] levels = new BlockState[9];
         for (int i = 1; i <= 8; i++) {
            levels[i] = getBlockForFluidByAmount(fluid, i);
         }
         return levels;
      }
   }

   private static BlockState blockOf(Fluid fluid, int amount) {
      if (amount <= 8 && Fluids.WATER.isSame(fluid)) return Levels.WATER[amount];
      if (amount <= 8 && Fluids.LAVA.isSame(fluid)) return Levels.LAVA[amount];
      return getBlockForFluidByAmount(fluid, amount);
   }

   public static boolean setFluidStateAtPosToNewAmount(LevelAccessor levelAccessor, BlockPos pos, Fluid fluid, int newAmount) {
      if (newAmount < 1) {
         return removeAllFluidAtPos(levelAccessor, pos, fluid);
      } else {
         BlockState blockState = levelAccessor.getBlockState(pos);
         if (blockState.getBlock() instanceof LiquidBlockContainer liquidBlockContainer) {
            if (newAmount == 8) {
               return liquidBlockContainer.placeLiquid(levelAccessor, pos, blockState, getStateForFluidByAmount(fluid, newAmount));
            }

            if (blockState.getBlock() instanceof BucketPickup bucketPickup) {
               bucketPickup.pickupBlock(levelAccessor, pos, blockState);
               return true;
            }

            if (!blockState.canBeReplaced(fluid)) {
               return false;
            }
         }

         BlockState now = blockOf(fluid, newAmount);
         if (isLevelChange(levelAccessor, blockState, fluid)) {
            return changeLevel((ServerLevel)levelAccessor, pos, blockState, now);
         }

         if (!blockState.isAir() && fluid instanceof FlowingFluid flowingFluid) {
            flowingFluid.beforeDestroyingBlock(levelAccessor, pos, blockState);
         }

         return levelAccessor.setBlock(pos, now, 3);
      }
   }

   public static boolean removeAllFluidAtPos(LevelAccessor levelAccessor, BlockPos pos, Fluid fluid) {
      BlockState blockState = levelAccessor.getBlockState(pos);
      if (blockState.getBlock() instanceof KeepsFluid) {
         return false;
      } else if (blockState.getBlock() instanceof LiquidBlockContainer && blockState.getBlock() instanceof BucketPickup bucketPickup) {
         bucketPickup.pickupBlock(levelAccessor, pos, blockState);
         return true;
      } else {
         if (isLevelChange(levelAccessor, blockState, fluid)) {
            return changeLevel((ServerLevel)levelAccessor, pos, blockState, Blocks.AIR.defaultBlockState());
         }

         if (!blockState.isAir() && fluid instanceof FlowingFluid flowingFluid) {
            flowingFluid.beforeDestroyingBlock(levelAccessor, pos, blockState);
         }

         return levelAccessor.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
      }
   }

   /**
    * Immersive Nature: farmland that found water to stay wet drinks a level of it now and then (fluids:
    * farmland_drain_water_chance) - vanilla farmland and ours (loamy, silty, sandy, earthen clay) alike.
    */
   public static void farmlandDrinks(LevelReader level, BlockPos waterPos) {
      if (FiniteFluids.enableMod
              && FiniteFluids.farmlandDrainWaterChance > 0.0F
              && FiniteFluids.isWaterAllowed()
              && level instanceof ServerLevel serverLevel
              && serverLevel.random.nextFloat() <= FiniteFluids.farmlandDrainWaterChance) {
         removeAmountFromFluidAtPosWithRemainder(serverLevel, waterPos.immutable(), Fluids.WATER, 1);
      }
   }

   /** A block with water inside (a slab, a fence, stairs...): it holds all 8 levels or none. */
   private static boolean isFullOrEmpty(BlockState state) {
      return state.getBlock() instanceof LiquidBlockContainer && state.getBlock() instanceof BucketPickup;
   }

   public static int removeAmountFromFluidAtPosWithRemainder(LevelAccessor levelAccessor, BlockPos pos, Fluid fluid, int removeAmount) {
      FluidState state = levelAccessor.getFluidState(pos);
      if (state.getType().isSame(fluid) && !(levelAccessor.getBlockState(pos).getBlock() instanceof KeepsFluid)) {
         int currentAmount = state.getAmount();
         if (currentAmount <= removeAmount) {
            removeAllFluidAtPos(levelAccessor, pos, fluid);
            return removeAmount - currentAmount;
         } else if (isFullOrEmpty(levelAccessor.getBlockState(pos))) {
            // Immersive Nature: such a block can't give away one level of its 8: it gives all of them, but that much more
            // seldom (one drink of farmland emptied the slab with water in the middle of a field)
            if (levelAccessor.getRandom().nextInt(currentAmount) < removeAmount) {
               removeAllFluidAtPos(levelAccessor, pos, fluid);
            }
            return 0;
         } else {
            setFluidStateAtPosToNewAmount(levelAccessor, pos, fluid, currentAmount - removeAmount);
            return 0;
         }
      } else {
         return removeAmount;
      }
   }

   public static int addAmountToFluidAtPosWithRemainderAndTrySpreadIfFull(LevelAccessor levelAccessor, BlockPos pos, FlowingFluid fluid, int addAmount) {
      Pair<Integer, Runnable> data = placeConnectedFluidAmountAndPlaceAction(levelAccessor, pos, addAmount, fluid);
      if ((Integer)data.first() != addAmount) {
         ((Runnable)data.second()).run();
         return (Integer)data.first();
      } else {
         return addAmount;
      }
   }

   public static int addAmountToFluidAtPosWithRemainder(LevelAccessor levelAccessor, BlockPos pos, Fluid fluid, int addAmount) {
      FluidState state = levelAccessor.getFluidState(pos);
      if (state.isEmpty() || state.getType().isSame(fluid)) {
         int currentAmount = state.getAmount();
         if (currentAmount == 8) {
            return addAmount;
         }

         if (currentAmount + addAmount <= 8) {
            if (setFluidStateAtPosToNewAmount(levelAccessor, pos, fluid, currentAmount + addAmount)) {
               return 0;
            }
         } else if (setFluidStateAtPosToNewAmount(levelAccessor, pos, fluid, 8)) {
            return currentAmount + addAmount - 8;
         }
      }

      return addAmount;
   }

   public static boolean canFluidFlowFromPosToDirection(FlowingFluid fluid, int amount, LevelAccessor levelAccessor, BlockPos fromPos, Direction direction) {
      BlockPos blockPos2 = fromPos.relative(direction);
      BlockState blockState2 = levelAccessor.getBlockState(blockPos2);
      FluidState fluidState2 = blockState2.getFluidState();
      return canFluidFlowFromPosToDirection(
         fluid, amount, levelAccessor, fromPos, levelAccessor.getBlockState(fromPos), direction, blockPos2, blockState2, fluidState2
      );
   }

   public static boolean canFluidFlowFromPosToDirection(
      FlowingFluid sourceFluid,
      int sourceAmount,
      BlockGetter blockGetter,
      BlockPos blockPos,
      BlockState blockState,
      Direction direction,
      BlockPos blockPos2,
      BlockState blockState2,
      FluidState fluidState2
   ) {
      // Immersive Nature: from water to water or air (nearly every time) there is no wall and nothing that holds it back
      if (isOpen(blockState) && isOpen(blockState2) && (fluidState2.isEmpty() || fluidState2.getType().isSame(sourceFluid))) {
         return canFitIntoFluid(sourceFluid, fluidState2, direction, sourceAmount, blockState2);
      }
      return (
            fluidState2.canBeReplacedWith(blockGetter, blockPos2, sourceFluid, direction)
               || canFitIntoFluid(sourceFluid, fluidState2, direction, sourceAmount, blockState2)
         )
         && sourceFluid.canPassThroughWall(direction, blockGetter, blockPos, blockState, blockPos2, blockState2)
         && sourceFluid.canHoldFluid(blockGetter, blockPos2, blockState2, sourceFluid);
   }

   public static boolean canFluidFlowFromPosToDirectionFitOverride(
      FlowingFluid sourceFluid,
      BlockGetter blockGetter,
      BlockPos blockPos,
      BlockState blockState,
      Direction direction,
      BlockPos blockPos2,
      BlockState blockState2
   ) {
      return sourceFluid.canPassThroughWall(direction, blockGetter, blockPos, blockState, blockPos2, blockState2)
         && sourceFluid.canHoldFluid(blockGetter, blockPos2, blockState2, sourceFluid);
   }

   /** Immersive Nature: air, or nothing but water or lava: it has no shape, whole or half, that could stop a fluid. */
   private static boolean isOpen(BlockState state) {
      Block block = state.getBlock();
      return block == Blocks.WATER || block == Blocks.AIR || block == Blocks.CAVE_AIR || block == Blocks.LAVA;
   }

   private static boolean canFitIntoFluid(Fluid thisFluid, FluidState fluidStateTo, Direction direction, int amount, BlockState blockStateTo) {
      if (fluidStateTo.isEmpty()) {
         return true;
      } else if (fluidStateTo.getType().isSame(thisFluid)) {
         return direction == Direction.DOWN ? fluidStateTo.getAmount() < 8 : fluidStateTo.getAmount() < amount;
      } else {
         return false;
      }
   }

   public static Pair<Integer, Runnable> placeConnectedFluidAmountAndPlaceAction(
      LevelAccessor levelAccessor, BlockPos blockPos, int amountToPlace, FlowingFluid fluid
   ) {
      return placeConnectedFluidAmountAndPlaceAction(levelAccessor, blockPos, amountToPlace, fluid, 80, true, true);
   }

   public static Pair<Integer, Runnable> placeConnectedFluidAmountAndPlaceAction(
      LevelAccessor levelAccessor, BlockPos blockPos, int amountToPlace, FlowingFluid fluid, int depth, boolean doUp, boolean doDown
   ) {
      return placeConnectedFluidAmountAndPlaceActionAndNotify(levelAccessor, blockPos, amountToPlace, fluid, depth, doUp, doDown, false);
   }

   public static Pair<Integer, Runnable> placeConnectedFluidAmountAndPlaceActionAndNotify(
      LevelAccessor levelAccessor, BlockPos blockPos, int amountToPlace, FlowingFluid fluid, int depth, boolean doUp, boolean doDown, boolean notifyListeners
   ) {
      FluidState originalState = levelAccessor.getFluidState(blockPos);
      int originalAmount = originalState.getAmount();
      if (originalState.getType().isSame(fluid) && originalAmount > 0) {
         return originalAmount + amountToPlace <= 8 ? Pair.of(0, (Runnable)() -> {
            setFluidStateAtPosToNewAmount(levelAccessor, blockPos, fluid, originalAmount + amountToPlace);
            if (notifyListeners) {
               notifyListeners(levelAccessor, blockPos, Direction.DOWN, fluid, false);
            }
         }) : ConnectedFluid.findRoom(levelAccessor, blockPos, amountToPlace, fluid, depth, doUp, doDown, null, notifyListeners);
      } else {
         return Pair.of(amountToPlace, null);
      }
   }

   public static int collectConnectedFluidAmountAndRemove(
      LevelAccessor levelAccessor, BlockPos blockPos, int minAmountRequired, int maxAmountToFind, FlowingFluid fluid
   ) {
      Pair<Integer, Runnable> data = collectConnectedFluidAmountAndRemoveAction(levelAccessor, blockPos, minAmountRequired, maxAmountToFind, fluid);
      if ((Integer)data.first() != 0) {
         ((Runnable)data.second()).run();
         return (Integer)data.first();
      } else {
         return 0;
      }
   }

   public static Pair<Integer, Runnable> collectConnectedFluidAmountAndRemoveAction(
      LevelAccessor levelAccessor, BlockPos blockPos, int minAmountRequired, int maxAmountToFind, FlowingFluid fluid
   ) {
      return collectConnectedFluidAmountAndRemoveAction(levelAccessor, blockPos, minAmountRequired, maxAmountToFind, fluid, 40);
   }

   public static Pair<Integer, Runnable> collectConnectedFluidAmountAndRemoveAction(
      LevelAccessor levelAccessor, BlockPos blockPos, int minAmountRequired, int maxAmountToFind, FlowingFluid fluid, int depth
   ) {
      FluidState originalState = levelAccessor.getFluidState(blockPos);
      int originalAmount = originalState.getAmount();
      if (!originalState.getType().isSame(fluid) || originalAmount <= 0) {
         return Pair.of(0, null);
      } else if (originalAmount >= maxAmountToFind) {
         return Pair.of(maxAmountToFind, (Runnable)() -> removeAmountFromFluidAtPosWithRemainder(levelAccessor, blockPos, fluid, maxAmountToFind));
      } else {
         List<BlockPos> toCheck = new ArrayList<>();
         toCheck.add(blockPos);

         for (Direction direction : Direction.allShuffled(levelAccessor.getRandom())) {
            BlockPos offset = blockPos.relative(direction);
            toCheck.add(offset);
         }

         List<Runnable> onSuccessAirSetters = new ArrayList<>();
         int foundAmount = 0;

         for (int i = 0; i < toCheck.size(); i++) {
            BlockPos pos = toCheck.get(i);
            if (toCheck.size() > depth) {
               break;
            }

            FluidState state = levelAccessor.getFluidState(pos);
            if (fluid.isSame(state.getType()) && !(levelAccessor.getBlockState(pos).getBlock() instanceof KeepsFluid)) {
               int amount = state.getAmount();
               if (amount > 0) {
                  foundAmount += amount;
                  if (foundAmount > maxAmountToFind) {
                     int taken = amount - (foundAmount - maxAmountToFind);
                     onSuccessAirSetters.add(() -> removeAmountFromFluidAtPosWithRemainder(levelAccessor, pos, fluid, taken));
                     foundAmount = maxAmountToFind;
                     break;
                  }

                  onSuccessAirSetters.add(() -> removeAllFluidAtPos(levelAccessor, pos, fluid));
                  if (foundAmount == maxAmountToFind) {
                     break;
                  }

                  for (Direction direction : Direction.allShuffled(levelAccessor.getRandom())) {
                     BlockPos offset = pos.relative(direction);
                     if (!toCheck.contains(offset)) {
                        toCheck.add(offset);
                     }
                  }
               }
            }
         }

         return foundAmount < minAmountRequired ? Pair.of(0, null) : Pair.of(foundAmount, (Runnable)() -> onSuccessAirSetters.forEach(Runnable::run));
      }
   }

   public static List<Direction> getCardinalsShuffle(RandomSource random) {
      return HORIZONTAL_PERMUTATIONS.get(random.nextInt(HORIZONTAL_PERMUTATIONS.size()));
   }

   private static boolean checkBlockIsNonDisplacer(FlowingFluid flowing, BlockState state) {
      // Immersive Nature: the lists are kept by the source fluid; water that is not full is "flowing water", which was
      // in none of them: freezing, it was pushed out of its own ice and multiplied
      Fluid fluid = flowing.getSource();
      if (matchesAny(FlowingFluids.nonDisplacers.get(fluid), state::is)) {
         return true;
      } else if (matchesAny(FlowingFluids.nonDisplacerTags.get(fluid), state::is)) {
         return true;
      } else {
         String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
         return matchesAny(FlowingFluids.nonDisplacerIds.get(fluid), blockId::equals)
            ? true
            : matchesAny(FlowingFluids.nonDisplacerTagIds.get(fluid), tag -> state.getTags().anyMatch(it -> it.location().toString().equals(tag)));
      }
   }

   private static <T> boolean matchesAny(Iterable<T> items, Predicate<T> condition) {
      if (items == null) {
         return false;
      } else {
         for (T item : items) {
            if (condition.test(item)) {
               return true;
            }
         }

         return false;
      }
   }

   public static void displaceFluids(Level level, BlockPos pos, BlockState state, int flags, LevelChunk levelChunk, BlockState originalState) {
      if (!level.isClientSide() && FiniteFluids.enableMod && !FlowingFluids.isManeuveringFluids) {
         boolean isPistonMove = FiniteFluids.enablePistonPushing && (flags & 18) == 18;
         if ((FiniteFluids.enableDisplacement || isPistonMove)
            && !originalState.getFluidState().isEmpty()
            && originalState.getFluidState().getType() instanceof FlowingFluid flowSource
            && FiniteFluids.isFluidAllowed(flowSource)
            && (isPistonMove || !state.isAir())
            && state.getFluidState().isEmpty()
            && (flags & 64) != 64
            && !takesItsWaterAlong(state, originalState)
            && !checkBlockIsNonDisplacer(flowSource, state)) {
            FlowingFluids.isManeuveringFluids = true;

            try {
               int amountRemaining = originalState.getFluidState().getAmount();
               boolean didUp = false;
               boolean piston = isPistonMove && FlowingFluids.lastPistonMoveDirection != null;
               if (piston) {
                  if (FlowingFluids.lastPistonMoveDirection == Direction.UP) {
                     amountRemaining = displaceUpFar(level, pos, levelChunk, flowSource, amountRemaining);
                     didUp = true;
                  }

                  if (amountRemaining > 0) {
                     amountRemaining = displaceDeepSearch(level, pos, flowSource, amountRemaining, FlowingFluids.lastPistonMoveDirection, false);
                  }
               }

               if (FiniteFluids.enableDisplacement) {
                  if (!didUp && amountRemaining > 0) {
                     amountRemaining = displaceUpFar(level, pos, levelChunk, flowSource, amountRemaining);
                  }

                  if (amountRemaining > 0) {
                     amountRemaining = displaceDeepSearch(level, pos, flowSource, amountRemaining, FlowingFluids.lastPistonMoveDirection, piston);
                  }
               }

               if (FiniteFluids.displacementSounds.allow(piston)) {
                  boolean lava = flowSource.isSame(Fluids.LAVA);
                  level.playSound(
                     null,
                     pos,
                     amountRemaining > 0 ? (lava ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL) : (lava ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY),
                     SoundSource.BLOCKS,
                     1.0F,
                     1.0F
                  );
               }
            } finally {
               FlowingFluids.isManeuveringFluids = false;
            }
         }
      }
   }

   /** The water that a bucket takes out of a block, or that goes with it into another one, is pushed nowhere. */
   private static boolean takesItsWaterAlong(BlockState state, BlockState before) {
      // Immersive Nature: but a fence, stairs, a chest... put into water that is not full pushes it aside like a stone,
      // and so does the other half of a slab with water in it: that water was gone
      return state.getBlock() instanceof LiquidBlockContainer
         && before.getBlock() instanceof BucketPickup
         && !(before.getBlock() instanceof LiquidBlock)
         && !(before.is(state.getBlock()) && state.hasProperty(SlabBlock.TYPE) && state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE);
   }

   private static int displaceDeepSearch(
      Level level, BlockPos pos, FlowingFluid flowSource, int amountRemaining, @Nullable Direction pistonDirection, boolean skipPistonDirection
   ) {
      ArrayList<BlockPos> positionsToIgnore = new ArrayList<>();
      positionsToIgnore.add(pos);
      if (pistonDirection != null) {
         if (skipPistonDirection) {
            positionsToIgnore.add(pos.relative(pistonDirection));
         } else {
            for (Direction direction : Direction.values()) {
               if (direction != pistonDirection) {
                  positionsToIgnore.add(pos.relative(direction));
               }
            }
         }
      }

      Pair<Integer, Runnable> result = ConnectedFluid.findRoom(
         level, pos, amountRemaining, flowSource, (int)(200.0F * FiniteFluids.displacementDepthMultiplier), true, true, positionsToIgnore, false
      );
      if ((Integer)result.first() < amountRemaining) {
         ((Runnable)result.second()).run();
         amountRemaining = (Integer)result.first();
      }

      return amountRemaining;
   }

   private static int displaceUpFar(Level level, BlockPos pos, LevelChunk levelChunk, FlowingFluid flowSource, int amountRemaining) {
      MutableBlockPos posTraversing = new MutableBlockPos(pos.getX(), pos.getY(), pos.getZ());
      int height = Math.min(levelChunk.getMaxBuildHeight(), pos.getY() + (int)(48.0F * FiniteFluids.displacementDepthMultiplier));

      while (amountRemaining > 0 && posTraversing.getY() < height) {
         posTraversing.move(Direction.UP);
         BlockState offsetState = level.getBlockState(posTraversing);
         if (flowSource.isSame(offsetState.getFluidState().getType())) {
            amountRemaining = addAmountToFluidAtPosWithRemainder(level, posTraversing, flowSource, amountRemaining);
         } else {
            // Immersive Nature: only what is left goes into the air: all of it was put there, also what the water
            // below had taken already (a stone put into a lake made water out of nothing)
            if (offsetState.isAir() && level.setBlock(posTraversing, getBlockForFluidByAmount(flowSource, amountRemaining), 3)) {
               amountRemaining = 0;
            }
            break;
         }
      }

      return amountRemaining;
   }

   /**
    * Where the game asks for a full block of water or lava ("source"), a surface of fewer levels will do as well: lakes
    * and ponds seldom have all 8. This gives the full block's fluid for any amount.
    */
   public static Fluid still(Fluid fluid) {
      return fluid instanceof FlowingFluid flowing && FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(fluid) ? flowing.getSource() : fluid;
   }

   public static boolean matchInfiniteBiomes(Holder<Biome> biome) {
      return FlowingFluids.infiniteBiomeTags.stream().anyMatch(biome::is);
   }

   public static void playFlowSound(Level level, BlockPos blockPos, Fluid fluid) {
      if (FiniteFluids.flowSoundChance != 0.0F) {
         if (!(level.getRandom().nextFloat() > FiniteFluids.flowSoundChance)) {
            long currentTime = level.getGameTime();
            // (the time of another world may be earlier than that of the last one)
            if (Math.abs(currentTime - lastFlowSoundTime) >= 60L) {
               boolean lava = fluid.isSame(Fluids.LAVA);
               level.playSound(null, blockPos, lava ? SoundEvents.LAVA_AMBIENT : SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 1.0F, 1.0F);
               lastFlowSoundTime = currentTime;
            }
         }
      }
   }

   public static void notifyListeners(LevelAccessor level, BlockPos pos, Direction direction, Fluid fluid, boolean downAlso) {
      if (!level.isClientSide() && level instanceof FFFlowListenerLevel flowListenerLevel) {
         Map<BlockPos, Set<BlockPos>> listeners = flowListenerLevel.ff$getFlowListenerPositions();
         Set<BlockPos> positions = listeners.get(pos);
         if (positions != null) {
            if (positions.isEmpty()) {
               listeners.remove(pos);
               return;
            }

            Iterator<BlockPos> iterator = positions.iterator();

            while (iterator.hasNext()) {
               BlockPos listenerPos = iterator.next();
               if (level.getBlockEntity(listenerPos) instanceof IFFFlowListener listener) {
                  listener.ff$acceptRecentFlow(pos, direction, fluid, downAlso);
               } else {
                  iterator.remove();
               }
            }
         }
      }
   }
}
