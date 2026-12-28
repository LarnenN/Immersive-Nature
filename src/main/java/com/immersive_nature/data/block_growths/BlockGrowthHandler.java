package com.immersive_nature.data.block_growths;

import it.unimi.dsi.fastutil.floats.FloatArrayList;

import com.google.common.base.Suppliers;
import com.google.common.collect.Maps;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.data.block_growths.growths.ConfigurableBlockGrowth;
import com.immersive_nature.data.block_growths.growths.IBlockGrowth;
import com.immersive_nature.data.block_growths.growths.builtin.BuiltinBlockGrowth;
import com.immersive_nature.data.block_growths.growths.builtin.LeavesGrowth;
import com.immersive_nature.data.block_growths.growths.builtin.NoOpBlockGrowth;
import net.minecraft.world.level.block.LeavesBlock;
import com.immersive_nature.data.WorldFiles;
import com.immersive_nature.util.RandomTicks;
import com.immersive_nature.util.TickingChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.*;
import java.util.function.Supplier;

public class BlockGrowthHandler extends WorldFiles {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static final BlockGrowthHandler RELOAD_INSTANCE = new BlockGrowthHandler();

    //these need to be as fast as possible as tick will be called very often
    //block specific growth. fast access with map
    private static final Map<TickSource, Map<Block, Set<IBlockGrowth>>> GROWTH_FOR_BLOCK = new EnumMap<>(TickSource.class);
    //set or universal ones
    private static final Map<TickSource, Set<IBlockGrowth>> UNIVERSAL_GROWTHS = new EnumMap<>(TickSource.class);
    //fallback growth for leaves from other mods (e.g. Dynamic Trees) that have no own entry
    private static IBlockGrowth LEAF_GROWTH = null;

    public BlockGrowthHandler() {
        super(GSON, "block_growths");
    }

    private static final TickSource[] SOURCES = TickSource.values();
    private static final IBlockGrowth[] NO_GROWTHS = new IBlockGrowth[0];
    // bumped on every reload, so the growths cached on blocks are rebuilt
    private static int cacheVersion = 0;

    /** The growths of one block for each tick source, cached on the block itself (see GrowthCacheHolder). */
    private static final class BlockCache {
        final int version;
        final int bakes;
        final IBlockGrowth[][] bySource;
        final boolean conditional;
        final boolean aerialRoot;
        /**
         * Per tick source, the growths split in two: those that roll their own chance, and plain configured growths
         * with small chances, for which one roll is made (see grow). rolledUpTo[i] = the sum of the highest chances of
         * rolled[0..i].
         */
        final IBlockGrowth[][] ownRoll;
        final ConfigurableBlockGrowth[][] rolled;
        final float[][] rolledUpTo;

        BlockCache(int version, IBlockGrowth[][] bySource, boolean conditional, boolean aerialRoot) {
            this.version = version;
            this.bakes = CommonConfigs.bakes;
            this.bySource = bySource;
            this.conditional = conditional;
            this.aerialRoot = aerialRoot;
            this.ownRoll = new IBlockGrowth[bySource.length][];
            this.rolled = new ConfigurableBlockGrowth[bySource.length][];
            this.rolledUpTo = new float[bySource.length][];
            for (int s = 0; s < bySource.length; s++) {
                List<IBlockGrowth> own = new ArrayList<>();
                List<ConfigurableBlockGrowth> one = new ArrayList<>();
                FloatArrayList upTo = new FloatArrayList();
                float sum = 0;
                for (IBlockGrowth g : bySource[s]) {
                    float bound = g instanceof ConfigurableBlockGrowth c ? c.rollBound() : -1;
                    if (bound > 0 && sum + bound <= 1) {
                        sum += bound;
                        one.add((ConfigurableBlockGrowth) g);
                        upTo.add(sum);
                    } else {
                        own.add(g);
                    }
                }
                this.ownRoll[s] = own.toArray(NO_GROWTHS);
                this.rolled[s] = one.toArray(new ConfigurableBlockGrowth[0]);
                this.rolledUpTo[s] = upTo.toFloatArray();
            }
        }
    }

    private static BlockCache cacheFor(Block block) {
        GrowthCacheHolder holder = (GrowthCacheHolder) block;
        if (holder.immersiveNature$getGrowthCache() instanceof BlockCache c && c.version == cacheVersion && c.bakes == CommonConfigs.bakes) return c;
        IBlockGrowth[][] bySource = new IBlockGrowth[SOURCES.length][];
        for (TickSource source : SOURCES) {
            // same order as before: growths for every block first, then the block's own (or the leaves fallback)
            List<IBlockGrowth> list = new ArrayList<>();
            var universal = UNIVERSAL_GROWTHS.get(source);
            if (universal != null) list.addAll(universal);
            var forSource = GROWTH_FOR_BLOCK.get(source);
            var own = forSource == null ? null : forSource.get(block);
            if (own != null) {
                list.addAll(own);
            } else if (source == TickSource.BLOCK_TICK && LEAF_GROWTH != null && block instanceof LeavesBlock) {
                list.add(LEAF_GROWTH);
            }
            bySource[source.ordinal()] = list.isEmpty() ? NO_GROWTHS : list.toArray(NO_GROWTHS);
        }
        BlockCache c = new BlockCache(cacheVersion, bySource, block instanceof IConditionalGrowingBlock,
                com.immersive_nature.integrations.DynamicTreesCompat.isAerialRootyBlock(block));
        holder.immersiveNature$setGrowthCache(c);
        return c;
    }

    /** How often a random tick of this block gets as far as a growth: 0 never, 1 always, else the chance of the one roll (see grow). */
    public static float randomTickChance(BlockState state) {
        BlockCache cache = cacheFor(state.getBlock());
        int source = TickSource.BLOCK_TICK.ordinal();
        if (cache.aerialRoot || cache.ownRoll[source].length != 0) return 1;
        float[] upTo = cache.rolledUpTo[source];
        return upTo.length == 0 || cache.conditional && !((IConditionalGrowingBlock) state.getBlock()).canGrow(state) ? 0 : upTo[upTo.length - 1];
    }

    /** Called by ServerLevelChunkTickMixin for every position a chunk random tick picks (after the block's own random tick). */
    public static void onRandomTick(ServerLevel level, BlockPos pos, BlockState state) {
        BlockCache cache = cacheFor(state.getBlock());
        int source = TickSource.BLOCK_TICK.ordinal();
        if (cache.bySource[source].length != 0) grow(cache, source, state, level, pos, ((TickingChunk.Holder) level).immersiveNature$growthRoll());
        if (cache.aerialRoot) com.immersive_nature.integrations.DynamicTreesCompat.onRandomTick(level, pos, state);
    }

    public static void tickBlock(TickSource source, BlockState state, ServerLevel level, BlockPos pos) {
        // most blocks (stone, logs, sand...) have no growths at all: one field read and they are done
        BlockCache cache = cacheFor(state.getBlock());
        if (cache.bySource[source.ordinal()].length != 0) grow(cache, source.ordinal(), state, level, pos, Float.NaN);
    }

    /**
     * Immersive Nature: growths that roll their own chance try as before. For the plain configured growths with small
     * chances (most of them: moss, frost, cracks...) one roll is made instead of one per growth: below the sum of
     * their highest chances it picks the growth whose share it fell into, and that growth goes on with the rest of
     * the roll, which is spread just like its own roll would be when it can succeed. So each growth happens exactly
     * as often as before; only two of them at the same tick on the same block can't (about 1 in 10000 of the times).
     *
     * @param made the roll if RandomPicks made it already, else NaN
     */
    private static void grow(BlockCache cache, int source, BlockState state, ServerLevel level, BlockPos pos, float made) {
        if (cache.conditional && !((IConditionalGrowingBlock) state.getBlock()).canGrow(state)) return;

        IBlockGrowth[] own = cache.ownRoll[source];
        float[] upTo = cache.rolledUpTo[source];
        int picked = -1;
        float roll = 0;
        if (upTo.length != 0) {
            roll = Float.isNaN(made) ? level.random.nextFloat() : made;
            if (roll < upTo[upTo.length - 1]) {
                picked = 0;
                while (roll >= upTo[picked]) picked++;
                if (picked > 0) roll -= upTo[picked - 1];
            }
        }
        if (own.length == 0 && picked < 0) return;

        Supplier<Holder<Biome>> biome = Suppliers.memoize(() -> com.immersive_nature.util.TickingChunk.biome(level, pos));
        for (IBlockGrowth config : own) {
            config.tryGrowing(pos, state, level, biome);
        }
        if (picked >= 0) {
            cache.rolled[source][picked].tryGrowingRolled(pos, state, level, biome, roll);
        }
    }

    //called by mixin
    public static void performSkyAccessTick(ServerLevel level, LevelChunk levelChunk, int randomTickSpeed) {
        ChunkPos chunkpos = levelChunk.getPos();

        float chance = randomTickSpeed / (3f * 16f);
        int minX = chunkpos.getMinBlockX();
        int minZ = chunkpos.getMinBlockZ();
        boolean isRaining = com.immersive_nature.util.NatureWeather.isRaining(level);
        do {
            if (chance > level.getRandom().nextFloat()) {

                BlockPos firstAirPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, level.getBlockRandomPos(minX, 0, minZ, 15));
                BlockPos targetPos = firstAirPos.below();
                BlockState state = level.getBlockState(targetPos);

                TickSource source = TickSource.CLEAR_SKY;
                if (isRaining && com.immersive_nature.util.NatureWeather.precipitatesAt(level, targetPos)) {
                    // snow or rain by the Serene Seasons temperature of the current season
                    source = com.immersive_nature.seasons.Climate.isCold(level, targetPos) ? TickSource.SNOW : TickSource.RAIN;
                } else if (isRaining && com.immersive_nature.util.NatureWeather.extraSnowstormAt.test(level, targetPos)) {
                    source = TickSource.SNOW; // Weather2 snowstorm
                } else if (isRaining && com.immersive_nature.util.NatureWeather.extraSandstormAt.test(level, targetPos)) {
                    source = TickSource.RAIN; // Weather2 sandstorm: the sandy block growth runs on the rain tick
                }
                tickBlock(source, state, level, new BlockPos(targetPos));
            }
            chance--;
        } while (chance > 0);
    }

    @Override
    protected void use(Map<ResourceLocation, JsonElement> jsonMap, RegistryAccess registryAccess) {
        Map<ResourceLocation, JsonElement> map = new HashMap<>();
        for (var e : jsonMap.entrySet()) {
            map.put(e.getKey(), e.getValue().deepCopy());
        }

        List<IBlockGrowth> growths = new ArrayList<>();

        for (var e : map.entrySet()) {
            String name = e.getKey().getPath();
            //blacklist
            if (CommonConfigs.DISABLED_GROWTHS.get().contains(name.toLowerCase(Locale.ROOT))) continue;

            var json = e.getValue();
            // Immersive Nature: the lone grass sprouting chance comes from the config
            if (name.equals("grass_block_seeding") && json instanceof JsonObject seed && seed.has("growth_chance")) {
                seed.addProperty("growth_chance", CommonConfigs.GRASS_SEEDING_CHANCE.get().floatValue());
            }
            DataResult<? extends IBlockGrowth> result;
            if (json instanceof JsonObject jo && jo.has("builtin")) {
                result = BuiltinBlockGrowth.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, registryAccess), json);
            } else {
                result = ConfigurableBlockGrowth.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, registryAccess), json);
            }
            var o = result.resultOrPartial(error -> ImmersiveNature.LOGGER.error("Failed to read block growth JSON object for {} : {}", e.getKey(), error));
            if (o.isPresent()) {
                IBlockGrowth g = o.get();
                if (!(g instanceof NoOpBlockGrowth)) {
                    growths.add(g);
                }
            }
        }
        ImmersiveNature.LOGGER.info("Loaded {} block growths configurations", map.size());

        GROWTH_FOR_BLOCK.clear();
        UNIVERSAL_GROWTHS.clear();
        LEAF_GROWTH = null;
        for (var config : growths) {
            if (config instanceof LeavesGrowth) LEAF_GROWTH = config;
        }

        for (var config : growths) {

            var sources = config.getTickSources();
            for (var s : sources) {
                var owners = config.getOwners();

                if (owners == null) { //null owners mean it applies to everything
                    var group = UNIVERSAL_GROWTHS.computeIfAbsent(s, e -> new HashSet<>());
                    group.add(config);
                } else {
                    var group = GROWTH_FOR_BLOCK.computeIfAbsent(s, e -> Maps.newIdentityHashMap());
                    config.getOwners().forEach(b -> {

                        group.computeIfAbsent(b, k -> new HashSet<>()).add(config);
                    });
                }

            }
        }
        cacheVersion++;
        RandomTicks.forget();
    }

}
