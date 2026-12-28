package com.immersive_nature.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * Which blocks of a section wait for their next flow step already. Every change of water wakes the water around it, and
 * most of that is awake: Minecraft finds that out too, but in the list of all waiting steps of the chunk, which takes
 * several times as long as a look at a note in the section.
 * <p>
 * A note is written with the step it is about and thrown away when a step of its block is due (FluidTimeLimit), so where
 * there is one, a step really is waiting: no water ever stands still because of a note.
 */
public final class FlowSteps {
    /** Implemented by LevelChunkSection: its notes, null = nothing flowed here yet. */
    public interface Section {
        @Nullable
        FlowSteps immersiveNature$flowSteps();

        void immersiveNature$setFlowSteps(FlowSteps steps);
    }

    /** All notes are thrown away after so many ticks, so that the times in them stay small. */
    private static final int KEPT_FOR = 16_000;

    /** Per block: when its step is due, in ticks since "from", times 2, plus 1 for a full block of the fluid; 0 = no note. */
    private final short[] due = new short[4096];
    private long from;

    private FlowSteps(long from) {
        this.from = from;
    }

    /** The fluid here flows on after its delay, if it does not wait for its step already. Section: that of pos, or null. */
    public static void wake(ServerLevel level, @Nullable LevelChunkSection section, BlockPos pos, Fluid fluid) {
        int delay = fluid.getTickDelay(level);
        if (section != null && delay < KEPT_FOR) {
            FlowSteps steps = ((Section) section).immersiveNature$flowSteps();
            if (steps == null) ((Section) section).immersiveNature$setFlowSteps(steps = new FlowSteps(level.getGameTime()));
            if (steps.waits(level.getGameTime(), pos, fluid.isSource(fluid.defaultFluidState()), delay)) return;
        }
        level.scheduleTick(pos.immutable(), fluid, delay);
    }

    /** Full water and lower water are two fluids for the game, each with steps of its own: a note is about one of them. */
    private boolean waits(long time, BlockPos pos, boolean full, int delay) {
        if (time < this.from || time - this.from >= KEPT_FOR) {
            Arrays.fill(this.due, (short) 0);
            this.from = time;
        }
        int now = (int) (time - this.from), kind = full ? 1 : 0, note = this.due[block(pos)] & 0xFFFF;
        if (note >> 1 > now && (note & 1) == kind) return true;
        this.due[block(pos)] = (short) (now + delay << 1 | kind);
        return false;
    }

    /** A step of this block is due: it waits no longer. */
    static void isDue(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null || level.isOutsideBuildHeight(pos)) return;
        FlowSteps steps = ((Section) chunk.getSection(chunk.getSectionIndex(pos.getY()))).immersiveNature$flowSteps();
        if (steps != null) steps.due[block(pos)] = 0;
    }

    private static int block(BlockPos pos) {
        return (pos.getY() & 15) << 8 | (pos.getZ() & 15) << 4 | pos.getX() & 15;
    }
}
