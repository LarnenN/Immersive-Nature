package com.immersive_nature.dynamicpack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.lib.BlockType;
import com.immersive_nature.lib.BlockTypes;
import com.immersive_nature.lib.LeavesType;
import com.immersive_nature.lib.WoodType;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Predicate;

/**
 * Client side of the leaf piles and barks made for other mods' trees: their blockstates, models, textures (made from
 * the textures of the leaves and logs) and names. Made again at every resource reload, before the game reads the
 * models and textures (ReloadableResourceManagerMixin), so resource packs are followed.
 */
public final class ClientDynamicResourcesHandler {

    public static final ClientDynamicResourcesHandler INSTANCE = new ClientDynamicResourcesHandler();

    private final DynamicPack pack = new DynamicPack(DynamicPack.ID, PackType.CLIENT_RESOURCES, null);

    private ClientDynamicResourcesHandler() {
    }

    public void register(IEventBus modBus) {
        pack.register(modBus);
    }

    /** right before a resource reload: makes everything again with the resources of this reload */
    public void onReload(ResourceManager manager) {
        // the reload of the first loading screen comes before Immersive Nature registered its blocks: nothing to make yet
        if (!BlockTypes.isReady()) return;
        // other mods sometimes make partial resource managers: only a full one has our own blockstates
        if (manager.getResource(ImmersiveNature.res("blockstates/oak_leaf_pile.json")).isEmpty()) return;
        long start = System.nanoTime();
        pack.clear();
        try {
            generate(manager);
        } catch (Exception e) {
            ImmersiveNature.LOGGER.error("An error occurred while trying to generate the leaf pile and bark assets", e);
        }
        ImmersiveNature.LOGGER.info("Generated the assets of leaf piles and barks in {} ms", (System.nanoTime() - start) / 1_000_000);
    }

    // --------------------------------------------------------------------------------------------------- generation

    public static final Predicate<String> LOOKS_LIKE_LEAF_TEXTURE = s -> {
        s = new ResourceLocation(s).getPath();
        return !s.contains("_bushy") && !s.contains("_snow") && !s.contains("_overlay");
    };

    private void generate(ResourceManager manager) {
        // ------ leaf piles ------
        Resource lpBlockState = getOrLog(manager, ImmersiveNature.res("blockstates/oak_leaf_pile.json"));
        Resource lpItemModel = getOrLog(manager, ImmersiveNature.res("models/item/oak_leaf_pile.json"));
        List<Resource> lpModels = new ArrayList<>();
        for (int h : new int[]{1, 2, 4, 6, 8, 10, 12, 14, 16}) {
            lpModels.add(getOrLog(manager, ImmersiveNature.res("models/block/leaf_piles/oak_leaf_pile_height" + h + ".json")));
        }

        ModBlocks.LEAF_PILES.forEach((leafType, pile) -> {
            // Minecraft's own leaves have their leaf pile assets in the mod
            if (leafType.isVanilla()) return;
            String id = leafType.getNamespace() + "/" + leafType.getTypeName() + "_leaf_pile";

            try {
                addSimilarJsonResource(manager, lpBlockState, "blockstates/oak_leaf_pile.json", "oak_leaf_pile", id);
            } catch (Exception ex) {
                ImmersiveNature.LOGGER.error("Failed to generate Leaf Pile blockstate definition for {} : {}", pile, ex);
            }
            try {
                addSimilarJsonResource(manager, lpItemModel, "models/item/oak_leaf_pile.json", "oak_leaf_pile", id);
            } catch (Exception ex) {
                ImmersiveNature.LOGGER.error("Failed to generate Leaf Pile item model for {} : {}", pile, ex);
            }
            try {
                ResourceLocation leavesTexture;
                try {
                    leavesTexture = findLeafTexture(manager, leafType.leaves);
                } catch (Exception exception) {
                    ImmersiveNature.LOGGER.warn("Failed to find texture for Leaf Pile {}, using oak one instead", pile);
                    leavesTexture = findFirstBlockTextureLocation(manager, Blocks.OAK_LEAVES, s -> true);
                }
                ResourceLocation light = handDrawnLeafPile(manager, leafType, "light");
                ResourceLocation medium = handDrawnLeafPile(manager, leafType, "medium");
                ResourceLocation heavy = handDrawnLeafPile(manager, leafType, "heavy");
                if (light == null) light = leavesTexture;
                if (medium == null) medium = leavesTexture;
                // untinted pictures drawn over the tinted pile, e.g. the flowers of flowering leaves
                Map<String, ResourceLocation> overlays = new HashMap<>();
                for (String kind : new String[]{"light", "medium", "heavy"}) {
                    ResourceLocation overlay = handDrawnLeafPile(manager, leafType, kind, "_overlay");
                    if (overlay != null) overlays.put(kind, overlay);
                }
                int i = 0;
                for (int h : new int[]{1, 2, 4, 6, 8, 10, 12, 14, 16}) {
                    addLeafPilesModel(Objects.requireNonNull(lpModels.get(i++)),
                            "models/block/leaf_piles/oak_leaf_pile_height" + h + ".json", id, light, medium, heavy, overlays);
                }
            } catch (Exception ex) {
                ImmersiveNature.LOGGER.error("Failed to generate Leaf Pile model for {} : {}", pile, ex);
            }
        });

        // ------ bark item models ------
        Resource barkModel = getOrLog(manager, ImmersiveNature.res("models/item/oak_bark.json"));
        ModItems.BARK.forEach((woodType, bark) -> {
            if (woodType.isVanilla()) return;
            String id = ForgeRegistries.ITEMS.getKey(bark).getPath();
            try {
                addSimilarJsonResource(manager, barkModel, "models/item/oak_bark.json", "oak_bark", id);
            } catch (Exception ex) {
                ImmersiveNature.LOGGER.error("Failed to generate Bark item model for {} : {}", bark, ex);
            }
        });

        // ------ thick leaf pile textures: the leaves texture without holes ------
        ModBlocks.LEAF_PILES.forEach((type, pile) -> {
            if (type.isVanilla()) return;
            if (handDrawnLeafPile(manager, type, "heavy") != null) return; // a hand-drawn one is used instead
            ResourceLocation textureRes = ImmersiveNature.res("block/" + type.getNamespace() + "/heavy_" + type.getTypeName() + "_leaf_pile");
            if (alreadyHasTexture(manager, textureRes)) return;
            try (Texture baseTexture = Texture.open(manager, findLeafTexture(manager, type.leaves))) {
                Palette targetPalette = Palette.fromImage(baseTexture);
                if (targetPalette.getDarkest().getOccurrence() > 5) {
                    try {
                        targetPalette.increaseDown();
                    } catch (RuntimeException ignored) {
                    }
                }
                var dark = targetPalette.getDarkest();
                makeOpaqueIfNotPlain(baseTexture, dark.value());
                addTexture(textureRes, baseTexture);
            } catch (Exception ex) {
                ImmersiveNature.LOGGER.error("Could not generate heavy leaf pile texture for type {}", type, ex);
            }
        });

        // ------ bark textures: the bark template filled with the log texture ------
        try (Texture template = Texture.open(manager, ImmersiveNature.res("item/bark_template"))) {
            ModItems.BARK.forEach((type, bark) -> {
                if (type.isVanilla()) return;
                ResourceLocation textureRes = ImmersiveNature.res("item/" + ForgeRegistries.ITEMS.getKey(bark).getPath());
                if (alreadyHasTexture(manager, textureRes)) return;
                try (Texture logTexture = Texture.open(manager, findFirstBlockTextureLocation(manager, type.log, s -> !s.contains("top")))) {
                    Palette palette = Palette.fromImage(logTexture);
                    palette.increaseDown();
                    PaletteColor dark = palette.getDarkest();
                    Texture newImage = template.makeCopy();
                    var logImage = logTexture.getImage();
                    newImage.forEachFramePixel((i, x, y) -> {
                        var image = newImage.getImage();
                        int darkBorder = image.getPixelRGBA(x, y);
                        if (darkBorder == -1) {
                            image.setPixelRGBA(x, y, 0);
                        } else if (FastColor.ABGR32.alpha(darkBorder) == 0) {
                            image.setPixelRGBA(x, y, logImage.getPixelRGBA(x, y));
                        } else {
                            image.setPixelRGBA(x, y, dark.value());
                        }
                    });
                    addTexture(textureRes, newImage);
                    newImage.close();
                } catch (Exception ex) {
                    ImmersiveNature.LOGGER.error("Failed to find log texture for bark {}", type, ex);
                }
            });
        } catch (Exception e) {
            ImmersiveNature.LOGGER.error("Could not generate any Bark texture : ", e);
        }
    }

    // ---------------------------------------------------------------------------------------------------- names

    /** names of the leaf piles and barks of other mods' trees, e.g. "Fir Bark" (ClientLanguageMixin) */
    public static void addTranslations(Map<String, String> lang) {
        if (!BlockTypes.isReady()) return;
        // type names, unless a language file names them
        for (WoodType type : BlockTypes.WOOD.getValues()) lang.computeIfAbsent(type.getTranslationKey(), k -> type.getReadableName());
        for (LeavesType type : BlockTypes.LEAVES.getValues()) lang.computeIfAbsent(type.getTranslationKey(), k -> type.getReadableName());
        ModItems.BARK.forEach((type, bark) -> addDynamicEntry(lang, "item.immersive_nature.bark", type, bark.getDescriptionId(), true));
        ModBlocks.LEAF_PILES.forEach((type, leaf) -> addDynamicEntry(lang, "block.immersive_nature.leaf_pile", type, leaf.getDescriptionId(), false));
    }

    private static void addDynamicEntry(Map<String, String> lang, String key, BlockType type, String entryKey, boolean logMissing) {
        String base = lang.get(key);
        if (base != null) {
            String typeName = lang.get(type.getTranslationKey());
            if (typeName != null) {
                lang.computeIfAbsent(entryKey, k -> String.format(base, typeName));
            } else if (logMissing) {
                ImmersiveNature.LOGGER.error("Could not find translation line for typeName: {}", type.getTranslationKey());
            }
        } else if (logMissing) {
            ImmersiveNature.LOGGER.error("Could not find translation line for base: {}", key);
        }
    }

    // ---------------------------------------------------------------------------------------------------- helpers

    /**
     * Hand-drawn leaf pile textures for leaves from other mods: assets/immersive_nature/textures/block/(mod id)/
     * light_(type)_leaves.png, medium_(type)_leaves.png and heavy_(type)_leaves.png (for example
     * biomesoplenty/medium_red_maple_leaves.png). Missing ones fall back to the generated textures. A picture named
     * like one of them with _overlay at the end (light_flowering_oak_leaves_overlay.png) is drawn over that stage
     * without the colour of the leaves, for parts that keep their own colour, like flowers.
     */
    @Nullable
    private ResourceLocation handDrawnLeafPile(ResourceManager manager, LeavesType type, String kind) {
        return handDrawnLeafPile(manager, type, kind, "");
    }

    @Nullable
    private ResourceLocation handDrawnLeafPile(ResourceManager manager, LeavesType type, String kind, String suffix) {
        ResourceLocation res = ImmersiveNature.res("block/" + type.getNamespace() + "/" + kind + "_" + type.getTypeName() + "_leaves" + suffix);
        return alreadyHasTexture(manager, res) ? res : null;
    }

    private void addLeafPilesModel(Resource resource, String templatePath, String id, ResourceLocation light, ResourceLocation medium,
                                   @Nullable ResourceLocation heavy, Map<String, ResourceLocation> overlays) throws Exception {
        String string = read(resource);
        String stage = string.contains("immersive_nature:block/heavy_oak_leaves") ? "heavy"
                : string.contains("immersive_nature:block/medium_oak_leaves") ? "medium" : "light";
        string = string.replace("immersive_nature:block/light_oak_leaves", light.toString());
        string = string.replace("immersive_nature:block/medium_oak_leaves", medium.toString());
        string = string.replace("immersive_nature:block/heavy_oak_leaves",
                heavy != null ? heavy.toString() : "immersive_nature:block/" + id.replace("/", "/heavy_"));
        ResourceLocation overlay = overlays.get(stage);
        if (overlay != null) string = withOverlay(string, overlay);
        pack.addBytes(ImmersiveNature.res(templatePath.replace("oak_leaf_pile", id)), string.getBytes(StandardCharsets.UTF_8));
    }

    /** the model with an untinted copy of its faces drawn over them, showing the overlay texture */
    private static String withOverlay(String model, ResourceLocation overlay) {
        JsonObject json = GsonHelper.parse(model);
        GsonHelper.getAsJsonObject(json, "textures").addProperty("overlay", overlay.toString());
        JsonArray elements = GsonHelper.getAsJsonArray(json, "elements");
        JsonArray copies = new JsonArray();
        for (JsonElement element : elements) {
            JsonObject copy = element.getAsJsonObject().deepCopy();
            for (Map.Entry<String, JsonElement> face : GsonHelper.getAsJsonObject(copy, "faces").entrySet()) {
                JsonObject f = face.getValue().getAsJsonObject();
                f.addProperty("texture", "#overlay");
                f.remove("tintindex");
            }
            copies.add(copy);
        }
        elements.addAll(copies);
        return json.toString();
    }

    /** a copy of an asset with a word replaced in its name (last part of the path) and in its text, unless a pack has one */
    private void addSimilarJsonResource(ResourceManager manager, @Nullable Resource resource, String templatePath, String keyword, String replaceWith) throws Exception {
        if (resource == null) throw new NoSuchElementException(templatePath);
        String[] partial = templatePath.split("/");
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < partial.length; i++) {
            if (i != 0) builder.append("/");
            builder.append(i == partial.length - 1 ? partial[i].replace(keyword, replaceWith) : partial[i]);
        }
        ResourceLocation newRes = ImmersiveNature.res(builder.toString());
        if (!alreadyHasAsset(manager, newRes)) {
            pack.addBytes(newRes, read(resource).replace(keyword, replaceWith).getBytes(StandardCharsets.UTF_8));
        }
    }

    private void addTexture(ResourceLocation textureRes, Texture image) throws Exception {
        ResourceLocation path = textureRes.withPath("textures/" + textureRes.getPath() + ".png");
        pack.addBytes(path, image.getImage().asByteArray());
        if (image.mcmeta() != null) {
            pack.addBytes(path.withPath(path.getPath() + ".mcmeta"), image.mcmeta());
        }
    }

    /** a pack other than this one already has this asset (full path, e.g. immersive_nature:models/item/x.json) */
    private boolean alreadyHasAsset(ResourceManager manager, ResourceLocation res) {
        return manager.getResource(res).filter(r -> !r.sourcePackId().equals(pack.packId())).isPresent();
    }

    private boolean alreadyHasTexture(ResourceManager manager, ResourceLocation res) {
        return alreadyHasAsset(manager, res.withPath("textures/" + res.getPath() + ".png"));
    }

    /** removes the holes of a leaves texture, unless all of it is one color already */
    private static void makeOpaqueIfNotPlain(Texture texture, int color) {
        var image = texture.getImage();
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                int pixel = image.getPixelRGBA(x, y);
                if (pixel >>> 24 != 0 && pixel != color) {
                    texture.makeOpaque(color);
                    return;
                }
            }
        }
    }

    @Nullable
    private static Resource getOrLog(ResourceManager manager, ResourceLocation location) {
        var resource = manager.getResource(location);
        if (resource.isEmpty()) ImmersiveNature.LOGGER.error("Could not find resource {}", location);
        return resource.orElse(null);
    }

    private static String read(Resource resource) throws Exception {
        try (InputStream in = resource.open()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** the texture of a leaves block that looks like plain leaves (not snowy, not an overlay), else any */
    private static ResourceLocation findLeafTexture(ResourceManager manager, Block block) throws FileNotFoundException {
        ResourceLocation found = null;
        try {
            found = findFirstBlockTextureLocation(manager, block, LOOKS_LIKE_LEAF_TEXTURE);
            if (textureExists(manager, found)) return found;
        } catch (Throwable ignored) {
        }
        try {
            ResourceLocation other = findFirstBlockTextureLocation(manager, block, Predicate.not(LOOKS_LIKE_LEAF_TEXTURE));
            if (textureExists(manager, other)) return other;
        } catch (Throwable ignored) {
        }
        return found != null ? found : findFirstBlockTextureLocation(manager, block, LOOKS_LIKE_LEAF_TEXTURE);
    }

    private static boolean textureExists(ResourceManager manager, @Nullable ResourceLocation texture) {
        if (texture == null) return false;
        try {
            return manager.getResource(new ResourceLocation(texture.getNamespace(), "textures/" + texture.getPath() + ".png")).isPresent();
        } catch (Throwable e) {
            return true;
        }
    }

    // ------------------------------------------------- texture of a block (from Moonlight Lib's RPUtils, GPL-3.0)

    /** the first texture of the block's models that matches the predicate */
    public static ResourceLocation findFirstBlockTextureLocation(ResourceManager manager, Block block, Predicate<String> texturePredicate) throws FileNotFoundException {
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(block);
        var blockState = manager.getResource(blockId.withPath("blockstates/" + blockId.getPath() + ".json"));
        try (var bsStream = blockState.orElseThrow().open()) {
            JsonElement bsElement = deserializeJson(bsStream);
            Set<String> models = findAllResourcesInJsonRecursive(bsElement.getAsJsonObject(), s -> s.equals("model"));
            for (var modelPath : models) {
                for (var t : findAllTexturesInModelRecursive(manager, modelPath)) {
                    if (texturePredicate.test(t)) return new ResourceLocation(t);
                }
            }
        } catch (Exception ignored) {
        }
        // no texture in the models: try to guess where it is
        for (var t : guessBlockTextureLocation(blockId, block)) {
            if (texturePredicate.test(t)) return new ResourceLocation(t);
        }
        throw new FileNotFoundException("Could not find any texture associated to the given block " + blockId);
    }

    private static List<String> guessBlockTextureLocation(ResourceLocation id, Block block) {
        String name = id.getPath();
        List<String> textures = new ArrayList<>();
        WoodType w = BlockTypes.WOOD.getBlockTypeOf(block);
        if (w != null) {
            String key = w.getChildKey(block);
            if (Objects.equals(key, "log") || Objects.equals(key, "stripped_log")) {
                textures.add(id.getNamespace() + ":block/" + name + "_top");
                textures.add(id.getNamespace() + ":block/" + name + "_side");
            }
        }
        textures.add(id.getNamespace() + ":block/" + name);
        return textures;
    }

    private static List<String> findAllTexturesInModelRecursive(ResourceManager manager, String modelPath) throws Exception {
        JsonObject modelElement;
        ResourceLocation model = new ResourceLocation(modelPath);
        try (var modelStream = manager.getResource(model.withPath("models/" + model.getPath() + ".json")).get().open()) {
            modelElement = deserializeJson(modelStream).getAsJsonObject();
        } catch (Exception e) {
            throw new Exception("Failed to parse model at " + modelPath);
        }
        var textures = new ArrayList<>(findAllResourcesInJsonRecursive(modelElement.getAsJsonObject("textures"), s -> true));
        if (textures.isEmpty() && modelElement.has("parent")) {
            textures.addAll(findAllTexturesInModelRecursive(manager, modelElement.get("parent").getAsString()));
        }
        return textures;
    }

    private static Set<String> findAllResourcesInJsonRecursive(JsonElement element, Predicate<String> filter) {
        if (element instanceof JsonArray array) {
            Set<String> list = new HashSet<>();
            array.forEach(e -> list.addAll(findAllResourcesInJsonRecursive(e, filter)));
            return list;
        } else if (element instanceof JsonObject json) {
            Set<String> list = new HashSet<>();
            for (var c : json.entrySet()) {
                if (c.getValue().isJsonPrimitive() && !filter.test(c.getKey())) continue;
                list.addAll(findAllResourcesInJsonRecursive(c.getValue(), filter));
            }
            return list;
        } else {
            return Set.of(element.getAsString());
        }
    }

    private static JsonObject deserializeJson(InputStream stream) {
        return GsonHelper.parse(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }
}
