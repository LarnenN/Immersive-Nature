package com.immersive_nature.blocks.stone;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The same while moss may still grow on it or cracks may come. */
public class WeatheringStoneWallBlock extends StoneWallBlock {

    public WeatheringStoneWallBlock(Kind kind, Properties settings) {
        super(kind, settings);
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

    // walls know their shapes only for the first value of other properties

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return super.getShape(state.setValue(WEATHERING, Weathering.FALSE), level, pos, context);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return super.getCollisionShape(state.setValue(WEATHERING, Weathering.FALSE), level, pos, context);
    }
}
