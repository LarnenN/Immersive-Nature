package com.immersive_nature.data.block_growths.growths.builtin;

import com.immersive_nature.configs.CommonConfigs;

import com.immersive_nature.blocks.ModBlockProperties;
import com.immersive_nature.blocks.sandy.Sandy;
import com.immersive_nature.data.block_growths.TickSource;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.util.WeatheringHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SandGrowth extends BuiltinBlockGrowth {

    protected SandGrowth(String name, @Nullable HolderSet<Block> owners, List<TickSource> sources, float chance) {
        super(name, owners, sources, chance);
    }

    @Override
    public @Nullable Iterable<Block> getOwners() {
        List<Block> blocks = new ArrayList<>();
        BuiltInRegistries.BLOCK.getTag(ModTags.SANDABLE).get().stream().forEach(h -> blocks.add(h.value()));
        BuiltInRegistries.BLOCK.getTag(ModTags.SANDY).get().stream().forEach(h -> blocks.add(h.value()));
        return blocks;
    }

    @Override
    public void tryGrowing(BlockPos pos, BlockState state, ServerLevel level, Supplier<Holder<Biome>> biome) {
        float chance = growthChance;
        if (com.immersive_nature.util.NatureWeather.isStrongSandstormAt(level, pos)) chance *= (float) CommonConfigs.Hot.stormWeatheringMultiplier;
        if (!(chance >= 1 || level.random.nextFloat() < chance)) return;

        if (com.immersive_nature.util.NatureWeather.isSandstormAt(level, pos)) {
            var sandyBlock = Sandy.getSandy(state);

            RandomSource random = level.random;
            // the sand age ends at 4 (ModBlockProperties.SAND_AGE): a higher one would throw and stop the server
            int rand = random.nextInt(5);
            if (state.is(ModTags.SANDY) && state.getValue(ModBlockProperties.SANDINESS) == 0 && Sandy.isRandomSandyPos(pos)) level.setBlockAndUpdate(pos, state.setValue(ModBlockProperties.SANDINESS, 1).setValue(ModBlockProperties.SAND_AGE, rand));

            else if (sandyBlock.isPresent()) {
                BlockPos downPos = pos.below();
                BlockState downBlock = level.getBlockState(downPos);

                if (WeatheringHelper.isRandomWeatheringPos(downPos)){
                    var sandyBlock2 = Sandy.getSandy(downBlock);
                    if (sandyBlock2.isPresent()) {
                        level.setBlockAndUpdate(pos, sandyBlock.get().setValue(ModBlockProperties.SANDINESS, 1));
                        level.setBlockAndUpdate(pos.below(), sandyBlock2.get().setValue(ModBlockProperties.SANDINESS, 0));
                        // Immersive Nature: the sand pile only goes into free air; it used to replace whatever stood on
                        // the block (torches, rails, redstone, flowers...) without dropping it
                        if (level.getBlockState(pos.above()).isAir()) {
                            level.setBlockAndUpdate(pos.above(), ModBlocks.SAND_LAYER_BLOCK.get().defaultBlockState());
                        }
                    }
                }
                else level.setBlockAndUpdate(pos, sandyBlock.get());
            }
        }
    }
}
