package com.immersive_nature.blocks.soil_types;

import net.minecraft.world.item.ItemStack;
import com.immersive_nature.blocks.KeepsFluid;
import com.immersive_nature.reg.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class EarthenClayBlockGrassy extends BaseSoilBlock implements SimpleWaterloggedBlock, KeepsFluid {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public EarthenClayBlockGrassy(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(WATERLOGGED, false).setValue(SNOWY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(WATERLOGGED).add(SNOWY);
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
        boolean bl = fluidState.getType() == Fluids.WATER;
        return super.getStateForPlacement(context).setValue(WATERLOGGED, bl);
    }

    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos currentPos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, currentPos, neighborPos);
    }

    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            if (random.nextInt(25) == 1) {
                com.immersive_nature.util.ParticleUtil.dripFromBelow(level, pos, random);
            }
        }
    }

    @Override
    public void randomTick(BlockState blockState, ServerLevel serverLevel, BlockPos pos, RandomSource random) {
        if (!canBeGrass(blockState, serverLevel, pos)) {
            // the grass dies, the clay keeps its water
            serverLevel.setBlockAndUpdate(pos, ModBlocks.EARTHEN_CLAY.get().withPropertiesOf(blockState));
            return;
        }
        EarthenClayBlock.wetOrDry(blockState, serverLevel, pos);
        super.randomTick(blockState, serverLevel, pos, random);
    }

    @Override
    public int levelsInside() {
        return EarthenClayBlock.waterLevels();
    }

    @Override
    public ItemStack pickupBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        return levelsInside() == 0 || SimpleWaterloggedBlock.super.pickupBlock(level, pos, state).isEmpty() ? ItemStack.EMPTY : EarthenClayBlock.bucketOfWater();
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        InteractionResult tilled = SoilTilling.till(level, pos, player, hand, () -> state.getValue(WATERLOGGED) ? ModBlocks.EARTHEN_CLAY_FARMLAND.get().defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7) : ModBlocks.EARTHEN_CLAY_FARMLAND.get().defaultBlockState());
        if (tilled != null) return tilled;
        return super.use(state, level, pos, player, hand, hitResult);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        EarthenClayBlock.leaveWaterLevels(state, level, pos, newState);
    }
}
