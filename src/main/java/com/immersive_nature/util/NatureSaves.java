package com.immersive_nature.util;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkDataEvent;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Nature is written to the disk less often. Minecraft writes a changed chunk again after 10 seconds, but here leaves
 * fall, moss grows and water flows in almost every chunk near players, so all of them were written over and over (a
 * forest: about 1000 chunks a minute, 400 without the mod). A chunk in which only nature changed something is written
 * at most once every performance.nature_save_minutes.
 * <p>
 * Whatever else changes a chunk (players, mobs, machines, commands, containers) has it written as before, and a chunk
 * is always written when it unloads and when the world is closed. Only a crash can lose these few minutes of nature.
 */
public final class NatureSaves {
    /** Light follows a block after a moment: for this many ticks new light counts as part of the last such change nearby. */
    private static final int LIGHT_TICKS = 40;

    private NatureSaves() {
    }

    /** Implemented by ServerLevel. */
    public interface World {
        /** More than 0 while nature is at work: what changes now is nature's change. */
        int immersiveNature$nature();

        void immersiveNature$setNature(int nature);
    }

    /** Implemented by LevelChunk. */
    public interface Chunk {
        State immersiveNature$saves();
    }

    public static final class State {
        /** Something else than nature changed the chunk since it was last written. */
        private boolean urgent;
        /** The game time of the last such change of a block that changes the light around it. */
        private long lightTime = -LIGHT_TICKS;
        /** When the chunk was last written or read (System.currentTimeMillis); 0 = a new chunk, written at once. */
        private long written;
    }

    public static void init() {
        // Minecraft counts a chunk as changed right after reading it
        MinecraftForge.EVENT_BUS.addListener((ChunkDataEvent.Load event) -> {
            if (event.getChunk() instanceof Chunk chunk) written(chunk, interval() / 2);
        });
    }

    private static long interval() {
        return CommonConfigs.Hot.natureSaveMinutes * 60_000L;
    }

    /** Runs a piece of nature's own work (random ticks, flowing water, snow, rain...). */
    public static void nature(ServerLevel level, Runnable work) {
        World world = (World) level;
        world.immersiveNature$setNature(world.immersiveNature$nature() + 1);
        try {
            work.run();
        } finally {
            world.immersiveNature$setNature(world.immersiveNature$nature() - 1);
        }
    }

    /** A chunk was changed just now. */
    public static void changed(LevelChunk chunk) {
        if (chunk.getLevel() instanceof ServerLevel level && ((World) level).immersiveNature$nature() == 0) {
            ((Chunk) chunk).immersiveNature$saves().urgent = true;
        }
    }

    /** A block of a chunk was changed just now. */
    public static void changed(LevelChunk chunk, BlockPos pos, BlockState old, BlockState now) {
        if (chunk.getLevel() instanceof ServerLevel level && ((World) level).immersiveNature$nature() == 0) {
            State state = ((Chunk) chunk).immersiveNature$saves();
            state.urgent = true;
            if (LightEngine.hasDifferentLightProperties(chunk, pos, old, now)) state.lightTime = level.getGameTime();
        }
    }

    /** A chunk is written (or read) just now. The time is spread a little, so that chunks don't come due all at once. */
    public static void written(Chunk chunk, long spread) {
        State state = chunk.immersiveNature$saves();
        state.urgent = false;
        state.written = System.currentTimeMillis() - ThreadLocalRandom.current().nextLong(spread + 1);
    }

    public static void written(Chunk chunk) {
        written(chunk, interval() / 10);
    }

    /** Only nature changed this chunk, and it was written not long ago. */
    public static boolean canWait(ChunkAccess access) {
        ChunkAccess chunk = access instanceof ImposterProtoChunk imposter ? imposter.getWrapped() : access;
        if (!chunk.isUnsaved() || !(chunk instanceof Chunk c)) return false;
        State state = c.immersiveNature$saves();
        return !state.urgent && System.currentTimeMillis() - state.written < interval();
    }

    /** New light in a chunk. It belongs to the change that made it, nature's or not. */
    public static void light(ServerLevel level, ChunkPos pos, Runnable work) {
        nature(level, work);
        if (level.getChunkSource().getChunkNow(pos.x, pos.z) instanceof Chunk chunk) {
            State state = chunk.immersiveNature$saves();
            if (!state.urgent) state.urgent = urgentLight(level, pos);
        }
    }

    /** Something else than nature changed the light in this chunk or one next to it a moment ago. */
    private static boolean urgentLight(ServerLevel level, ChunkPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (level.getChunkSource().getChunkNow(pos.x + dx, pos.z + dz) instanceof Chunk chunk
                        && level.getGameTime() - chunk.immersiveNature$saves().lightTime < LIGHT_TICKS) {
                    return true;
                }
            }
        }
        return false;
    }
}
