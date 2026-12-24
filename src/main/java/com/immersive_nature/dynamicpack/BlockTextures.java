package com.immersive_nature.dynamicpack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Which textures a block shows: read from its blockstate file and its models, the way the resource packs have them. */
final class BlockTextures {

    /** The parts of a model that show the cut or upper side of a log, not its bark. */
    private static final Set<String> ENDS = Set.of("end", "top", "bottom", "up", "down");

    private final ResourceManager packs;
    private final Set<String> textures = new LinkedHashSet<>();
    /** Files that were read: a second time they say nothing new, and a model that is its own parent never ends. */
    private final Set<ResourceLocation> read = new HashSet<>();

    private BlockTextures(ResourceManager packs) {
        this.packs = packs;
    }

    /** All textures of the block's models, those of the ends of a log after the others of the same model. */
    static List<ResourceLocation> of(ResourceManager packs, Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        BlockTextures found = new BlockTextures(packs);
        // some blocks have several models (magic_leaves, magic_leaves_alt). The order of this set is odd but always the
        // same, so that a leaf pile keeps the picture it has had since the first version
        Set<String> models = new HashSet<>();
        findModels(found.read(id, "blockstates/"), models);
        models.forEach(model -> found.addTexturesOf(found.read(new ResourceLocation(model), "models/")));
        // no texture there: the block is drawn in some other way, its texture is most likely called like it
        if (found.textures.isEmpty()) found.textures.add(id.withPrefix("block/").toString());
        // "#side" stands for another texture of the same model
        return found.textures.stream().map(ResourceLocation::tryParse).filter(Objects::nonNull).toList();
    }

    /** Every "model" of a blockstate file, in variants and multipart cases. */
    private static void findModels(@Nullable JsonElement json, Set<String> models) {
        if (json == null) return;
        if (json.isJsonArray()) json.getAsJsonArray().forEach(part -> findModels(part, models));
        if (json.isJsonObject()) json.getAsJsonObject().asMap().forEach((name, value) -> {
            if (name.equals("model")) models.add(value.getAsString());
            else findModels(value, models);
        });
    }

    /** The textures a model names; if it names none, those of the models it is made of or of its parent. */
    private void addTexturesOf(@Nullable JsonObject model) {
        if (model == null) return;
        int before = textures.size();
        JsonObject own = GsonHelper.getAsJsonObject(model, "textures", new JsonObject());
        for (boolean ends : new boolean[]{false, true}) {
            own.asMap().forEach((part, texture) -> {
                if (ENDS.contains(part) == ends) textures.add(texture.getAsString());
            });
        }
        if (own.size() > 0) return;
        GsonHelper.getAsJsonObject(model, "children", new JsonObject()).asMap().values()
                .forEach(child -> addTexturesOf(child.getAsJsonObject()));
        if (textures.size() == before && model.has("parent")) {
            addTexturesOf(read(new ResourceLocation(GsonHelper.getAsString(model, "parent")), "models/"));
        }
    }

    @Nullable
    private JsonObject read(ResourceLocation name, String folder) {
        ResourceLocation path = name.withPath(folder + name.getPath() + ".json");
        var file = read.add(path) ? packs.getResource(path) : Optional.<Resource>empty();
        if (file.isEmpty()) return null;
        try (Reader reader = file.get().openAsReader()) {
            return GsonHelper.parse(reader);
        } catch (IOException | RuntimeException e) {
            return null; // the game itself reports broken files
        }
    }
}
