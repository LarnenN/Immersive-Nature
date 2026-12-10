package com.immersive_nature.items;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** An item that burns in a furnace for the given time (0: not a fuel). */
public class FuelItem extends Item {

    private final Supplier<Integer> burnTime;

    public FuelItem(Properties properties, Supplier<Integer> burnTime) {
        super(properties);
        this.burnTime = burnTime;
    }

    @Override
    public int getBurnTime(ItemStack itemStack, @Nullable RecipeType<?> recipeType) {
        return burnTime.get();
    }
}
