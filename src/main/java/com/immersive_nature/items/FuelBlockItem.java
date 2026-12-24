package com.immersive_nature.items;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/** The item of a block that burns in a furnace for so many ticks. */
public class FuelBlockItem extends BlockItem {

    private final int ticks;

    public FuelBlockItem(Block block, Properties properties, int ticks) {
        super(block, properties);
        this.ticks = ticks;
    }

    @Override
    public int getBurnTime(ItemStack fuel, @Nullable RecipeType<?> furnace) {
        return ticks;
    }
}
