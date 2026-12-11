package com.immersive_nature.seasons;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.init.ModConfig;
import sereneseasons.init.ModTags;

/**
 * How the season speeds up nature (the idea of Serene Seasons Plus, our own code):
 * plants on grass grow faster from late spring to early autumn (in tropical biomes: in the wet season),
 * and leaves fall into leaf piles more often in autumn. Biomes without seasons are not changed.
 */
public final class SeasonalGrowth {

    private SeasonalGrowth() {
    }

    private static boolean seasonal(Level level, Holder<Biome> biome) {
        return ModConfig.seasons.isDimensionWhitelisted(level.dimension()) && !biome.is(ModTags.Biomes.BLACKLISTED_BIOMES);
    }

    /** How many times faster plants on grass grow here now (1 = normal). */
    public static float plantGrowth(Level level, Holder<Biome> biome) {
        if (!seasonal(level, biome)) {
            return 1;
        }
        if (biome.is(ModTags.Biomes.TROPICAL_BIOMES)) {
            Season.TropicalSeason t = SeasonHelper.getSeasonState(level).getTropicalSeason();
            boolean wet = t == Season.TropicalSeason.EARLY_WET || t == Season.TropicalSeason.MID_WET || t == Season.TropicalSeason.LATE_WET;
            return wet ? CommonConfigs.TROPICAL_WET_SEASON_PLANT_GROWTH.get().floatValue() : 1;
        }
        Season.SubSeason s = SeasonHelper.getSeasonState(level).getSubSeason();
        boolean warm = s == Season.SubSeason.LATE_SPRING || s.getSeason() == Season.SUMMER || s == Season.SubSeason.EARLY_AUTUMN;
        return warm ? CommonConfigs.SUMMER_PLANT_GROWTH.get().floatValue() : 1;
    }

    /** How many times more often leaves fall here now (1 = normal). */
    public static float leafFall(Level level, Holder<Biome> biome) {
        if (!seasonal(level, biome) || biome.is(ModTags.Biomes.TROPICAL_BIOMES)) {
            return 1;
        }
        return SeasonHelper.getSeasonState(level).getSeason() == Season.AUTUMN ? CommonConfigs.AUTUMN_LEAF_FALL.get().floatValue() : 1;
    }

    private static volatile java.util.List<String> worldChangesFrom;
    private static volatile java.util.Map<String, float[]> worldChanges = java.util.Map.of();

    private static java.util.Map<String, float[]> worldChanges() {
        java.util.List<String> list = CommonConfigs.SEASONAL_WORLD_CHANGES.get();
        if (list != worldChangesFrom) {
            java.util.Map<String, float[]> map = new java.util.HashMap<>();
            for (String entry : list) {
                int eq = entry.indexOf('=');
                String[] parts = eq < 0 ? new String[0] : entry.substring(eq + 1).split(",");
                if (parts.length != 4) {
                    com.immersive_nature.ImmersiveNature.LOGGER.warn("Immersive Nature config: '{}' is not name=spring,summer,autumn,winter", entry);
                    continue;
                }
                try {
                    float[] v = new float[4];
                    for (int i = 0; i < 4; i++) {
                        v[i] = Math.max(0, Float.parseFloat(parts[i].trim()));
                    }
                    map.put(entry.substring(0, eq).trim(), v);
                } catch (NumberFormatException e) {
                    com.immersive_nature.ImmersiveNature.LOGGER.warn("Immersive Nature config: '{}' has a value that is not a number", entry);
                }
            }
            worldChanges = map;
            worldChangesFrom = list;
        }
        return worldChanges;
    }

    /** The largest speed of this world change in any season (1 if not listed). */
    public static float worldChangeMax(String name) {
        float[] v = worldChanges().get(name);
        if (v == null) {
            return 1;
        }
        return Math.max(Math.max(v[0], v[1]), Math.max(v[2], v[3]));
    }

    /** How many times as often this world change (path_decay, mud_drying...) happens here in the current season. */
    public static float worldChange(Level level, Holder<Biome> biome, String name) {
        float[] v = worldChanges().get(name);
        if (v == null) {
            return 1;
        }
        Season season = Climate.season(level, biome);
        return season == null ? 1 : v[season.ordinal()];
    }

    /** After a random tick that dried the farmland by a level, dry it some more in summer. */
    public static void dryFarmlandMore(BlockState before, ServerLevel level, BlockPos pos) {
        BlockState now = level.getBlockState(pos);
        if (!(now.getBlock() instanceof FarmBlock) || now.getBlock() != before.getBlock()
                || now.getValue(FarmBlock.MOISTURE) >= before.getValue(FarmBlock.MOISTURE)) {
            return;
        }
        float extra = Climate.farmlandDrying(level, pos) - 1;
        int moisture = now.getValue(FarmBlock.MOISTURE);
        int steps = (int) extra;
        if (level.random.nextFloat() < extra - steps) {
            steps++;
        }
        int dried = Math.max(0, moisture - steps);
        if (dried != moisture) {
            level.setBlock(pos, now.setValue(FarmBlock.MOISTURE, dried), 2);
        }
    }
}
