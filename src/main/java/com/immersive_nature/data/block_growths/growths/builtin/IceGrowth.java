package com.immersive_nature.data.block_growths.growths.builtin;

import net.minecraft.world.level.block.IceBlock;
import com.immersive_nature.blocks.IcicleBlock;
import com.immersive_nature.data.block_growths.TickSource;
import com.immersive_nature.reg.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

public class IceGrowth extends BuiltinBlockGrowth {


    public IceGrowth(String name, @Nullable HolderSet<Block> owners, List<TickSource> sources, float chance) {
        super(name, owners, sources, chance);
    }

    @Override
    public void tryGrowing(BlockPos pos, BlockState state, ServerLevel level,  Supplier<Holder<Biome>> b) {
        if (!(growthChance == 1 || level.random.nextFloat() < growthChance)) return;

        RandomSource random = level.random;

        if (random.nextFloat() < 0.003f) {
            BlockPos icePos = pos.below();

            if (level.getBlockState(icePos).is(Blocks.AIR)) {
                Biome biome = b.get().value();
                //to form we need hot weather in a cold biome or water above & cold biome
                if (com.immersive_nature.seasons.Climate.isCold(level, pos, b.get())) {
                    if (level.getFluidState(pos.above()).is(FluidTags.WATER) || (level.isDay() && !level.isRaining() && !level.isThundering())) {
                        level.setBlockAndUpdate(icePos, ModBlocks.ICICLE.get().defaultBlockState()
                                .setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.DOWN)
                                .setValue(IcicleBlock.THICKNESS, DripstoneThickness.TIP));
                    }
                }
            }
        }

        //melt ice
        if (state.getBlock() instanceof IceBlock ice) {
            if (level.dimensionType().ultraWarm()) {
                steam(level, pos);
                ice.melt(state, level, pos);
            }
        }
    }

    /** The hiss and the steam of ice in a world too hot for water. */
    public static void steam(ServerLevel level, BlockPos pos) {
        RandomSource random = level.random;
        level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 2.9F + (random.nextFloat() - random.nextFloat()) * 0.6F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.2D, 0.2D, 0.2D, 0);
    }
}
