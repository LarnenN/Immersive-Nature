package com.immersive_nature.seasons;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import sereneseasons.api.SSGameRules;
import sereneseasons.init.ModConfig;
import sereneseasons.season.SeasonHandler;
import sereneseasons.season.SeasonSavedData;
import sereneseasons.season.SeasonTime;

/**
 * The season follows the time of the world (idea from Serene Seasons Fix by Oros, MIT; our own code).
 * Season time = (world time + start) mod the length of a year, so sleeping or /time set moves the season with the time.
 * The start is saved with the world; when the season must not move (game rule doSeasonCycle off, or nobody online
 * while Serene Seasons does not progress offline) the start is moved instead, so the season stays where it is.
 * Only dimensions whitelisted in the Serene Seasons config have seasons.
 */
public final class SeasonClock {

    private SeasonClock() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(SeasonClock::onLevelTick);
    }

    public static boolean hasSeasons(Level level) {
        return SeasonNow.hasSeasons(level);
    }

    public static int yearLength() {
        return SeasonTime.ZERO.getCycleDuration();
    }

    /** The saved start of the season clock of this dimension. */
    public static Start start(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Start::load, () -> {
            // first time: start where the season already is, so nothing jumps
            Start s = new Start();
            s.ticks = Math.floorMod(SeasonHandler.getSeasonSavedData(level).seasonCycleTicks - level.getDayTime(), (long) yearLength());
            return s;
        }, "immersive_nature_season_clock");
    }

    /** Season time from the world time. */
    public static int seasonTicks(ServerLevel level) {
        return (int) Math.floorMod(level.getDayTime() + start(level).ticks, (long) yearLength());
    }

    /** Sets the season time; the start moves so that the season follows the world time from here. */
    public static void setSeasonTicks(ServerLevel level, int ticks) {
        Start s = start(level);
        s.ticks = Math.floorMod(ticks - level.getDayTime(), (long) yearLength());
        s.setDirty();
        apply(level, true);
    }

    public static void setStart(ServerLevel level, long ticks) {
        Start s = start(level);
        s.ticks = Math.floorMod(ticks, (long) yearLength());
        s.setDirty();
        apply(level, true);
    }

    private static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (!CommonConfigs.SEASONS_FOLLOW_WORLD_TIME.get() || !hasSeasons(level)) return;
        boolean frozen = !level.getGameRules().getBoolean(SSGameRules.RULE_DOSEASONCYCLE)
                || (!ModConfig.seasons.progressSeasonWhileOffline && level.getServer().getPlayerList().getPlayerCount() == 0);
        if (frozen) {
            // keep the season where Serene Seasons left it
            int now = SeasonHandler.getSeasonSavedData(level).seasonCycleTicks;
            if (now != seasonTicks(level)) {
                Start s = start(level);
                s.ticks = Math.floorMod(now - level.getDayTime(), (long) yearLength());
                s.setDirty();
            }
            return;
        }
        apply(level, false);
    }

    /** Puts the season time from the world time into Serene Seasons; big jumps are sent to the players at once. */
    private static void apply(ServerLevel level, boolean force) {
        SeasonSavedData data = SeasonHandler.getSeasonSavedData(level);
        int target = seasonTicks(level);
        int old = data.seasonCycleTicks;
        if (old == target && !force) return;
        data.seasonCycleTicks = target;
        data.setDirty();
        SeasonNow.changed(level);
        int diff = Math.abs(target - old);
        if (force || Math.min(diff, yearLength() - diff) > 20) SeasonHandler.sendSeasonUpdate(level);
    }

    /** Called after /season set: the season clock starts from the new season. */
    public static void afterSeasonSet(Level level) {
        if (level instanceof ServerLevel server && hasSeasons(level)) {
            setSeasonTicks(server, SeasonHandler.getSeasonSavedData(level).seasonCycleTicks);
        }
    }

    public static final class Start extends SavedData {
        long ticks;

        public long ticks() {
            return ticks;
        }

        static Start load(CompoundTag tag) {
            Start s = new Start();
            s.ticks = tag.getLong("Start");
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putLong("Start", ticks);
            return tag;
        }
    }
}
