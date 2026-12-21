package com.immersive_nature.reg;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.ComposterBlock;

public class ModCompostable {
    public static void register() {
        ModItems.BARK.values().forEach(b -> registerCompostable(b, 0.8f));
        ModBlocks.LEAF_PILES.values().forEach(b -> registerCompostable(b.asItem(), 0.1f));
        registerCompostable(ModItems.AZALEA_FLOWER_PILE.get(), 0.3f);
        registerCompostable(ModItems.OAK_FLOWER_PILE.get(), 0.3f);
        registerCompostable(ModItems.MOSS_CLUMP.get(), 0.5f);
        registerCompostable(ModItems.AZALEA_FLOWERS.get(), 0.5f);
        registerCompostable(ModItems.OAK_FLOWERS.get(), 0.5f);
        registerCompostable(ModBlocks.MULCH_BLOCK.get().asItem(), 1f);
        registerCompostable(ModItems.FLOWER_CROWN.get(), 0.8f);
        registerCompostable(ModBlocks.WEEDS.get().asItem(), 0.3f);
        registerCompostable(ModBlocks.IVY.get().asItem(), 0.3f);
        registerCompostable(ModBlocks.DUNE_GRASS.get().asItem(), 0.3f);
    }

    private static void registerCompostable(ItemLike itemLike, float chance) {
        ComposterBlock.COMPOSTABLES.put(itemLike.asItem(), chance);
    }
}
