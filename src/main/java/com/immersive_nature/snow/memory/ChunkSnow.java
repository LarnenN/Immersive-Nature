package com.immersive_nature.snow.memory;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.shorts.Short2FloatOpenHashMap;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** What a chunk remembers about snow (saved with the chunk, see {@link SnowMemory}). */
public final class ChunkSnow {
    public static final Capability<ChunkSnow> CAP = CapabilityManager.get(new CapabilityToken<>() {
    });

    /** The snow depth of the world when this chunk last matched it, NaN = never. */
    public float synced = Float.NaN;
    /** The warm season ticks of the world when this chunk last matched them, -1 = never. */
    public long warmSynced = -1;
    /** Columns (x << 4 | z) a player cleared of snow during snowfall {@link #clearedStorm}, with the depth of the world then. */
    public final Short2FloatOpenHashMap cleared = new Short2FloatOpenHashMap();
    public int clearedStorm = -1;
    /** Ice made by freezing water (BlockPos.asLong), the only ice the warm season melts in cold biomes. */
    public final LongOpenHashSet ice = new LongOpenHashSet();
    /** Not saved: the game time this chunk was last ticked near a player. */
    public long lastLive = -1_000_000_000L;
    /** Not saved: all remembered ice is where it is still cold, so meltTopIce looks again only after this game time. */
    public long noThawBefore;

    // not saved, see BareChunks (game times):
    /** Until then there is no snow and no ice in the chunk. */
    public long bareUntil;
    /** Until then a chunk with snow is not looked through again. */
    public long lookAgain;
    /** Until then "warm" holds, in the sub-season climateSeason. */
    public long climateUntil;
    @Nullable
    public Object climateSeason;
    /** No column of the chunk is cold enough for snow. */
    public boolean warm;

    /** Implemented by LevelChunk (snow.LevelChunkMixin): the chunk's snow data once it was looked up. */
    public interface Holder {
        ChunkSnow immersiveNature$snow();

        void immersiveNature$setSnow(ChunkSnow snow);
    }

    public static ChunkSnow get(LevelChunk chunk) {
        // asked for every chunk near players every tick: look the capability up once and keep it on the chunk
        if (chunk instanceof Holder holder) {
            ChunkSnow snow = holder.immersiveNature$snow();
            if (snow == null) {
                snow = chunk.getCapability(CAP).orElse(null);
                if (snow != null) holder.immersiveNature$setSnow(snow);
            }
            return snow;
        }
        return chunk.getCapability(CAP).orElse(null);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (!Float.isNaN(synced)) {
            tag.putFloat("synced", synced);
        }
        tag.putLong("warm", warmSynced);
        if (!cleared.isEmpty()) {
            tag.putInt("storm", clearedStorm);
            int[] cols = new int[cleared.size()];
            int[] depths = new int[cleared.size()];
            int i = 0;
            for (Short2FloatOpenHashMap.Entry e : cleared.short2FloatEntrySet()) {
                cols[i] = e.getShortKey();
                depths[i++] = Float.floatToIntBits(e.getFloatValue());
            }
            tag.putIntArray("cleared", cols);
            tag.putIntArray("cleared_depth", depths);
        }
        if (!ice.isEmpty()) {
            tag.putLongArray("ice", ice.toLongArray());
        }
        return tag;
    }

    void load(CompoundTag tag) {
        synced = tag.contains("synced") ? tag.getFloat("synced") : Float.NaN;
        warmSynced = tag.contains("warm") ? tag.getLong("warm") : -1;
        cleared.clear();
        clearedStorm = tag.getInt("storm");
        int[] cols = tag.getIntArray("cleared");
        int[] depths = tag.getIntArray("cleared_depth");
        for (int i = 0; i < Math.min(cols.length, depths.length); i++) {
            cleared.put((short) cols[i], Float.intBitsToFloat(depths[i]));
        }
        ice.clear();
        for (long l : tag.getLongArray("ice")) {
            ice.add(l);
        }
    }

    static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final ChunkSnow data = new ChunkSnow();
        private final LazyOptional<ChunkSnow> optional = LazyOptional.of(() -> data);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return CAP.orEmpty(cap, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.save();
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            data.load(nbt);
        }
    }
}
