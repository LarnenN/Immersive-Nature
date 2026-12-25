package com.immersive_nature.data.block_growths.growths.builtin;

import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.data.block_growths.TickSource;
import com.immersive_nature.events.FireEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * A lit fire source sets flammable blocks around it on fire (idea from Ignition by Mrbysco, MIT).
 * Each tick one block around the source is tried: if it can burn, fire appears in the air next to it.
 * "ignite_nearby" (campfires; torches with a low growth_chance) tries blocks up to 2 blocks away; "ignite_touching"
 * (candles, furnaces, smokers and blast furnaces, with a low growth_chance too) only the 6 blocks the source touches.
 */
public class IgniteGrowth extends BuiltinBlockGrowth {

    private static final Direction[] DIRECTIONS = Direction.values();
    private final boolean touchingOnly;

    private IgniteGrowth(String name, @Nullable HolderSet<Block> owners, List<TickSource> sources, float chance, boolean touchingOnly) {
        super(name, owners, sources, chance);
        this.touchingOnly = touchingOnly;
    }

    public static IgniteGrowth nearby(String name, @Nullable HolderSet<Block> owners, List<TickSource> sources, float chance) {
        return new IgniteGrowth(name, owners, sources, chance, false);
    }

    public static IgniteGrowth touching(String name, @Nullable HolderSet<Block> owners, List<TickSource> sources, float chance) {
        return new IgniteGrowth(name, owners, sources, chance, true);
    }

    @Override
    public void tryGrowing(BlockPos pos, BlockState state, ServerLevel level, Supplier<Holder<Biome>> biome) {
        RandomSource random = level.random;
        // candles have their own switch; torches, campfires and furnaces share fire.spreading.torches_campfires_furnaces
        if (!(state.is(net.minecraft.tags.BlockTags.CANDLES) ? CommonConfigs.IGNITE_CANDLES : CommonConfigs.IGNITE_NEARBY).get()) return;
        if (random.nextFloat() >= growthChance) return;
        // campfires, furnaces and candles burn only while lit
        if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) return;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) return;

        // the block that may catch fire
        BlockPos target;
        if (touchingOnly) {
            target = pos.relative(DIRECTIONS[random.nextInt(6)]);
        } else {
            target = pos.offset(random.nextInt(5) - 2, random.nextInt(5) - 2, random.nextInt(5) - 2);
            if (target.equals(pos)) return;
        }
        if (!level.isLoaded(target)) return;

        // fire appears in the air on one side of it, as when fire spreads
        Direction side = DIRECTIONS[random.nextInt(6)];
        BlockPos firePos = target.relative(side);
        if (firePos.equals(pos) || !level.isLoaded(firePos) || !FireEvents.isFreeForFire(level.getBlockState(firePos))) return;
        BlockState burning = level.getBlockState(target);
        if (!burning.isFlammable(level, target, side)) return;
        if (level.isRainingAt(firePos)) return;

        BlockState fire = BaseFireBlock.getState(level, firePos);
        if (fire.canSurvive(level, firePos)) level.setBlock(firePos, fire, Block.UPDATE_ALL_IMMEDIATE);
    }
}
