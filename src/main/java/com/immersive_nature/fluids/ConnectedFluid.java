package com.immersive_nature.fluids;

import it.unimi.dsi.fastutil.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * Immersive Nature: the search for room that Flowing Fluids makes when a fluid is pushed into a full block (water lying
 * on water, a bucket, a block put into water): the nearest places in the connected fluid and in the air next to it that
 * can take it. One step of water in four asks for it, so the places are kept in flat arrays that are used again by the
 * next search, instead of new lists, sets and positions each time. One instance per thread.
 */
public final class ConnectedFluid {
    private static final ThreadLocal<ConnectedFluid> PER_THREAD = ThreadLocal.withInitial(ConnectedFluid::new);

    private boolean busy;
    /** The places to look at, in this order, and the direction each of them was reached in. */
    private long[] list = new long[0];
    private byte[] reached;
    private int size;
    /** A hash set of the places that are in the list: a slot is taken if its stamp is the one of this search. */
    private long[] slots;
    private int[] stamps;
    private int mask;
    private int stamp;
    /** Where the search found room, and the amount of fluid there then. */
    private long[] room;
    private int[] amounts;

    private ConnectedFluid() {
    }

    /** How much of the fluid finds no room, and what puts the rest there (null if there is no room at all). */
    public static Pair<Integer, Runnable> findRoom(LevelAccessor level, BlockPos start, int amount, FlowingFluid fluid, int depth,
                                                   boolean up, boolean down, @Nullable List<BlockPos> ignore, boolean notifyListeners) {
        ConnectedFluid search = PER_THREAD.get();
        // (a block read by a search can load a chunk, and something there can start another search)
        if (search.busy) search = new ConnectedFluid();
        search.busy = true;
        try {
            return search.search(level, start, amount, fluid, depth, up, down, ignore, notifyListeners);
        } finally {
            search.busy = false;
        }
    }

    private Pair<Integer, Runnable> search(LevelAccessor level, BlockPos start, int amount, FlowingFluid fluid, int depth,
                                           boolean up, boolean down, @Nullable List<BlockPos> ignore, boolean notifyListeners) {
        begin(Math.max(depth, 0) + 16);
        list[size++] = start.asLong();
        isNew(start.asLong()); // found again next to its neighbours it would be filled up twice
        if (ignore != null) {
            for (BlockPos pos : ignore) isNew(pos.asLong());
        }
        RandomSource random = level.getRandom();
        addAround(start.asLong(), random, up, down);
        int left = amount;
        int found = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int i = ignore != null && ignore.contains(start) ? 1 : 0;
        for (; i < size && size <= depth; i++) {
            BlockState state = level.getBlockState(pos.set(list[i]));
            FluidState there = state.getFluidState();
            if (there.isEmpty() ? !state.isAir() : !fluid.isSame(there.getType())) continue;
            int space = 8 - there.getAmount();
            if (space > 0) {
                int put = Math.min(space, left);
                room[found] = list[i];
                amounts[found++] = there.getAmount() + put;
                left -= put;
                if (left == 0) break;
            }
            if (i > 0) addAround(list[i], random, up, down);
        }
        if (left == amount) return Pair.of(amount, null);

        long[] places = Arrays.copyOf(room, found);
        int[] levels = Arrays.copyOf(amounts, found);
        int flows = notifyListeners ? Math.min(i, size - 1) : 0;
        long[] from = Arrays.copyOf(list, flows);
        byte[] directions = Arrays.copyOfRange(reached, 1, flows + 1);
        return Pair.of(left, (Runnable) () -> {
            for (int k = 0; k < places.length; k++) {
                FFFluidUtils.setFluidStateAtPosToNewAmount(level, BlockPos.of(places[k]), fluid, levels[k]);
            }
            for (int k = 0; k < from.length; k++) {
                FFFluidUtils.notifyListeners(level, BlockPos.of(from[k]), Direction.from3DDataValue(directions[k]), fluid, false);
            }
        });
    }

    private void begin(int capacity) {
        if (list.length < capacity) {
            list = new long[capacity];
            reached = new byte[capacity];
            room = new long[capacity];
            amounts = new int[capacity];
            int n = Integer.highestOneBit(capacity) * 4;
            slots = new long[n];
            stamps = new int[n];
            mask = n - 1;
            stamp = 0;
        }
        if (++stamp == Integer.MAX_VALUE) {
            Arrays.fill(stamps, 0);
            stamp = 1;
        }
        size = 0;
    }

    /** Remembers this place; false if it was there already. */
    private boolean isNew(long pos) {
        int slot = (int) (pos * 0x9E3779B97F4A7C15L >>> 40) & mask;
        while (stamps[slot] == stamp) {
            if (slots[slot] == pos) return false;
            slot = slot + 1 & mask;
        }
        stamps[slot] = stamp;
        slots[slot] = pos;
        return true;
    }

    private void add(long from, Direction direction) {
        long pos = BlockPos.offset(from, direction);
        if (isNew(pos)) {
            reached[size] = (byte) direction.get3DDataValue();
            list[size++] = pos;
        }
    }

    private void addAround(long pos, RandomSource random, boolean up, boolean down) {
        for (Direction direction : FFFluidUtils.getCardinalsShuffle(random)) add(pos, direction);
        if (up) add(pos, Direction.UP);
        if (down) add(pos, Direction.DOWN);
    }
}
