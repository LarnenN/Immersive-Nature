package com.immersive_nature.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/**
 * A registered object, filled in when Forge registers it. Like Forge's RegistryObject, plus the checks the snow code
 * uses everywhere ("is this state my block").
 */
public final class Registered<T> implements Supplier<T> {

    private final RegistryObject<T> object;

    public Registered(RegistryObject<T> object) {
        this.object = object;
    }

    @Override
    public T get() {
        return object.get();
    }

    public ResourceLocation id() {
        return object.getId();
    }

    /** true when the block state, block, item stack, item or entity type is this object */
    public boolean is(Object o) {
        T value = get();
        if (o instanceof BlockState state) return value instanceof Block b && state.is(b);
        if (o instanceof ItemStack stack) return value instanceof Item i && stack.is(i);
        if (o instanceof EntityType<?> || o instanceof Block || o instanceof Item) return value == o;
        return value == o;
    }

    public BlockState defaultBlockState() {
        return ((Block) get()).defaultBlockState();
    }
}
