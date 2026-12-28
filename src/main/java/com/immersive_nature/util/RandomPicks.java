package com.immersive_nature.util;

import com.immersive_nature.erosion.WaterErosion;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Picks the blocks of a chunk that get a random tick, only among those that do something with it (see {@link RandomTicks}).
 * One per world. The game's own loop still ticks them (ServerLevelChunkTickMixin): it just gets no others, and none at all
 * in most chunks.
 */
public final class RandomPicks {
    /** Working out what the blocks of a section do takes about as long as a hundred picks: no more than so many in a tick. */
    private static final int COUNTS = 256;
    private long tick;
    private int counts;

    /** The picks of the chunk: section * 4096 + the block in it, and the roll for its growths if it was made here, else NaN. */
    private final IntArrayList blocks = new IntArrayList();
    private final FloatArrayList rolls = new FloatArrayList();
    private int next, section;
    private float growthRoll = Float.NaN;
    private long seed = System.nanoTime() | 1;

    /** Random numbers for the picks alone (xorshift): the world's own ones cost more than all the rest of this. */
    private int random(int bits) {
        this.seed ^= this.seed << 13;
        this.seed ^= this.seed >>> 7;
        this.seed ^= this.seed << 17;
        return (int) (this.seed >>> 64 - bits);
    }

    /** All picks of this chunk. False if there are none. */
    public boolean pick(ServerLevel level, LevelChunk chunk, int perSection) {
        this.blocks.clear();
        this.rolls.clear();
        this.next = 0;
        this.section = -1;
        if (this.tick != level.getGameTime()) {
            this.tick = level.getGameTime();
            this.counts = 0;
        }
        RandomTicks ticks = ((RandomTicks.Chunk) chunk).immersiveNature$randomTicks();
        for (int section = 0; section < ticks.sections.length; section++) {
            if (!ticks.knows(section) && ++this.counts > COUNTS) continue; // (many chunks came at once: next tick)
            int weight = ticks.weight(section);
            if (weight == 0) continue;
            for (int i = 0; i < perSection; i++) {
                int roll = this.random(28); // (4096 blocks * ALWAYS)
                if (roll < weight) this.find(level, chunk, ticks, section, roll);
            }
        }
        return !this.blocks.isEmpty();
    }

    /** roll: from 0 to the weight of the section. It tells the layer; in the layer blocks are tried until one is met. */
    private void find(ServerLevel level, LevelChunk chunk, RandomTicks ticks, int section, int roll) {
        int y = 0;
        while (y < 15 && roll >= ticks.weight(section, y)) roll -= ticks.weight(section, y++);
        for (int tries = 0; tries < 100_000; tries++) {
            int random = this.random(24), at = random & 255, chance = random >> 8;
            int kind = ticks.kind(section, y, at);
            if (chance >= RandomTicks.WEIGHT[kind]) continue;
            if (kind == RandomTicks.DEEP) {
                BlockPos pos = new BlockPos(chunk.getPos().getBlockX(at & 15), SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(section), y), chunk.getPos().getBlockZ(at >> 4));
                if (TickingChunk.loadedAround(level, pos)) WaterErosion.mossAround(level, pos);
                return;
            }
            float growth = Float.NaN;
            if (kind == RandomTicks.SELDOM) {
                if (chance >= RandomTicks.weight(ticks.sections[section].getBlockState(at & 15, y, at >> 4))) return;
                growth = (chance + this.random(16) * 0x1p-16f) * 0x1p-16f;
            }
            this.blocks.add(section << 12 | y << 8 | at);
            this.rolls.add(growth);
            return;
        }
        ticks.countAnew(section);
    }

    /** The game's loop comes to the next section. False if nothing was picked there. */
    public boolean nextSection() {
        this.section++;
        return this.hasNext();
    }

    private boolean hasNext() {
        return this.next < this.blocks.size() && this.blocks.getInt(this.next) >> 12 == this.section;
    }

    /** The next pick in this section: y * 256 + z * 16 + x, or -1 if there are no more. */
    public int next() {
        this.growthRoll = Float.NaN;
        if (!this.hasNext()) return -1;
        this.growthRoll = this.rolls.getFloat(this.next);
        return this.blocks.getInt(this.next++) & 4095;
    }

    /** The roll for the growths of the last pick if it was made with the pick, else NaN. */
    public float growthRoll() {
        return this.growthRoll;
    }
}
