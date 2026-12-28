package com.immersive_nature.erosion;

import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.util.TickingChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Running water shapes the land. A random tick of a block of water does one or two of these:
 * <ul>
 *     <li>a full block of still water breaks through a weak bank (water_erosion.source_break);</li>
 *     <li>cobblestone and stone bricks beside the water get mossy (mossy_blocks.moss_near_water);</li>
 *     <li>a stream cuts through what it runs against, on the shortest way out into the open;</li>
 *     <li>it washes its bed out where the bed drops off and where the stream ends;</li>
 *     <li>its bed evens out: where the ground is finer a step downstream, it gets finer here too.</li>
 * </ul>
 * What gives way and what is left of it is in {@link Washable}. The water itself is finite: where the bed goes, the
 * water sinks into the hole, none is made and none is lost.
 */
public final class WaterErosion {

    /** LiquidBlock.LEVEL: 0 is a full block, 1 to 7 get lower and lower, 8 and more fall. */
    private static final int LOWEST = 7;
    /** Still water never breaks what holds this well: only soil, no stonework. */
    private static final int FIRM = 8;
    private static final int NO_WAY_OUT = Integer.MAX_VALUE;

    private WaterErosion() {
    }

    public static void tick(Level level, BlockState water, BlockPos pos, RandomSource random) {
        if (!CommonConfigs.WATER_EROSION.get()) return;
        int height = water.getValue(LiquidBlock.LEVEL);
        if (height == 0 && CommonConfigs.WATER_EROSION_SOURCE_BREAK.get()) breakBank(level, water, pos, random);
        if (CommonConfigs.WATER_EROSION_MOSS.get() && growMoss(level, pos, random)) return;
        if (height == 0) return;

        boolean falls = height > LOWEST;
        if (!falls && !runs(level, water, pos)) return;
        Vec3 flow = flow(level, water, pos);
        if (flow.lengthSqr() < 1.0E-4) return; // a puddle: lower than a full block, but it stands still
        Vec3i way = falls ? null : way(flow);
        if (way != null && cutThrough(level, pos, way, height, random)) return;
        if (washBedOut(level, water, pos, height, random) && !falls) way = way(flow(level, water, pos));
        if (way != null) evenBedOut(level, pos, way);
    }

    /** The same for all eight blocks around (a full block of water with water above it, RandomPicks). */
    public static void mossAround(Level level, BlockPos pos) {
        if (!CommonConfigs.WATER_EROSION.get() || !CommonConfigs.WATER_EROSION_MOSS.get()) return;
        for (int i = 0; i < 9; i++) {
            if (i != 4) growMoss(level, pos.offset(i % 3 - 1, 0, i / 3 - 1));
        }
    }

    private static BlockState state(Level level, BlockPos pos) {
        return TickingChunk.state(level, pos);
    }

    /** Two levels or more higher or lower beside it, or the way down: single levels always differ on a pond, and it stands still. */
    private static boolean runs(Level level, BlockState water, BlockPos pos) {
        int amount = water.getFluidState().getAmount();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos beside = pos.relative(side);
            BlockState state = state(level, beside);
            if (state.getBlock() instanceof LiquidBlock ? Math.abs(state.getFluidState().getAmount() - amount) > 1
                    : !state.blocksMotion() && state(level, beside.below()).getBlock() instanceof LiquidBlock) return true;
        }
        return false;
    }

    private static Vec3 flow(Level level, BlockState water, BlockPos pos) {
        return water.getFluidState().getFlow(level, pos);
    }

    /** The way a flow goes, null if it goes between two ways, at about 45 degrees. */
    @Nullable
    private static Vec3i way(Vec3 flow) {
        if (Math.abs(flow.x) < 0.8 && Math.abs(flow.z) < 0.8) return null;
        return new Vec3i((int) Math.round(flow.x), 0, (int) Math.round(flow.z));
    }

    /** Still water at sea level or higher, with air above it, and more water behind it (the pools of farms stay). */
    private static void breakBank(Level level, BlockState water, BlockPos pos, RandomSource random) {
        if (pos.getY() < level.getSeaLevel() || !state(level, pos.above()).isAir() || flow(level, water, pos).lengthSqr() > 0) return;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos bank = pos.relative(side);
            Washable washable = Washable.of(state(level, bank));
            if (washable == null || washable.hold() >= FIRM) continue;
            if (random.nextInt(washable.hold()) != 0) return;
            if (state(level, pos.relative(side.getOpposite())).is(Blocks.WATER) && wayOut(level, pos, side.getNormal(), 0) != NO_WAY_OUT) {
                level.setBlockAndUpdate(bank, Blocks.AIR.defaultBlockState());
                return;
            }
        }
    }

    private static boolean growMoss(Level level, BlockPos pos, RandomSource random) {
        // one of the eight blocks around, counted row by row without the middle one
        int i = random.nextInt(8);
        if (i > 3) i++;
        return growMoss(level, pos.offset(i % 3 - 1, 0, i / 3 - 1));
    }

    private static boolean growMoss(Level level, BlockPos side) {
        BlockState stone = state(level, side);
        if (!Washable.getsMossy(stone)) return false;
        level.setBlockAndUpdate(side, Washable.of(stone).rest().withPropertiesOf(stone));
        return true;
    }

    private static boolean cutThrough(Level level, BlockPos pos, Vec3i way, int height, RandomSource random) {
        Vec3i ahead = height == LOWEST ? way.below() : way; // the end of a stream only gets on by digging down
        BlockState wall = state(level, pos.offset(ahead));
        if (wall.isAir() || wall.is(Blocks.WATER) || wall.is(Blocks.LAVA)) return false;

        Vec3i best = null;
        int shortest = NO_WAY_OUT;
        for (Vec3i to : new Vec3i[]{ahead, new Vec3i(way.getZ(), 0, -way.getX()), new Vec3i(-way.getZ(), 0, way.getX())}) {
            BlockPos first = pos.offset(to);
            if (Washable.of(state(level, first)) == null || carriesTree(level, first)) continue;
            int steps = wayOut(level, pos, to, height);
            if (steps < shortest) {
                shortest = steps;
                best = to;
            }
        }
        if (best == null) return false;
        BlockPos gap = pos.offset(best);
        if (random.nextInt(Washable.of(state(level, gap)).hold()) != 0) return false;
        level.setBlockAndUpdate(gap, Blocks.AIR.defaultBlockState());
        return true;
    }

    /** A trunk stands on it: water leaves trees their ground. */
    private static boolean carriesTree(Level level, BlockPos ground) {
        for (int up = 1; up <= 5; up++) {
            BlockState above = state(level, ground.above(up));
            if (above.is(BlockTags.LOGS)) return true;
            if (above.isAir()) return false;
        }
        return false;
    }

    /**
     * How many steps it is to air, leaves or water: straight on as far as water this high still runs, then up to eight
     * blocks more, one block deeper. {@link #NO_WAY_OUT} if there is something in between that water can't wash away.
     */
    private static int wayOut(Level level, BlockPos from, Vec3i to, int height) {
        int runs = LOWEST - height;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 1; i <= runs + 8; i++) {
            int deeper = i > runs ? 1 : 0;
            int steps = i - deeper;
            pos.set(from.getX() + to.getX() * steps, from.getY() + to.getY() * steps - deeper, from.getZ() + to.getZ() * steps);
            BlockState state = state(level, pos);
            if (state.isAir() || state.is(BlockTags.LEAVES) || state.is(Blocks.WATER)) return steps;
            if (Washable.of(state) == null) return NO_WAY_OUT;
        }
        return NO_WAY_OUT;
    }

    private static boolean washBedOut(Level level, BlockState water, BlockPos pos, int height, RandomSource random) {
        BlockPos bed = pos.below();
        BlockState ground = state(level, bed);
        Washable washable = Washable.of(ground);
        if (washable == null || random.nextInt(washable.hold()) != 0 || height != LOWEST && !dropsOff(level, bed)) return false;
        if (washable.leavesRest(random)) {
            level.setBlockAndUpdate(bed, washable.rest().withPropertiesOf(ground));
        } else {
            level.setBlockAndUpdate(bed, water);
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        return true;
    }

    /** There is water or lava beside the bed, so beside the water it goes down. */
    private static boolean dropsOff(Level level, BlockPos bed) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (state(level, bed.relative(side)).getBlock() instanceof LiquidBlock) return true;
        }
        return false;
    }

    private static void evenBedOut(Level level, BlockPos pos, Vec3i way) {
        BlockPos bed = pos.below();
        BlockState ground = state(level, bed);
        Washable washable = Washable.of(ground);
        if (washable == null || washable.rest() == null) return;
        if (Washable.leadsTo(ground.getBlock(), state(level, bed.offset(way)).getBlock())) {
            level.setBlockAndUpdate(bed, washable.rest().withPropertiesOf(ground));
        }
    }
}
