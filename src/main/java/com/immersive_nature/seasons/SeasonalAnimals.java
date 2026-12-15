package com.immersive_nature.seasons;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import sereneseasons.api.season.Season;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Immersive Nature: in winter the animals that like the cold (config seasons.cold_animals) spawn more often (a larger
 * spawn weight) and the others less often (a natural spawn of theirs is turned down with the rest of the chance). Only
 * animals the biome spawns anyway: nothing new appears in a biome.
 */
public final class SeasonalAnimals {

    private static volatile List<String> parsedFrom;
    private static volatile Set<EntityType<?>> coldAnimals = Set.of();

    private SeasonalAnimals() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(SeasonalAnimals::onPotentialSpawns);
        MinecraftForge.EVENT_BUS.addListener(SeasonalAnimals::onSpawnCheck);
    }

    private static Set<EntityType<?>> coldAnimals() {
        List<String> list = CommonConfigs.COLD_ANIMALS.get();
        if (list != parsedFrom) {
            Set<EntityType<?>> set = new HashSet<>();
            for (String s : list) {
                ResourceLocation id = ResourceLocation.tryParse(s.trim());
                if (id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                    set.add(BuiltInRegistries.ENTITY_TYPE.get(id));
                }
            }
            coldAnimals = set;
            parsedFrom = list;
        }
        return coldAnimals;
    }

    private static final java.util.Map<MobSpawnSettings.SpawnerData, MobSpawnSettings.SpawnerData> SCALED = new java.util.concurrent.ConcurrentHashMap<>();

    /** In winter: the biome's entries with the cold animals' weights raised (the same objects every time, so vanilla's later check finds them). */
    private static List<MobSpawnSettings.SpawnerData> winterWeights(List<MobSpawnSettings.SpawnerData> list) {
        float f = CommonConfigs.WINTER_COLD_ANIMAL_SPAWN.get().floatValue();
        Set<EntityType<?>> cold = coldAnimals();
        List<MobSpawnSettings.SpawnerData> out = null;
        for (int i = 0; i < list.size(); i++) {
            MobSpawnSettings.SpawnerData d = list.get(i);
            if (!cold.contains(d.type)) {
                continue;
            }
            int w = Math.max(1, Math.round(d.getWeight().asInt() * f));
            MobSpawnSettings.SpawnerData scaled = SCALED.get(d);
            if (scaled == null || scaled.getWeight().asInt() != w) {
                scaled = new MobSpawnSettings.SpawnerData(d.type, w, d.minCount, d.maxCount);
                SCALED.put(d, scaled);
            }
            if (out == null) {
                out = new ArrayList<>(list);
            }
            out.set(i, scaled);
        }
        return out == null ? list : out;
    }

    private static void onPotentialSpawns(LevelEvent.PotentialSpawns event) {
        if (event.getMobCategory() != MobCategory.CREATURE || !(event.getLevel() instanceof Level level)) {
            return;
        }
        Holder<Biome> biome = level.getBiome(event.getPos());
        if (Climate.season(level, biome) != Season.WINTER) {
            return;
        }
        List<MobSpawnSettings.SpawnerData> before = new ArrayList<>(event.getSpawnerDataList());
        List<MobSpawnSettings.SpawnerData> after = winterWeights(before);
        if (after == before) {
            return;
        }
        for (int i = 0; i < before.size(); i++) {
            if (before.get(i) != after.get(i)) {
                event.removeSpawnerData(before.get(i));
                event.addSpawnerData(after.get(i));
            }
        }
    }

    /** In winter the other animals spawn less often: a natural spawn is turned down with the rest of the chance. */
    private static void onSpawnCheck(net.minecraftforge.event.entity.living.MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getSpawnType() != net.minecraft.world.entity.MobSpawnType.NATURAL
                || event.getEntityType().getCategory() != MobCategory.CREATURE) {
            return;
        }
        Level level = event.getLevel().getLevel();
        if (!otherAllowed(level, level.getBiome(event.getPos()), event.getEntityType())) {
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    /** False when it is winter, the animal is not a cold one and the "less often" roll fails. */
    private static boolean otherAllowed(Level level, Holder<Biome> biome, EntityType<?> type) {
        if (coldAnimals().contains(type) || Climate.season(level, biome) != Season.WINTER) {
            return true;
        }
        float f = CommonConfigs.WINTER_OTHER_ANIMAL_SPAWN.get().floatValue();
        return f >= 1 || level.random.nextFloat() < f;
    }

    /** A random animal the biome spawns here now (season weights and chances), or null for none this time. */
    /** Bees stay in their hive and fly home where it is cold enough to snow (config seasons.bees_stay_home_in_cold). */
    public static boolean beesStayHome(Level level, net.minecraft.core.BlockPos pos) {
        return !level.isClientSide() && CommonConfigs.BEES_STAY_HOME_IN_COLD.get() && Climate.isCold(level, pos);
    }

    public static MobSpawnSettings.SpawnerData pick(Level level, Holder<Biome> biome) {
        List<MobSpawnSettings.SpawnerData> list = biome.value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap();
        if (Climate.season(level, biome) == Season.WINTER) {
            list = winterWeights(list);
        }
        MobSpawnSettings.SpawnerData d = WeightedRandomList.create(list).getRandom(level.random).orElse(null);
        return d == null || !otherAllowed(level, biome, d.type) ? null : d;
    }
}
