package com.immersive_nature.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;

/**
 * Immersive Nature: reusable scratch space for one water/lava flow decision (the "where does this fluid go" search).
 * Replaces the hash maps, sets, lists and pairs the search used to create on every fluid tick with flat arrays over
 * the blocks around the fluid (one cell per x/z offset, all on the fluid's own height), reused tick after tick.
 * A stamp per cell says whether the cell was filled during the current search, so nothing has to be cleared.
 * One instance per thread (fluid ticks run on the server thread).
 */
public final class FFSearch {
    private static final ThreadLocal<FFSearch> PER_THREAD = ThreadLocal.withInitial(FFSearch::new);

    /** Water looks up to 64 blocks away, lava up to 8: the grid covers that (and grows for other fluids if needed). */
    private static final int DEFAULT_RADIUS = 66;

    private int radius;
    private int size;
    private int stamp;
    private int[] stateStamp;
    private BlockState[] states;
    private int[] downStamp;
    private boolean[] down;
    private int[] visitStamp;
    // breadth-first search layers: cell indexes and the start direction (index in the direction list) they came from
    public int[] layer;
    public int[] next;
    public byte[] layerLabel;
    public byte[] nextLabel;
    /** The four blocks right next to the fluid, by Direction.get2DDataValue(), read by the current search. */
    public final BlockState[] around = new BlockState[4];
    /** The four directions sorted by the fluid amount next to them, and those the fluid can spread to. */
    public final net.minecraft.core.Direction[] sorted = new net.minecraft.core.Direction[4];
    public final int[] sortedAmount = new int[4];
    public final net.minecraft.core.Direction[] canSpread = new net.minecraft.core.Direction[4];

    /** So little water flows here that only one level of it arrives: it washes nothing away (FFFluidUtils.withstandsOneLevel). */
    public boolean oneLevel;

    private FFSearch() {
        grow(DEFAULT_RADIUS);
    }

    public static FFSearch get() {
        return PER_THREAD.get();
    }

    /** Starts a new search: everything remembered by the previous one is forgotten. */
    public void begin() {
        if (++stamp == Integer.MAX_VALUE) {
            Arrays.fill(stateStamp, 0);
            Arrays.fill(downStamp, 0);
            Arrays.fill(visitStamp, 0);
            stamp = 1;
        }
        Arrays.fill(around, null);
    }

    /** Makes sure offsets up to r blocks away fit; growing forgets the cells of the current search (they are read again). */
    public void ensureRadius(int r) {
        if (r > radius) grow(r);
    }

    private void grow(int r) {
        radius = r;
        size = 2 * r + 1;
        int cells = size * size;
        stateStamp = new int[cells];
        states = new BlockState[cells];
        downStamp = new int[cells];
        down = new boolean[cells];
        visitStamp = new int[cells];
        layer = new int[cells];
        next = new int[cells];
        layerLabel = new byte[cells];
        nextLabel = new byte[cells];
        if (stamp < 1) stamp = 1;
    }

    public int index(int dx, int dz) {
        return (dx + radius) * size + (dz + radius);
    }

    public int dx(int index) {
        return index / size - radius;
    }

    public int dz(int index) {
        return index % size - radius;
    }

    /** The block in this cell (pos is its position), read from the level only the first time in a search. */
    public BlockState state(Level level, int index, BlockPos pos) {
        if (stateStamp[index] == stamp) return states[index];
        BlockState state = level.getBlockState(pos);
        states[index] = state;
        stateStamp[index] = stamp;
        return state;
    }

    public boolean downKnown(int index) {
        return downStamp[index] == stamp;
    }

    public boolean down(int index) {
        return down[index];
    }

    public void setDown(int index, boolean value) {
        down[index] = value;
        downStamp[index] = stamp;
    }

    public boolean visited(int index) {
        return visitStamp[index] == stamp;
    }

    public void visit(int index) {
        visitStamp[index] = stamp;
    }

    /** Swaps the current and the next layer arrays (labels too). */
    public void swapLayers() {
        int[] l = layer;
        layer = next;
        next = l;
        byte[] b = layerLabel;
        layerLabel = nextLabel;
        nextLabel = b;
    }
}
