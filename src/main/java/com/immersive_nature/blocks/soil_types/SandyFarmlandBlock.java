package com.immersive_nature.blocks.soil_types;

import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;


/** Sandy farmland: a soil farmland (sandy dirt, sand crops, water 2 blocks away) that falls like sand, as sandy dirt. */
public class SandyFarmlandBlock extends SoilFarmlandBlock implements Fallable {

    public SandyFarmlandBlock(Properties properties) {
        super(properties, () -> ModBlocks.SANDY_DIRT.get(), ModTags.SAND_SOIL_CROP, 2);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource randomSource) {
        if (isFree(level.getBlockState(pos.below())) && pos.getY() >= level.getMinBuildHeight()) {
            // it falls as plain sandy dirt, and what grew on it breaks off
            FallingBlockEntity.fall(level, pos, ModBlocks.SANDY_DIRT.get().defaultBlockState());
        } else if (!state.canSurvive(level, pos)) {
            turnToSoil(state, level, pos);
        }
    }

    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        level.scheduleTick(pos, this, this.getDelayAfterPlace());
    }

    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        level.scheduleTick(pos, this, this.getDelayAfterPlace());
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    protected int getDelayAfterPlace() {
        return 2;
    }

    public static boolean isFree(BlockState state) {
        return state.isAir() || state.is(BlockTags.FIRE) || state.liquid() || state.canBeReplaced();
    }

    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(16) == 0) {
            BlockPos blockPos = pos.below();
            if (isFree(level.getBlockState(blockPos))) {
                // falling dust takes its color from the block it names: sandy dirt (a falling block) gives the sand color,
                // this farmland (not one) would give the brown map color of dirt
                ParticleUtils.spawnParticleBelow(level, pos, random, new BlockParticleOption(ParticleTypes.FALLING_DUST, ModBlocks.SANDY_DIRT.get().defaultBlockState()));
            }
        }

    }
}