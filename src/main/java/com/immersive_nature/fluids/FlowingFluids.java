// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.fluids;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.LoadingModList;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FlowingFluids {
   public static final String MOD_ID = "immersive_nature";
   public static final Logger LOG = LoggerFactory.getLogger("immersive_nature/fluids");
   public static boolean isManeuveringFluids = false;
   public static boolean pistonTick = false;
   @Nullable
   public static Direction lastPistonMoveDirection = null;
   public static boolean TWILIGHT_FOREST = false;
   public static Map<Fluid, List<TagKey<Block>>> nonDisplacerTags = new Object2ObjectOpenHashMap();
   public static Map<Fluid, List<Block>> nonDisplacers = new Object2ObjectOpenHashMap();
   public static Map<Fluid, List<String>> nonDisplacerTagIds = new Object2ObjectOpenHashMap();
   public static Map<Fluid, List<String>> nonDisplacerIds = new Object2ObjectOpenHashMap();
   public static Set<TagKey<Biome>> infiniteBiomeTags = new HashSet<>();
   public static Set<ResourceKey<Biome>> infiniteBiomes = new HashSet<>();

   public static void info(String str) {
      LOG.info("[Flowing Fluids] {}", str);
   }

   public static void error(String str) {
      LOG.error("[Flowing Fluids] {}", str);
   }

   public static void start() {
      info("initialising.");
      infiniteBiomeTags.add(BiomeTags.IS_OCEAN);
      infiniteBiomeTags.add(BiomeTags.IS_RIVER);
      infiniteBiomeTags.add(BiomeTags.IS_BEACH);
      infiniteBiomes.add(Biomes.SWAMP);
      infiniteBiomes.add(Biomes.MANGROVE_SWAMP);
      ArrayList<Block> waterBlockList = new ArrayList<>();
      ArrayList<Block> lavaBlockList = new ArrayList<>();
      ArrayList<TagKey<Block>> waterBlockTagList = new ArrayList<>();
      ArrayList<String> waterBlockListIds = new ArrayList<>();
      waterBlockTagList.add(BlockTags.ICE);
      waterBlockList.add(Blocks.SPONGE);
      lavaBlockList.add(Blocks.OBSIDIAN);
      waterBlockListIds.add("twilightforest:twilight_portal");
      nonDisplacerTags.put(Fluids.WATER, waterBlockTagList);
      nonDisplacers.put(Fluids.WATER, waterBlockList);
      nonDisplacers.put(Fluids.LAVA, lavaBlockList);
      nonDisplacerIds.put(Fluids.WATER, waterBlockListIds);
      TWILIGHT_FOREST = isThisModLoaded("twilightforest");
      // Immersive Nature: a bucket of lava that is not full burns in a furnace as long as there is lava in it
      MinecraftForge.EVENT_BUS.addListener((FurnaceFuelBurnTimeEvent event) -> {
         ItemStack fuel = event.getItemStack();
         if (fuel.getItem() instanceof FFBucketItem && fuel.getDamageValue() > 0) {
            event.setBurnTime(event.getBurnTime() * (8 - fuel.getDamageValue()) / 8);
         }
      });
   }

   public static boolean isThisModLoaded(String modId) {
      try {
         ModList list = ModList.get();
         if (list != null) {
            return list.isLoaded(modId);
         }

         LoadingModList list2 = LoadingModList.get();
         if (list2 != null) {
            return list2.getModFileById(modId) != null;
         }

         error("Forge ModList checking failed!");
      } catch (Exception var3) {
         error("Forge ModList checking failed, via exception!");
      }

      return false;
   }
}
