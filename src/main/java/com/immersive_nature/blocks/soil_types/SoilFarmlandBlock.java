package com.immersive_nature.blocks.soil_types;

import net.minecraft.world.level.block.PitcherCropBlock;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.function.Supplier;

/**
 * The farmland of one of our soils (loamy, silty, sandy):
 * <ul>
 *     <li>its own crops (block tag) grow almost three times as fast on it when it is wet and lit;</li>
 *     <li>water this many blocks away keeps it wet (loam 6, silt 8, sand 2; vanilla farmland 4);</li>
 *     <li>dry and empty, trampled or covered, it turns back into its own soil, not into dirt;</li>
 *     <li>in summer it dries out faster, as vanilla farmland does (config seasons.summer_farmland_drying);</li>
 *     <li>crops, berry bushes, bamboo, fence gates and pistons may stand on it.</li>
 * </ul>
 */
public class SoilFarmlandBlock extends FarmBlock {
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
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /** Wet, it lets crops grow as fast as wet vanilla farmland does (it was as slow as a dry one). */
    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(MOISTURE) > 0;
    }

    /** Something on the farmland keeps it farmland when it dries out: crops, stems, berry bushes, bamboo. */
    public static boolean isUnderCrops(BlockGetter level, BlockPos pos) {
        Block block = level.getBlockState(pos.above()).getBlock();
        return block instanceof CropBlock || block instanceof PitcherCropBlock || block instanceof StemBlock || block instanceof AttachedStemBlock || block instanceof SweetBerryBushBlock || block instanceof BambooStalkBlock || block instanceof BambooSaplingBlock;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState blockState = level.getBlockState(pos.above());
        Block block = blockState.getBlock();
        return !blockState.isSolid() || block instanceof FenceGateBlock || block instanceof MovingPistonBlock || block instanceof SweetBerryBushBlock || block instanceof BambooStalkBlock || block instanceof BambooSaplingBlock;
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
                for (int j = 0; j < 2; j++) {
                    cropState.randomTick(serverLevel, blockPos.above(), randomSource);
                }
            }
        }
        int i = blockState.getValue(MOISTURE);
        if (!this.isNearWater(serverLevel, blockPos) && !serverLevel.isRainingAt(blockPos.above())) {
            if (i > 0) {
                serverLevel.setBlock(blockPos, blockState.setValue(MOISTURE, i - 1), 2);
                // dries out faster in summer, as vanilla farmland
                com.immersive_nature.seasons.SeasonalGrowth.dryFarmlandMore(blockState, serverLevel, blockPos);
            } else if (!isUnderCrops(serverLevel, blockPos)) {
                this.turnToSoil(blockState, serverLevel, blockPos);
            }
        } else if (i < MAX_MOISTURE) {
            serverLevel.setBlock(blockPos, blockState.setValue(MOISTURE, MAX_MOISTURE), 2);
        }
    }

    /**
     * Immersive Nature: false only if no chunk section the search below would look at holds any water at all (each
     * section keeps a short list of the block kinds in it). Then the search would find nothing, so up to
     * (2 x range + 1)^2 x 2 blocks aren't looked at one by one. Sections that may hold water, and chunks that aren't
     * loaded, are searched as before.
     */
    private static boolean maybeWaterAround(LevelReader level, BlockPos pos, int r) {
        int minY = pos.getY() >> 4;
        int maxY = (pos.getY() + 1) >> 4;
        for (int cx = (pos.getX() - r) >> 4; cx <= (pos.getX() + r) >> 4; cx++) {
            for (int cz = (pos.getZ() - r) >> 4; cz <= (pos.getZ() + r) >> 4; cz++) {
                net.minecraft.world.level.chunk.ChunkAccess chunk = level.getChunk(cx, cz, net.minecraft.world.level.chunk.ChunkStatus.FULL, false);
                if (chunk == null) return true;
                for (int sy = minY; sy <= maxY; sy++) {
                    int index = chunk.getSectionIndexFromSectionY(sy);
                    if (index < 0 || index >= chunk.getSectionsCount()) continue;
                    net.minecraft.world.level.chunk.LevelChunkSection section = chunk.getSection(index);
                    if (!section.hasOnlyAir() && section.maybeHas(state -> state.getFluidState().is(FluidTags.WATER))) return true;
                }
            }
        }
        return false;
    }

    /**
     * Water within waterRange blocks around, on this level or one above. Like vanilla farmland, the water found is
     * drunk a level at a time now and then (fluids: farmland_drain_water_chance).
     */
    public boolean isNearWater(LevelReader level, BlockPos pos) {
        int r = this.waterRange;
        if (!maybeWaterAround(level, pos, r)) return false;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, 0, -r), pos.offset(r, 1, r))) {
            if (level.getFluidState(p).is(FluidTags.WATER) && drinks(level, pos, p)) return true;
        }
        return false;
    }

    /** The farmland found water and takes some of it; false if it is too little. */
    protected boolean drinks(LevelReader level, BlockPos farmland, BlockPos water) {
        com.immersive_nature.fluids.FFFluidUtils.farmlandDrinks(level, water);
        return true;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float f) {
        if (!level.isClientSide && level.random.nextFloat() < f - 0.5F && entity instanceof LivingEntity && (entity instanceof Player || level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) && entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight() > 0.512F) {
            this.turnToSoil(state, level, pos);
        }
        // (not vanilla's fallOn: that would trample it into dirt)
        entity.causeFallDamage(f, 1.0F, level.damageSources().fall());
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
