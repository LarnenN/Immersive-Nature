package com.immersive_nature.seasons;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;
import sereneseasons.api.season.ISeasonState;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.init.ModConfig;
import sereneseasons.init.ModTags;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The season of a world, read from Serene Seasons once per tick instead of at every place that asks (random ticks ask
 * thousands of times a tick). Same answers as asking Serene Seasons directly:
 * <ul>
 *     <li>the snapshot is taken again in every new tick, and right after the season changes (Serene Seasons' own
 *     tick, /season set, the season clock of Immersive Nature), so it is never behind;</li>
 *     <li>on the client, and for a world without a snapshot, Serene Seasons is asked directly as before.</li>
 * </ul>
 * Also the one place that says whether a dimension and a biome have seasons.
 */
public final class SeasonNow {
    private SeasonNow() {
    }

    /** Implemented by ServerLevel (ServerLevelSeasonMixin): the snapshot of this tick, or null. */
    public interface Cache {
        @Nullable
        State immersiveNature$season();

        void immersiveNature$season(@Nullable State state);
    }

    /** The season at gameTime. */
    public record State(long gameTime, Season season, Season.SubSeason subSeason, Season.TropicalSeason tropicalSeason) {
    }

    public static State of(Level level) {
        if (level instanceof Cache cache) {
            long time = level.getGameTime();
            State state = cache.immersiveNature$season();
            if (state == null || state.gameTime != time) {
                state = read(level, time);
                cache.immersiveNature$season(state);
            }
            return state;
        }
        return read(level, 0);
    }

    private static State read(Level level, long time) {
        ISeasonState s = SeasonHelper.getSeasonState(level);
        return new State(time, s.getSeason(), s.getSubSeason(), s.getTropicalSeason());
    }

    /** The season of this world was just changed: the next question reads it again. */
    public static void changed(Level level) {
        if (level instanceof Cache cache) {
            cache.immersiveNature$season(null);
        }
    }

    public static Season season(Level level) {
        return of(level).season;
    }

    public static Season.SubSeason subSeason(Level level) {
        return of(level).subSeason;
    }

    public static Season.TropicalSeason tropicalSeason(Level level) {
        return of(level).tropicalSeason;
    }

    // ------------------------------------------------------------------ which worlds and biomes have seasons

    /** Serene Seasons' dimension list as last read; a new list (its config loaded again) empties the answers below. */
    private static volatile List<String> dimensionsFrom;
    private static volatile Map<ResourceKey<Level>, Boolean> dimensions = new ConcurrentHashMap<>();

    /** The last dimension asked about and its answer (chunks of one world tick one after another). */
    private record Last(List<String> from, ResourceKey<Level> dimension, boolean has) {
    }

    private static volatile Last last;

    /** The dimension has seasons (Serene Seasons' whitelisted_dimensions). */
    public static boolean hasSeasons(ResourceKey<Level> dimension) {
        List<String> list = ModConfig.seasons.whitelistedDimensions;
        Last l = last;
        if (l != null && l.dimension == dimension && l.from == list) {
            return l.has;
        }
        boolean has = lookUp(list, dimension);
        last = new Last(list, dimension, has);
        return has;
    }

    private static boolean lookUp(List<String> list, ResourceKey<Level> dimension) {
        Map<ResourceKey<Level>, Boolean> known = dimensions;
        if (list != dimensionsFrom) {
            known = new ConcurrentHashMap<>();
            dimensions = known;
            dimensionsFrom = list;
        }
        Boolean has = known.get(dimension);
        if (has == null) {
            // (Serene Seasons builds a new string from the dimension for every entry of its list, on every call)
            has = ModConfig.seasons.isDimensionWhitelisted(dimension);
            known.put(dimension, has);
        }
        return has;
    }

    public static boolean hasSeasons(Level level) {
        return hasSeasons(level.dimension());
    }

    /**
     * The biome has seasons here: the dimension has seasons and the biome is not in sereneseasons:blacklisted_biomes.
     * tropicalToo = false also leaves out the tropical biomes (only the four seasons count).
     */
    public static boolean seasonalBiome(ResourceKey<Level> dimension, Holder<Biome> biome, boolean tropicalToo) {
        return hasSeasons(dimension) && !biome.is(ModTags.Biomes.BLACKLISTED_BIOMES)
                && (tropicalToo || !biome.is(ModTags.Biomes.TROPICAL_BIOMES));
    }
}
