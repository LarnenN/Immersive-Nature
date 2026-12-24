package com.immersive_nature.items;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

/** An item that burns in a furnace for so many ticks (0: no fuel). */
public class FuelItem extends Item {

    private final int ticks;

    public FuelItem(Properties properties, int ticks) {
        super(properties);
        this.ticks = ticks;
    }

    @Override
    public int getBurnTime(ItemStack fuel, @Nullable RecipeType<?> furnace) {
        return ticks;
    }
}
