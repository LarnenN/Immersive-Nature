package com.immersive_nature.seasons;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.BlockPos;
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
 * Immersive Nature: in winter the animals that like the cold (config seasons.cold_animals) spawn more often and the
 * others less often. Only the weights of the animals the biome spawns anyway change: nothing new appears in a biome.
 */
public final class SeasonalAnimals {

    private static volatile List<String> parsedFrom;
    private static volatile Set<EntityType<?>> coldAnimals = Set.of();

    private SeasonalAnimals() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(SeasonalAnimals::onPotentialSpawns);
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

    /** How many times as often this animal spawns here now (1 outside winter). */
    public static float factor(Level level, Holder<Biome> biome, EntityType<?> type) {
        if (Climate.season(level, biome) != Season.WINTER) {
            return 1;
        }
        return coldAnimals().contains(type)
                ? CommonConfigs.WINTER_COLD_ANIMAL_SPAWN.get().floatValue()
                : CommonConfigs.WINTER_OTHER_ANIMAL_SPAWN.get().floatValue();
    }

    /** The biome's spawn entries of this category with the weights of the current season (0-weight entries left out). */
    public static List<MobSpawnSettings.SpawnerData> seasonal(Level level, Holder<Biome> biome, List<MobSpawnSettings.SpawnerData> list) {
        if (Climate.season(level, biome) != Season.WINTER) {
            return list;
        }
        // more often: a larger weight; less often: the animal is left out of this spawn attempt with the rest of the
        // chance, so fewer of them spawn at all (not just a smaller share)
        List<MobSpawnSettings.SpawnerData> out = new ArrayList<>(list.size());
        for (MobSpawnSettings.SpawnerData d : list) {
            float f = factor(level, biome, d.type);
            if (f < 1) {
                if (level.random.nextFloat() < f) {
                    out.add(d);
                }
            } else {
                int w = Math.round(d.getWeight().asInt() * f);
                out.add(w == d.getWeight().asInt() ? d : new MobSpawnSettings.SpawnerData(d.type, w, d.minCount, d.maxCount));
            }
        }
        return out;
    }

    private static void onPotentialSpawns(LevelEvent.PotentialSpawns event) {
        if (event.getMobCategory() != MobCategory.CREATURE || !(event.getLevel() instanceof Level level)) {
            return;
        }
        BlockPos pos = event.getPos();
        Holder<Biome> biome = level.getBiome(pos);
        if (Climate.season(level, biome) != Season.WINTER) {
            return;
        }
        List<MobSpawnSettings.SpawnerData> before = new ArrayList<>(event.getSpawnerDataList());
        List<MobSpawnSettings.SpawnerData> after = seasonal(level, biome, before);
        if (after == before) {
            return;
        }
        for (MobSpawnSettings.SpawnerData d : before) {
            event.removeSpawnerData(d);
        }
        for (MobSpawnSettings.SpawnerData d : after) {
            event.addSpawnerData(d);
        }
    }

    /** A random animal the biome spawns here now (season weights), or null if it spawns none. */
    public static MobSpawnSettings.SpawnerData pick(Level level, Holder<Biome> biome) {
        List<MobSpawnSettings.SpawnerData> list = seasonal(level, biome,
                biome.value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap());
        return WeightedRandomList.create(list).getRandom(level.random).orElse(null);
    }
}
