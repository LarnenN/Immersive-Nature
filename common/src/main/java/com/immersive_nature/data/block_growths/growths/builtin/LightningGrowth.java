package com.immersive_nature.data.block_growths.growths.builtin;

import com.immersive_nature.blocks.FulguriteBlock;
import com.immersive_nature.blocks.cracked.Crackable;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.data.block_growths.TickSource;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class LightningGrowth extends BuiltinBlockGrowth {


    public LightningGrowth(String name, @Nullable HolderSet<Block> owners, List<TickSource> sources, float chance) {
        super(name, owners, sources, chance);
    }

    @Override
    public @Nullable Iterable<Block> getOwners() {
        List<Block> blocks = new ArrayList<>();
        BuiltInRegistries.BLOCK.getTag(BlockTags.SAND).get().stream().forEach(h -> blocks.add(h.value()));
        BuiltInRegistries.BLOCK.getTag(ModTags.CRACKABLE).get().stream().forEach(h -> blocks.add(h.value()));
        return blocks;
    }

    @Override
    public void tryGrowing(BlockPos pos, BlockState state, ServerLevel level, Supplier<Holder<Biome>> biome) {
        onLightningHit(pos, level, 0);
    }

    public void onLightningHit(BlockPos centerPos, Level level, int rec) {
        if (!(growthChance == 1 || level.random.nextFloat() < growthChance)) return;

        if (rec == 0 && !CommonConfigs.VITRIFIED_LIGHTNING.get()) return;


        this.convert(level, centerPos);
        if (rec >= 5) return;

        rec++;
        float decrement = 0.7f;
        double p = Math.pow(decrement, rec);
        if (rec == 0 || level.random.nextFloat() < 1 * p) {
            BlockPos downPos = centerPos.below();
            if (isValidTarget(level, downPos)) {
                onLightningHit(downPos, level, rec);
            }
        }
        for (BlockPos target : BlockPos.withinManhattan(centerPos, 1, 0, 1)) {
            if (level.random.nextFloat() < 0.3 * p && !target.equals(centerPos)) {
                if (isValidTarget(level, target)) {
                    onLightningHit(target, level, rec);
                }
            }
        }
    }

    private boolean isValidTarget(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(ModTags.CRACKABLE) || state.is(BlockTags.SAND);
    }

    public static final SimpleWeightedRandomList<Direction> list = SimpleWeightedRandomList.<Direction>builder().add(Direction.UP, 7)
            .add(Direction.DOWN, 1).add(Direction.NORTH, 1)
            .add(Direction.EAST, 1).add(Direction.WEST, 1)
            .add(Direction.SOUTH, 1).build();

    private void convert(Level level, BlockPos pos) {

        var state = level.getBlockState(pos);
        // bricks near the strike crack (this checked the block state instead of its block, so it never ran)
        if (Crackable.getIncreasedCrackBlock(state.getBlock()).isPresent()) {
            level.setBlock(pos, Crackable.getCrackedBlock(state), 3);
        } else if (state.is(BlockTags.SAND)) {
            level.setBlock(pos, ModBlocks.VITRIFIED_SAND.get().defaultBlockState(), 3);
            if (level.random.nextFloat() < 0.6f) { // 60% of strikes on sand make fulgurite
                var dir = list.getRandom(level.random).get().getData();
                var offset = pos.relative(dir);
                if(level.getBlockState(offset).isAir()){
                    // fresh fulgurite glows and gives a redstone signal for a while (it used to stay on forever)
                    BlockState fulgurite = ModBlocks.FULGURITE.get().defaultBlockState().setValue(FulguriteBlock.FACING, dir);
                    level.setBlock(offset, fulgurite, 3);
                    ((FulguriteBlock) fulgurite.getBlock()).setPowered(fulgurite, level, offset);
                }
            }
        }
    }

}
