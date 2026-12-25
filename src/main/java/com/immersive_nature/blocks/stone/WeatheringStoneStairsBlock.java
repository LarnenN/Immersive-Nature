package com.immersive_nature.blocks.stone;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** The same while moss may still grow on it or cracks may come. */
public class WeatheringStoneStairsBlock extends StoneStairsBlock {

    public WeatheringStoneStairsBlock(Kind kind, Supplier<Block> base, Properties settings) {
        super(kind, base, settings);
        this.registerDefaultState(this.defaultBlockState().setValue(WEATHERING, Weathering.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WEATHERING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return placed(super.getStateForPlacement(context), context);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos neighbor, boolean isMoving) {
        lookAround(state, level, pos);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        weather(state, level, pos, random);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tellStonesAround(level, pos);
    }
}
