package com.immersive_nature.blocks.sandy;

import com.immersive_nature.util.BlockPairs;
import com.immersive_nature.blocks.ModBlockProperties;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModTags;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Optional;
import java.util.Random;

public interface Sandy {

    IntegerProperty SANDINESS = ModBlockProperties.SANDINESS;
    BooleanProperty TRICKLES = ModBlockProperties.TRICKLES;

    /** Clean stone and what it is with sand on it. */
    BlockPairs CLEAN_AND_SANDY = new BlockPairs(pairs -> pairs
            .put(Blocks.STONE, ModBlocks.SANDY_STONE.get())
            .put(Blocks.STONE_STAIRS, ModBlocks.SANDY_STONE_STAIRS.get())
            .put(Blocks.STONE_SLAB, ModBlocks.SANDY_STONE_SLAB.get())
            .put(ModBlocks.STONE_WALL.get(), ModBlocks.SANDY_STONE_WALL.get())
            .put(Blocks.COBBLESTONE, ModBlocks.SANDY_COBBLESTONE.get())
            .put(Blocks.COBBLESTONE_STAIRS, ModBlocks.SANDY_COBBLESTONE_STAIRS.get())
            .put(Blocks.COBBLESTONE_SLAB, ModBlocks.SANDY_COBBLESTONE_SLAB.get())
            .put(Blocks.COBBLESTONE_WALL, ModBlocks.SANDY_COBBLESTONE_WALL.get())
            .put(Blocks.STONE_BRICKS, ModBlocks.SANDY_STONE_BRICKS.get())
            .put(Blocks.CHISELED_STONE_BRICKS, ModBlocks.SANDY_CHISELED_STONE_BRICKS.get())
            .put(Blocks.STONE_BRICK_STAIRS, ModBlocks.SANDY_STONE_BRICK_STAIRS.get())
            .put(Blocks.STONE_BRICK_SLAB, ModBlocks.SANDY_STONE_BRICK_SLAB.get())
            .put(Blocks.STONE_BRICK_WALL, ModBlocks.SANDY_STONE_BRICK_WALL.get()));

    static Optional<BlockState> getSandy(BlockState state) {
        return CLEAN_AND_SANDY.next(state);
    }

    static Optional<BlockState> getUnSandy(BlockState state) {
        return CLEAN_AND_SANDY.previous(state);
    }

    default boolean interactWithPlayer(BlockState state, Level level, BlockPos pos, Player player,
                                       InteractionHand hand, BlockHitResult hitResult) {
        ItemStack stack = player.getItemInHand(hand);
        Item item = stack.getItem();
        Optional<BlockState> unSandy = getUnSandy(state);
        if (unSandy.isPresent() && item instanceof ShovelItem) {
            level.playSound(player, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
            ParticleUtils.spawnParticlesOnBlockFaces(level, pos, new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), UniformInt.of(3, 5));
            stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
            if (player instanceof ServerPlayer serverPlayer) {
                // one sand level comes off: a fully sandy block keeps a thin layer, a thin layer leaves the clean block
                if (state.getValue(ModBlockProperties.SANDINESS) == 1) level.setBlockAndUpdate(pos, state.setValue(ModBlockProperties.SANDINESS, 0));
                else level.setBlockAndUpdate(pos, unSandy.get());
                                    Block.popResourceFromFace(level, pos, hitResult.getDirection(), new ItemStack(ModBlocks.SAND_LAYER_BLOCK.get()));
                CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
                player.awardStat(Stats.ITEM_USED.get(item));
            }
            return true;
        }
        return false;
    }

    default void spawnParticles(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 1) {
            BlockPos blockpos = pos.below();
            BlockState blockstate = level.getBlockState(blockpos);
            if (!blockstate.isFaceSturdy(level, blockpos, Direction.UP)) {
                double d0 = pos.getX() + random.nextDouble();
                double d1 = pos.getY() - 0.05D;
                double d2 = pos.getZ() + random.nextDouble();
                level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), d0, d1, d2, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    static boolean isRandomSandyPos(BlockPos pos) {
        Random posRandom = new Random(Mth.getSeed(pos));
        return posRandom.nextInt(5) > 2;
    }

    /** Whether sand trickles from a block that has just become sandy: from four of five, two layers of it on average. */
    static boolean trickles(RandomSource random) {
        return random.nextInt(5) != 0;
    }

    default void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos belowPos = pos.below();
        BlockState belowState = level.getBlockState(belowPos);
        Optional<BlockState> unSandy = getUnSandy(state);
        Optional<BlockState> sandy = getSandy(belowState);
        if (belowState.isAir() && state.getValue(TRICKLES)) {
            // was that the last layer? (It shows nowhere: only the server knows, the players get it with the next visible change)
            if (random.nextInt(5) < 2) level.setBlock(pos, state.setValue(TRICKLES, false), Block.UPDATE_KNOWN_SHAPE);
            level.setBlockAndUpdate(belowPos, ModBlocks.SAND_LAYER_BLOCK.get().defaultBlockState());
        }
        else if (belowState.is(ModTags.DOUBLE_SANDABLE) && isRandomSandyPos(pos) && sandy.isPresent()) {
            if (state.getValue(SANDINESS) == 1) level.setBlockAndUpdate(pos, state.setValue(SANDINESS, 0));
            if (state.getValue(SANDINESS) == 0 && unSandy.isPresent()) level.setBlockAndUpdate(pos, unSandy.get());
            level.setBlockAndUpdate(belowPos, sandy.get());
        }
    }

    default void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos neighborPos, boolean isMoving) {
        Optional<BlockState> unSandy = Sandy.getUnSandy(state);
        BlockState neighborState = level.getBlockState(neighborPos);
        if (neighborState.getFluidState().is(Fluids.FLOWING_WATER) && unSandy.isPresent()) {
            level.setBlockAndUpdate(pos, unSandy.get());
            ItemStack stack = new ItemStack(ModBlocks.SAND_LAYER_BLOCK.get());
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            level.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);

            if (level instanceof ServerLevel serverLevel) serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()),
                    pos.getX() + 0.5D,
                    pos.getY() + 0.5D,
                    pos.getZ() + 0.5D,
                    10,
                    0.5D, 0.5D, 0.5D,
                    0.0D);

            ParticleUtils.spawnParticlesOnBlockFaces(level, pos, new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), UniformInt.of(3, 5));
        }
    }
}
