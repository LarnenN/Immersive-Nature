package com.immersive_nature.util;

import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import com.google.common.collect.BiMap;
import com.immersive_nature.reg.ModItems;
import com.immersive_nature.reg.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Flowers that make a block flower when used on it, and that shears take back off the flowering block: azalea
 * flowers on azaleas, oak flowers on oak leaves, oak leaf piles and oak saplings (Biomes O' Plenty's flowering oak).
 */
public enum Flowering {
    AZALEA(() -> ModItems.AZALEA_FLOWERS.get(), () -> ModParticles.GRAVITY_AZALEA_FLOWER.get(), WeatheringHelper.FLOWERY_BLOCKS),
    OAK(() -> ModItems.OAK_FLOWERS.get(), () -> ModParticles.GRAVITY_OAK_FLOWER.get(), WeatheringHelper.FLOWERY_OAK_BLOCKS);

    private final Supplier<Item> flowers;
    private final Supplier<? extends ParticleOptions> particle;
    private final BlockPairs floweringToPlain;

    Flowering(Supplier<Item> flowers, Supplier<? extends ParticleOptions> particle, BlockPairs floweringToPlain) {
        this.flowers = flowers;
        this.particle = particle;
        this.floweringToPlain = floweringToPlain;
    }

    public Item flowers() {
        return flowers.get();
    }

    /** the petals that fall when the flowers are put on or sheared off */
    public ParticleOptions particle() {
        return particle.get();
    }

    /** flowering block -> the same block without flowers */
    public BiMap<Block, Block> blocks() {
        return floweringToPlain.map();
    }

    /** the block in flower, if these flowers can be put on it */
    public Optional<BlockState> flowering(BlockState plain) {
        return floweringToPlain.previous(plain);
    }

    /** the block without its flowers, if it is a block in flower of these flowers */
    public Optional<BlockState> sheared(BlockState flowering) {
        return floweringToPlain.next(flowering);
    }

    /** bone meal: the blocks around come into flower too, each with a chance of one half */
    public void spread(ServerLevel level, RandomSource random, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (random.nextFloat() <= 0.5f) continue;
            BlockPos side = pos.relative(direction);
            flowering(level.getBlockState(side)).ifPresent(flowers -> level.setBlockAndUpdate(side, flowers));
        }
    }

    /** the flowers this block is in flower with, if any */
    @Nullable
    public static Flowering of(Block flowering) {
        for (Flowering f : values()) {
            if (f.blocks().containsKey(flowering)) return f;
        }
        return null;
    }
}
