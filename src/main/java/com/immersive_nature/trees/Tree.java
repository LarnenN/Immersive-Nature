package com.immersive_nature.trees;

import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.StringUtils;

import java.util.Map;

/** A kind of tree, of Minecraft or of another mod. Its id is its name, like minecraft:oak or biomesoplenty:fir. */
public interface Tree {

    ResourceLocation id();

    default boolean isVanilla() {
        return id().getNamespace().equals("minecraft");
    }

    /** What a thing made for this tree is called: oak_bark, for the trees of other mods biomesoplenty/fir_bark. */
    default String nameOf(String thing) {
        String name = id().getPath() + '_' + thing;
        return isVanilla() ? name : id().getNamespace() + '/' + name;
    }

    /** The tree in the names players read: from the language files (leaves_type.biomesoplenty.fir) or "Fir" made of the id. */
    default String title(String kind, Map<String, String> language) {
        String written = language.get(kind + '.' + id().getNamespace() + '.' + id().getPath());
        if (written != null) return written;
        StringBuilder title = new StringBuilder();
        for (String word : id().getPath().split("_")) title.append(title.isEmpty() ? "" : " ").append(StringUtils.capitalize(word));
        return title.toString();
    }
}
