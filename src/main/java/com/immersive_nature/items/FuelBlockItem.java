package com.immersive_nature.items;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** A block item that burns in a furnace for the given time. */
public class FuelBlockItem extends BlockItem {

    private final Supplier<Integer> burnTime;

    public FuelBlockItem(Block block, Properties properties, Supplier<Integer> burnTime) {
        super(block, properties);
        this.burnTime = burnTime;
    }

    @Override
    public int getBurnTime(ItemStack itemStack, @Nullable RecipeType<?> recipeType) {
        return burnTime.get();
    }
}
