package com.immersive_nature.reg;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.blocks.LeafPileBlock;
import com.immersive_nature.items.*;
import com.immersive_nature.items.materials.FlowerCrownMaterial;
import com.immersive_nature.items.materials.IcicleToolMaterial;
import com.immersive_nature.items.FuelItem;
import net.minecraft.resources.ResourceLocation;
import com.immersive_nature.lib.BlockTypes;
import com.immersive_nature.lib.LeavesType;
import com.immersive_nature.lib.WoodType;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class ModItems {

    public static void init() {
        BlockTypes.addDynamicItemRegistration(BlockTypes.LEAVES, ModItems::registerLeafPilesItems);
        BlockTypes.addDynamicItemRegistration(BlockTypes.WOOD, ModItems::registerBark);

    }

    public static <T extends Item> Supplier<T> regItem(String name, Supplier<T> itemSup) {
        return Registration.item(name, itemSup);
    }

    //helpers

    private static Supplier<BlockItem> regLeafPile(String name, Supplier<LeafPileBlock> oakLeafPile) {
        return regItem(name, () -> new LeafPileBlockItem(oakLeafPile.get(), new Item.Properties()));
    }

    //icicle

    public static final Supplier<BlockItem> ICICLE = regItem("icicle", () -> new BlockItem(
            ModBlocks.ICICLE.get(), new Item.Properties()));

    //leaf pile
    public static final Map<LeavesType, BlockItem> LEAF_PILES = new LinkedHashMap<>();
    public static final Supplier<BlockItem> AZALEA_FLOWER_PILE = regLeafPile("azalea_flower_pile", ModBlocks.AZALEA_FLOWER_PILE);
    public static final Supplier<BlockItem> OAK_FLOWER_PILE = regLeafPile("oak_flower_pile", ModBlocks.OAK_FLOWER_PILE);

    //bricks

    public static final Supplier<Item> STONE_BRICK = regItem("stone_brick", () ->
            new Item(new Item.Properties()));
    public static final Supplier<Item> PRISMARINE_BRICK = regItem("prismarine_brick", () ->
            new Item(new Item.Properties()));
    public static final Supplier<Item> END_STONE_BRICK = regItem("end_stone_brick", () ->
            new Item(new Item.Properties()));
    public static final Supplier<Item> BLACKSTONE_BRICK = regItem("blackstone_brick", () ->
            new Item(new Item.Properties()));
    public static final Supplier<Item> DEEPSLATE_BRICK = regItem("deepslate_brick", () ->
            new Item(new Item.Properties()));
    public static final Supplier<Item> DEEPSLATE_TILE = regItem("deepslate_tile", () ->
            new Item(new Item.Properties()));
    public static final Supplier<Item> MORTAR = regItem("mortar", () ->
        new Item(new Item.Properties()));

    //flowers

    public static final Supplier<Item> AZALEA_FLOWERS = regItem("azalea_flowers", () ->
            new AzaleaFlowersItem(new Item.Properties().food(ModFoods.AZALEA_FLOWER), com.immersive_nature.util.Flowering.AZALEA));

    // everything azalea flowers do, for Biomes O' Plenty's flowering oak (dropped by its fallen leaves)
    public static final Supplier<Item> OAK_FLOWERS = regItem("oak_flowers", () ->
            new AzaleaFlowersItem(new Item.Properties().food(ModFoods.AZALEA_FLOWER), com.immersive_nature.util.Flowering.OAK));

    public static final Supplier<Item> FLOWER_CROWN = regItem("flower_crown", () ->
            new FlowerCrownItem(FlowerCrownMaterial.INSTANCE, ArmorItem.Type.HELMET,
                    new Item.Properties()));

    public static final Supplier<Item> MOSS_CLUMP = regItem("moss_clump", () ->
            new MossClumpItem(ModBlocks.MOSS.get(), new Item.Properties().food(ModFoods.MOSS_CLUMP)));

    public static final Supplier<Item> GOLDEN_MOSS_CLUMP = regItem("golden_moss_clump", () ->
            new Item(new Item.Properties().food(ModFoods.GOLDEN_MOSS_CLUMP)));

    public static final Supplier<Item> ENCHANTED_GOLDEN_MOSS_CLUMP = regItem("enchanted_golden_moss_clump", () ->
            new EnchantedGoldenMossClumpItem(new Item.Properties()
                    .rarity(Rarity.EPIC).food(ModFoods.ENCHANTED_GOLDEN_MOSS_CLUMP)));

    //bark

    public static final Map<WoodType, Item> BARK = new LinkedHashMap<>();

    public static final Supplier<Item> TALLOW = regItem("tallow",
            () -> new HoneycombItem(new Item.Properties()));

    public static final Supplier<Item> STEEL_WOOL = regItem("steel_wool", () ->
            new Item(new Item.Properties().defaultDurability(128)));

    public static final Supplier<Item> ICE_SICKLE = regItem("ice_sickle", () ->
            new SwordItem(IcicleToolMaterial.INSTANCE, 5, -1f,
                    new Item.Properties()));

    public static final Supplier<Item> THIN_ICE_ITEM = regItem("thin_ice", () ->
            new ThinIceItem(ModBlocks.THIN_ICE.get(), new Item.Properties()));

    public static final Supplier<Item> FROST_ITEM = regItem("frost", () ->
            new FrostItem(ModBlocks.FROST.get(), new Item.Properties()));

    public static final Supplier<Item> FIRE = regItem("fire", () ->
        new BlockItem(Blocks.FIRE, new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> SOUL_FIRE = regItem("soul_fire", () ->
        new BlockItem(Blocks.SOUL_FIRE, new Item.Properties().stacksTo(1)));


    private static void registerBark(java.util.function.BiConsumer<ResourceLocation, Item> event, Collection<WoodType> woodTypes) {
        for (WoodType type : woodTypes) {
            // a wood that can't be stripped (like Immersive Nature's own charred wood) has no bark to give
            if (type.getChild("stripped_log") == null && type.getChild("stripped_wood") == null) continue;
            String name = !type.canBurn() ? type.getVariantId("scales", false) : type.getVariantId("bark", false);

            // burns like wood, except the bark (scales) of woods that don't burn
            Item item = new FuelItem(new Item.Properties(), type.canBurn() ? () -> 200 : () -> 0);
            event.accept(ImmersiveNature.res(name), item);
            BARK.put(type, item);
            type.addChild("immersive_nature:bark", item);
        }
    }

    private static void registerLeafPilesItems(java.util.function.BiConsumer<ResourceLocation, Item> event, Collection<LeavesType> leavesTypes) {
        for (LeavesType type : leavesTypes) {
            var b = ModBlocks.LEAF_PILES.get(type);
            if (b == null) continue; // leaves without a leaf pile
            BlockItem i = new LeafPileBlockItem(b, new Item.Properties());
            event.accept(ForgeRegistries.BLOCKS.getKey(b), i);
            LEAF_PILES.put(type, i);
        }
    }
}
