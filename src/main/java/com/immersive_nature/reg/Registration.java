package com.immersive_nature.reg;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Everything Immersive Nature registers in Minecraft's registries goes through here (Forge DeferredRegister).
 * Blocks and items made for the wood and leaves of every mod are registered later: lib.BlockTypes.
 */
public final class Registration {

    private static final Map<ResourceKey<? extends Registry<?>>, DeferredRegister<?>> REGISTERS = new LinkedHashMap<>();

    private Registration() {
    }

    @SuppressWarnings("unchecked")
    private static <T> DeferredRegister<T> registerOf(ResourceKey<? extends Registry<T>> registry) {
        return (DeferredRegister<T>) REGISTERS.computeIfAbsent(registry,
                r -> DeferredRegister.create((ResourceKey<? extends Registry<T>>) r, ImmersiveNature.MOD_ID));
    }

    public static <T, E extends T> RegistryObject<E> register(String name, Supplier<E> factory, ResourceKey<? extends Registry<T>> registry) {
        return registerOf(registry).register(name, factory);
    }

    public static <T extends Block> RegistryObject<T> block(String name, Supplier<T> factory) {
        return register(name, factory, ForgeRegistries.Keys.BLOCKS);
    }

    public static <T extends Item> RegistryObject<T> item(String name, Supplier<T> factory) {
        return register(name, factory, ForgeRegistries.Keys.ITEMS);
    }

    /** like Moonlight did on Forge: only size and category, the tracking range and update interval stay vanilla */
    public static <T extends Entity> RegistryObject<EntityType<T>> entity(String name, EntityType.EntityFactory<T> factory,
                                                                          MobCategory category, float width, float height) {
        ResourceLocation id = ImmersiveNature.res(name);
        return register(name, () -> EntityType.Builder.of(factory, category).sized(width, height).build(id.toString()),
                ForgeRegistries.Keys.ENTITY_TYPES);
    }

    public static <T extends BlockEntityType<?>> RegistryObject<T> blockEntity(String name, Supplier<T> factory) {
        return register(name, factory, ForgeRegistries.Keys.BLOCK_ENTITY_TYPES);
    }

    public static RegistryObject<SimpleParticleType> particle(String name) {
        return register(name, () -> new SimpleParticleType(true), ForgeRegistries.Keys.PARTICLE_TYPES);
    }

    public static RegistryObject<SoundEvent> sound(String name) {
        ResourceLocation id = ImmersiveNature.res(name);
        return register(name, () -> SoundEvent.createVariableRangeEvent(id), ForgeRegistries.Keys.SOUND_EVENTS);
    }

    /** call once all registering classes are loaded */
    public static void register(IEventBus modBus) {
        REGISTERS.values().forEach(r -> r.register(modBus));
    }
}
