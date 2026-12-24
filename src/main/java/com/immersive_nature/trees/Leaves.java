package com.immersive_nature.trees;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/** The leaves of a tree. Every kind of leaves gets a leaf pile. */
public record Leaves(ResourceLocation id, Block block) implements Tree {
}
