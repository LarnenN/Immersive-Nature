package com.immersive_nature.events;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootTableReference;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

public class ModLootInjects {

    /** extra loot (ash from blazes, tallow from pigs, chest and hero of the village gifts): our tables added as a pool */
    public static void onLootInject(LootTableLoadEvent event) {

        ResourceLocation name = event.getName();

        if (name.equals(EntityType.BLAZE.getDefaultLootTable())) {
            addTableReference(event, ImmersiveNature.res("injects/blaze_ash"));
        }
        if (name.equals(EntityType.PIG.getDefaultLootTable())) {
            addTableReference(event, ImmersiveNature.res("injects/pig_tallow"));
        }
        if (name.equals(EntityType.HOGLIN.getDefaultLootTable())) {
            addTableReference(event, ImmersiveNature.res("injects/hoglin_tallow"));
        }
        if (name.equals(new ResourceLocation("minecraft", "chests/buried_treasure"))) {
            addTableReference(event, ImmersiveNature.res("injects/buried_treasure"));
        }
        if (name.equals(new ResourceLocation("minecraft", "chests/shipwreck_supply"))) {
            addTableReference(event, ImmersiveNature.res("injects/shipwreck_supply"));
        }
        if (name.equals(new ResourceLocation("minecraft", "chests/shipwreck_treasure"))) {
            addTableReference(event, ImmersiveNature.res("injects/shipwreck_treasure"));
        }
        if (name.equals(new ResourceLocation("minecraft", "gameplay/hero_of_the_village/farmer_gift"))) {
            addTableReference(event, ImmersiveNature.res("injects/farmer_gift"));
        }
        if (name.equals(new ResourceLocation("minecraft", "gameplay/hero_of_the_village/mason_gift"))) {
            addTableReference(event, ImmersiveNature.res("injects/mason_gift"));
        }
        if (name.equals(new ResourceLocation("minecraft", "gameplay/hero_of_the_village/toolsmith_gift"))) {
            addTableReference(event, ImmersiveNature.res("injects/toolsmith_gift"));
        }
        if (name.equals(new ResourceLocation("minecraft", "gameplay/hero_of_the_village/weaponsmith_gift"))) {
            addTableReference(event, ImmersiveNature.res("injects/weaponsmith_gift"));
        }


    }

    private static void addTableReference(LootTableLoadEvent event, ResourceLocation targetId) {
        event.getTable().addPool(LootPool.lootPool().add(LootTableReference.lootTableReference(targetId)).build());
    }
}
