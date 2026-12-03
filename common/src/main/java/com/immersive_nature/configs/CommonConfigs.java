package com.immersive_nature.configs;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.NaturePlatform;
import net.mehvahdjukaar.moonlight.api.platform.configs.ConfigBuilder;
import net.mehvahdjukaar.moonlight.api.platform.configs.ConfigSpec;
import net.mehvahdjukaar.moonlight.api.platform.configs.ConfigType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class CommonConfigs {


    public static final ConfigSpec SERVER_SPEC;

    public static final Supplier<Boolean> WATER_EROSION;
    public static final Supplier<Boolean> WATER_EROSION_FARMLAND;
    public static final Supplier<Boolean> WATER_EROSION_MOSS;
    public static final Supplier<Boolean> WATER_EROSION_SOURCE_BREAK;
    public static final Supplier<Boolean> RAIN_WATER;
    public static final Supplier<Integer> RAIN_WATER_CHANCE;
    public static final Supplier<Integer> RAIN_WATER_RADIUS;
    public static final Supplier<Integer> RAIN_WATER_AMOUNT;
    public static final Supplier<Boolean> RAIN_WATER_FLOODS;
    public static final Supplier<Boolean> RAIN_WATER_OTHER_DIMENSIONS;
    public static final Supplier<Boolean> WATER_SOAKING;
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
    public static final Supplier<Integer> DESIRE_PATHS_GRASS_WEAR;
    public static final Supplier<Integer> DESIRE_PATHS_PODZOL_WEAR;
    public static final Supplier<Integer> DESIRE_PATHS_DIRT_WEAR;
    public static final Supplier<Integer> DESIRE_PATHS_SILT_WEAR;
    public static final Supplier<Integer> DESIRE_PATHS_SANDY_DIRT_WEAR;
    public static final Supplier<Integer> DESIRE_PATHS_LOAM_WEAR;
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
    public static final Supplier<Boolean> DT_BRANCH_CHARRING;
    public static final Supplier<Integer> DT_THIN_MAX_RADIUS;
    public static final Supplier<Integer> DT_MEDIUM_MAX_RADIUS;
    public static final Supplier<Double> DT_THIN_CHAR_CHANCE;
    public static final Supplier<Double> DT_MEDIUM_CHAR_CHANCE;
    public static final Supplier<Double> DT_THICK_CHAR_CHANCE;
    public static final Supplier<Double> DT_SMOLDERING_CHANCE;
    public static final Supplier<Boolean> WEATHER2_RAIN;
    public static final Supplier<Boolean> WEATHER2_SAND;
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


    public static final Supplier<Boolean> ICICLE_FOOD;

    public static final Supplier<Boolean> LEGGINGS_PREVENTS_THORN_DAMAGE;
    public static final Supplier<String> GENERIC_BARK;
    public static final Supplier<Boolean> GRASS_OVER_MYCELIUM;

    public static final Supplier<Boolean> LEAF_PILES_SLOW;
    public static final Supplier<Double> LEAF_PILES_FROM_DECAY_CHANCE;
    public static final Supplier<Integer> LEAF_PILE_MAX_HEIGHT;
    public static final Supplier<Integer> LEAF_PILES_REACH;
    public static final Supplier<List<String>> LEAF_PILES_BLACKLIST;


    public static final Supplier<Boolean> THIN_ICE_MELTING;

    public static final Supplier<Boolean> VITRIFIED_LIGHTNING;
    public static final Supplier<Double> FULGURITE_CHANCE;


    public static final Supplier<Boolean> RUSTING;
    public static final Supplier<Integer> RUSTING_INFLUENCE_RADIUS;
    public static final Supplier<Double> RUSTING_RATE;
    public static final Supplier<Boolean> WATER_EXTINGUISHES;
    public static final Supplier<Integer> LEAF_PILE_FIRES;
    public static final Supplier<Integer> SMOLDERING_LOG_FIRES;
    public static final Supplier<Boolean> RUST_STREAKING;


    public static void init() {
    }

    static{
        ConfigBuilder builder = ConfigBuilder.create(ImmersiveNature.res("common"), ConfigType.COMMON);

        builder.setSynced();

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
        LEAF_PILES_BLACKLIST = builder.comment("leaves that wont spawn leaf piles").define("leaf_piles_blacklist", List.of());
        LEAF_PILE_FIRES = builder.comment("A burning leaf pile sets this many fires on free spots right around it (0 = off)")
                .define("leaf_pile_fires", 2, 0, 26);
        builder.pop();

        builder.push("mossy_blocks");
        MOSS_SPREADING_ENABLED = builder.define("enabled", true);
        MOSS_INTERESTS_FOR_FACE = builder.define("interest_for_face", 0.3, 0, 1d);
        MOSS_PATCHINESS = builder.define("patchiness", 0.5, 0, 1);
        MOSS_IMMUNE_CHANCE = builder.define("immune_chance", 0.4, 0, 1);
        MOSS_NEEDS_AIR = builder.define("needs_air", true);
        MOSS_RAIN_MULTIPLIER = builder.comment("Moss spreads this many times faster while it rains on the block or right next to it (1 = no change)")
                .define("rain_multiplier", 3.0, 1, 100);
        WATER_EROSION_MOSS = builder.comment("Cobblestone and stone bricks next to flowing water slowly turn mossy")
                .define("moss_near_water", true);
        MOSS_SHEARING = builder.define("moss_shearing", true);
        MOSS_BURNING = builder.define("moss_burning", true);
        builder.pop();

        builder.push("cracked_blocks");
        CRACK_SPREADING_ENABLED = builder.define("enabled", true);
        CRACK_INTERESTS_FOR_FACE = builder.define("interest_for_face", 0.6, 0, 1d);
        CRACK_PATCHINESS = builder.define("patchiness", 0.4, 0, 1);
        CRACK_IMMUNE_CHANCE = builder.define("immune_chance", 0.4, 0, 1);
        CRACK_NEEDS_AIR = builder.define("needs_air", false);
        CRACK_SPREAD_SPEED = builder.comment("How fast cracks spread from lava, fire and other cracked blocks: 1 = normal, 2 = twice as fast, 0.5 = half as fast, 0 = they don't spread")
                .define("spread_speed", 1.0, 0, 10);
        CRACK_NEXT_TO_AIR_MINUTES = builder.comment("Bricks, stone bricks, tiles and their stairs, slabs and walls that touch air crack on their own, on average once in this many minutes of game time. 0 = only near lava, fire and other cracks")
                .define("crack_next_to_air_minutes", 60, 0, 100000);
        PICKAXE_CRACKING = builder.define("pickaxe_cracking", true);
        PICKAXE_CRACKING_SHIFT = builder.define("pickaxe_cracking_shift", false);
        CRACKING_DROPS_BRICK = builder.define("cracking_drops_brick", true);
        builder.pop();

        builder.push("rusting");
        RUSTING = builder.define("rusting", true);
        RUSTING_INFLUENCE_RADIUS = builder.define("rusting_influence_radius", 4, 1, 8);
        RUSTING_RATE = builder.define("rusting_rate", 0.06, 0, 1);
        RUST_STREAKING = builder.define("rust_streaking", true);
        SPONGE_RUSTING = builder.define("sponge_rusting", true);
        SPONGE_RUST_DRYING = builder.define("sponge_rust_drying", true);
        AXE_SCRAPING = builder.define("axe_rusting", true);
        builder.pop();

        builder.push("bark");
        AXE_STRIPPING = builder.define("axe_stripping", true);
        GENERIC_BARK = builder.comment("Bark item that logs from other mods without their own bark drop when stripped. Empty = no bark from them")
                .define("generic_bark", "immersive_nature:oak_bark");
        builder.pop();

        builder.push("charring");
        FIRE_CHARS_WOOD_CHANCE = builder.define("fire_chars_wood", 0.6, 0, 1);
        ASH_SPAWN_CHANCE = builder.comment("Chance for a pile of ash to be left when fire burns a block that has no charred variant")
                .define("ash_spawn", 0.3, 0, 1);
        SMOLDERING_LOG_FIRES = builder.comment("A log or Dynamic Trees branch that chars into a smoldering one sets fire next to itself on this many different sides (0 = off)")
                .define("smoldering_log_fires", 3, 0, 6);
        WATER_EXTINGUISHES = builder.comment("Water that flows onto or next to smoldering charred blocks, smoldering Dynamic Trees branches or fire puts them out right away (flowing water, puddles, rain water, buckets). Without it they only go out slowly on random ticks")
                .define("water_extinguishes", true);
        builder.comment("Dynamic Trees branches. Branch radius 1-8 is a branch inside one block (thickness = radius x 2 pixels, 8 = full block, oak tops out at 8); radius 9-24 is a thick trunk wider than one block (up to 3x3, e.g. dark oak)")
                .push("dynamic_trees");
        DT_BRANCH_CHARRING = builder.comment("Burning branches can turn into charred branches of the same thickness")
                .define("branch_charring", true);
        DT_THIN_MAX_RADIUS = builder.comment("Branches with a radius up to this value are thin")
                .define("thin_max_radius", 3, 1, 24);
        DT_MEDIUM_MAX_RADIUS = builder.comment("Branches with a radius above thin_max_radius and up to this value are medium; anything thicker is thick")
                .define("medium_max_radius", 8, 1, 24);
        DT_THIN_CHAR_CHANCE = builder.comment("Chance that a burning thin branch turns charred instead of burning away")
                .define("thin_char_chance", 1.0, 0, 1);
        DT_MEDIUM_CHAR_CHANCE = builder.comment("Chance that a burning medium branch turns charred instead of burning away")
                .define("medium_char_chance", 1.0, 0, 1);
        DT_THICK_CHAR_CHANCE = builder.comment("Chance that a burning thick branch turns charred instead of burning away")
                .define("thick_char_chance", 1.0, 0, 1);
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

        builder.push("ice");
        ICICLE_RARITY = builder.comment("Icicles grow under leaves and roofs in the cold at 1 in this many spots (higher = fewer icicles). 0 = icicles never grow. Icicles in caves from world generation are not affected")
                .define("spawn_rarity", 12, 0, 100);
        ICICLE_FOOD = builder.define("icicle_food", true);
        THIN_ICE_MELTING = builder.define("natural_melting", false);
        builder.pop();

        builder.push("lightning_growths");
        VITRIFIED_LIGHTNING = builder.define("vitrified_lightning", true);
        FULGURITE_CHANCE = builder.comment("chance that a lightning strike on sand creates fulgurite")
                .define("fulgurite_chance", 0.4, 0, 1);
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
        WATER_SOAKING_CONSUME = builder.comment("Soaking uses up one water level (only with Flowing Fluids, so puddles slowly dry into the ground)")
                .define("consume_water", true);
        WATER_SOAKING_GRASS_DIES_COARSE = builder.comment("Grass that dies under a full block of water picks its result from the rules below too (by their chances) instead of always dirt")
                .define("drowned_grass_uses_rules", true);
        WATER_SOAKING_TRANSFORMATIONS = builder.comment("What soaks into what, as \"from,to,chance\". Chance is per random tick of the water above (0.05 = 5%). One block can have several results, e.g. grass -> dirt, coarse dirt or mud, each with its own chance. From can be a block id or a #block_tag")
                .define("rules", List.of(
                        "minecraft:grass_block,minecraft:dirt,0.06",
                        "minecraft:grass_block,minecraft:coarse_dirt,0.04",
                        "minecraft:grass_block,minecraft:mud,0.02",
                        "minecraft:dirt,minecraft:mud,0.05",
                        "minecraft:coarse_dirt,minecraft:mud,0.02"));
        WET_CLAY_WATER_LEVELS = builder.comment("How many water levels wet earthen clay leaves behind when broken (0 = none, 8 = a full water block). Uses Flowing Fluids levels")
                .define("wet_earthen_clay_water_levels", 4, 0, 8);
        builder.pop();

        builder.push("rain_water");
        RAIN_WATER = builder.comment("While it rains, water slowly gathers on the ground around players (best with Flowing Fluids)")
                .define("enabled", true);
        RAIN_WATER_CHANCE = builder.comment("Every tick, each player has a 1 in this number chance to make a spot of rain water nearby")
                .define("chance", 200, 1, 100000);
        RAIN_WATER_RADIUS = builder.comment("How far from the player (in blocks) rain water can appear")
                .define("radius", 20, 1, 128);
        RAIN_WATER_AMOUNT = builder.comment("How many water levels each raindrop spot adds (1-8, Flowing Fluids levels): 8 = a full water block, 1 = a thin puddle. The water then flows by Flowing Fluids physics")
                .define("amount", 4, 1, 8);
        RAIN_WATER_FLOODS = builder.comment("Rain also adds water to full water blocks (lakes, rivers, oceans), so long rain makes them rise and flood their shores. If false, rain only fills puddles up to a full block")
                .define("floods", true);
        RAIN_WATER_OTHER_DIMENSIONS = builder.comment("Also gather rain water in dimensions other than the Overworld")
                .define("other_dimensions", false);
        builder.pop();

        builder.push("desire_paths");
        DESIRE_PATHS = builder.comment("Walking over grass and podzol slowly wears it down into dirt and then coarse dirt, grassy silt and grassy sandy dirt into silt and sandy dirt, loam into dirt and then coarse dirt, and presses sand down, forming trails where people and mobs walk often")
                .define("enabled", true);
        DESIRE_PATHS_WEAR = builder.comment("Wear speed of the extra entries in transformations below. Every block remembers how much it was walked on: each tick someone walks on it adds 1 (sprinting more, sneaking less), and at this amount it wears down one step. About 5 ticks = one walk across a block, so 100 = about 20 walks")
                .define("wear_to_change", 100, 1, 100000);
        DESIRE_PATHS_GRASS_WEAR = builder.comment("How much walking turns a grass block into dirt (about 5 = one walk across a block). 0 = off")
                .define("grass_block_wear_to_change", 100, 0, 100000);
        DESIRE_PATHS_PODZOL_WEAR = builder.comment("How much walking turns podzol into dirt. 0 = off")
                .define("podzol_wear_to_change", 100, 0, 100000);
        DESIRE_PATHS_DIRT_WEAR = builder.comment("How much walking turns dirt into coarse dirt. 0 = off")
                .define("dirt_wear_to_change", 100, 0, 100000);
        DESIRE_PATHS_SILT_WEAR = builder.comment("How much walking turns grassy silt into silt (grass can grow back on it later). 0 = off")
                .define("grassy_silt_wear_to_change", 100, 0, 100000);
        DESIRE_PATHS_SANDY_DIRT_WEAR = builder.comment("How much walking turns grassy sandy dirt into sandy dirt (grass can grow back on it later). 0 = off")
                .define("grassy_sandy_dirt_wear_to_change", 100, 0, 100000);
        DESIRE_PATHS_LOAM_WEAR = builder.comment("How much walking turns loam into dirt (which then wears into coarse dirt). 0 = off")
                .define("loam_wear_to_change", 100, 0, 100000);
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
        DESIRE_PATHS_TRANSFORMATIONS = builder.comment("Extra blocks that wear into other blocks, as \"from,to\" (they use wear_to_change). From can be a block id or a #block_tag. Grass, podzol, dirt, grassy silt, grassy sandy dirt and sand have their own options above and below, entries for them here are ignored")
                .define("transformations", new ArrayList<>());
        DESIRE_PATHS_SAND = builder.comment("Walking over sand piles (sand and red sand layers) presses them down: the pile loses one layer at a time")
                .define("sand_layers", true);
        DESIRE_PATHS_SAND_BLOCKS = builder.comment("Walking over full sand and red sand blocks presses them into a pile of 7 layers, which then keeps losing layers (needs sand_layers). A pile of 8 layers is always a full sand block again")
                .define("sand_blocks", true);
        DESIRE_PATHS_SAND_WEAR = builder.comment("How much walking takes one layer off sand and sand piles (about 5 = one walk across a block, so 500 = about 100 walks). 0 = off")
                .define("sand_wear_to_change", 500, 0, 100000);
        DESIRE_PATHS_SAND_MIN = builder.comment("Sand piles are never walked down below this many layers. 0 = the last layer can be walked away completely")
                .define("sand_min_layers", 0, 0, 7);
        builder.pop();

        builder.push("storms");
        STORM_WEATHERING_MULTIPLIER = builder.comment("Blocks turn sandy this many times faster during a sandstorm (a thunderstorm in a desert or a Weather2 sandstorm), and snowy during a blizzard (a thunderstorm while it snows or a Weather2 snowstorm). 1 = no change")
                .define("storm_sandy_snowy_multiplier", 3.0, 1, 100);
        builder.pop();

        builder.push("weather2");
        WEATHER2_RAIN = builder.comment("Weather2 storms (rain, lightning, high wind and hail) count as rain where they rain: rain water, rain refill, moss and other rain effects work under them")
                .define("storms_are_rain", true);
        WEATHER2_SAND = builder.comment("Weather2 sandstorms pile up Immersive Nature sand piles (8 layers = a sand block) instead of Weather2's own sand layer")
                .define("sandstorms_make_sand_piles", true);
        builder.comment("How much rain water each kind of Weather2 storm makes, compared with normal rain (rain_water.chance): 1 = the same as normal rain, 2 = twice as much, 0.5 = half, 0 = no rain water under this storm. Works with storms_are_rain = true")
                .push("rain_water");
        WEATHER2_WATER_RAIN = builder.comment("Rain storm (/weather2 summon storm_rain)")
                .define("storm_rain", 1.0, 0, 20);
        WEATHER2_WATER_LIGHTNING = builder.comment("Thunderstorm (/weather2 summon storm_lightning)")
                .define("storm_lightning", 1.0, 0, 20);
        WEATHER2_WATER_HIGHWIND = builder.comment("High wind storm (/weather2 summon storm_highwind)")
                .define("storm_highwind", 1.0, 0, 20);
        WEATHER2_WATER_HAIL = builder.comment("Hail storm (/weather2 summon storm_hail)")
                .define("storm_hail", 1.0, 0, 20);
        WEATHER2_WATER_TORNADO = builder.comment("Tornadoes and hurricanes, and storms that are forming into one (/weather2 summon tornado_f0 ... tornado_f5)")
                .define("tornado", 1.0, 0, 20);
        builder.pop();
        builder.pop();

        // overgrowth, snow and fluids
        NaturePlatform.addCommonConfigs(builder);
        builder.onChange(NaturePlatform::applyCommonConfigs);

        SERVER_SPEC = builder.buildAndRegister();
        SERVER_SPEC.loadFromFile();
        NaturePlatform.applyCommonConfigs();
    }
}
