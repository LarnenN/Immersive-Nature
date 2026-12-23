package com.immersive_nature.configs;

import com.immersive_nature.ImmersiveNature;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fml.config.ModConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class CommonConfigs {


    public static final ConfigFile SERVER_SPEC;

    public static final Supplier<Boolean> WATER_EROSION;
    public static final Supplier<Boolean> WATER_EROSION_FARMLAND;
    public static final Supplier<Boolean> WATER_EROSION_MOSS;
    public static final Supplier<Boolean> WATER_EROSION_SOURCE_BREAK;
    public static final Supplier<Integer> RAIN_WATER_CHANCE;
    public static final Supplier<Integer> RAIN_WATER_AMOUNT;
    public static final Supplier<Boolean> RAIN_WATER_FLOODS;
    public static final Supplier<Boolean> RAIN_WATER_OTHER_DIMENSIONS;
    public static final Supplier<Boolean> WATER_SOAKING;
    public static final Supplier<Integer> WATER_SOAKING_MAX_LEVELS;
    public static final Supplier<Boolean> WATER_SOAKING_CONSUME;
    public static final Supplier<Boolean> WATER_SOAKING_GRASS_DIES_COARSE;
    public static final Supplier<List<String>> WATER_SOAKING_TRANSFORMATIONS;
    public static final Supplier<Boolean> DESIRE_PATHS;
    public static final Supplier<Integer> DESIRE_PATHS_WEAR;
    public static final Supplier<Boolean> DESIRE_PATHS_MOBS;
    public static final Supplier<Integer> DESIRE_PATHS_FORGET;
    public static final Supplier<Boolean> DESIRE_PATHS_SPEED_BASED;
    public static final Supplier<Double> DESIRE_PATHS_FEATHER_FALLING;
    public static final Supplier<Boolean> DESIRE_PATHS_CROUCH_PREVENTS;
    public static final Supplier<Boolean> DESIRE_PATHS_BREAK_TALL_GRASS;
    public static final Supplier<List<String>> DESIRE_PATHS_TRANSFORMATIONS;
    public static final Supplier<Boolean> DESIRE_PATHS_SAND;
    public static final Supplier<Boolean> DESIRE_PATHS_SAND_BLOCKS;
    public static final Supplier<Integer> DESIRE_PATHS_SAND_WEAR;
    public static final Supplier<Integer> DESIRE_PATHS_SAND_MIN;
    public static final Supplier<List<String>> DISABLED_GROWTHS;
    public static final Supplier<Double> PLANT_GROWTH_MULTIPLIER;
    public static final Supplier<Integer> WET_CLAY_WATER_LEVELS;

    public static final Supplier<Double> MOSS_INTERESTS_FOR_FACE;
    public static final Supplier<Double> MOSS_PATCHINESS;
    public static final Supplier<Double> MOSS_IMMUNE_CHANCE;
    public static final Supplier<Boolean> MOSS_NEEDS_AIR;
    public static final Supplier<Boolean> MOSS_SPREADING_ENABLED;


    public static final Supplier<Boolean> CRACKING_DROPS_BRICK;
    public static final Supplier<Integer> CRACK_NEXT_TO_AIR_MINUTES;
    public static final Supplier<Double> CRACK_SPREAD_SPEED;
    public static final Supplier<Double> CRACK_INTERESTS_FOR_FACE;
    public static final Supplier<Double> CRACK_PATCHINESS;
    public static final Supplier<Double> CRACK_IMMUNE_CHANCE;
    public static final Supplier<Boolean> CRACK_NEEDS_AIR;
    public static final Supplier<Boolean> CRACK_SPREADING_ENABLED;


    public static final Supplier<Integer> ICICLE_RARITY;


    public static final Supplier<Double> FIRE_CHARS_WOOD_CHANCE;
    public static final Supplier<Double> FURNACE_SOOT_CHANCE;
    public static final Supplier<Integer> SOOT_RADIUS;
    public static final Supplier<Integer> SOOT_HEIGHT;
    public static final Supplier<Double> SOOT_MULTIPLIER;
    public static final Supplier<Double> DT_SMOLDERING_CHANCE;
    public static final Supplier<Double> WEATHER2_WATER_RAIN;
    public static final Supplier<Double> WEATHER2_WATER_LIGHTNING;
    public static final Supplier<Double> WEATHER2_WATER_HIGHWIND;
    public static final Supplier<Double> WEATHER2_WATER_HAIL;
    public static final Supplier<Double> WEATHER2_WATER_TORNADO;
    public static final Supplier<Double> MOSS_RAIN_MULTIPLIER;
    public static final Supplier<Double> GRASS_SEEDING_CHANCE;
    public static final Supplier<Double> STORM_WEATHERING_MULTIPLIER;
    public static final Supplier<Double> ASH_SPAWN_CHANCE;


    public static final Supplier<Boolean> PICKAXE_CRACKING;
    public static final Supplier<Boolean> PICKAXE_CRACKING_SHIFT;
    public static final Supplier<Boolean> AZALEA_SHEARING;
    public static final Supplier<Boolean> MOSS_SHEARING;
    public static final Supplier<Boolean> MOSS_BURNING;
    public static final Supplier<Boolean> SPONGE_RUSTING;
    public static final Supplier<Boolean> SPONGE_RUST_DRYING;
    public static final Supplier<Boolean> AXE_STRIPPING;
    public static final Supplier<Boolean> AXE_SCRAPING;



    public static final Supplier<Boolean> LEGGINGS_PREVENTS_THORN_DAMAGE;
    public static final Supplier<String> GENERIC_BARK;
    public static final Supplier<Boolean> GRASS_OVER_MYCELIUM;

    public static final Supplier<Boolean> LEAF_PILES_SLOW;
    public static final Supplier<Double> LEAF_PILES_FROM_DECAY_CHANCE;
    public static final Supplier<Integer> LEAF_PILE_MAX_HEIGHT;
    public static final Supplier<Integer> LEAF_PILES_REACH;
    public static final Supplier<List<String>> LEAF_PILES_BLACKLIST;



    public static final Supplier<Boolean> VITRIFIED_LIGHTNING;


    public static final Supplier<Boolean> RUSTING;
    public static final Supplier<Integer> RUSTING_INFLUENCE_RADIUS;
    public static final Supplier<Double> RUSTING_RATE;
    public static final Supplier<Double> MOSS_SPREAD_SPEED;
    public static final Supplier<Boolean> BEES_STAY_HOME_IN_COLD;
    public static final Supplier<Integer> CONFIG_VERSION;
    public static final Supplier<Double> LIT_WEATHERING;
    public static final Supplier<Integer> LIT_LIGHT_LEVEL;
    public static final Supplier<Boolean> WEBS_NEED_DARKNESS;
    public static final Supplier<Boolean> WATER_EXTINGUISHES;
    public static final Supplier<Integer> LEAF_PILE_FIRES;
    public static final Supplier<Integer> SMOLDERING_LOG_FIRES;
    public static final Supplier<Boolean> RUST_STREAKING;

    // campfire fuel (ticks)
    public static final Supplier<Integer> CAMPFIRE_START_FUEL;
    public static final Supplier<Integer> CAMPFIRE_FUEL_PER_ITEM;
    public static final Supplier<Integer> CAMPFIRE_MAX_FUEL;
    public static final Supplier<Integer> SOUL_CAMPFIRE_START_FUEL;
    public static final Supplier<Integer> SOUL_CAMPFIRE_FUEL_PER_ITEM;
    public static final Supplier<Integer> SOUL_CAMPFIRE_MAX_FUEL;
    public static final Supplier<Boolean> CAMPFIRE_COUNT_SLEEP;
    public static final Supplier<Boolean> SEASONS_FOLLOW_WORLD_TIME;
    public static final Supplier<Double> SUMMER_PLANT_GROWTH;
    public static final Supplier<Double> COLD_PLANT_GROWTH;
    public static final Supplier<Double> SNOW_MELTWATER;
    public static final Supplier<Double> FIRE_TEMPERATURE_EFFECT;
    public static final Supplier<Double> SUMMER_FIRE_SPEED;
    public static final Supplier<Double> WINTER_FIRE_SPEED;
    public static final Supplier<Boolean> SNOWFALL_PUTS_OUT_FIRE;
    public static final Supplier<List<String>> COLD_ANIMALS;
    public static final Supplier<Double> WINTER_COLD_ANIMAL_SPAWN;
    public static final Supplier<Double> WINTER_OTHER_ANIMAL_SPAWN;
    public static final Supplier<Double> TROPICAL_WET_SEASON_PLANT_GROWTH;
    public static final Supplier<List<String>> TROPICAL_BIOMES;
    public static final Supplier<List<String>> NORMAL_SEASON_BIOMES;
    public static final Supplier<Double> AUTUMN_LEAF_FALL;
    public static final Supplier<Double> SUMMER_EVAPORATION;
    public static final Supplier<Double> SUMMER_FARMLAND_DRYING;
    public static final Supplier<List<String>> SEASONAL_WORLD_CHANGES;
    public static final Supplier<Double> EVAPORATION_TEMPERATURE_EFFECT;
    public static final Supplier<Double> PRECIPITATION_DOWNFALL_EFFECT;
    public static final Supplier<Double> SNOW_MELT_SPEED;
    public static final Supplier<Double> SNOW_MELT_TEMPERATURE_EFFECT;
    public static final Supplier<Double> SPRING_SNOW_MELT;
    public static final Supplier<Double> SUMMER_SNOW_MELT;
    public static final Supplier<List<String>> BIOME_EVAPORATION;
    public static final Supplier<List<String>> BIOME_RAIN;
    public static final Supplier<List<String>> BIOME_SNOWFALL;
    public static final Supplier<List<String>> BIOME_SNOW_MELT;
    public static final Supplier<Double> CAMPFIRE_RAIN_FUEL;
    public static final Supplier<Boolean> IGNITE_NEARBY;
    public static final Supplier<Boolean> IGNITE_CANDLES;
    public static final Supplier<Boolean> FIRE_ARROWS;
    public static final Supplier<Boolean> WATER_BOTTLE_EXTINGUISHES;
    public static final Supplier<Double> PUNCH_FIRE_DAMAGE;



    /** Copies (filled while the spec is built, so declared before it): the values read in hot code into the Snow and FiniteFluids fields. */
    private static final List<Runnable> BAKE = new ArrayList<>();

    public static void init() {
    }

    static{
        ConfigBuilder builder = ConfigBuilder.create(ImmersiveNature.res("common"), ModConfig.Type.COMMON);

        builder.setSynced();

        CONFIG_VERSION = builder.comment("Version of the default values. When a newer Immersive Nature changes a default, the options of this file that still have the old default are moved to the new one once. Don't change this")
                .define("config_version", CommonConfigs.CURRENT_CONFIG_VERSION, 1, 1000);
        builder.migrate(CommonConfigs::migrate);

        builder.push("performance");
        bool(builder, "share_block_shapes_all_mods", "Blocks of all mods (not only Immersive Nature) keep equal block shapes once in memory: saves memory in big modpacks. Read when the game starts", false, v -> Hot.shareAllShapes = v);
        integer(builder, "nature_save_minutes", "Chunks in which only nature changed something (falling leaves, moss, grass, snow, flowing water...) are written to the disk at most once in this many minutes. Minecraft writes every changed chunk again after 10 seconds, and in a living world that is almost every chunk near players, all the time. Chunks changed by players, mobs or machines are written as usual, and every chunk is written when it unloads and when the world is closed: only a crash of the game can lose these minutes of nature. 0 = always as Minecraft does", 5, 0, 60, v -> Hot.natureSaveMinutes = v);
        builder.pop();

        builder.push("plants");
        DISABLED_GROWTHS = builder.comment("Block growths that are turned off, by the name of their json file (data/immersive_nature/block_growths). Empty = all of them work. "
                        + "Needs /reload or a restart. To turn all of them off, copy this whole list in: "
                        + "[\"coral_brain_growth\", \"coral_bubble_growth\", \"coral_fire_growth\", \"coral_horn_growth\", \"coral_tube_growth\", \"crimson_nylium_vegetation\", \"earthen_clay_sugarcane\", \"fire_burns_grass_block\", \"frost_fern\", \"frost_fern_snow\", \"frost_glass\", \"frost_glass_pane\", \"frost_glass_pane_snow\", \"frost_glass_snow\", \"frost_grass\", \"frost_grass_snow\", \"frost_growth\", \"frost_spreading\", \"grass_block_badlands\", \"grass_block_bamboo_jungle\", \"grass_block_base\", \"grass_block_birch_forest\", \"grass_block_cherry_grove\", \"grass_block_dark_forest\", \"grass_block_flower_forest\", \"grass_block_forest\", \"grass_block_jungle\", \"grass_block_lush_caves\", \"grass_block_old_growth_spruce\", \"grass_block_plains\", \"grass_block_seeding\", \"grass_block_sparse_jungle\", \"grass_block_sunflower_plains\", \"grass_block_swamp\", \"grass_block_taiga\", \"grass_block_wooded_badlands\", \"ice_icicle_and_melt\", \"icicle_from_snow\", \"leaf_piles_from_leaves\", \"lightning_crying_obsidian\", \"lightning_lava\", \"lightning_magma_block\", \"lightning_vitrified_sand\", \"magma_block_from_lava\", \"mycelium\", \"podzol\", \"rooted_dirt\", \"rooted_grass\", \"rooted_grass_block_birch_forest\", \"rooted_grass_block_cherry_grove\", \"rooted_grass_block_forest\", \"rooted_grass_block_jungle\", \"rooted_grass_block_mangrove_swamp\", \"rooted_grass_block_taiga\", \"rooted_grass_block_wooded_badlands\", \"roots\", \"sand_layer_seeping\", \"sandstone_erosion\", \"sandstone_erosion_red\", \"sapling\", \"sapling_nether\", \"soot_campfire\", \"soot_fire\", \"soot_fire_above\", \"soot_furnace\", \"tall_fern\", \"tall_grass\", \"tall_seagrass\", \"thin_ice_from_ice\", \"thin_ice_from_ice_snow\", \"thin_ice_from_thin_ice\", \"thin_ice_from_thin_ice_snow\", \"thin_ice_to_ice\", \"warped_nylium\", \"wart_vines_twisting\", \"wart_vines_weeping\", \"weather_sandstorm\", \"weather_snowstorm\", \"weeds\", \"weeds_spread\"]")
                .define("block_growth_blacklist", new ArrayList<>());
        PLANT_GROWTH_MULTIPLIER = builder.comment("Speeds up grass, ferns, flowers and other plants growing on grass blocks (1 = original Immersive Weathering speed). Plants grow next to other grass plants")
                .define("plant_growth_multiplier", 1.0, 0, 100);
        GRASS_SEEDING_CHANCE = builder.comment("Chance per random tick that a grass plant sprouts on a grass block with no plants within 2 blocks (the grass_block_seeding growth). 0 = off. Needs /reload or a restart to apply")
                .define("grass_seeding_chance", 0.00022, 0, 1);
        GRASS_OVER_MYCELIUM = builder.define("grass_over_mycelium", true);
        AZALEA_SHEARING = builder.define("azalea_shearing", true);
        LEGGINGS_PREVENTS_THORN_DAMAGE = builder.define("leggings_prevents_thorn_damage", true);
        builder.pop();

        builder.push("leaf_piles");
        LEAF_PILES_SLOW = builder.define("leaf_piles_slow", true);
        LEAF_PILES_FROM_DECAY_CHANCE = builder.define("spawn_entity_from_decay", 0.3, 0, 1);
        LEAF_PILES_REACH = builder.define("reach", 12, 1, 256);
        LEAF_PILE_MAX_HEIGHT = builder.define("max_pile_height", 3, 1, 8);
        LEAF_PILES_BLACKLIST = builder.comment("Trees whose leaves never fall into leaf piles, for example [\"oak\", \"fir\", \"biomesoplenty:red_maple\"]: the name of the tree, with or without its mod. The same name also stops the leaves of Dynamic Trees and, in new chunks, Biomes O' Plenty's own maple leaf piles. Piles that already lie there stay until they rot")
                .define("leaf_piles_blacklist", List.of());
        builder.pop();

        builder.push("mossy_blocks");
        MOSS_SPREADING_ENABLED = builder.define("enabled", true);
        MOSS_INTERESTS_FOR_FACE = builder.define("interest_for_face", 0.3, 0, 1d);
        MOSS_PATCHINESS = builder.define("patchiness", 0.5, 0, 1);
        MOSS_IMMUNE_CHANCE = builder.define("immune_chance", 0.4, 0, 1);
        MOSS_NEEDS_AIR = builder.define("needs_air", true);
        MOSS_RAIN_MULTIPLIER = builder.comment("Moss spreads this many times faster while it rains on the block or right next to it (1 = no change)")
                .define("rain_multiplier", 3.0, 1, 100);
        MOSS_SPREAD_SPEED = builder.comment("How fast moss spreads onto the next block: 1 = the old Immersive Weathering speed (about half an in-game day per block), 0.2 = five times slower (about 3 days, 1 in the rain), 0 = it doesn't spread")
                .define("spread_speed", 0.2, 0, 10);
        WATER_EROSION_MOSS = builder.comment("Cobblestone and stone bricks next to flowing water slowly turn mossy")
                .define("moss_near_water", true);
        MOSS_SHEARING = builder.define("moss_shearing", true);
        builder.pop();

        builder.push("cracked_blocks");
        CRACK_SPREADING_ENABLED = builder.define("enabled", true);
        CRACK_INTERESTS_FOR_FACE = builder.define("interest_for_face", 0.6, 0, 1d);
        CRACK_PATCHINESS = builder.define("patchiness", 0.4, 0, 1);
        CRACK_IMMUNE_CHANCE = builder.define("immune_chance", 0.4, 0, 1);
        CRACK_NEEDS_AIR = builder.define("needs_air", false);
        CRACK_SPREAD_SPEED = builder.comment("How fast cracks spread from lava, fire and other cracked blocks: 1 = normal, 2 = twice as fast, 0.5 = half as fast, 0 = they don't spread")
                .define("spread_speed", 1.0, 0, 10);
        CRACK_NEXT_TO_AIR_MINUTES = builder.comment("Bricks, stone bricks, tiles and their stairs, slabs and walls that touch air crack on their own, on average once in this many minutes of game time (1440 = 72 in-game days; 4 times longer where lit_buildings applies). 0 = only near lava, fire and other cracks")
                .define("crack_next_to_air_minutes", 1440, 0, 100000);
        PICKAXE_CRACKING = builder.define("pickaxe_cracking", true);
        PICKAXE_CRACKING_SHIFT = builder.define("pickaxe_cracking_shift", false);
        CRACKING_DROPS_BRICK = builder.define("cracking_drops_brick", true);
        builder.pop();

        builder.push("rusting");
        RUSTING = builder.define("rusting", true);
        RUSTING_INFLUENCE_RADIUS = builder.define("rusting_influence_radius", 4, 1, 8);
        RUSTING_RATE = builder.comment("How fast iron rusts: the chance per random tick when water, rain or (clean iron only) air touches it. 0.06 = the old speed, 0.015 = four times slower")
                .define("rusting_rate", 0.015, 0, 1);
        RUST_STREAKING = builder.define("rust_streaking", true);
        SPONGE_RUSTING = builder.define("sponge_rusting", true);
        SPONGE_RUST_DRYING = builder.define("sponge_rust_drying", true);
        AXE_SCRAPING = builder.define("axe_rusting", true);
        builder.pop();

        builder.comment("Lived-in places weather slower: blocks lit by torches, lanterns and other light sources (not the sun)").push("lit_buildings");
        LIT_WEATHERING = builder.comment("Moss, cracks and rust on lit blocks happen this part as often: 1 = no change, 0.25 = four times slower, 0 = never")
                .define("weathering_multiplier", 0.25, 0, 1);
        LIT_LIGHT_LEVEL = builder.comment("Block light (from torches, lanterns, glowstone...) from which a place counts as lit. A torch gives 14 next to it and 7 six blocks away")
                .define("light_level", 8, 1, 15);
        WEBS_NEED_DARKNESS = builder.comment("Cobwebs only appear in rooms that are not lit")
                .define("webs_need_darkness", true);
        builder.pop();

        builder.push("bark");
        AXE_STRIPPING = builder.define("axe_stripping", true);
        GENERIC_BARK = builder.comment("Bark item that logs from other mods without their own bark drop when stripped. Empty = no bark from them")
                .define("generic_bark", "immersive_nature:oak_bark");
        builder.pop();



        builder.comment("Fire: what it burns and leaves behind, what lights it and what puts it out").push("fire");
            builder.push("charring");
            FIRE_CHARS_WOOD_CHANCE = builder.define("fire_chars_wood", 0.6, 0, 1);
            MOSS_BURNING = builder.comment("Flint and steel burns the moss off mossy blocks").define("moss_burning", true);
            ASH_SPAWN_CHANCE = builder.comment("Chance for a pile of ash to be left when fire burns a block that has no charred variant")
                    .define("ash_spawn", 0.3, 0, 1);
            SMOLDERING_LOG_FIRES = builder.comment("A log or Dynamic Trees branch that chars into a smoldering one sets fire next to itself on this many different sides (0 = off)")
                    .define("smoldering_log_fires", 3, 0, 6);
            WATER_EXTINGUISHES = builder.comment("Water that flows onto or next to smoldering charred blocks, smoldering Dynamic Trees branches or fire puts them out right away (flowing water, puddles, rain water, buckets). Without it they only go out slowly on random ticks")
                    .define("water_extinguishes", true);
            builder.comment("Dynamic Trees branches: every burning branch chars, thin or thick")
                    .push("dynamic_trees");
            DT_SMOLDERING_CHANCE = builder.comment("Chance that a branch that just charred keeps smoldering (glows and gives off embers, like a smoldering charred log). Rain and water put it out, fire next to it or a flint and steel light it again")
                    .define("smoldering_chance", 0.5, 0, 1);
            builder.pop();
            builder.pop();
            builder.push("soot");
            FURNACE_SOOT_CHANCE = builder.comment("Chance per random tick that a lit furnace, smoker or blast furnace leaves soot in the smoke above its opening. 0 = off")
                    .define("furnace_soot", 0.3, 0, 1);
            SOOT_RADIUS = builder.comment("Campfires and furnaces leave soot on walls and ceilings inside a circle of this radius around the smoke")
                    .define("soot_radius", 2, 0, 8);
            SOOT_HEIGHT = builder.comment("...and up to this many blocks above the campfire or the furnace opening (the smoke stops at the first ceiling). Signal campfires reach up to 23 blocks")
                    .define("soot_height", 10, 1, 32);
            SOOT_MULTIPLIER = builder.comment("How much soot campfires, furnaces and fire leave: 1 = the base amount, 4 = four times as much. (Soot on the walls next to fire is the data-driven growth soot_fire.json; its chance already includes the default 4)")
                    .define("soot_multiplier", 4.0, 0, 64);
            builder.pop();
            builder.push("spreading");
            LEAF_PILE_FIRES = builder.comment("A burning leaf pile sets this many fires on free spots right around it (0 = off)")
                    .define("leaf_pile_fires", 2, 0, 26);
            IGNITE_NEARBY = builder.comment("Lit campfires set flammable blocks up to 2 blocks away on fire, torches too but rarely, lit furnaces, smokers and blast furnaces only the blocks they touch (on random ticks, only with doFireTick; how often is in the block growths ignite_nearby, ignite_torches and ignite_furnaces)")
                    .define("torches_campfires_furnaces", true);
            IGNITE_CANDLES = builder.comment("Lit candles set the 6 blocks they touch on fire, if those can burn")
                    .define("candles", true);
            FIRE_ARROWS = builder.comment("A burning arrow lights fire where it hits, burning away grass and ferns there (block tag immersive_nature:burned_by_fire_arrows)")
                    .define("fire_arrows", true);
            builder.pop();
            builder.push("putting_out");
            WATER_BOTTLE_EXTINGUISHES = builder.comment("A water bottle used on fire puts it out and becomes an empty bottle")
                    .define("water_bottle", true);
            PUNCH_FIRE_DAMAGE = builder.comment("Damage for putting fire out with the hand (1 = half a heart, 0 = none)")
                    .define("punch_damage", 1.0, 0, 20);
            builder.pop();
            builder.comment("Campfires burn fuel. A campfire placed by a player starts unlit; right-click it with a burnable item to add fuel (one item at a time). "
                    + "A lit campfire uses 1 tick of fuel per tick, 2 in rain or snow, gets darker over its last 1000 ticks and turns into ash with no fuel left. "
                    + "Campfires of villages and other structures never go out").push("campfires");
            CAMPFIRE_START_FUEL = builder.comment("Ticks of fuel a placed campfire starts with (20 ticks = 1 second)").define("campfire_start_fuel", 6000, 1, 1000000);
            CAMPFIRE_FUEL_PER_ITEM = builder.comment("Ticks of fuel one burnable item adds to a campfire").define("campfire_fuel_per_item", 500, 1, 1000000);
            CAMPFIRE_MAX_FUEL = builder.comment("Most ticks of fuel a campfire can hold").define("campfire_max_fuel", 20000, 1, 1000000);
            SOUL_CAMPFIRE_START_FUEL = builder.comment("Ticks of fuel a placed soul campfire starts with").define("soul_campfire_start_fuel", 6000, 1, 1000000);
            SOUL_CAMPFIRE_FUEL_PER_ITEM = builder.comment("Ticks of fuel one burnable item adds to a soul campfire").define("soul_campfire_fuel_per_item", 500, 1, 1000000);
            SOUL_CAMPFIRE_MAX_FUEL = builder.comment("Most ticks of fuel a soul campfire can hold").define("soul_campfire_max_fuel", 20000, 1, 1000000);
            CAMPFIRE_COUNT_SLEEP = builder.comment("Lit campfires also burn the time skipped by sleeping").define("count_sleep", true);
            CAMPFIRE_RAIN_FUEL = builder.comment("A campfire under the open sky burns its fuel this many times as fast while it rains or snows on it. 1 = the weather changes nothing")
                    .define("rain_fuel_multiplier", 2.0, 1, 100);
            builder.pop();
        builder.pop();

        builder.comment("Seasons (Serene Seasons)").push("seasons");
        SEASONS_FOLLOW_WORLD_TIME = builder.comment("The season follows the time of the world: sleeping or /time set moves the season too. Commands: /immersive_nature season info | sync | set <time> | start <time>")
                .define("follow_world_time", true);
        TROPICAL_BIOMES = builder.comment("More tropical biomes: a wet and a dry season instead of the four seasons. Biome ids or #biome_tags, e.g. \"minecraft:plains\" or \"#minecraft:is_savanna\". "
                        + "Added to Serene Seasons' tag sereneseasons:tropical_biomes, so Serene Seasons and other mods see it too. Takes effect after /reload or a restart")
                .define("tropical_biomes", List.<String>of());
        NORMAL_SEASON_BIOMES = builder.comment("Biomes with the four normal seasons even if Serene Seasons or another mod makes them tropical. Biome ids or #biome_tags. "
                        + "Wins over tropical_biomes. Takes effect after /reload or a restart")
                .define("normal_season_biomes", List.<String>of());
        SUMMER_PLANT_GROWTH = builder.comment("From late spring to early autumn grass, ferns, flowers and other plants on grass grow this many times faster in biomes with seasons where snow can fall. 1 = no change")
                .define("summer_plant_growth", 2.0, 0, 100);
        TROPICAL_WET_SEASON_PLANT_GROWTH = builder.comment("In tropical biomes (jungles, savannas, deserts, badlands, mangrove swamps...) plants on grass grow this many times faster in the wet season. 1 = no change")
                .define("tropical_wet_season_plant_growth", 2.0, 0, 100);
        COLD_PLANT_GROWTH = builder.comment("Where it is cold enough to snow (Serene Seasons), grass, flowers, ferns, saplings, mushrooms, moss and other plants grow this many times as fast. 0 = they don't grow in the frost, 1 = the cold changes nothing")
                .define("cold_plant_growth", 0.0, 0, 100);
        BAKE.add(() -> {
            Growth.plantMultiplier = PLANT_GROWTH_MULTIPLIER.get().floatValue();
            Growth.summer = SUMMER_PLANT_GROWTH.get().floatValue();
            Growth.tropicalWet = TROPICAL_WET_SEASON_PLANT_GROWTH.get().floatValue();
            Growth.cold = COLD_PLANT_GROWTH.get().floatValue();
            Growth.mostSeasonal = Math.max(1, Math.max(Growth.summer, Growth.tropicalWet));
        });
        COLD_ANIMALS = builder.comment("Animals that like the cold: in winter they spawn more often, the others less often. Only animals the biome spawns anyway: nothing new appears in a biome")
                .define("cold_animals", List.of("minecraft:rabbit", "minecraft:fox", "minecraft:polar_bear", "minecraft:wolf", "minecraft:goat"));
        WINTER_COLD_ANIMAL_SPAWN = builder.comment("In winter the animals from cold_animals spawn this many times as often (1 = no change)")
                .define("winter_cold_animal_spawn", 3.0, 0, 100);
        WINTER_OTHER_ANIMAL_SPAWN = builder.comment("In winter the other animals (cows, pigs, sheep, horses...) spawn this many times as often (0.3 = about a third as often, 0 = not at all)")
                .define("winter_other_animal_spawn", 0.3, 0, 100);
        AUTUMN_LEAF_FALL = builder.comment("In autumn leaves fall into leaf piles this many times as often (biomes with seasons, not tropical ones). 1 = no change")
                .define("autumn_leaf_fall", 1.5, 0, 100);
        BAKE.add(() -> Growth.autumnLeafFallAtLeast1 = Math.max(1, AUTUMN_LEAF_FALL.get().floatValue()));
        SUMMER_EVAPORATION = builder.comment("In summer water evaporates this many times faster (in tropical biomes: in the dry season). 1 = no change")
                .define("summer_evaporation", 1.5, 0, 100);
        SUMMER_FARMLAND_DRYING = builder.comment("In summer farmland away from water dries out this many times faster (in tropical biomes: in the dry season). 1 = no change")
                .define("summer_farmland_drying", 2.0, 1, 100);
        SEASONAL_WORLD_CHANGES = builder.comment("How often the slow world changes happen in each season, as \"name=spring,summer,autumn,winter\" (1 = normal, 0 = never; "
                        + "tropical biomes: dry season = summer, wet season = spring). Names: path_decay, mud_drying, spider_webs, farm_animals, farmland_decay, lava_cooling, nylium_spread. Not listed = the same all year")
                .define("seasonal_world_changes", List.of(
                        "path_decay=1.5,1.5,1,0",
                        "mud_drying=1,2,1,0",
                        "spider_webs=1,1,2,1",
                        "farm_animals=2,1,1,1",
                        "farmland_decay=1,1,1,0"));
        BEES_STAY_HOME_IN_COLD = builder.comment("Bees stay in their hive where it is cold enough to snow (Serene Seasons): in winter they don't fly out, and bees that are out fly home")
                .define("bees_stay_home_in_cold", true);
        builder.pop();

        builder.comment("Climate: how the biome changes evaporation, rain, snowfall and snow melting. Biome lists take \"biome_id=value\" or \"#biome_tag=value\" "
                + "(the first that fits wins) and replace the value worked out from the biome's temperature or wetness; the season still counts").push("climate");
        EVAPORATION_TEMPERATURE_EFFECT = builder.comment("How much the temperature changes evaporation: speed x (1 + (temperature - 0.8) x this), from x0.25 to x3. "
                        + "Temperature is the biome's in the current season: plains 0.8 = x1, desert 2.0 = x2.2, taiga 0.25 = x0.45. 0 = the same everywhere")
                .define("evaporation_temperature_effect", 1.0, 0, 10);
        BIOME_EVAPORATION = builder.comment("Evaporation speed of these biomes (instead of the one from temperature)")
                .define("biome_evaporation", List.of("minecraft:desert=2.0", "#minecraft:is_badlands=1.8", "minecraft:swamp=0.6", "minecraft:mangrove_swamp=0.6"));
        PRECIPITATION_DOWNFALL_EFFECT = builder.comment("How much the wetness of the biome (its downfall) changes rain water and snowfall: x (1 + (downfall / 0.4 - 1) x this), from x0.25 to x4. "
                        + "Plains = x1, forests and taigas = x1.5, jungles and swamps = x1.6. 0 = the same everywhere")
                .define("precipitation_downfall_effect", 0.5, 0, 10);
        BIOME_RAIN = builder.comment("How much rain water falls in these biomes (instead of the one from wetness), e.g. \"minecraft:swamp=2.0\"")
                .define("biome_rain", List.<String>of());
        BIOME_SNOWFALL = builder.comment("How much snow falls in these biomes (instead of the one from wetness), e.g. \"minecraft:grove=2.0\"")
                .define("biome_snowfall", List.<String>of());
        SNOW_MELT_SPEED = builder.comment("How fast snow melts where it is warm enough, compared with the old speed. 1 = old (a block of snow is gone within hours in early spring), 0.07 = a block of snow melts in about 5 in-game days in early spring, 2 in late spring, about a day in summer. Heat from torches, lava and fire melts snow as fast as before")
                .define("snow_melt_speed", 0.07, 0, 100);
        SNOW_MELT_TEMPERATURE_EFFECT = builder.comment("How much the temperature changes snow melting: x (1 + (temperature - 0.15) x this), from x0.25 to x6. "
                        + "Just above freezing (0.2) = x1.1, plains in spring (0.5) = x1.7, desert = x4.7. 0 = the same everywhere")
                .define("snow_melt_temperature_effect", 2.0, 0, 20);
        SPRING_SNOW_MELT = builder.comment("In spring snow melts this many times faster (on top of the above)")
                .define("spring_snow_melt", 1.5, 0, 100);
        SUMMER_SNOW_MELT = builder.comment("In summer snow melts this many times faster (on top of the above)")
                .define("summer_snow_melt", 2.0, 0, 100);
        SNOW_MELTWATER = builder.comment("When a layer of snow melts, the chance that it leaves 1/8 block of water (Flowing Fluids) where the snow was or next to the pile, so melting snow makes puddles and streams. 0 = no meltwater")
                .define("snow_meltwater", 0.2, 0, 1);
        FIRE_TEMPERATURE_EFFECT = builder.comment("How much the temperature changes how fast fire burns and spreads: x (1 + (temperature - 0.8) x this), from x0.5 to x2. Plains = x1, desert = x1.6, snowy biomes = x0.6. 0 = the same everywhere")
                .define("fire_temperature_effect", 0.5, 0, 10);
        SUMMER_FIRE_SPEED = builder.comment("In summer (the dry season in tropical biomes) fire burns and spreads this many times as fast")
                .define("summer_fire_speed", 1.5, 0.1, 10);
        WINTER_FIRE_SPEED = builder.comment("In winter fire burns and spreads this many times as fast (1 = no change: the cold of winter already slows fire through fire_temperature_effect)")
                .define("winter_fire_speed", 1.0, 0.1, 10);
        SNOWFALL_PUTS_OUT_FIRE = builder.comment("Snowfall puts out fire under the open sky, like rain")
                .define("snowfall_puts_out_fire", true);
        BIOME_SNOW_MELT = builder.comment("How fast snow melts in these biomes (instead of the one from temperature), e.g. \"minecraft:frozen_peaks=0.3\"")
                .define("biome_snow_melt", List.<String>of());
        builder.pop();

        builder.push("ice");
        ICICLE_RARITY = builder.comment("Icicles grow under leaves and roofs in the cold at 1 in this many spots (higher = fewer icicles). 0 = icicles never grow. Icicles in caves from world generation are not affected")
                .define("spawn_rarity", 12, 0, 100);
        builder.pop();

        builder.push("lightning_growths");
        VITRIFIED_LIGHTNING = builder.define("vitrified_lightning", true);
        builder.pop();

        builder.push("water_erosion");
        WATER_EROSION = builder.comment("Flowing water slowly erodes dirt, sand, gravel and similar blocks, carving streams and waterfalls")
                .define("enabled", true);
        WATER_EROSION_FARMLAND = builder.comment("Allow water to erode and decay farmland")
                .define("erode_farmland", true);
        WATER_EROSION_SOURCE_BREAK = builder.comment("Still water can break through weak walls next to it")
                .define("source_break", true);
        builder.pop();

        builder.push("water_soaking");
        WATER_SOAKING = builder.comment("Water standing on soil slowly soaks into it and changes the block below")
                .define("enabled", true);
        WATER_SOAKING_MAX_LEVELS = builder.comment("Only water this shallow soaks into the ground: at most this many water levels of 8 (8 = any water, also full blocks)")
                .define("max_water_levels", 5, 1, 8);
        WATER_SOAKING_CONSUME = builder.comment("Soaking uses up one water level (only with Flowing Fluids, so puddles slowly dry into the ground)")
                .define("consume_water", true);
        WATER_SOAKING_GRASS_DIES_COARSE = builder.comment("Grass that dies under a full block of water picks its result from the rules below too (by their chances) instead of always dirt")
                .define("drowned_grass_uses_rules", true);
        WATER_SOAKING_TRANSFORMATIONS = builder.comment("What soaks into what, as \"from,to,chance\". Chance is per random tick of the water above (0.05 = 5%). One block can have several results, e.g. grass -> dirt, coarse dirt or mud, each with its own chance. From can be a block id or a #block_tag")
                .define("rules", List.of(
                        "minecraft:grass_block,minecraft:dirt,0.006",
                        "minecraft:grass_block,minecraft:coarse_dirt,0.004",
                        "minecraft:grass_block,minecraft:mud,0.002",
                        "minecraft:dirt,minecraft:mud,0.05",
                        "minecraft:coarse_dirt,minecraft:mud,0.02"));
        WET_CLAY_WATER_LEVELS = builder.comment("How many water levels wet earthen clay leaves behind when broken (0 = none, 8 = a full water block). Uses Flowing Fluids levels")
                .define("wet_earthen_clay_water_levels", 4, 0, 8);
        builder.pop();

        builder.push("rain_water");
        RAIN_WATER_CHANCE = builder.comment("Every tick, each loaded chunk where it rains has a 1 in this number chance to make a spot of rain water in it. 7350 = about once every 6 minutes per chunk")
                .define("chance_per_chunk", 7350, 1, 10000000);
        RAIN_WATER_AMOUNT = builder.comment("How many water levels each spot of rain water adds (1-8, Flowing Fluids levels): 1 = one level, the thinnest puddle, 8 = a full water block. The water then flows by Flowing Fluids physics")
                .define("amount", 1, 1, 8);
        RAIN_WATER_FLOODS = builder.comment("Rain also adds water to full water blocks (lakes, rivers, oceans), so long rain makes them rise and flood their shores. If false, rain only fills puddles up to a full block")
                .define("floods", true);
        RAIN_WATER_OTHER_DIMENSIONS = builder.comment("Also gather rain water in dimensions other than the Overworld")
                .define("other_dimensions", true);
        builder.pop();

        builder.push("desire_paths");
        DESIRE_PATHS = builder.comment("Walking over grass and podzol slowly wears it down into dirt and then coarse dirt, grassy silt and grassy sandy dirt into silt and sandy dirt, loam into dirt and then coarse dirt, grassy earthen clay into earthen clay and then dirt, and presses sand down, forming trails where people and mobs walk often")
                .define("enabled", true);
        DESIRE_PATHS_WEAR = builder.comment("How much walking wears the ground down one step: grass block, podzol and loam into dirt, dirt into coarse dirt, grassy silt and grassy sandy dirt into silt and sandy dirt, and the extra entries in transformations below. Every block remembers how much it was walked on: each tick someone walks on it adds 1 (sprinting more, sneaking less); about 5 = one walk across a block, so 100 = about 20 walks. 0 = off (sand has its own sand_wear_to_change)")
                .define("wear_to_change", 100, 0, 100000);
        DESIRE_PATHS_MOBS = builder.comment("Mobs wear down paths too (except the ones in the entity tag immersive_nature:no_desire_paths, sheep by default). If false, only players and mobs in immersive_nature:makes_desire_paths do")
                .define("mobs_make_paths", true);
        DESIRE_PATHS_FORGET = builder.comment("Minutes after which a block forgets that it was walked on, if nobody walks on it again")
                .define("forget_after_minutes", 20, 1, 100000);
        DESIRE_PATHS_SPEED_BASED = builder.comment("Sprinting wears paths faster, sneaking-speed movement slower (walking adds 1 per tick)")
                .define("speed_based", true);
        DESIRE_PATHS_FEATHER_FALLING = builder.comment("Each level of Feather Falling on your boots lowers the wear by this part (0.25 = Feather Falling IV stops it)")
                .define("feather_falling_reduction", 0.25, 0, 1);
        DESIRE_PATHS_CROUCH_PREVENTS = builder.comment("Crouching does not wear down the ground")
                .define("crouch_prevents", true);
        DESIRE_PATHS_BREAK_TALL_GRASS = builder.comment("Grass and ferns on top get trampled when the block below wears down")
                .define("break_tall_grass", true);
        DESIRE_PATHS_TRANSFORMATIONS = builder.comment("Extra blocks that wear into other blocks, as \"from,to\" (they use wear_to_change). From can be a block id or a #block_tag. Grass, podzol, dirt, loam, grassy silt, grassy sandy dirt, earthen clay and sand have their own options above and below, entries for them here are ignored")
                .define("transformations", new ArrayList<>());
        DESIRE_PATHS_SAND = builder.comment("Walking over sand piles (sand and red sand layers) presses them down: the pile loses one layer at a time")
                .define("sand_layers", true);
        DESIRE_PATHS_SAND_BLOCKS = builder.comment("Walking over full sand and red sand blocks presses them into a pile of 7 layers, which then keeps losing layers (needs sand_layers). A pile of 8 layers is always a full sand block again")
                .define("sand_blocks", true);
        DESIRE_PATHS_SAND_WEAR = builder.comment("How much walking takes one layer off sand and sand piles (about 5 = one walk across a block, so 1000 = about 200 walks). 0 = off")
                .define("sand_wear_to_change", 1000, 0, 100000);
        DESIRE_PATHS_SAND_MIN = builder.comment("Sand piles are never walked down below this many layers. 0 = the last layer can be walked away completely")
                .define("sand_min_layers", 0, 0, 7);
        builder.pop();

        builder.push("storms");
        STORM_WEATHERING_MULTIPLIER = builder.comment("Blocks turn sandy this many times faster during a sandstorm (a thunderstorm in a desert or a Weather2 sandstorm), and snowy during a blizzard (a thunderstorm while it snows or a Weather2 snowstorm). 1 = no change")
                .define("storm_sandy_snowy_multiplier", 3.0, 1, 100);
        builder.pop();

        builder.push("weather2");
        builder.comment("How much rain water each kind of Weather2 storm makes, compared with normal rain (rain_water.chance_per_chunk): 1 = the same as normal rain, 2 = twice as much, 0.5 = half, 0 = no rain water under this storm. ")
                .push("rain_water");
        WEATHER2_WATER_RAIN = builder.comment("Rain storm (/weather2 summon storm_rain)")
                .define("storm_rain", 3.0, 0, 20);
        WEATHER2_WATER_LIGHTNING = builder.comment("Thunderstorm (/weather2 summon storm_lightning)")
                .define("storm_lightning", 2.0, 0, 20);
        WEATHER2_WATER_HIGHWIND = builder.comment("High wind storm (/weather2 summon storm_highwind)")
                .define("storm_highwind", 0.5, 0, 20);
        WEATHER2_WATER_HAIL = builder.comment("Hail storm (/weather2 summon storm_hail)")
                .define("storm_hail", 0.8, 0, 20);
        WEATHER2_WATER_TORNADO = builder.comment("Tornadoes and hurricanes, and storms that are forming into one (/weather2 summon tornado_f0 ... tornado_f5)")
                .define("tornado", 1.5, 0, 20);
        builder.pop();
        builder.pop();


        addSnow(builder);
        addFluids(builder);
        builder.onChange(CommonConfigs::bake);

        SERVER_SPEC = builder.buildAndRegister();
        SERVER_SPEC.loadFromFile();
        BAKE.add(() -> {
            Hot.summerEvaporation = SUMMER_EVAPORATION.get();
            Hot.evaporationTemperatureEffect = EVAPORATION_TEMPERATURE_EFFECT.get();
            Hot.precipitationDownfallEffect = PRECIPITATION_DOWNFALL_EFFECT.get();
            Hot.snowMeltTemperatureEffect = SNOW_MELT_TEMPERATURE_EFFECT.get();
            Hot.snowMeltSpeed = SNOW_MELT_SPEED.get();
            Hot.springSnowMelt = SPRING_SNOW_MELT.get();
            Hot.summerSnowMelt = SUMMER_SNOW_MELT.get();
            Hot.fireTemperatureEffect = FIRE_TEMPERATURE_EFFECT.get();
            Hot.summerFireSpeed = SUMMER_FIRE_SPEED.get();
            Hot.winterFireSpeed = WINTER_FIRE_SPEED.get();
            Hot.summerFarmlandDrying = SUMMER_FARMLAND_DRYING.get();
            Hot.leafPilesFromDecayChance = LEAF_PILES_FROM_DECAY_CHANCE.get();
            Hot.stormWeatheringMultiplier = STORM_WEATHERING_MULTIPLIER.get();
            Hot.leafPilesReach = LEAF_PILES_REACH.get();
            Hot.treesWithoutPiles = LEAF_PILES_BLACKLIST.get().stream().map(CommonConfigs::treeName).collect(Collectors.toUnmodifiableSet());
            Hot.leafPileMaxHeight = LEAF_PILE_MAX_HEIGHT.get();
            Hot.snowfallPutsOutFire = SNOWFALL_PUTS_OUT_FIRE.get();
            Hot.leafPilesSlow = LEAF_PILES_SLOW.get();
            Hot.desirePaths = DESIRE_PATHS.get();
            Hot.desirePathsMobs = DESIRE_PATHS_MOBS.get();
            Hot.desirePathsCrouchPrevents = DESIRE_PATHS_CROUCH_PREVENTS.get();
        });
        bake();
    }

    // ---------------------------------------------------------------- moving old defaults to new ones

    /** The version of the default values; raise it when a default changes and add the change to migrate(). */
    private static final int CURRENT_CONFIG_VERSION = 3;

    /**
     * An options file from an older Immersive Nature: options that still have their old default get the new default,
     * once (options someone changed keep their value). Runs while the file is read, before Forge checks it.
     */
    private static void migrate(com.electronwill.nightconfig.core.CommentedConfig config) {
        Object stored = config.get("config_version");
        int version = stored instanceof Number n ? n.intValue() : 1;
        if (version < 2) {
            // 2.1.0: realistic balance (slower snow melting, cracks, rust; no doubled winter slowdown of fire;
            // grass survives a puddle)
            replaceIfOld(config, "climate.snow_melt_speed", 1.5, 0.07);
            replaceIfOld(config, "cracked_blocks.crack_next_to_air_minutes", 60, 1440);
            replaceIfOld(config, "rusting.rusting_rate", 0.06, 0.015);
            replaceIfOld(config, "climate.winter_fire_speed", 0.75, 1.0);
            replaceIfOld(config, "water_soaking.rules", List.of(
                    "minecraft:grass_block,minecraft:dirt,0.06",
                    "minecraft:grass_block,minecraft:coarse_dirt,0.04",
                    "minecraft:grass_block,minecraft:mud,0.02",
                    "minecraft:dirt,minecraft:mud,0.05",
                    "minecraft:coarse_dirt,minecraft:mud,0.02"), List.of(
                    "minecraft:grass_block,minecraft:dirt,0.006",
                    "minecraft:grass_block,minecraft:coarse_dirt,0.004",
                    "minecraft:grass_block,minecraft:mud,0.002",
                    "minecraft:dirt,minecraft:mud,0.05",
                    "minecraft:coarse_dirt,minecraft:mud,0.02"));
        }
        if (version < 3) {
            // 2.4.0: faster water, time_limit_ms keeps it from slowing the server down
            replaceIfOld(config, "fluids.general.water_tick_delay", 16, 10);
            replaceIfOld(config, "fluids.general.tick_delay_spread", 8, 5);
        }
        if (version != CURRENT_CONFIG_VERSION) {
            config.set("config_version", CURRENT_CONFIG_VERSION);
        }
    }

    private static void replaceIfOld(com.electronwill.nightconfig.core.CommentedConfig config, String path, Object oldDefault, Object newDefault) {
        Object value = config.get(path);
        if (value == null) return;
        boolean old = value instanceof Number n && oldDefault instanceof Number o
                ? Math.abs(n.doubleValue() - o.doubleValue()) < 1e-9
                : value.equals(oldDefault);
        if (old) {
            config.set(path, newDefault);
            ImmersiveNature.LOGGER.info("Immersive Nature config: {} {} -> {} (new default)", path, value, newDefault);
        }
    }

    // ---------------------------------------------------------------- snow and fluids
    // Snow and fluids are read many times per tick, so their values are copied into plain fields
    // (Snow, FiniteFluids) every time the config loads or changes.

    /** How many times the config was baked: caches built from config values compare it to see they are out of date. */
    public static int bakes;

    public static void bake() {
        BAKE.forEach(Runnable::run);
        bakes++;
    }


    private static void addSnow(ConfigBuilder b) {
        b.comment("Snow: snow layers that cover plants, slabs, stairs, fences and leaves, fall like sand and pile up during snowfall")
                .push("snow");
        bool(b, "always_replaceable", "Snow can be replaced by any block, no matter how many layers it has", Snow.snowAlwaysReplaceable, v -> Snow.snowAlwaysReplaceable = v);
        bool(b, "thinner_bounding_box", "The collision box of snow is halved", Snow.thinnerBoundingBox, v -> Snow.thinnerBoundingBox = v);
        bool(b, "never_melt", "Snow never melts", Snow.snowNeverMelt, v -> Snow.snowNeverMelt = v);
        integer(b, "persist_max_light_level", "Heat: snow melts where the block light is above this (torches, campfires, lava...). Snow still falls there, but melts again within a few seconds", Snow.snowPersistMaxLightLevel, 0, 15, v -> Snow.snowPersistMaxLightLevel = v);
        bool(b, "reduce_fall_damage", "Snow reduces fall damage", Snow.snowReduceFallDamage, v -> Snow.snowReduceFallDamage = v);
        bool(b, "sustain_grass", "Grass blocks don't turn into dirt under more than one snow layer", Snow.sustainGrassIfLayerMoreThanOne, v -> Snow.sustainGrassIfLayerMoreThanOne = v);
        bool(b, "sneak_snowball", "Crouch and right-click snow to take a snowball", Snow.sneakSnowball, v -> Snow.sneakSnowball = v);
        bool(b, "fancy_snow_on_upper_slab", "Snow placed on a top slab becomes the detailed snow block", Snow.fancySnowOnUpperSlab, v -> Snow.fancySnowOnUpperSlab = v);
        integer(b, "mob_spawning_max_layers", "Mobs can spawn on snow with at most this many layers", Snow.mobSpawningMaxLayers, 1, 8, v -> Snow.mobSpawningMaxLayers = v);
        b.push("snow_cover");
        bool(b, "place_on_blocks", "Snow can be placed on some blocks (plants, fences, stairs...) to make them snow-covered", Snow.placeSnowOnBlock, v -> Snow.placeSnowOnBlock = v);
        bool(b, "place_naturally", "Snowfall and world generation also cover such blocks, not only players", Snow.placeSnowOnBlockNaturally, v -> Snow.placeSnowOnBlockNaturally = v);
        bool(b, "replace_worldgen_feature", "Snow made by world generation covers blocks the same way", Snow.replaceWorldFeature, v -> Snow.replaceWorldFeature = v);
        bool(b, "retain_original_blocks", "Turn snow-covered blocks back to normal over time (use before removing the mod)", Snow.retainOriginalBlocks, v -> Snow.retainOriginalBlocks = v);
        b.pop();
        b.push("accumulation");
        bool(b, "during_snowfall", "Snow piles up during normal snowfall", Snow.snowAccumulationDuringSnowfall, v -> Snow.snowAccumulationDuringSnowfall = v);
        bool(b, "during_snowstorm", "Snow piles up during thunderstorms", Snow.snowAccumulationDuringSnowstorm, v -> Snow.snowAccumulationDuringSnowstorm = v);
        bool(b, "natural_melting", "Snow thicker than one layer slowly melts down", Snow.snowNaturalMelt, v -> Snow.snowNaturalMelt = v);
        bool(b, "winter_only", "With a seasons mod, snow piles up only in winter", Snow.accumulationWinterOnly, v -> Snow.accumulationWinterOnly = v);
        integer(b, "weather_tick_slowness", "How slowly rain and snow tick. 16 = default, higher = slower", Snow.weatherTickSlowness, 1, 1000, v -> Snow.weatherTickSlowness = v);
        bool(b, "drift", "Wind blows falling snow up to 3 blocks sideways, also under roofs and overhangs (50% straight down, 25% 1 block, 15% 2 blocks, 10% 3 blocks)", Snow.drift, v -> Snow.drift = v);
        Supplier<Double> snowfall = b.comment("How much snow falls: 1 = the old amount (a block of snow in one in-game day of snowfall on plains), 0.25 = a quarter (about two layers a day, a metre or so on plains by the end of winter). Blizzards, Weather2 snowstorms and the biome (climate) multiply this")
                .define("snowfall_amount", (double) Snow.snowfallAmount, 0, 16);
        BAKE.add(() -> Snow.snowfallAmount = snowfall.get().floatValue());
        integer(b, "blizzard_multiplier", "In a thunderstorm while it snows, snow falls this many times faster", Snow.blizzardMultiplier, 1, 16, v -> Snow.blizzardMultiplier = v);
        Supplier<Double> w2snow = b.comment("How much snow falls in a Weather2 snowstorm, compared with normal snowfall: 1 = the same, 3 = three times as much, 0.5 = half. 0 = Immersive Nature adds no snow there (Weather2's own snow still falls). Also snows outside cold biomes; that snow melts there afterwards")
                .define("weather2_snowstorm_snow", (double) Snow.weather2SnowstormSnow, 0, 16);
        BAKE.add(() -> Snow.weather2SnowstormSnow = w2snow.get().floatValue());
        bool(b, "freeze_water_during_snowfall", "During snowfall the whole surface of still water in cold biomes freezes, not only its edges", Snow.freezeDuringSnowfall, v -> Snow.freezeDuringSnowfall = v);
        b.pop();
        b.push("memory");
        bool(b, "enabled", "Snow memory: the world remembers how much snow lies on the ground. Chunks that were not loaded (or too far from players for snowfall) get the snow that fell or melted meanwhile when they load, so every chunk matches the snow around players. Spots a player cleared are not filled again by the same snowfall", Snow.memoryEnabled, v -> Snow.memoryEnabled = v);
        b.pop();
        b.pop();
    }

    private static void addFluids(ConfigBuilder b) {
        b.comment("Fluids: realistic, mostly finite water and lava that flow level by level. They can also be changed in game with /immersive_nature config")
                .push("fluids");
        b.push("general");
        bool(b, "enabled", "Turns the finite fluids on or off", FiniteFluids.enableMod, v -> FiniteFluids.enableMod = v);
        bool(b, "flow_to_edges", "Fluids flow towards nearby edges and holes", FiniteFluids.flowToEdges, v -> FiniteFluids.flowToEdges = v);
        integer(b, "water_flow_distance", "How far water looks for an edge to flow to (higher = water finds slopes further away, but costs more server time)", FiniteFluids.waterFlowDistance, 1, 64, v -> FiniteFluids.waterFlowDistance = v);
        integer(b, "lava_flow_distance", "How far lava looks for an edge to flow to", FiniteFluids.lavaFlowDistance, 1, 8, v -> FiniteFluids.lavaFlowDistance = v);
        integer(b, "lava_nether_flow_distance", "How far lava looks for an edge in the Nether", FiniteFluids.lavaNetherFlowDistance, 1, 8, v -> FiniteFluids.lavaNetherFlowDistance = v);
        integer(b, "water_tick_delay", "Ticks between water flow steps (1 = every tick, the fastest)", FiniteFluids.waterTickDelay, 1, 255, v -> FiniteFluids.waterTickDelay = v);
        integer(b, "lava_tick_delay", "Ticks between lava flow steps", FiniteFluids.lavaTickDelay, 1, 255, v -> FiniteFluids.lavaTickDelay = v);
        integer(b, "lava_nether_tick_delay", "Ticks between lava flow steps in the Nether", FiniteFluids.lavaNetherTickDelay, 1, 255, v -> FiniteFluids.lavaNetherTickDelay = v);
        integer(b, "tick_delay_spread", "Every flow step of water comes up to this many ticks earlier than water_tick_delay says, at random, so that water doesn't all move at once (delay 10 and spread 5 = 5 to 10 ticks). Keep it below water_tick_delay", FiniteFluids.tickDelaySpread, 0, 255, v -> FiniteFluids.tickDelaySpread = v);
        integer(b, "time_limit_ms", "At most this many milliseconds of every server tick (a tick has 50) go to flowing water and lava. The rest of the flow waits for the next ticks: a big flood flows slower instead of making the server lag. 0 = no limit", FiniteFluids.timeLimitMs, 0, 50, v -> FiniteFluids.timeLimitMs = v);
        integer(b, "random_tick_leveling_distance", "How far random ticks look to level out uneven water surfaces", FiniteFluids.randomTickLevelingDistance, 0, 64, v -> FiniteFluids.randomTickLevelingDistance = v);
        integer(b, "player_block_distance_for_flowing", "Fluids only flow within this many blocks of a player (0 = everywhere)", FiniteFluids.playerBlockDistanceForFlowing, 0, 512, v -> FiniteFluids.playerBlockDistanceForFlowing = v);
        choice(b, "water_log_flow_mode", "How water flows in and out of waterlogged blocks", FiniteFluids.waterLogFlowMode, v -> FiniteFluids.waterLogFlowMode = v);
        list(b, "fluid_blacklist", "Fluids that keep their normal behaviour, e.g. [\"minecraft:lava\"]", v -> FiniteFluids.fluidBlacklist = new ObjectOpenHashSet<>(v));
        b.pop();
        b.push("refill_and_evaporation");
        decimal(b, "ocean_river_swamp_refill_chance", "Chance for water in oceans, rivers and swamps to refill itself", FiniteFluids.oceanRiverSwampRefillChance, v -> FiniteFluids.oceanRiverSwampRefillChance = v);
        bool(b, "fast_biome_refill_at_sea_level_only", "Oceans, rivers and swamps only refill at sea level", FiniteFluids.fastBiomeRefillAtSeaLevelOnly, v -> FiniteFluids.fastBiomeRefillAtSeaLevelOnly = v);
        decimal(b, "infinite_biome_non_consume_chance", "Chance that taking water in an ocean, river or swamp doesn't use it up", FiniteFluids.infiniteWaterBiomeNonConsumeChance, v -> FiniteFluids.infiniteWaterBiomeNonConsumeChance = v);
        decimal(b, "infinite_biome_drain_surface_chance", "Chance that taking water in those biomes lowers the surface instead", FiniteFluids.infiniteWaterBiomeDrainSurfaceChance, v -> FiniteFluids.infiniteWaterBiomeDrainSurfaceChance = v);
        decimal(b, "evaporation_chance_per_level", "Chance per random tick that water open to the sky (and not rained on) loses one level; not in oceans, rivers and swamps. 0 = no evaporation", FiniteFluids.evaporationChanceV2, v -> FiniteFluids.evaporationChanceV2 = v);
        decimal(b, "lake_evaporation", "Water that is a full block or has water below it (ponds and lakes, not puddles) evaporates this many times as fast as puddles. 1 = the same, 0.05 = twenty times slower", FiniteFluids.lakeEvaporation, v -> FiniteFluids.lakeEvaporation = v);
        decimal(b, "evaporation_nether_chance", "Chance for water to evaporate in the Nether", FiniteFluids.evaporationNetherChance, v -> FiniteFluids.evaporationNetherChance = v);
        decimal(b, "farmland_drain_water_chance", "Chance for farmland to drink a nearby water level", FiniteFluids.farmlandDrainWaterChance, v -> FiniteFluids.farmlandDrainWaterChance = v);
        decimal(b, "concrete_drains_water_chance", "Chance that concrete powder uses up the water that hardens it", FiniteFluids.concreteDrainsWaterChance, v -> FiniteFluids.concreteDrainsWaterChance = v);
        decimal(b, "animal_breeding_drinks_water_chance", "Chance that breeding animals drink a nearby water level", FiniteFluids.drinkWaterToBreedAnimalChance, v -> FiniteFluids.drinkWaterToBreedAnimalChance = v);
        integer(b, "min_water_level_for_ice", "Water needs at least this many levels to freeze", FiniteFluids.minWaterLevelForIce, 1, 8, v -> FiniteFluids.minWaterLevelForIce = v);
        integer(b, "default_sea_level_override", "Sea level used for refilling (-2147483648 = the world's own)", FiniteFluids.defaultSeaLevelOverride, Integer.MIN_VALUE, Integer.MAX_VALUE, v -> FiniteFluids.defaultSeaLevelOverride = v);
        list(b, "dimension_sea_level_overrides", "Sea level per dimension, as \"dimension_id=level\", e.g. [\"minecraft:the_nether=31\"]",
                v -> FiniteFluids.dimensionSeaLevelOverrides = seaLevels(v));
        b.pop();
        b.push("interactions");
        bool(b, "enable_displacement", "Blocks placed into fluids push the fluid aside", FiniteFluids.enableDisplacement, v -> FiniteFluids.enableDisplacement = v);
        decimal(b, "displacement_depth_multiplier", "How deep displaced fluid can be pushed", FiniteFluids.displacementDepthMultiplier, v -> FiniteFluids.displacementDepthMultiplier = v);
        choice(b, "displacement_sounds", "When displacing fluid plays a sound", FiniteFluids.displacementSounds, v -> FiniteFluids.displacementSounds = v);
        bool(b, "enable_piston_pushing", "Pistons push fluids", FiniteFluids.enablePistonPushing, v -> FiniteFluids.enablePistonPushing = v);
        bool(b, "easy_piston_pump", "A simple piston setup can pump water", FiniteFluids.easyPistonPump, v -> FiniteFluids.easyPistonPump = v);
        bool(b, "flow_affects_boats", "Flowing water pushes boats", FiniteFluids.waterFlowAffectsBoats, v -> FiniteFluids.waterFlowAffectsBoats = v);
        bool(b, "flow_affects_entities", "Flowing water pushes mobs", FiniteFluids.waterFlowAffectsEntities, v -> FiniteFluids.waterFlowAffectsEntities = v);
        bool(b, "flow_affects_players", "Flowing water pushes players", FiniteFluids.waterFlowAffectsPlayers, v -> FiniteFluids.waterFlowAffectsPlayers = v);
        bool(b, "flow_affects_items", "Flowing water pushes items", FiniteFluids.waterFlowAffectsItems, v -> FiniteFluids.waterFlowAffectsItems = v);
        bool(b, "enclose_fluids_on_worldgen", "World generation closes off fluids so new chunks don't flood", FiniteFluids.encloseAllFluidOnWorldGen, v -> FiniteFluids.encloseAllFluidOnWorldGen = v);
        choice(b, "create_water_wheel_mode", "Create mod: what a water wheel needs to turn", FiniteFluids.create_waterWheelMode, v -> FiniteFluids.create_waterWheelMode = v);
        bool(b, "create_infinite_pipes", "Create mod: open pipes are an infinite water source", FiniteFluids.create_infinitePipes, v -> FiniteFluids.create_infinitePipes = v);
        integer(b, "create_water_wheel_flow_max_tick_interval", "Create mod: ticks a water wheel keeps turning after the flow stops", FiniteFluids.create_waterWheelFlowMaxTickInterval, 1, 100000, v -> FiniteFluids.create_waterWheelFlowMaxTickInterval = v);
        b.pop();
        b.push("visuals_and_sound");
        bool(b, "hide_flowing_texture", "Settled water uses the still water texture", FiniteFluids.hideFlowingTexture, v -> FiniteFluids.hideFlowingTexture = v);
        choice(b, "full_liquid_height", "How high a full fluid block is drawn", FiniteFluids.fullLiquidHeight, v -> FiniteFluids.fullLiquidHeight = v);
        decimal(b, "flow_sound_chance", "Chance for flowing water to make a sound", FiniteFluids.flowSoundChance, v -> FiniteFluids.flowSoundChance = v);
        b.pop();
        b.pop();
    }

    /** The tree a leaves block or a leaf pile is named after: "minecraft:oak_leaves" -> "minecraft:oak", "fir" stays "fir". */
    public static String treeName(String id) {
        return id.trim().toLowerCase(Locale.ROOT).replaceFirst("_(leaves|leaf_pile)$", "");
    }

    /** "dimension_id=level" entries; entries without a namespaced id or a number are ignored. */
    private static Object2IntOpenHashMap<String> seaLevels(List<String> entries) {
        Object2IntOpenHashMap<String> m = new Object2IntOpenHashMap<>();
        for (String s : entries) {
            String[] p = s.split("=");
            // the dimension id must be a namespaced id (older numeric ids are ignored)
            if (p.length != 2 || !p[0].contains(":")) continue;
            try {
                m.put(p[0].trim(), Integer.parseInt(p[1].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return m;
    }

    private static void bool(ConfigBuilder b, String key, String comment, boolean def, Consumer<Boolean> set) {
        Supplier<Boolean> v = b.comment(comment).define(key, def);
        BAKE.add(() -> set.accept(v.get()));
    }

    private static void integer(ConfigBuilder b, String key, String comment, int def, int min, int max, Consumer<Integer> set) {
        Supplier<Integer> v = b.comment(comment).define(key, def, min, max);
        BAKE.add(() -> set.accept(v.get()));
    }

    private static void decimal(ConfigBuilder b, String key, String comment, float def, Consumer<Float> set) {
        // the float default as written (0.05, not 0.05000000074505806)
        Supplier<Double> v = b.comment(comment).define(key, Double.parseDouble(Float.toString(def)), 0, 1000);
        BAKE.add(() -> set.accept(v.get().floatValue()));
    }

    private static <E extends Enum<E>> void choice(ConfigBuilder b, String key, String comment, E def, Consumer<E> set) {
        Supplier<E> v = b.comment(comment).define(key, def);
        BAKE.add(() -> set.accept(v.get()));
    }

    private static void list(ConfigBuilder b, String key, String comment, Consumer<List<String>> set) {
        Supplier<List<String>> v = b.comment(comment).define(key, new ArrayList<String>());
        BAKE.add(() -> set.accept(v.get()));
    }

    // ---------------------------------------------------------------- values read in hot code

    /** Values read on random ticks (climate, snow melt, fire, leaves, storms): filled in by every bake. */
    public static final class Hot {
        private Hot() {
        }

        public static double summerEvaporation;
        public static double evaporationTemperatureEffect;
        public static double precipitationDownfallEffect;
        public static double snowMeltTemperatureEffect;
        public static double snowMeltSpeed;
        public static double springSnowMelt;
        public static double summerSnowMelt;
        public static double fireTemperatureEffect;
        public static double summerFireSpeed;
        public static double winterFireSpeed;
        public static double summerFarmlandDrying;
        public static double leafPilesFromDecayChance;
        public static double stormWeatheringMultiplier;
        public static int leafPilesReach;
        /** leaf_piles_blacklist, asked through WeatheringHelper.makesNoPiles. */
        public static Set<String> treesWithoutPiles = Set.of();
        public static int leafPileMaxHeight;
        public static boolean snowfallPutsOutFire;
        public static boolean leafPilesSlow;
        public static boolean desirePaths;
        /** Read while the block states are set up at startup (SharedShapes). */
        public static boolean shareAllShapes;
        public static int natureSaveMinutes;
        public static boolean desirePathsMobs;
        public static boolean desirePathsCrouchPrevents;
    }

    /** Plant growth speeds (general and seasons sections), read for every plant growth roll. */
    public static final class Growth {
        private Growth() {
        }

        public static float plantMultiplier = 1;
        public static float summer = 2;
        public static float tropicalWet = 2;
        public static float cold = 0;
        /** The fastest seasonal speed, at least 1: a roll at or above chance x this can't succeed. */
        public static float mostSeasonal = 2;
        /** max(1, autumn_leaf_fall): leaves can't fall more often than this many times the base chance. */
        public static float autumnLeafFallAtLeast1 = 1;
    }

    /** The "snow" section (snow based on Snow! Real Magic). */
    public static final class Snow {
        private Snow() {
        }

        public static boolean snowAlwaysReplaceable = true;
        public static boolean thinnerBoundingBox = true;
        public static boolean snowNeverMelt = false;
        public static int snowPersistMaxLightLevel = 11;
        public static boolean snowReduceFallDamage = true;
        public static boolean sustainGrassIfLayerMoreThanOne = true;
        public static boolean sneakSnowball = true;
        public static boolean fancySnowOnUpperSlab = true;
        public static int mobSpawningMaxLayers = 8;
        public static boolean placeSnowOnBlock = true;
        public static boolean placeSnowOnBlockNaturally = true;
        public static boolean replaceWorldFeature = true;
        public static boolean retainOriginalBlocks = false;
        public static boolean snowAccumulationDuringSnowfall = true;
        public static boolean snowAccumulationDuringSnowstorm = true;
        /** Immersive Nature: snow (not ice) melts in warm biomes, e.g. snow left by Weather2 snowstorms outside cold biomes. */
        public static boolean snowNaturalMelt = true;

        public static boolean accumulationWinterOnly = false;
        public static int weatherTickSlowness = 16;
        public static boolean drift = true;
        public static int blizzardMultiplier = 3;
        public static float weather2SnowstormSnow = 3;
        public static float snowfallAmount = 0.25f;
        public static boolean freezeDuringSnowfall = true;
        public static boolean memoryEnabled = true;

        public static boolean canPlaceSnowInBlock() {
        return placeSnowOnBlock && !retainOriginalBlocks;
        }
    }


    /** The "fluids" section (finite water and lava based on Flowing Fluids). */
    public static final class FiniteFluids {
        private FiniteFluids() {
        }

        public static boolean flowToEdges = true;
        public static boolean enableMod = true;
        public static boolean enableDisplacement = true;
        public static boolean enablePistonPushing = true;
        public static float oceanRiverSwampRefillChance = 1.0F;
        public static float evaporationChanceV2 = 0.02F;
        public static float lakeEvaporation = 0.05F;
        public static float evaporationNetherChance = 1.0F;
        public static boolean hideFlowingTexture = true;
        public static LiquidHeight fullLiquidHeight = LiquidHeight.REGULAR;
        public static float farmlandDrainWaterChance = 0.01F;
        public static WaterLogFlowMode waterLogFlowMode = WaterLogFlowMode.IN_FROM_TOP_ELSE_OUT;
        public static int waterFlowDistance = 4;
        public static int lavaFlowDistance = 2;
        public static int lavaNetherFlowDistance = 4;
        public static int waterTickDelay = 10;
        public static int lavaTickDelay = 15;
        public static int lavaNetherTickDelay = 5;
        public static int randomTickLevelingDistance = 32;
        public static float drinkWaterToBreedAnimalChance = 0.1F;
        public static boolean encloseAllFluidOnWorldGen = true;
        public static boolean easyPistonPump = true;
        public static boolean waterFlowAffectsBoats = true;
        public static boolean waterFlowAffectsEntities = true;
        public static boolean waterFlowAffectsPlayers = true;
        public static boolean waterFlowAffectsItems = true;
        public static float infiniteWaterBiomeNonConsumeChance = 0.01F;
        public static float infiniteWaterBiomeDrainSurfaceChance = 0.5F;
        public static int minWaterLevelForIce = 4;
        public static boolean fastBiomeRefillAtSeaLevelOnly = false;
        public static int playerBlockDistanceForFlowing = 0;
        public static float concreteDrainsWaterChance = 0.5F;
        public static float displacementDepthMultiplier = 1.0F;
        public static DisplacementSounds displacementSounds = DisplacementSounds.BOTH;
        public static float flowSoundChance = 0.15F;
        public static int tickDelaySpread = 5;
        public static int timeLimitMs = 10;
        public static CreateWaterWheelMode create_waterWheelMode = CreateWaterWheelMode.REQUIRE_FLOW_OR_RIVER;
        public static boolean create_infinitePipes = false;
        public static int create_waterWheelFlowMaxTickInterval = 80;
        public static ObjectOpenHashSet<String> fluidBlacklist = new ObjectOpenHashSet();
        public static int defaultSeaLevelOverride = Integer.MIN_VALUE;
        /** Sea level per dimension, by dimension id (e.g. "minecraft:overworld"). */
        public static Object2IntOpenHashMap<String> dimensionSeaLevelOverrides = new Object2IntOpenHashMap<>();

        public static boolean isFluidAllowed(Fluid fluid) {
           if (fluid == null) {
              return false;
           } else {
              return !fluidBlacklist.isEmpty() && fluid != Fluids.EMPTY
                 ? !fluidBlacklist.contains(BuiltInRegistries.FLUID.getKey(fluid).toString())
                 : true;
           }
        }

        public static boolean isFluidAllowed(FluidState fluid) {
           return isFluidAllowed(fluid.getType());
        }

        public static boolean isWaterAllowed() {
           return isFluidAllowed(Fluids.WATER);
        }

        public static boolean dontTickAtLocation(BlockPos pos, LevelAccessor level) {
           if (playerBlockDistanceForFlowing == 0) {
              return false;
           } else {
              int sqrDist = playerBlockDistanceForFlowing * playerBlockDistanceForFlowing;

              for (Player player2 : level.players()) {
                 double i = player2.distanceToSqr((double)pos.getX(), (double)pos.getY(), (double)pos.getZ());
                 if (i < (double)sqrDist) {
                    return false;
                 }
              }

              return true;
           }
        }

        public static enum CreateWaterWheelMode {
           ALWAYS,
           REQUIRE_FLOW,
           REQUIRE_FLOW_OR_RIVER,
           REQUIRE_FLUID,
           REQUIRE_FULL_FLUID,
           RIVER_ONLY,
           REQUIRE_FLOW_OR_RIVER_OPPOSITE,
           REQUIRE_FLUID_OPPOSITE,
           REQUIRE_FULL_FLUID_OPPOSITE,
           ALWAYS_OPPOSITE,
           RIVER_ONLY_OPPOSITE;

           public boolean isCounterSpin() {
              return this.ordinal() > 5;
           }

           public boolean isRiver() {
              return this == REQUIRE_FLOW_OR_RIVER || this == REQUIRE_FLOW_OR_RIVER_OPPOSITE || this == RIVER_ONLY || this == RIVER_ONLY_OPPOSITE;
           }

           public boolean isRiverOnly() {
              return this == RIVER_ONLY || this == RIVER_ONLY_OPPOSITE;
           }

           public boolean needsFullFluid() {
              return this == REQUIRE_FULL_FLUID || this == REQUIRE_FULL_FLUID_OPPOSITE;
           }

           public boolean always() {
              return this == ALWAYS || this == ALWAYS_OPPOSITE;
           }

           public boolean needsFlow() {
              return this == REQUIRE_FLOW || this == REQUIRE_FLOW_OR_RIVER || this == REQUIRE_FLOW_OR_RIVER_OPPOSITE;
           }
        }

        public static enum DisplacementSounds {
           NONE,
           PISTON_ONLY,
           BLOCKS_ONLY,
           BOTH;

           public boolean allow(boolean isPiston) {
              return switch (this) {
                 case NONE -> false;
                 case BOTH -> true;
                 case PISTON_ONLY -> isPiston;
                 case BLOCKS_ONLY -> !isPiston;
              };
           }
        }

        public static enum LiquidHeight {
           REGULAR,
           REGULAR_LOWER_BOUND,
           BLOCK,
           BLOCK_LOWER_BOUND,
           SLAB,
           CARPET;
        }

        public static enum WaterLogFlowMode {
           ONLY_IN,
           ONLY_OUT,
           IN_FROM_TOP_ELSE_OUT,
           OUT_DOWN_ELSE_IN,
           IGNORE;

           public boolean blocksFlowOutDown() {
              return this == ONLY_IN || this == IGNORE;
           }

           public boolean blocksFlowIn(boolean down) {
              return down ? this == ONLY_OUT || this == IGNORE : this == ONLY_OUT || this == IN_FROM_TOP_ELSE_OUT || this == IGNORE;
           }

           public boolean blocksFlowOutSides() {
              return this == ONLY_IN || this == OUT_DOWN_ELSE_IN || this == IGNORE;
           }
        }
    }
}
