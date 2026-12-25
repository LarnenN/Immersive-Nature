package com.immersive_nature.blocks.soil_types;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import com.immersive_nature.fluids.FFFluidUtils;
import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.blocks.KeepsFluid;
import com.immersive_nature.reg.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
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

import java.util.Objects;

public class EarthenClayBlock extends Block implements SimpleWaterloggedBlock, KeepsFluid {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public EarthenClayBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(WATERLOGGED);
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
        boolean bl = fluidState.getType() == Fluids.WATER;
        return Objects.requireNonNull(super.getStateForPlacement(context)).setValue(WATERLOGGED, bl);
    }

    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos currentPos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return state;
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

    /** The water in wet clay and in wet clay farmland: they take as much when they get wet, give it to a bucket, and clay leaves it when it breaks. */
    public static int waterLevels() {
        return FiniteFluids.enableMod && FiniteFluids.isWaterAllowed() ? CommonConfigs.WET_CLAY_WATER_LEVELS.get() : 8;
    }

    @Override
    public int levelsInside() {
        return waterLevels();
    }

    /** The water of wet clay in an empty bucket. */
    public static ItemStack bucketOfWater() {
        ItemStack bucket = new ItemStack(Items.WATER_BUCKET);
        if (waterLevels() < 8) bucket.setDamageValue(8 - waterLevels());
        return bucket;
    }

    @Override
    public ItemStack pickupBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        return waterLevels() == 0 || SimpleWaterloggedBlock.super.pickupBlock(level, pos, state).isEmpty() ? ItemStack.EMPTY : bucketOfWater();
    }

    /** Dry clay gets wet in the rain and from water next to it. */
    public static boolean getsWet(ServerLevel level, BlockPos pos) {
        if (level.isRainingAt(pos.above())) return true;
        for (Direction side : Direction.values()) {
            if (drinks(level, pos.relative(side))) return true;
        }
        return false;
    }

    /** Clay takes its water out of the water at this place (never out of other clay); false if there is not enough of it. */
    public static boolean drinks(ServerLevel level, BlockPos pos) {
        if (!level.getFluidState(pos).is(FluidTags.WATER) || level.getBlockState(pos).getBlock() instanceof KeepsFluid) return false;
        int levels = waterLevels();
        return !FiniteFluids.enableMod || !FiniteFluids.isWaterAllowed() || levels == 0
                || FFFluidUtils.collectConnectedFluidAmountAndRemove(level, pos.immutable(), levels, levels, Fluids.WATER) > 0;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public void randomTick(BlockState blockState, ServerLevel serverLevel, BlockPos pos, RandomSource randomSource) {
        wetOrDry(blockState, serverLevel, pos);
    }

    static void wetOrDry(BlockState state, ServerLevel level, BlockPos pos) {
        boolean wet = state.getValue(WATERLOGGED);
        if (wet ? level.dimensionType().ultraWarm() : getsWet(level, pos)) level.setBlock(pos, state.setValue(WATERLOGGED, !wet), 2);
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        InteractionResult tilled = SoilTilling.till(level, pos, player, hand, () -> state.getValue(WATERLOGGED)
                ? ModBlocks.EARTHEN_CLAY_FARMLAND.get().defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7)
                : ModBlocks.EARTHEN_CLAY_FARMLAND.get().defaultBlockState());
        if (tilled != null) return tilled;
        return super.use(state, level, pos, player, hand, hitResult);
    }

    // Immersive Nature: broken wet clay leaves the configured number of water levels instead of a full water block
    public static void leaveWaterLevels(BlockState state, Level level, BlockPos pos, BlockState newState) {
        if (level.isClientSide || !state.getValue(WATERLOGGED)) return;
        if (!newState.is(net.minecraft.world.level.block.Blocks.WATER) || !newState.getFluidState().isSource()) return;
        int levels = CommonConfigs.WET_CLAY_WATER_LEVELS.get();
        if (levels >= 8) return;
        BlockState water = levels <= 0 ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : Fluids.WATER.getFlowing(levels, false).createLegacyBlock();
        level.setBlock(pos, water, 3);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        EarthenClayBlock.leaveWaterLevels(state, level, pos, newState);
    }
}
