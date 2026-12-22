package com.immersive_nature.snow.memory;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.configs.CommonConfigs.Snow;
import com.immersive_nature.snow.Hooks;
import com.immersive_nature.snow.block.SnowVariant;
import com.immersive_nature.snow.SnowRules;
import com.immersive_nature.snow.WorldTickHandler;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Snow memory (the idea of Serene Seasons Plus, our own code). Each dimension with weather keeps one number: how many
 * snow layers lie on open ground in cold biomes ({@link #depth}). It grows while it snows, sinks back to one layer
 * when the snowfall is over and to nothing in the warm season, and it is pulled towards the snow players really see
 * around them (columns sampled in chunks near players).
 * <p>
 * Chunks near players get their snow from the snowfall itself. Every other loaded chunk, and every chunk when it
 * loads, is brought to the same depth: the snow that fell meanwhile is added, the snow that melted is taken away
 * (so a chunk loaded after the snow is gone around the players gets none, however long ago the storm was).
 * A column a player cleared during a snowfall only gets the snow that fell after that. Ice made by freezing is
 * remembered, so the warm season can melt it (the topmost first) without melting glaciers or placed ice.
 */
public final class SnowMemory extends SavedData {
    private static final String NAME = "immersive_nature_snow_memory";
    /** How long a chunk is still "near a player" after its last tick. */
    private static final int LIVE_TICKS = 100;
    private static final int CHUNKS_PER_TICK = 8;
    private static final long SYNC_BUDGET_NS = 2_000_000L;

    /** Layers of snow on open ground in cold biomes. */
    public float depth;
    /** The last measured average around players, -1 = none yet. */
    public float average = -1;
    /** Ticks spent in the warm season so far. */
    public long warmTicks;
    public int stormId;
    public boolean storming;
    public long stormStart;
    public float stormStartDepth;
    /** The last snowfalls: start, end, layers added. */
    public final ArrayDeque<long[]> storms = new ArrayDeque<>();

    // not saved
    private double sampleSum;
    private int sampleCount;
    /** Columns sampled this tick (see onLiveChunk): at most SAMPLES_PER_TICK, however many chunks are near players. */
    private int samplesThisTick;
    private static final int SAMPLES_PER_TICK = 4;
    private final Long2LongOpenHashMap heat = new Long2LongOpenHashMap();

    /** The time spent this tick on chunks that just came near a player (see onLiveChunk). */
    private long liveSyncNanos;

    /** Loaded chunks of each level, in the order they are visited. */
    private static final Map<ServerLevel, LongLinkedOpenHashSet> LOADED = new WeakHashMap<>();
    /** Chunks whose last missing neighbour may have just loaded: they are brought to the depth first (see syncNewChunks). */
    private static final Map<ServerLevel, LongLinkedOpenHashSet> NEW = new WeakHashMap<>();

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterCapabilitiesEvent e) -> e.register(ChunkSnow.class));
        MinecraftForge.EVENT_BUS.addGenericListener(LevelChunk.class, SnowMemory::attach);
        MinecraftForge.EVENT_BUS.addListener(SnowMemory::onChunkLoad);
        MinecraftForge.EVENT_BUS.addListener(SnowMemory::onChunkUnload);
        MinecraftForge.EVENT_BUS.addListener(SnowMemory::onLevelUnload);
        MinecraftForge.EVENT_BUS.addListener(SnowMemory::onBreak);
    }

    public static boolean hasWeather(ServerLevel level) {
        return level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling();
    }

    public static SnowMemory get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(SnowMemory::load, SnowMemory::new, NAME);
    }

    // ---- events ----

    private static void attach(AttachCapabilitiesEvent<LevelChunk> event) {
        if (!event.getObject().getLevel().isClientSide()) {
            event.addCapability(ImmersiveNature.res("snow"), new ChunkSnow.Provider());
        }
    }

    private static LongLinkedOpenHashSet chunks(Map<ServerLevel, LongLinkedOpenHashSet> map, ServerLevel level) {
        synchronized (map) {
            return map.computeIfAbsent(level, l -> new LongLinkedOpenHashSet());
        }
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
            ChunkPos cp = chunk.getPos();
            LongLinkedOpenHashSet set = chunks(LOADED, level);
            synchronized (set) {
                set.add(cp.toLong());
            }
            if (!Snow.memoryEnabled || !hasWeather(level)) {
                return; // nobody takes them out of the list there
            }
            LongLinkedOpenHashSet fresh = chunks(NEW, level);
            synchronized (fresh) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        fresh.add(ChunkPos.asLong(cp.x + dx, cp.z + dz));
                    }
                }
            }
        }
    }

    private static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LongLinkedOpenHashSet set = chunks(LOADED, level);
            synchronized (set) {
                set.remove(event.getChunk().getPos().toLong());
            }
        }
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            synchronized (LOADED) {
                LOADED.remove(level);
            }
            synchronized (NEW) {
                NEW.remove(level);
            }
        }
    }

    /** 2.4: a player clears snow during a snowfall: that column is not filled again by the snow fallen until now. */
    private static void onBreak(BlockEvent.BreakEvent event) {
        if (!Snow.memoryEnabled || !(event.getLevel() instanceof ServerLevel level) || !hasWeather(level)) {
            return;
        }
        BlockState state = event.getState();
        if (!(state.getBlock() instanceof SnowVariant snow) || snow.layers(state, level, event.getPos()) <= 0) {
            return;
        }
        SnowMemory m = get(level);
        if (!m.storming) {
            return;
        }
        LevelChunk chunk = level.getChunkAt(event.getPos());
        ChunkSnow data = ChunkSnow.get(chunk);
        if (data == null) {
            return;
        }
        if (data.clearedStorm != m.stormId) {
            data.cleared.clear();
            data.clearedStorm = m.stormId;
        }
        data.cleared.put(column(event.getPos()), m.depth);
        chunk.setUnsaved(true);
    }

    private static short column(BlockPos pos) {
        return (short) ((pos.getX() & 15) << 4 | (pos.getZ() & 15));
    }

    /** At the start of each tick of a world (NatureTick). */
    public static void levelTick(ServerLevel level) {
        if (!Snow.memoryEnabled || !hasWeather(level)) {
            return;
        }
        get(level).tick(level);
    }

    // ---- the depth ----

    private void tick(ServerLevel level) {
        long time = level.getGameTime();
        samplesThisTick = 0;
        liveSyncNanos = 0;
        boolean warm = SnowRules.isWarmSeason(level);
        if (warm) {
            warmTicks++;
        }
        boolean snowing = level.isRaining() && !warm;
        if (snowing != storming) {
            if (snowing) {
                stormId++;
                stormStart = time;
                stormStartDepth = depth;
            } else {
                storms.addLast(new long[]{stormStart, time, Float.floatToIntBits(depth - stormStartDepth)});
                while (storms.size() > 16) {
                    storms.removeFirst();
                }
            }
            storming = snowing;
        }

        // the same rates as the snow itself: the weather tick puts a layer on one of the 256 columns of a chunk,
        // random ticks pile snow up or melt it a layer at a time
        float randomTicks = level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING) / 4096f * 0.125f;
        float weather = 1f / Snow.weatherTickSlowness / 256f;
        float old = depth;
        if (snowing) {
            depth += (weather + randomTicks) * (level.isThundering() ? Snow.blizzardMultiplier : 1) * Snow.snowfallAmount;
        } else if (warm || Snow.snowNeverMelt) {
            if (!Snow.snowNeverMelt) {
                depth = Math.max(0, depth - (weather + randomTicks) * com.immersive_nature.seasons.Climate.snowMeltSeason(level));
            }
        } else if (Snow.snowNaturalMelt && depth > 1) {
            depth = Math.max(1, depth - randomTicks);
        }

        // 2.5: follow what is really lying around the players
        if (time % 1200 == 0) {
            if (sampleCount >= 16) {
                average = (float) (sampleSum / sampleCount);
                depth += (average - depth) * 0.5f;
            }
            sampleSum = 0;
            sampleCount = 0;
        }
        if (depth != old || time % 1200 == 0) {
            setDirty();
        }

        tickHeat(level, time);
        // at most SYNC_BUDGET_NS of work per tick (at least one chunk): when many chunks load at once the catching up
        // is spread over a few more ticks
        long deadline = System.nanoTime() + SYNC_BUDGET_NS;
        if (syncNewChunks(level, deadline)) {
            syncSomeChunks(level, time, deadline);
        }
    }

    /** Called for each chunk ticked near a player (ServerLevel.tickChunk). */
    public static void onLiveChunk(ServerLevel level, LevelChunk chunk) {
        if (!Snow.memoryEnabled || !hasWeather(level)) {
            return;
        }
        ChunkSnow data = ChunkSnow.get(chunk);
        if (data == null) {
            return;
        }
        SnowMemory m = get(level);
        long time = level.getGameTime();
        if (Float.isNaN(data.synced) || time - data.lastLive > LIVE_TICKS) {
            // a chunk just loaded or just come near a player: catch up first. After a teleport or a portal hundreds of
            // them come at once: past the budget of this tick the others follow in the next ticks
            if (m.liveSyncNanos >= SYNC_BUDGET_NS) {
                return;
            }
            long start = System.nanoTime();
            m.sync(level, chunk, data);
            m.liveSyncNanos += System.nanoTime() - start;
        } else {
            if (Math.abs(data.synced - m.depth) >= 0.25f) {
                data.synced = m.depth;
                chunk.setUnsaved(true);
            }
            if (m.warmTicks - data.warmSynced >= 1200) {
                data.warmSynced = m.warmTicks;
                chunk.setUnsaved(true);
            }
        }
        data.lastLive = time;
        // 1 in 8 chunks, but no more than SAMPLES_PER_TICK columns per tick: with many chunks near players the cost
        // stays the same. Chunks tick in a new random order every tick, so the samples are still spread over all of
        // them and the average depth is the same (up to 32 chunks nothing changes at all)
        if (m.samplesThisTick < SAMPLES_PER_TICK && level.random.nextInt(8) == 0) {
            m.samplesThisTick++;
            m.sample(level, chunk);
        }
    }

    private void sample(ServerLevel level, LevelChunk chunk) {
        int x = chunk.getPos().getMinBlockX() + level.random.nextInt(16);
        int z = chunk.getPos().getMinBlockZ() + level.random.nextInt(16);
        MutableBlockPos p = new MutableBlockPos();
        int layers = snowColumn(level, x, z, p);
        if (layers >= 0 && SnowRules.coldEnoughToSnow(level, p, com.immersive_nature.util.TickingChunk.biome(level, p))) {
            sampleSum += layers;
            sampleCount++;
        }
    }

    /**
     * The snow layers of a column that can hold snow, -1 if it can't (water, too much heat...).
     * p is left at the block the next layer goes into.
     */
    private static int snowColumn(ServerLevel level, int x, int z, MutableBlockPos p) {
        p.set(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
        BlockState state = level.getBlockState(p);
        if (state.getBlock() instanceof SnowVariant snow) {
            // snow layers don't count in the heightmap: climb a stack of full layers
            while (snow.layers(state, level, p) >= 8) {
                BlockState up = level.getBlockState(p.above());
                if (up.getBlock() instanceof SnowVariant s2 && s2.layers(up, level, p.above()) > 0) {
                    p.move(Direction.UP);
                    state = up;
                    snow = s2;
                } else {
                    break;
                }
            }
        } else {
            p.move(Direction.DOWN);
            BlockState below = level.getBlockState(p);
            if (below.getBlock() instanceof SnowVariant) {
                state = below;
            } else {
                p.move(Direction.UP);
            }
        }
        int total = 0;
        if (state.getBlock() instanceof SnowVariant snow && snow.layers(state, level, p) > 0) {
            int top = snow.layers(state, level, p);
            total = top;
            MutableBlockPos q = p.mutable();
            for (int i = 0; i < 8; i++) {
                q.move(Direction.DOWN);
                BlockState s = level.getBlockState(q);
                if (s.getBlock() instanceof SnowVariant sv && sv.layers(s, level, q) == 8) {
                    total += 8;
                } else {
                    break;
                }
            }
            if (top >= 8) {
                p.move(Direction.UP);
                if (!level.getBlockState(p).isAir()) {
                    return -1;
                }
            }
        } else if (!(state.isAir() && Hooks.canSnowSurvive(Blocks.SNOW.defaultBlockState(), level, p)) && !Hooks.canContainState(state)) {
            return -1;
        }
        if (level.getBrightness(LightLayer.BLOCK, p) > Snow.snowPersistMaxLightLevel) {
            return -1;
        }
        return total;
    }

    // ---- catching up ----

    private boolean needsSync(ChunkSnow data) {
        return Float.isNaN(data.synced) || Math.abs(data.synced - depth) >= 1 || needsIceMelt(data);
    }

    /**
     * Brings the chunks that just loaded to the depth of the world, each as soon as all its neighbours are loaded: that
     * is when players begin to see it, so it appears with its snow. Without its neighbours a chunk is left alone:
     * placing snow at its edge updates the blocks next to it, and the server would stop to make the missing chunk.
     * Returns false if the time of this tick was used up.
     */
    private boolean syncNewChunks(ServerLevel level, long deadline) {
        LongLinkedOpenHashSet fresh = chunks(NEW, level);
        while (true) {
            long key;
            synchronized (fresh) {
                if (fresh.isEmpty()) {
                    return true;
                }
                key = fresh.removeFirstLong();
            }
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
            ChunkSnow data = chunk == null ? null : ChunkSnow.get(chunk);
            // (if a neighbour is still missing, this chunk is added again when that one loads)
            if (data != null && needsSync(data) && WorldTickHandler.neighboursLoaded(level, chunk.getPos())) {
                sync(level, chunk, data);
            }
            if (System.nanoTime() >= deadline) {
                return false;
            }
        }
    }

    private void syncSomeChunks(ServerLevel level, long time, long deadline) {
        LongLinkedOpenHashSet set = chunks(LOADED, level);
        int n;
        synchronized (set) {
            n = Math.min(CHUNKS_PER_TICK, set.size());
        }
        for (int i = 0; i < n && (i == 0 || System.nanoTime() < deadline); i++) {
            long key;
            synchronized (set) {
                if (set.isEmpty()) {
                    return;
                }
                key = set.removeFirstLong();
                set.addAndMoveToLast(key);
            }
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
            if (chunk == null) {
                continue;
            }
            ChunkSnow data = ChunkSnow.get(chunk);
            if (data == null || time - data.lastLive <= LIVE_TICKS) {
                continue;
            }
            if (needsSync(data) && WorldTickHandler.neighboursLoaded(level, chunk.getPos())) {
                sync(level, chunk, data);
            }
        }
    }

    private boolean needsIceMelt(ChunkSnow data) {
        return data.warmSynced >= 0 && warmTicks - data.warmSynced >= 6000 && !data.ice.isEmpty();
    }

    /** Brings a chunk to the depth of the world. */
    private void sync(ServerLevel level, LevelChunk chunk, ChunkSnow data) {
        float target = depth;
        float old = Float.isNaN(data.synced) ? 0 : data.synced;
        if (data.clearedStorm != stormId || !storming) {
            data.cleared.clear();
        }
        ChunkPos cp = chunk.getPos();
        MutableBlockPos p = new MutableBlockPos();
        if (Math.floor(old) != Math.floor(target) || Math.abs(old - target) >= 1) {
            for (int col = 0; col < 256; col++) {
                float r = noise(cp, col);
                float c0 = data.cleared.containsKey((short) col) ? data.cleared.get((short) col) : 0;
                int from = Math.max(0, (int) Math.floor(old - c0 + r));
                int to = Math.max(0, (int) Math.floor(target - c0 + r));
                if (from == to) {
                    continue;
                }
                int x = cp.getMinBlockX() + (col >> 4);
                int z = cp.getMinBlockZ() + (col & 15);
                int layers = snowColumn(level, x, z, p);
                if (to > from) {
                    if (layers < 0 || layers >= to) {
                        continue;
                    }
                    Holder<Biome> biome = com.immersive_nature.util.TickingChunk.biomeIn(chunk, p);
                    if (!SnowRules.coldEnoughToSnow(level, p, biome)) {
                        continue;
                    }
                    addLayers(level, x, z, p, Math.min(to - layers, to - from));
                } else if (layers > to) {
                    // melting brings the column down to the depth around, also the snow that fell there meanwhile;
                    // where it is still cold (Serene Seasons) the snow stays
                    if (SnowRules.coldEnoughToSnow(level, p, com.immersive_nature.util.TickingChunk.biomeIn(chunk, p))) {
                        continue;
                    }
                    removeLayers(level, x, z, p, layers - to);
                }
            }
        }
        if (data.warmSynced < 0) {
            data.warmSynced = warmTicks;
        } else if (warmTicks - data.warmSynced >= 6000) {
            // 3.4: a warm season went by while nobody was here
            meltAllIce(level, chunk, data);
            data.warmSynced = warmTicks;
        }
        data.synced = target;
        chunk.setUnsaved(true);
    }

    private static float noise(ChunkPos cp, int col) {
        long h = cp.toLong() * 0x9E3779B97F4A7C15L + col * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFF) / 65536f;
    }

    private static void addLayers(ServerLevel level, int x, int z, MutableBlockPos p, int n) {
        while (n > 0) {
            BlockState state = level.getBlockState(p);
            int have = state.getBlock() instanceof SnowVariant snow ? snow.layers(state, level, p) : 0;
            int k = Math.min(n, 8 - have);
            if (k <= 0 || !Hooks.placeLayersOn(level, p.immutable(), k, false,
                    new DirectionalPlaceContext(level, p.immutable(), Direction.UP, ItemStack.EMPTY, Direction.DOWN), false, Snow.placeSnowOnBlockNaturally)) {
                return;
            }
            n -= k;
            if (n > 0 && snowColumn(level, x, z, p) < 0) {
                return;
            }
        }
    }

    private static void removeLayers(ServerLevel level, int x, int z, MutableBlockPos p, int n) {
        // p is where the next layer would go: the top snow is there or just below
        for (int i = 0; i < n; i++) {
            BlockState state = level.getBlockState(p);
            if (!(state.getBlock() instanceof SnowVariant snow) || snow.layers(state, level, p) <= 0) {
                p.move(Direction.DOWN);
                state = level.getBlockState(p);
                if (!(state.getBlock() instanceof SnowVariant) || ((SnowVariant) state.getBlock()).layers(state, level, p) <= 0) {
                    return;
                }
            }
            SnowVariant snow = (SnowVariant) state.getBlock();
            level.setBlock(p, snow.decreaseLayer(state, level, p, false), 3);
        }
    }

    // ---- ice ----

    /** 2.2: remembers ice made by freezing water. */
    public static void trackIce(ServerLevel level, BlockPos pos) {
        if (!Snow.memoryEnabled) {
            return;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        ChunkSnow data = chunk == null ? null : ChunkSnow.get(chunk);
        if (data != null && data.ice.add(pos.asLong())) {
            chunk.setUnsaved(true);
        }
    }

    /** This chunk remembers ice made by freezing water (what meltTopIce can melt). */
    public static boolean hasRememberedIce(LevelChunk chunk) {
        ChunkSnow data = ChunkSnow.get(chunk);
        return data != null && !data.ice.isEmpty();
    }

    /** 3.3: where it is warm, the topmost frozen water of a chunk thaws first. */
    public static void meltTopIce(ServerLevel level, BlockPos inChunk) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(inChunk.getX() >> 4, inChunk.getZ() >> 4);
        ChunkSnow data = chunk == null ? null : ChunkSnow.get(chunk);
        if (data == null || data.ice.isEmpty() || level.getGameTime() < data.noThawBefore) {
            return;
        }
        BlockPos top = topIce(level, chunk, data, false);
        // it can be warm in one part of a chunk and cold in another (two biomes, the cold patches of a frozen ocean):
        // ice in the cold part stays, or it would freeze and thaw over and over
        if (top != null && staysFrozen(level, chunk, top)) {
            top = topIce(level, chunk, data, true);
        }
        if (top == null) {
            data.noThawBefore = level.getGameTime() + 1200;
            return;
        }
        melt(level, top);
        data.ice.remove(top.asLong());
        chunk.setUnsaved(true);
    }

    /** The highest remembered ice of a chunk (only where it thaws, if asked), or null. */
    @Nullable
    private static BlockPos topIce(ServerLevel level, LevelChunk chunk, ChunkSnow data, boolean onlyWarm) {
        BlockPos top = null;
        LongArrayList gone = new LongArrayList();
        for (long l : data.ice) {
            if (top != null && BlockPos.getY(l) <= top.getY()) {
                continue;
            }
            BlockPos pos = BlockPos.of(l);
            if (!(level.getBlockState(pos).getBlock() instanceof IceBlock)) {
                gone.add(l);
            } else if (!onlyWarm || !staysFrozen(level, chunk, pos)) {
                top = pos;
            }
        }
        data.ice.removeAll(gone);
        return top;
    }

    private static boolean staysFrozen(ServerLevel level, LevelChunk chunk, BlockPos pos) {
        Holder<Biome> biome = com.immersive_nature.util.TickingChunk.biomeIn(chunk, pos);
        return SnowRules.coldEnoughToSnow(level, pos, biome) || !SnowRules.snowAndIceMeltInWarmBiomes(level.dimension(), biome);
    }

    private static void meltAllIce(ServerLevel level, LevelChunk chunk, ChunkSnow data) {
        // from the top down
        LongArrayList sorted = new LongArrayList(data.ice);
        sorted.sort((a, b) -> Integer.compare(BlockPos.getY(b), BlockPos.getY(a)));
        for (int i = 0; i < sorted.size(); i++) {
            BlockPos pos = BlockPos.of(sorted.getLong(i));
            if (!staysFrozen(level, chunk, pos)) {
                melt(level, pos);
                data.ice.remove(pos.asLong());
            }
        }
    }

    private static void melt(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof IceBlock ice) {
            ice.melt(state, level, pos);
        }
    }

    // ---- heat ----

    /** 1.4: snow that fell next to heat melts again after a few seconds. */
    public static void checkHeat(ServerLevel level, BlockPos pos) {
        if (Snow.snowNeverMelt) {
            return;
        }
        int light = Math.max(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.BLOCK, pos.above()));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            // thick snow keeps the light out of its own block: the heat next to it counts too
            light = Math.max(light, level.getBrightness(LightLayer.BLOCK, pos.relative(d)) - 1);
        }
        if (light > Snow.snowPersistMaxLightLevel) {
            get(level).heat.put(pos.asLong(), level.getGameTime() + 40 + level.random.nextInt(60));
        }
    }

    private void tickHeat(ServerLevel level, long time) {
        if (heat.isEmpty() || time % 10 != 0) {
            return;
        }
        LongArrayList due = new LongArrayList();
        for (Long2LongOpenHashMap.Entry e : heat.long2LongEntrySet()) {
            if (e.getLongValue() <= time) {
                due.add(e.getLongKey());
            }
        }
        for (long l : due) {
            heat.remove(l);
            BlockPos pos = BlockPos.of(l);
            if (!com.immersive_nature.util.TickingChunk.loadedAround(level, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof SnowVariant snow && snow.layers(state, level, pos) > 0) {
                level.setBlockAndUpdate(pos, snow.decreaseLayer(state, level, pos, false));
                checkHeat(level, pos);
            }
        }
    }

    // ---- saving ----

    public static SnowMemory load(CompoundTag tag) {
        SnowMemory m = new SnowMemory();
        m.depth = tag.getFloat("depth");
        m.average = tag.contains("average") ? tag.getFloat("average") : -1;
        m.warmTicks = tag.getLong("warm_ticks");
        m.stormId = tag.getInt("storm");
        m.storming = tag.getBoolean("storming");
        m.stormStart = tag.getLong("storm_start");
        m.stormStartDepth = tag.getFloat("storm_start_depth");
        ListTag list = tag.getList("storms", Tag.TAG_LONG_ARRAY);
        for (int i = 0; i < list.size(); i++) {
            long[] s = ((net.minecraft.nbt.LongArrayTag) list.get(i)).getAsLongArray();
            if (s.length == 3) {
                m.storms.addLast(s);
            }
        }
        return m;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putFloat("depth", depth);
        tag.putFloat("average", average);
        tag.putLong("warm_ticks", warmTicks);
        tag.putInt("storm", stormId);
        tag.putBoolean("storming", storming);
        tag.putLong("storm_start", stormStart);
        tag.putFloat("storm_start_depth", stormStartDepth);
        ListTag list = new ListTag();
        for (long[] s : storms) {
            list.add(new net.minecraft.nbt.LongArrayTag(s));
        }
        tag.put("storms", list);
        return tag;
    }

    public void setDepth(float d) {
        depth = Math.max(0, d);
        setDirty();
    }

    public int loadedChunks(ServerLevel level) {
        LongLinkedOpenHashSet set = chunks(LOADED, level);
        synchronized (set) {
            return set.size();
        }
    }
}
