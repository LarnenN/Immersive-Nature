package com.immersive_nature.blocks;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;

import java.util.function.Supplier;

/** Stairs made from a block that may be registered later (Forge's state supplier). */
public class ModStairBlock extends StairBlock {

    public ModStairBlock(Supplier<? extends Block> baseBlock, Properties settings) {
        super(() -> baseBlock.get().defaultBlockState(), settings);
    }
}
