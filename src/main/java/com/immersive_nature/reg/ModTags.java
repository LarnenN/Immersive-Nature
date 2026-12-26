package com.immersive_nature.reg;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

public final class ModTags {

    //blocks
    public static final TagKey<Block> MOSSY = registerBlockTag("mossy");
    public static final TagKey<Block> CRACKED = registerBlockTag("cracked");
    public static final TagKey<Block> CRACKABLE = registerBlockTag("crackable");
    public static final TagKey<Block> MOSS_SOURCE = registerBlockTag("moss_source");
    public static final TagKey<Block> LEAF_PILES = registerBlockTag("leaf_piles");
    public static final TagKey<Block> SMOKEY_BLOCKS = registerBlockTag("smokey_blocks");
    /** Plants a burning arrow burns away to light a fire in their place. */
    public static final TagKey<Block> BURNED_BY_FIRE_ARROWS = registerBlockTag("burned_by_fire_arrows");
    public static final TagKey<Block> ICE = registerBlockTag("ice");
    public static final TagKey<Block> MAGMA_SOURCE = registerBlockTag("magma_source");
    public static final TagKey<Block> CRACK_SOURCE = registerBlockTag("crack_source");
    public static final TagKey<Block> ICICLE_REPLACEABLE_BLOCKS = registerBlockTag("icicle_replaceable_blocks");
    public static final TagKey<Block> LEAFY_LEAVES = registerBlockTag("leaves_leafy");
    public static final TagKey<Block> PINE_LEAVES = registerBlockTag("leaves_pine");
    public static final TagKey<Block> DIRT_BASE_BLOCKS = registerBlockTag("dirt_base_blocks");
    public static final TagKey<Block> FLATTENS_TO_DIRT_PATH = registerBlockTag("flattens_to_dirt_path");
    public static final TagKey<Block> FIRE_REPLACEABLE = registerBlockTag("fire_replaceable");
    public static final TagKey<Block> SANDY = registerBlockTag("sandy");
    public static final TagKey<Block> SANDABLE = registerBlockTag("sandable");
    public static final TagKey<Block> DOUBLE_SANDABLE = registerBlockTag("double_sandable");
    public static final TagKey<Block> SNOWABLE = registerBlockTag("snowable");
    public static final TagKey<Block> DOUBLE_SNOWABLE = registerBlockTag("double_snowable");
    public static final TagKey<Block> QUARTZ_BLOCKS = registerBlockTag("quartz_blocks");
    /** Blocks that never change by themselves but on which something grows (block_growths): cobwebs next to planks... */
    public static final TagKey<Block> TICKS_FOR_GROWTHS = registerBlockTag("ticks_for_growths");

    public static final TagKey<Block> CLAY_SOIL_CROP = registerBlockTag("soil_clay_crops");
    public static final TagKey<Block> SILT_SOIL_CROP = registerBlockTag("soil_silt_crops");
    public static final TagKey<Block> SAND_SOIL_CROP = registerBlockTag("soil_sand_crops");
    public static final TagKey<Block> LOAM_SOIL_CROP = registerBlockTag("soil_loam_crops");
    public static final TagKey<Block> GRASSY_BLOCKS = registerBlockTag("grassy_blocks");

    public static final TagKey<Block> CLEAN_IRON = registerBlockTag("clean_iron");
    public static final TagKey<Block> WEATHERED_IRON = registerBlockTag("weathered_iron");
    public static final TagKey<Block> RUSTED_IRON = registerBlockTag("rusted_iron");
    public static final TagKey<Block> WAXED_BLOCKS = registerBlockTag("waxed_blocks");

    //items
    public static final TagKey<Item> BARK = registerItemTag("bark");

    //biomes
    public static final TagKey<Biome> WET = registerBiomeTag("wet");

    public static final TagKey<Biome> HAS_SANDSTORM = registerBiomeTag("has_sandstorm");
    /** Swamps, and caves with a floor of mud: the mud there does not dry. */
    public static final TagKey<Biome> MUD_STAYS_WET = registerBiomeTag("mud_stays_wet");

    //entity type

    public static final TagKey<Block> FERTILE_BLOCKS = registerBlockTag("fertile_blocks");
    public static final TagKey<Block> BUBBLES_ASCENDING = registerBlockTag("bubbles_ascending");
    public static final TagKey<Block> BUBBLES_DESCENDING = registerBlockTag("bubbles_descending");

    public static final TagKey<Block> COPPER = registerBlockTag("copper");

    // snow (based on Snow! Real Magic)
    /** blocks that get a snow-covered version (fences, stairs, slabs, gates, walls) */
    public static final TagKey<Block> SNOWY_SETTING = registerBlockTag("snowy_setting");
    /** plants the snow layer can hold inside */
    public static final TagKey<Block> CONTAINABLES = registerBlockTag("containables");
    public static final TagKey<Block> NOT_CONTAINABLES = registerBlockTag("not_containables");
    public static final TagKey<Block> OFFSET_Y = registerBlockTag("offset_y");
    public static final TagKey<Block> CANNOT_ACCUMULATE_ON = registerBlockTag("cannot_accumulate_on");
    public static final TagKey<Block> ENTITY_INSIDE = registerBlockTag("entity_inside");
    /** leaf piles that falling snow turns into snow */
    public static final TagKey<Block> REPLACED_BY_SNOW = registerBlockTag("replaced_by_snow");

    private ModTags() {
    }

    private static TagKey<Block> registerBlockTag(String id) {
        return TagKey.create(Registries.BLOCK, ImmersiveNature.res(id));
    }

    private static TagKey<Item> registerItemTag(String id) {
        return TagKey.create(Registries.ITEM, ImmersiveNature.res(id));
    }

    private static TagKey<Biome> registerBiomeTag(String id) {
        return TagKey.create(Registries.BIOME, ImmersiveNature.res(id));
    }

}
