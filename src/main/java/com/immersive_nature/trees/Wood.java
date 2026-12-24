package com.immersive_nature.trees;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * The wood of a tree. Every wood an axe can strip gets a bark.
 *
 * @param wood         the block with bark on all sides
 * @param strippedLog  what an axe makes of the log
 * @param strippedWood what an axe makes of the wood
 * @param burns        false for the woods of the Nether: their bark is called scales and is no fuel
 */
public record Wood(ResourceLocation id, Block log, @Nullable Block wood, @Nullable Block strippedLog,
                   @Nullable Block strippedWood, boolean burns) implements Tree {

    public boolean hasBark() {
        return strippedLog != null || strippedWood != null;
    }

    public String barkName() {
        return burns ? "bark" : "scales";
    }

    /** What an axe makes of this block of the tree. */
    @Nullable
    public Block strip(Block block) {
        return block == log ? strippedLog : block == wood ? strippedWood : null;
    }

    /** The block this stripped one was before the axe. */
    @Nullable
    public Block unstrip(Block block) {
        return block == strippedLog ? log : block == strippedWood ? wood : null;
    }
}
