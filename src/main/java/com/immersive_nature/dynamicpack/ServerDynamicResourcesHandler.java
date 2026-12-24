package com.immersive_nature.dynamicpack;

import com.google.gson.JsonArray;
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
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagFile;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.resource.PathPackResources;
import net.minecraftforge.resource.ResourcePackLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

/**
 * The data of the leaf piles and barks made for other mods' trees: the leaf_piles and bark tags, and a loot table and
 * a recipe for each leaf pile (copies of the oak ones). Also the advancements that unlock Immersive Nature's recipes in
 * the recipe book, for the recipes no advancement file unlocks. Made once, the first time the server reads the data
 * packs.
 */
public final class ServerDynamicResourcesHandler {

    public static final ServerDynamicResourcesHandler INSTANCE = new ServerDynamicResourcesHandler();

    private final DynamicPack pack = new DynamicPack(DynamicPack.ID, PackType.SERVER_DATA, this::generateOnce);
    private volatile boolean generated;
    private int recipeUnlocks;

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
        ImmersiveNature.LOGGER.info("Generated the data of {} leaf piles and {} barks and {} recipe unlocks in {} ms",
                ModBlocks.LEAF_PILES.size(), ModItems.BARK.size(), recipeUnlocks, (System.nanoTime() - start) / 1_000_000);
    }

    private void generate() {
        addTag("tags/blocks/leaf_piles.json", ModBlocks.LEAF_PILES.values(), b -> ForgeRegistries.BLOCKS.getKey(b));
        addTag("tags/items/bark.json", ModItems.BARK.values(), i -> ForgeRegistries.ITEMS.getKey(i));

        String lootTable = readOwn("loot_tables/blocks/oak_leaf_pile.json");
        String recipe = readOwn("recipes/oak_leaf_pile.json");
        Map<String, String> pileRecipes = new LinkedHashMap<>();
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
            if (recipe != null) pileRecipes.put(id, addLeafPileJson("recipes/oak_leaf_pile.json", recipe, id, leavesId));
        }
        addRecipeUnlocks(pileRecipes);
    }

    // ------ recipe book: every recipe is unlocked by an advancement, like vanilla's ------

    /**
     * For each recipe of Immersive Nature that no advancement unlocks: an advancement that unlocks it (shows it in the
     * recipe book) as soon as the player has one of its ingredients, like vanilla's recipe advancements.
     */
    private void addRecipeUnlocks(Map<String, String> pileRecipes) {
        Map<String, String> recipes = new LinkedHashMap<>(readOwnFolder("recipes"));
        recipes.putAll(pileRecipes);
        Set<String> unlocked = new HashSet<>();
        for (String advancement : readOwnFolder("advancements").values()) {
            JsonObject rewards = GsonHelper.getAsJsonObject(JsonParser.parseString(advancement).getAsJsonObject(), "rewards", new JsonObject());
            for (JsonElement r : GsonHelper.getAsJsonArray(rewards, "recipes", new JsonArray())) unlocked.add(r.getAsString());
        }
        for (var e : recipes.entrySet()) {
            String id = ImmersiveNature.MOD_ID + ":" + e.getKey();
            if (unlocked.contains(id)) continue;
            JsonObject advancement = recipeUnlock(id, JsonParser.parseString(e.getValue()).getAsJsonObject());
            if (advancement == null) continue;
            pack.addBytes(ImmersiveNature.res("advancements/recipes/auto/" + e.getKey() + ".json"),
                    advancement.toString().getBytes(StandardCharsets.UTF_8));
            recipeUnlocks++;
        }
    }

    /** the advancement unlocking the recipe when the player gets any of its ingredients (or the recipe), or null */
    @Nullable
    private static JsonObject recipeUnlock(String id, JsonObject recipe) {
        Set<String> items = new LinkedHashSet<>();
        Set<String> tags = new LinkedHashSet<>();
        for (var entry : recipe.entrySet()) {
            if (!entry.getKey().equals("result") && !entry.getKey().equals("conditions")) collectIngredients(entry.getValue(), items, tags);
        }
        if (items.isEmpty() && tags.isEmpty()) return null;
        JsonObject criteria = new JsonObject();
        JsonArray any = new JsonArray();
        int n = 0;
        for (String item : items) {
            criteria.add("has_" + n, hasItem("items", item));
            any.add("has_" + n++);
        }
        for (String tag : tags) {
            criteria.add("has_" + n, hasItem("tag", tag));
            any.add("has_" + n++);
        }
        JsonObject recipeUnlocked = new JsonObject();
        recipeUnlocked.addProperty("trigger", "minecraft:recipe_unlocked");
        JsonObject unlockedConditions = new JsonObject();
        unlockedConditions.addProperty("recipe", id);
        recipeUnlocked.add("conditions", unlockedConditions);
        criteria.add("has_the_recipe", recipeUnlocked);
        any.add("has_the_recipe");

        JsonObject advancement = new JsonObject();
        // a recipe only made with some mod (Biomes O' Plenty...) has its advancement only with that mod too
        if (recipe.has("conditions")) advancement.add("conditions", recipe.get("conditions"));
        advancement.addProperty("parent", "minecraft:recipes/root");
        JsonObject rewards = new JsonObject();
        JsonArray rewarded = new JsonArray();
        rewarded.add(id);
        rewards.add("recipes", rewarded);
        advancement.add("rewards", rewards);
        advancement.add("criteria", criteria);
        JsonArray requirements = new JsonArray();
        requirements.add(any);
        advancement.add("requirements", requirements);
        return advancement;
    }

    private static JsonObject hasItem(String key, String value) {
        JsonObject predicate = new JsonObject();
        if (key.equals("items")) {
            JsonArray list = new JsonArray();
            list.add(value);
            predicate.add("items", list);
        } else {
            predicate.addProperty("tag", value);
        }
        JsonArray predicates = new JsonArray();
        predicates.add(predicate);
        JsonObject conditions = new JsonObject();
        conditions.add("items", predicates);
        JsonObject criterion = new JsonObject();
        criterion.addProperty("trigger", "minecraft:inventory_changed");
        criterion.add("conditions", conditions);
        return criterion;
    }

    /** the items and item tags of a recipe's ingredients ({"item": ...} and {"tag": ...} objects) */
    private static void collectIngredients(JsonElement element, Set<String> items, Set<String> tags) {
        if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) collectIngredients(e, items, tags);
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("item") && object.get("item").isJsonPrimitive()) items.add(object.get("item").getAsString());
            else if (object.has("tag") && object.get("tag").isJsonPrimitive()) tags.add(object.get("tag").getAsString());
            else for (var entry : object.entrySet()) collectIngredients(entry.getValue(), items, tags);
        }
    }

    /** every .json file in a data folder of Immersive Nature itself, by its path in the folder without .json */
    private static Map<String, String> readOwnFolder(String folder) {
        Map<String, String> files = new LinkedHashMap<>();
        ownFiles().listResources(PackType.SERVER_DATA, ImmersiveNature.MOD_ID, folder, (location, file) -> {
            String path = location.getPath().substring(folder.length() + 1);
            String json = path.endsWith(".json") ? read(location, file) : null;
            if (json != null) files.put(path.substring(0, path.length() - 5), json);
        });
        return files;
    }

    /** a data file of Immersive Nature itself, e.g. loot_tables/blocks/oak_leaf_pile.json */
    @Nullable
    private static String readOwn(String path) {
        ResourceLocation location = ImmersiveNature.res(path);
        return read(location, ownFiles().getResource(PackType.SERVER_DATA, location));
    }

    private static PathPackResources ownFiles() {
        return ResourcePackLoader.getPackFor(ImmersiveNature.MOD_ID).orElseThrow();
    }

    @Nullable
    private static String read(ResourceLocation location, @Nullable IoSupplier<InputStream> file) {
        if (file != null) try (InputStream in = file.get()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ImmersiveNature.LOGGER.error("Could not read {}", location, e);
            return null;
        }
        ImmersiveNature.LOGGER.error("Could not find {}", location);
        return null;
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

    private String addLeafPileJson(String templatePath, String template, String id, String leafBlockId) {
        String json = template.replace("oak_leaf_pile", id).replace("minecraft:oak_leaves", leafBlockId);
        pack.addBytes(ImmersiveNature.res(templatePath.replace("oak_leaf_pile", id)), json.getBytes(StandardCharsets.UTF_8));
        return json;
    }
}
