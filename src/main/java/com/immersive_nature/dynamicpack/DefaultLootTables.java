package com.immersive_nature.dynamicpack;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.immersive_nature.ImmersiveNature;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * The plain loot tables of Immersive Nature's blocks, made in code instead of kept as dozens of files in the jar.
 * They are exactly what the files were. They are only added when no data pack has a table with the same name,
 * so data packs still replace them.
 */
public final class DefaultLootTables {

    /** the block drops itself, unless it is blown up */
    private static final String SELF_DROP = "{\"pools\": [{\"bonus_rolls\": 0.0, \"conditions\": [{\"condition\": \"minecraft:survives_explosion\"}], \"entries\": [{\"name\": \"SELF\", \"type\": \"minecraft:item\"}], \"rolls\": 1.0}], \"type\": \"minecraft:block\"}";
    private static final String[] SELF_DROP_BLOCKS = {
            "chiseled_prismarine_bricks", "cracked_brick_stairs", "cracked_brick_wall", "cracked_bricks",
            "cracked_deepslate_brick_stairs", "cracked_deepslate_brick_wall", "cracked_deepslate_tile_stairs",
            "cracked_deepslate_tile_wall", "cracked_end_stone_brick_stairs", "cracked_end_stone_brick_wall",
            "cracked_end_stone_bricks", "cracked_nether_brick_stairs", "cracked_nether_brick_wall",
            "cracked_polished_blackstone_brick_stairs", "cracked_polished_blackstone_brick_wall",
            "cracked_prismarine_brick_stairs", "cracked_prismarine_brick_wall", "cracked_prismarine_bricks",
            "cracked_stone_brick_stairs", "cracked_stone_brick_wall", "dark_prismarine_wall", "earthen_clay",
            "exposed_iron_bars", "exposed_iron_trapdoor", "fulgurite", "mossy_brick_stairs",
            "mossy_brick_wall", "mossy_bricks", "mossy_chiseled_stone_bricks", "mossy_stone_stairs",
            "mossy_stone_wall", "mulch_block", "nulch_block", "prismarine_brick_wall", "rusted_iron_bars",
            "rusted_iron_trapdoor", "sandy_dirt", "silt", "stone_wall", "tinted_glass_pane", "vitrified_sand",
            "waxed_exposed_iron_bars", "waxed_exposed_iron_trapdoor", "waxed_iron_bars", "waxed_iron_trapdoor",
            "waxed_rusted_iron_bars", "waxed_rusted_iron_trapdoor", "waxed_weathered_iron_bars",
            "waxed_weathered_iron_trapdoor", "weathered_iron_bars", "weathered_iron_trapdoor"
    };

    /** a slab drops itself, two for a double slab */
    private static final String SLAB = "{\"pools\": [{\"bonus_rolls\": 0.0, \"entries\": [{\"functions\": [{\"add\": false, \"conditions\": [{\"block\": \"SELF\", \"condition\": \"minecraft:block_state_property\", \"properties\": {\"type\": \"double\"}}], \"count\": 2.0, \"function\": \"minecraft:set_count\"}, {\"function\": \"minecraft:explosion_decay\"}], \"name\": \"SELF\", \"type\": \"minecraft:item\"}], \"rolls\": 1.0}], \"type\": \"minecraft:block\"}";
    private static final String[] SLAB_BLOCKS = {
            "cracked_brick_slab", "cracked_deepslate_brick_slab", "cracked_deepslate_tile_slab",
            "cracked_end_stone_brick_slab", "cracked_nether_brick_slab", "cracked_polished_blackstone_brick_slab",
            "cracked_prismarine_brick_slab", "cracked_stone_brick_slab", "mossy_brick_slab", "mossy_stone_slab"
    };

    /** a door drops itself once, from its lower half, unless it is blown up */
    private static final String DOOR = "{\"pools\": [{\"bonus_rolls\": 0.0, \"conditions\": [{\"condition\": \"minecraft:survives_explosion\"}], \"entries\": [{\"conditions\": [{\"block\": \"SELF\", \"condition\": \"minecraft:block_state_property\", \"properties\": {\"half\": \"lower\"}}], \"name\": \"SELF\", \"type\": \"minecraft:item\"}], \"rolls\": 1.0}], \"type\": \"minecraft:block\"}";
    private static final String[] DOOR_BLOCKS = {
            "exposed_iron_door", "rusted_iron_door", "waxed_exposed_iron_door", "waxed_iron_door",
            "waxed_rusted_iron_door", "waxed_weathered_iron_door", "weathered_iron_door"
    };

    private DefaultLootTables() {
    }

    /** adds the tables no data pack has to the loot tables just read (folder loot_tables) */
    public static void addMissing(Map<ResourceLocation, JsonElement> tables) {
        add(tables, SELF_DROP, SELF_DROP_BLOCKS);
        add(tables, SLAB, SLAB_BLOCKS);
        add(tables, DOOR, DOOR_BLOCKS);
    }

    private static void add(Map<ResourceLocation, JsonElement> tables, String template, String[] blocks) {
        for (String block : blocks) {
            ResourceLocation id = ImmersiveNature.res("blocks/" + block);
            if (!tables.containsKey(id)) {
                tables.put(id, JsonParser.parseString(template.replace("SELF", ImmersiveNature.MOD_ID + ":" + block)));
            }
        }
    }
}
