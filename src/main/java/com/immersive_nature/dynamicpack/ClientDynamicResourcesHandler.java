package com.immersive_nature.dynamicpack;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModItems;
import com.immersive_nature.trees.Leaves;
import com.immersive_nature.trees.Tree;
import com.immersive_nature.trees.Trees;
import com.immersive_nature.trees.Wood;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * How the leaf piles and barks of other mods' trees look and what they are called: block states, models, pictures drawn
 * from the textures of the leaves and logs, and names. Made again whenever the game reloads its resources, right before
 * it reads models and textures (ReloadableResourceManagerMixin), so that resource packs count.
 */
public final class ClientDynamicResourcesHandler {

    private static final DynamicPack PACK = new DynamicPack(DynamicPack.ID, PackType.CLIENT_RESOURCES, null);

    private static final int[] HEIGHTS = {1, 2, 4, 6, 8, 10, 12, 14, 16};
    private static final String[] STAGES = {"light", "medium", "heavy"};
    private static final String PILE = "oak_leaf_pile", BARK = "oak_bark";

    private final ResourceManager packs;
    /** Files of the mod for the oak that are copied for every other tree. */
    private final Map<String, String> oakFiles = new HashMap<>();

    private ClientDynamicResourcesHandler(ResourceManager packs) {
        this.packs = packs;
    }

    public static void register(IEventBus modBus) {
        PACK.register(modBus);
    }

    /** The game has opened these packs and is about to read them. */
    public static void onReload(ResourceManager packs) {
        // when the first loading screen comes the trees are not found yet; some mods open a few packs only for themselves
        if (!Trees.areFound() || packs.getResource(ImmersiveNature.res("blockstates/oak_leaf_pile.json")).isEmpty()) return;
        long start = System.nanoTime();
        PACK.clear();
        var maker = new ClientDynamicResourcesHandler(packs);
        ModBlocks.LEAF_PILES.keySet().forEach(leaves -> maker.make(leaves, maker::makeLeafPile));
        ModItems.BARK.keySet().forEach(wood -> maker.make(wood, maker::makeBark));
        ImmersiveNature.LOGGER.info("Made the models and pictures of the leaf piles and barks in {} ms", (System.nanoTime() - start) / 1_000_000);
    }

    private interface Maker<T extends Tree> {
        void make(T tree) throws IOException;
    }

    /** Odd files of one mod must not spoil the trees of the others. The trees of Minecraft have files in the mod. */
    private <T extends Tree> void make(T tree, Maker<T> maker) {
        if (tree.isVanilla()) return;
        try {
            maker.make(tree);
        } catch (IOException | RuntimeException e) {
            ImmersiveNature.LOGGER.error("Could not make the leaf pile or bark of {} look right", tree.id(), e);
        }
    }

    // ------------------------------------------------------------------------------------------------------ leaf piles

    private void makeLeafPile(Leaves leaves) throws IOException {
        String name = leaves.nameOf("leaf_pile");
        copy("blockstates/oak_leaf_pile.json", PILE, name);
        copy("models/item/oak_leaf_pile.json", PILE, name);

        ResourceLocation texture = textureOf(leaves.block());
        if (texture == null) {
            ImmersiveNature.LOGGER.warn("Found no texture of {}: their leaf pile looks like oak leaves", leaves.block());
            texture = new ResourceLocation("block/oak_leaves");
        }
        for (int height : HEIGHTS) {
            String file = "models/block/leaf_piles/oak_leaf_pile_height" + height + ".json", model = oakFile(file);
            for (String stage : STAGES) {
                String oak = "immersive_nature:block/" + stage + "_oak_leaves";
                if (!model.contains(oak)) continue;
                ResourceLocation drawn = drawn(leaves, stage + "_%s_leaves");
                if (drawn == null) drawn = stage.equals("heavy") ? withoutHoles(leaves, texture) : texture;
                model = model.replace(oak, drawn.toString());
                ResourceLocation overlay = drawn(leaves, stage + "_%s_leaves_overlay");
                if (overlay != null) model = withOverlay(model, overlay);
            }
            PACK.put(ImmersiveNature.res(file.replace(PILE, name)), model);
        }
    }

    /**
     * A picture for this tree in the mod or in a resource pack: assets/immersive_nature/textures/block/(mod)/
     * light_(tree)_leaves.png, medium_... and heavy_..., for example biomesoplenty/medium_red_maple_leaves.png. Without
     * them the texture of the leaves is used. One with _overlay at the end (light_flowering_oak_leaves_overlay.png) lies
     * over the pile and does not take the color of the leaves: for flowers.
     */
    @Nullable
    private ResourceLocation drawn(Leaves leaves, String name) {
        ResourceLocation picture = ImmersiveNature.res("block/" + leaves.id().getNamespace() + '/' + name.formatted(leaves.id().getPath()));
        return isInOtherPack(png(picture)) ? picture : null;
    }

    /** The texture of the leaves with their holes closed, for thick piles. */
    private ResourceLocation withoutHoles(Leaves leaves, ResourceLocation texture) {
        ResourceLocation made = ImmersiveNature.res("block/" + leaves.id().getNamespace() + "/heavy_" + leaves.id().getPath() + "_leaf_pile");
        if (has(png(made))) return made; // the models of several heights use it
        try (NativeImage picture = open(texture)) {
            TreePictures.closeHoles(picture);
            PACK.put(png(made), picture.asByteArray());
            // leaves that move
            ResourceLocation frames = png(texture).withSuffix(".mcmeta");
            if (has(frames)) PACK.put(png(made).withSuffix(".mcmeta"), bytes(frames));
            return made;
        } catch (IOException | RuntimeException e) {
            ImmersiveNature.LOGGER.warn("Could not close the holes of {}: {}", texture, e.toString());
            return texture;
        }
    }

    /** The model with every face drawn a second time, with the overlay and without color. */
    private static String withOverlay(String model, ResourceLocation overlay) {
        JsonObject json = GsonHelper.parse(model);
        if (!json.has("elements")) return model; // a resource pack has another model for the piles
        json.getAsJsonObject("textures").addProperty("overlay", overlay.toString());
        JsonArray elements = json.getAsJsonArray("elements"), above = elements.deepCopy();
        above.forEach(element -> element.getAsJsonObject().getAsJsonObject("faces").asMap().values().forEach(face -> {
            face.getAsJsonObject().addProperty("texture", "#overlay");
            face.getAsJsonObject().remove("tintindex");
        }));
        elements.addAll(above);
        return json.toString();
    }

    // ----------------------------------------------------------------------------------------------------------- barks

    private void makeBark(Wood wood) throws IOException {
        String name = wood.nameOf(wood.barkName());
        copy("models/item/oak_bark.json", BARK, name);
        ResourceLocation made = png(ImmersiveNature.res("item/" + name));
        if (isInOtherPack(made)) return;
        ResourceLocation side = BlockTextures.of(packs, wood.log()).stream().filter(t -> !t.getPath().contains("top")).findFirst()
                .orElse(new ResourceLocation("block/oak_log"));
        try (NativeImage template = open(ImmersiveNature.res("item/bark_template")); NativeImage log = open(side);
             NativeImage bark = TreePictures.bark(template, log)) {
            PACK.put(made, bark.asByteArray());
        } catch (IOException | RuntimeException e) {
            ImmersiveNature.LOGGER.warn("Found no good picture of {}, its bark looks like oak bark: {}", wood.log(), e.toString());
            PACK.put(made, bytes(png(ImmersiveNature.res("item/oak_bark"))));
        }
    }

    // ----------------------------------------------------------------------------------------------------------- names

    /** Names for the trees of other mods, "Fir Bark", unless a language file has one (ClientLanguageMixin). */
    public static void addNames(Map<String, String> language) {
        if (!Trees.areFound()) return;
        String pile = language.get("block.immersive_nature.leaf_pile"), bark = language.get("item.immersive_nature.bark");
        if (pile != null) ModBlocks.LEAF_PILES.forEach((leaves, block) ->
                language.putIfAbsent(block.getDescriptionId(), pile.formatted(leaves.title("leaves_type", language))));
        if (bark != null) ModItems.BARK.forEach((wood, item) ->
                language.putIfAbsent(item.getDescriptionId(), bark.formatted(wood.title("wood_type", language))));
    }

    // ----------------------------------------------------------------------------------------------------------- files

    /** The texture of leaves. Snowy leaves and pictures drawn over the leaves are only taken if there is no other. */
    @Nullable
    private ResourceLocation textureOf(Block leaves) {
        ResourceLocation other = null;
        for (ResourceLocation texture : BlockTextures.of(packs, leaves)) {
            if (!has(png(texture))) continue;
            if (!StringUtils.containsAny(texture.getPath(), "_bushy", "_snow", "_overlay")) return texture;
            if (other == null) other = texture;
        }
        return other;
    }

    /** The oak's file for another tree. A resource pack may bring its own. */
    private void copy(String file, String oak, String name) throws IOException {
        ResourceLocation copy = ImmersiveNature.res(file.replace(oak, name));
        if (!isInOtherPack(copy)) PACK.put(copy, oakFile(file).replace(oak, name));
    }

    private String oakFile(String file) throws IOException {
        String text = oakFiles.get(file);
        if (text == null) oakFiles.put(file, text = new String(bytes(ImmersiveNature.res(file)), StandardCharsets.UTF_8));
        return text;
    }

    private static ResourceLocation png(ResourceLocation texture) {
        return texture.withPath("textures/" + texture.getPath() + ".png");
    }

    private NativeImage open(ResourceLocation texture) throws IOException {
        try (InputStream in = packs.open(png(texture))) {
            return NativeImage.read(in);
        }
    }

    private byte[] bytes(ResourceLocation file) throws IOException {
        try (InputStream in = packs.open(file)) {
            return IOUtils.toByteArray(in);
        }
    }

    private boolean has(ResourceLocation file) {
        return packs.getResource(file).isPresent();
    }

    private boolean isInOtherPack(ResourceLocation file) {
        return packs.getResource(file).filter(found -> !found.sourcePackId().equals(PACK.packId())).isPresent();
    }
}
