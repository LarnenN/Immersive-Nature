package com.immersive_nature.blocks.soil_types;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.function.Supplier;

/**
 * The farmland of one of our soils (loamy, silty, sandy):
 * <ul>
 *     <li>its own crops (block tag) grow ten times as fast on it when it is wet and lit;</li>
 *     <li>water this many blocks away keeps it wet (loam 6, silt 8, sand 2; vanilla farmland 4);</li>
 *     <li>dry and empty, trampled or covered, it turns back into its own soil, not into dirt.</li>
 * </ul>
 */
public class SoilFarmlandBlock extends ModFarmlandBlock {
    private final Supplier<? extends Block> soil;
    private final TagKey<Block> crops;
    private final int waterRange;

    public SoilFarmlandBlock(Properties properties, Supplier<? extends Block> soil, TagKey<Block> crops, int waterRange) {
        super(properties);
        this.soil = soil;
        this.crops = crops;
        this.waterRange = waterRange;
        this.registerDefaultState(this.stateDefinition.any().setValue(MOISTURE, 0));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return !this.defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos()) ? this.soil.get().defaultBlockState() : super.getStateForPlacement(context);
    }

    @Override
    public void randomTick(BlockState blockState, ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource) {
        if (serverLevel.getRawBrightness(blockPos.above(), 0) >= 9 && blockState.getValue(BlockStateProperties.MOISTURE) == 7) {
            BlockState cropState = serverLevel.getBlockState(blockPos.above());
            if (cropState.is(this.crops)) {
                for (int j = 0; j < 10; j++) {
                    cropState.randomTick(serverLevel, blockPos.above(), randomSource);
                }
            }
        }
        int i = blockState.getValue(MOISTURE);
        if (!this.isNearWater(serverLevel, blockPos) && !serverLevel.isRainingAt(blockPos.above())) {
            if (i > 0) {
                serverLevel.setBlock(blockPos, blockState.setValue(MOISTURE, i - 1), 2);
            } else if (!isUnderCrops(serverLevel, blockPos)) {
                this.turnToSoil(blockState, serverLevel, blockPos);
            }
        } else if (i < MAX_MOISTURE) {
            serverLevel.setBlock(blockPos, blockState.setValue(MOISTURE, MAX_MOISTURE), 2);
        }
    }

    /** Water within waterRange blocks around, on this level or one above. */
    public boolean isNearWater(LevelReader level, BlockPos pos) {
        int r = this.waterRange;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, 0, -r), pos.offset(r, 1, r))) {
            if (level.getFluidState(p).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float f) {
        if (!level.isClientSide && level.random.nextFloat() < f - 0.5F && entity instanceof LivingEntity && (entity instanceof Player || level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) && entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight() > 0.512F) {
            this.turnToSoil(state, level, pos);
        }
        super.fallOn(level, state, pos, entity, f);
    }

    @Override
    public void tick(BlockState blockState, ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource) {
        if (!blockState.canSurvive(serverLevel, blockPos)) {
            this.turnToSoil(blockState, serverLevel, blockPos);
        }
    }

    /** Back to its own soil (entities standing on it are pushed up, as with vanilla farmland). */
    public void turnToSoil(BlockState state, Level level, BlockPos pos) {
        level.setBlockAndUpdate(pos, pushEntitiesUp(state, this.soil.get().withPropertiesOf(state), level, pos));
    }
}
