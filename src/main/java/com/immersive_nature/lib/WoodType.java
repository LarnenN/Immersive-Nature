// Ported from Moonlight Lib by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
package com.immersive_nature.lib;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.block.Block;

import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * A wood of Minecraft or of any mod: its planks and log, and the blocks found next to them (wood, stripped log...).
 */
public class WoodType extends BlockType {

    public final Block planks;
    public final Block log;

    public WoodType(ResourceLocation id, Block baseBlock, Block logBlock) {
        super(id);
        this.planks = baseBlock;
        this.log = logBlock;
    }

    /** nether woods (crimson, warped) and the like don't burn: their bark is called scales */
    public boolean canBurn() {
        return this.planks.defaultBlockState().ignitedByLava();
    }

    @Override
    public String getTranslationKey() {
        return "wood_type." + this.getNamespace() + "." + this.getTypeName();
    }

    @Override
    protected void initializeChildrenBlocks() {
        this.addChild("planks", this.planks);
        this.addChild("log", this.log);
        this.addChild("leaves", this.findRelatedEntry("leaves", BuiltInRegistries.BLOCK));
        this.addChild("wood", this.findLogRelatedBlock("", "wood", "hyphae", "bark"));
        this.addChild("stripped_log", this.findStrippedLog("log", "stem", "stalk"));
        this.addChild("stripped_wood", this.findStrippedLog("wood", "hyphae", "bark"));
    }

    @Override
    protected void initializeChildrenItems() {
    }

    @Nullable
    protected Block findStrippedLog(String... possibleNames) {
        for (var v : possibleNames) {
            var b = this.getBlockOfThis(v);
            if (b == null) continue;
            var strippedState = AxeItem.getAxeStrippingState(b.defaultBlockState());
            Block stripped = strippedState == null ? null : strippedState.getBlock();
            if (stripped != null && stripped != b) {
                return stripped;
            }
        }
        return findLogRelatedBlock("stripped", possibleNames);
    }

    @Nullable
    protected Block findLogRelatedBlock(String prefix, String... possibleSuffix) {
        for (var n : possibleSuffix) {
            var b = findWithPrefix(prefix, n);
            if (b != null) return b;
        }
        return null;
    }

    @Nullable
    protected Block findWithPrefix(String prefix, String suffix) {
        String prefix_ = prefix.isEmpty() ? "" : prefix + "_";
        String logName = BuiltInRegistries.BLOCK.getKey(this.log).getPath();
        String path = id.getPath();
        String namespace = id.getNamespace();
        if (namespace.matches("tfc|afc")) {
            var o = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(namespace, "wood/" + prefix_ + suffix + "/" + path));
            if (o.isPresent()) return o.get();
        }
        Set<ResourceLocation> targets = new HashSet<>();
        Collections.addAll(targets,
                new ResourceLocation(namespace, path + "_" + prefix_ + suffix),
                new ResourceLocation(namespace, prefix_ + path + "_" + suffix),
                new ResourceLocation(namespace, logName + "_" + prefix_ + suffix),
                new ResourceLocation(namespace, prefix_ + logName + "_" + suffix)
        );
        // for things like grimwood_wood -> grimwood
        if (path.endsWith(suffix)) {
            targets.add(new ResourceLocation(namespace, prefix_ + path));
        }
        return findFirstInRegistry(BuiltInRegistries.BLOCK, targets.toArray(new ResourceLocation[0]));
    }

    static ResourceLocation[] knownIdConventions(ResourceLocation id, String... suffixKeyword) {
        List<ResourceLocation> resources = new ArrayList<>();
        for (String keyword : suffixKeyword) {
            resources.add(new ResourceLocation(id.getNamespace(), id.getPath() + "_" + keyword));
            resources.add(new ResourceLocation(id.getNamespace(), keyword + "_" + id.getPath()));
        }
        return resources.toArray(new ResourceLocation[0]);
    }

    @Nullable
    static Block findLog(ResourceLocation id) {
        return findFirstInRegistry(BuiltInRegistries.BLOCK, knownIdConventions(id, "log", "stem", "stalk", "hyphae"));
    }

    @Nullable
    static Block findPlanks(ResourceLocation id) {
        return findFirstInRegistry(BuiltInRegistries.BLOCK, knownIdConventions(id, "planks", "plank"));
    }
}
