package com.immersive_nature.reg;

import net.minecraft.world.food.FoodProperties;

public class ModFoods {

    public static final FoodProperties MOSS_CLUMP = (new FoodProperties.Builder())
            .nutrition(1).saturationMod(0.2F).alwaysEat().fast()
            .build();

    public static final FoodProperties AZALEA_FLOWER = (new FoodProperties.Builder()).nutrition(0).saturationMod(0F).alwaysEat().fast().build();
}
