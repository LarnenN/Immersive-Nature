package com.immersive_nature.blocks.soil_types;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

public class SandyDirtBlock extends FallingBlock {
    public SandyDirtBlock(Properties properties) {
        super(properties);
    }

    public int getDustColor(BlockState state, BlockGetter level, BlockPos pos) {
        return 0xd3b893;
    }
}
