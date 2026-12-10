// Block sets (wood and leaves of every mod) ported from Moonlight Lib by MehVahdJukaar
// (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0. Trimmed to what Immersive Nature uses.
package com.immersive_nature.lib;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.immersive_nature.ImmersiveNature;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * A kind of wood or leaves found in the game (from Minecraft or any mod), with its blocks ("children"):
 * for wood the planks, log, wood, stripped log... See {@link BlockTypes}.
 */
public abstract class BlockType {

    private final BiMap<String, Object> children = HashBiMap.create();
    public final ResourceLocation id;

    protected BlockType(ResourceLocation id) {
        this.id = id;
    }

    public ResourceLocation getId() {
        return id;
    }

    public String getTypeName() {
        String path = id.getPath();
        if (path.contains("/")) {
            return path.substring(path.lastIndexOf("/") + 1);
        }
        return path;
    }

    public String getNamespace() {
        return id.getNamespace();
    }

    public boolean isVanilla() {
        return this.getNamespace().equals("minecraft");
    }

    @Override
    public String toString() {
        return this.id.toString();
    }

    public abstract String getTranslationKey();

    public String getReadableName() {
        return readableName(this.getTypeName());
    }

    public static String readableName(String name) {
        return Arrays.stream(name.replace(":", "_").split("_"))
                .map(StringUtils::capitalize).collect(Collectors.joining(" "));
    }

    /** "oak_leaf_pile" for Minecraft's oak, "biomesoplenty/fir_leaf_pile" for a type of another mod */
    public String getVariantId(String baseName) {
        String namespace = this.isVanilla() ? "" : this.getNamespace() + "/";
        if (baseName.contains("%s")) return namespace + String.format(baseName, this.getTypeName());
        else return namespace + baseName + "_" + this.getTypeName();
    }

    public String getVariantId(String baseName, boolean prefix) {
        return getVariantId(prefix ? baseName + "_%s" : "%s_" + baseName);
    }

    @Nullable
    protected <V> V findRelatedEntry(String after, Registry<V> reg) {
        ResourceLocation[] targets = {
                new ResourceLocation(id.getNamespace(), id.getPath() + "_" + after),
                new ResourceLocation(id.getNamespace(), after + "_" + id.getPath()),
        };
        return findFirstInRegistry(reg, targets);
    }

    @Nullable
    public Item getItemOfThis(String key) {
        var v = this.getChild(key);
        return v instanceof ItemLike i ? i.asItem() : null;
    }

    @Nullable
    public Block getBlockOfThis(String key) {
        var v = this.getChild(key);
        if (v instanceof BlockItem bi) return bi.getBlock();
        return v instanceof Block b ? b : null;
    }

    @Nullable
    public Object getChild(String key) {
        return this.children.get(key);
    }

    public void addChild(String genericName, @Nullable Object obj) {
        if (obj == Items.AIR || obj == Blocks.AIR) {
            throw new IllegalStateException("Tried to add air block/item to Block Type. Key " + genericName);
        }
        if (obj != null) {
            try {
                this.children.put(genericName, obj);
                BlockTypes.registryOf(this).mapObjectToType(obj, this);
            } catch (Exception e) {
                ImmersiveNature.LOGGER.error("Failed to add block type child: value already present. Key {}, Object {}, BlockType {}", genericName, obj, this);
            }
        }
    }

    @Nullable
    public String getChildKey(Object child) {
        return children.inverse().get(child);
    }

    protected abstract void initializeChildrenBlocks();

    protected abstract void initializeChildrenItems();

    @Nullable
    public static <T> T findFirstInRegistry(Registry<T> registry, ResourceLocation... ids) {
        for (ResourceLocation r : ids) {
            var optional = registry.getOptional(r);
            if (optional.isPresent()) return optional.get();
        }
        return null;
    }

    public static ResourceLocation idWithOptionalNamespace(String id, String namespace) {
        return id.contains(":") ? new ResourceLocation(id) : new ResourceLocation(namespace, id);
    }
}
