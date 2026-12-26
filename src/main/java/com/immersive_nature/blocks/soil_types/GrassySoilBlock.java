package com.immersive_nature.blocks.soil_types;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/**
 * A grassy soil: the grass dies back to its bare soil where grass can't live (as on a grass block). Grassy silt: silt.
 */
public class GrassySoilBlock extends BaseSoilBlock {
    private final Supplier<? extends Block> bare;

    public GrassySoilBlock(Properties properties, Supplier<? extends Block> bare) {
        super(properties);
        this.bare = bare;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canBeGrass(state, level, pos)) {
            level.setBlockAndUpdate(pos, this.bare.get().defaultBlockState());
        }
        super.randomTick(state, level, pos, random);
    }
}
