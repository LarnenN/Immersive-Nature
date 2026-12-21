package com.immersive_nature.dynamicpack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.lib.LeavesType;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModItems;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagFile;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The data of the leaf piles and barks made for other mods' trees: the leaf_piles and bark tags, and a loot table and
 * a recipe for each leaf pile (copies of the oak ones). Made once, the first time the server reads the data packs.
 */
public final class ServerDynamicResourcesHandler {

    public static final ServerDynamicResourcesHandler INSTANCE = new ServerDynamicResourcesHandler();

    private final DynamicPack pack = new DynamicPack(DynamicPack.ID, PackType.SERVER_DATA, this::generateOnce);
    private volatile boolean generated;

    private ServerDynamicResourcesHandler() {
    }

    public void register(IEventBus modBus) {
        pack.register(modBus);
    }

    private synchronized void generateOnce() {
        if (generated || ModBlocks.LEAF_PILES.isEmpty()) return;
        generated = true;
        long start = System.nanoTime();
        try {
            generate();
        } catch (Exception e) {
            ImmersiveNature.LOGGER.error("Failed to generate the data of leaf piles and barks", e);
        }
        ImmersiveNature.LOGGER.info("Generated the data of {} leaf piles and {} barks in {} ms", ModBlocks.LEAF_PILES.size(),
                ModItems.BARK.size(), (System.nanoTime() - start) / 1_000_000);
    }

    private void generate() {
        addTag("tags/blocks/leaf_piles.json", ModBlocks.LEAF_PILES.values(), b -> ForgeRegistries.BLOCKS.getKey(b));
        addTag("tags/items/bark.json", ModItems.BARK.values(), i -> ForgeRegistries.ITEMS.getKey(i));

        String lootTable = readOwn("loot_tables/blocks/oak_leaf_pile.json");
        String recipe = readOwn("recipes/oak_leaf_pile.json");
        for (var e : ModBlocks.LEAF_PILES.entrySet()) {
            LeavesType leafType = e.getKey();
            if (leafType.isVanilla()) continue;
            String id = leafType.getNamespace() + "/" + leafType.getTypeName() + "_leaf_pile";
            String leavesId = ForgeRegistries.BLOCKS.getKey(leafType.leaves).toString();
            if (lootTable != null) {
                String flowers = FLOWERS_OF_PILE.get(id);
                addLeafPileJson("loot_tables/blocks/oak_leaf_pile.json",
                        flowers == null ? lootTable : flowersInsteadOfSticks(lootTable, flowers), id, leavesId);
            }
            if (recipe != null) addLeafPileJson("recipes/oak_leaf_pile.json", recipe, id, leavesId);
        }
    }

    // piles of trees in flower drop their flowers instead of sticks, as often as the flowering azalea pile drops
    // azalea flowers
    private static final Map<String, String> FLOWERS_OF_PILE = Map.of(
            "biomesoplenty/flowering_oak_leaf_pile", "immersive_nature:oak_flowers");
    private static final double FLOWER_CHANCE = 0.125;

    private static String flowersInsteadOfSticks(String lootTable, String flowers) {
        JsonElement json = JsonParser.parseString(lootTable);
        replaceSticks(json, flowers);
        return json.toString();
    }

    private static void replaceSticks(JsonElement element, String flowers) {
        if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) replaceSticks(e, flowers);
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("name") && "minecraft:stick".equals(object.get("name").getAsString())) {
                object.addProperty("name", flowers);
                if (object.has("conditions")) for (JsonElement c : object.getAsJsonArray("conditions")) {
                    JsonObject condition = c.getAsJsonObject();
                    if ("minecraft:random_chance".equals(condition.get("condition").getAsString())) {
                        condition.addProperty("chance", FLOWER_CHANCE);
                    }
                }
                return;
            }
            for (var entry : object.entrySet()) replaceSticks(entry.getValue(), flowers);
        }
    }

    private <T> void addTag(String path, Collection<T> entries, Function<T, ResourceLocation> idOf) {
        var unique = new LinkedHashSet<String>();
        List<TagEntry> list = new ArrayList<>();
        for (T entry : entries) {
            TagEntry tagEntry = TagEntry.element(idOf.apply(entry));
            if (unique.add(tagEntry.toString())) list.add(tagEntry);
        }
        JsonElement json = TagFile.CODEC.encodeStart(JsonOps.INSTANCE, new TagFile(list, false))
                .getOrThrow(false, ImmersiveNature.LOGGER::error);
        pack.addBytes(ImmersiveNature.res(path), json.toString().getBytes(StandardCharsets.UTF_8));
    }

    private void addLeafPileJson(String templatePath, String template, String id, String leafBlockId) {
        String json = template.replace("oak_leaf_pile", id).replace("minecraft:oak_leaves", leafBlockId);
        pack.addBytes(ImmersiveNature.res(templatePath.replace("oak_leaf_pile", id)), json.getBytes(StandardCharsets.UTF_8));
    }

    /** a data file of Immersive Nature itself, e.g. loot_tables/blocks/oak_leaf_pile.json */
    private static String readOwn(String path) {
        try {
            var file = ModList.get().getModFileById(ImmersiveNature.MOD_ID).getFile();
            return Files.readString(file.findResource("data", ImmersiveNature.MOD_ID, path), StandardCharsets.UTF_8);
        } catch (Exception e) {
            ImmersiveNature.LOGGER.error("Could not find resource {}", path, e);
            return null;
        }
    }
}
