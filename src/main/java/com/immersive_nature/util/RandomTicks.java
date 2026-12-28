package com.immersive_nature.util;

import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.data.block_growths.BlockGrowthHandler;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.Fluids;

import java.util.Arrays;

/**
 * Which blocks of a chunk do something with their random ticks. In every tick the game picks three blocks of each section
 * (16x16x16 blocks), looks them up all over the memory and finds out that four of five have nothing to do: stone, dirt,
 * air. Here a chunk knows the kind of every block of its ticking sections (2 bits each), so {@link RandomPicks} first
 * rolls whether a pick meets a block that does something at all, and only then looks for it. Each block gets its random
 * ticks exactly as often as before.
 */
public final class RandomTicks {
    /** Implemented by LevelChunk. */
    public interface Chunk {
        RandomTicks immersiveNature$randomTicks();
    }

    /** Implemented by LevelChunkSection: the chunk that wants to know about its changes. */
    public interface Section {
        void immersiveNature$randomTicks(RandomTicks chunk, int index);
    }

    /** Implemented by BlockState: its weight, and the version that is from. */
    public interface Weighed {
        long immersiveNature$weight();

        void immersiveNature$weight(long weight);
    }

    /** A weight is how many of so many random ticks do something. */
    static final int ALWAYS = 1 << 16;
    /**
     * The kinds. SELDOM: nothing happens to the block but our growths, and these roll a small chance first (moss or
     * frost on stone): that roll is made with the pick. DEEP: a full block of water with water above it does nothing but
     * grow moss on one of the eight blocks around it: in one of eight ticks it does on all of them.
     */
    static final int NOTHING = 0, SELDOM = 1, DEEP = 2, TICKS = 3;
    static final int[] WEIGHT = {0, 0, ALWAYS / 8, ALWAYS};

    private static final int UNKNOWN = -1;
    private static int version = 1;
    /** Water with water above it does nothing but moss. */
    private static boolean deepWaterRests;

    /** The growths, the tags or the config changed: everything is worked out anew. */
    public static void forget() {
        version++;
    }

    final LevelChunkSection[] sections;
    /** Per section the weights of its blocks together, 0 while the game does not tick it. */
    private final int[] weights;
    /** Per section the weights of its 16 layers (two in each of the first 8 numbers), then the kinds of its blocks. */
    private final long[][] known;
    private int from;

    public RandomTicks(LevelChunk chunk) {
        this.sections = chunk.getSections();
        this.weights = new int[this.sections.length];
        this.known = new long[this.sections.length][];
    }

    /** What happens at a random tick of this block, from 0 (never anything) to ALWAYS. */
    static int weight(BlockState state) {
        long weight = ((Weighed) state).immersiveNature$weight();
        if (weight >> 32 != version) {
            float chance = state.isRandomlyTicking() || state.getFluidState().isRandomlyTicking() ? 1 : BlockGrowthHandler.randomTickChance(state);
            ((Weighed) state).immersiveNature$weight(weight = (long) version << 32 | (int) Math.ceil(chance * ALWAYS));
        }
        return (int) weight;
    }

    /** Whether the weight of this section is worked out already. */
    boolean knows(int section) {
        if (this.from != version) {
            this.from = version;
            Arrays.fill(this.weights, UNKNOWN);
            WEIGHT[SELDOM] = weight(Blocks.STONE.defaultBlockState());
            // (nothing of ours grows on water, but a data pack may add something)
            deepWaterRests = (!CommonConfigs.WATER_SOAKING.get() || CommonConfigs.WATER_SOAKING_MAX_LEVELS.get() < 8)
                    && BlockGrowthHandler.randomTickChance(Blocks.WATER.defaultBlockState()) == 0;
        }
        return this.weights[section] != UNKNOWN;
    }

    /** The weight of a section. */
    int weight(int section) {
        if (!this.knows(section)) this.count(section);
        return this.weights[section];
    }

    int weight(int section, int y) {
        return (int) (this.known[section][y >> 1] >>> ((y & 1) << 5));
    }

    /** at: z * 16 + x */
    int kind(int section, int y, int at) {
        return (int) (this.known[section][8 + (y << 3) + (at >> 5)] >>> ((at & 31) << 1)) & 3;
    }

    private void count(int section) {
        LevelChunkSection blocks = this.sections[section];
        ((Section) blocks).immersiveNature$randomTicks(this, section);
        this.weights[section] = 0;
        this.known[section] = null;
        if (!blocks.isRandomlyTicking()) return;
        long[] known = new long[8 + 16 * 8];
        for (int y = 0; y < 16; y++) {
            long layer = 0;
            for (int at = 0; at < 256; at++) {
                int kind = this.kindOf(blocks.getBlockState(at & 15, y, at >> 4), section, at & 15, y, at >> 4);
                known[8 + (y << 3) + (at >> 5)] |= (long) kind << ((at & 31) << 1);
                layer += WEIGHT[kind];
            }
            known[y >> 1] |= layer << ((y & 1) << 5);
            this.weights[section] += (int) layer;
        }
        this.known[section] = known;
    }

    private int kindOf(BlockState state, int section, int x, int y, int z) {
        if (deepWaterRests && isFullWater(state)) {
            BlockState above = y < 15 ? this.sections[section].getBlockState(x, y + 1, z)
                    : section + 1 < this.sections.length ? this.sections[section + 1].getBlockState(x, 0, z) : Blocks.AIR.defaultBlockState();
            return isWater(above) ? DEEP : TICKS;
        }
        int weight = weight(state);
        return weight == 0 ? NOTHING : weight <= WEIGHT[SELDOM] ? SELDOM : TICKS;
    }

    private static boolean isWater(BlockState state) {
        return state.getFluidState().getType().isSame(Fluids.WATER);
    }

    private static boolean isFullWater(BlockState state) {
        return state.getBlock() == Blocks.WATER && state.getValue(LiquidBlock.LEVEL) == 0;
    }

    /** A block of a section changed (LevelChunkSectionMixin). */
    public void changed(int section, int x, int y, int z, BlockState was, BlockState now) {
        if (this.from != version) return;
        boolean wasWater = isWater(was), water = isWater(now);
        // (a stream changes its levels all the time: that makes no difference)
        if (!wasWater || !water || isFullWater(was) || isFullWater(now)) this.changed(section, x, y, z, now);
        if (wasWater == water || section == 0 && y == 0) return;
        int below = y == 0 ? section - 1 : section;
        BlockState state = this.sections[below].getBlockState(x, y - 1 & 15, z);
        if (isFullWater(state)) this.changed(below, x, y - 1 & 15, z, state);
    }

    private void changed(int section, int x, int y, int z, BlockState now) {
        if (this.weights[section] == UNKNOWN) return;
        boolean ticks = this.sections[section].isRandomlyTicking();
        long[] known = this.known[section];
        if (known == null) {
            if (ticks) this.weights[section] = UNKNOWN;
            return;
        }
        int at = z << 4 | x, was = this.kind(section, y, at), kind = this.kindOf(now, section, x, y, z);
        if (kind == was && ticks == this.weights[section] > 0) return;
        known[8 + (y << 3) + (at >> 5)] ^= (long) (was ^ kind) << ((at & 31) << 1);
        known[y >> 1] += (long) (WEIGHT[kind] - WEIGHT[was]) << ((y & 1) << 5);
        int sum = 0;
        if (ticks) for (int i = 0; i < 16; i++) sum += this.weight(section, i);
        this.weights[section] = sum;
    }

    /** Another mod wrote into a section past its setBlockState (LevelChunkSectionMixin), or a pick found nothing where it should. */
    public void countAnew(int section) {
        this.weights[section] = UNKNOWN;
        if (section > 0) this.weights[section - 1] = UNKNOWN;
    }
}
