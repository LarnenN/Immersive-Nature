package com.immersive_nature.blocks.soil_types;

import net.minecraft.world.level.LevelReader;
import com.immersive_nature.fluids.FFBucketItem;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Objects;

/**
 * Earthen clay farmland: a soil farmland (earthen clay, clay crops, water 3 blocks away) that is wet or dry at once:
 * rain or water nearby make it wet, a dry sunny day turns it back into clay; a bucket waters it or takes its water.
 */
public class EarthenClayFarmlandBlock extends SoilFarmlandBlock {

    public EarthenClayFarmlandBlock(Properties properties) {
        super(properties, () -> ModBlocks.EARTHEN_CLAY.get(), ModTags.CLAY_SOIL_CROP, 3);
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
        boolean bl = fluidState.getType() == Fluids.WATER;
        int i = 0;
        if (bl) i = 7;
        return !this.defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos()) ? ModBlocks.EARTHEN_CLAY.get().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, bl) : Objects.requireNonNull(super.getStateForPlacement(context)).setValue(MOISTURE, i);
    }

    @Override
    public void randomTick(BlockState blockState, ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource) {
        if (serverLevel.getRawBrightness(blockPos.above(), 0) >= 9 && blockState.getValue(BlockStateProperties.MOISTURE) == 7) {
            BlockState cropState = serverLevel.getBlockState(blockPos.above());
            if(cropState.is(ModTags.CLAY_SOIL_CROP)) {
                for(int j = 0; j < 10; j++){
                    cropState.randomTick(serverLevel, blockPos.above(), randomSource);
                }
            }
        }
        int i = blockState.getValue(MOISTURE);
        boolean rain = serverLevel.isRainingAt(blockPos.above());
        // dry farmland is glad of the rain, wet one drinks from the water near it even then, as vanilla
        if (i == 0 ? rain || isNearWater(serverLevel, blockPos) : isNearWater(serverLevel, blockPos) || rain) {
            serverLevel.setBlock(blockPos, blockState.setValue(MOISTURE, MAX_MOISTURE), 2);
        } else if (serverLevel.isDay() && !serverLevel.isRaining() && serverLevel.canSeeSky(blockPos.above())) {
            if (!isUnderCrops(serverLevel, blockPos)) turnToSoil(blockState, serverLevel, blockPos);
        }
    }

    /** Dry clay farmland takes as much water as wet clay holds, wet one a level now and then like the others. */
    @Override
    protected boolean drinks(LevelReader level, BlockPos farmland, BlockPos water) {
        return level instanceof ServerLevel server && level.getBlockState(farmland).getValue(MOISTURE) == 0
                ? EarthenClayBlock.drinks(server, water) : super.drinks(level, farmland, water);
    }

    /** Back to earthen clay: wet clay (waterlogged) if the farmland was wet. */
    @Override
    public void turnToSoil(BlockState state, Level level, BlockPos pos) {
        if (state.getValue(MOISTURE) == 7) level.setBlockAndUpdate(pos, pushEntitiesUp(state, ModBlocks.EARTHEN_CLAY.get().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true), level, pos));
        else level.setBlockAndUpdate(pos, pushEntitiesUp(state, ModBlocks.EARTHEN_CLAY.get().defaultBlockState(), level, pos));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.isSecondaryUseActive()) {
            ItemStack stack = player.getItemInHand(hand);
            net.minecraft.world.item.Item usedItem = stack.getItem(); // the stack may be used up below
            int levels = EarthenClayBlock.waterLevels(), left = 8 - stack.getDamageValue() - levels;
            if (stack.is(Items.WATER_BUCKET) && state.getValue(MOISTURE) == 0 && left >= 0) {
                level.playSound(player, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0f, 1.0f);
                if (player instanceof ServerPlayer) {
                    ItemStack itemStack2 = ItemUtils.createFilledResult(stack, player, ((FFBucketItem) usedItem).ff$bucketOfAmount(stack, left));
                    player.setItemInHand(hand, itemStack2);
                    level.setBlockAndUpdate(pos, state.setValue(MOISTURE, 7));
                    player.awardStat(Stats.ITEM_USED.get(usedItem));
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            else if (stack.is(Items.BUCKET) && state.getValue(MOISTURE) > 0 && levels > 0) {
                level.playSound(player, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0f, 1.0f);
                if (player instanceof ServerPlayer) {
                    ItemStack itemStack2 = ItemUtils.createFilledResult(stack, player, EarthenClayBlock.bucketOfWater());
                    player.setItemInHand(hand, itemStack2);
                    level.setBlockAndUpdate(pos, state.setValue(MOISTURE, 0));
                    player.awardStat(Stats.ITEM_USED.get(usedItem));
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.use(state, level, pos, player, hand, hit);
    }
}
