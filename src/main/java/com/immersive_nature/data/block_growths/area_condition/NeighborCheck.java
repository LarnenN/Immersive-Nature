package com.immersive_nature.data.block_growths.area_condition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.immersive_nature.data.block_growths.growths.ConfigurableBlockGrowth;
import com.immersive_nature.util.StrOpt;
import com.immersive_nature.util.AreaTemplates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.AlwaysTrueTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;

import java.util.List;

record NeighborCheck(RuleTest mustHavePredicate, RuleTest mustNotHavePredicate,
                     Integer requiredAmount, List<Direction> directions) implements AreaCondition {

    public static final String NAME = "neighbor_based_generation";
    public static final Codec<NeighborCheck> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RuleTest.CODEC.fieldOf("must_have").forGetter(NeighborCheck::mustHavePredicate),
            StrOpt.of(RuleTest.CODEC,"must_not_have", AlwaysTrueTest.INSTANCE).forGetter(NeighborCheck::mustNotHavePredicate),
            StrOpt.of(Codec.INT,"required_amount", 1).forGetter(NeighborCheck::requiredAmount),
            StrOpt.of(Direction.CODEC.listOf(),"directions",List.of(Direction.values())).forGetter(NeighborCheck::directions)

    ).apply(instance, NeighborCheck::new));
    static final AreaConditionType<NeighborCheck> TYPE = new AreaConditionType<>(NeighborCheck.CODEC, NeighborCheck.NAME);

    @Override
    public AreaConditionType<NeighborCheck> getType() {
        return TYPE;
    }

    @Override
    public boolean test(BlockPos pos, Level level, ConfigurableBlockGrowth config) {
        int count = 0;
        //shuffling. provides way better result that iterating through it conventionally
        // Immersive Nature: the same shuffle (Util.toShuffledList) with the same seed, without a new random, stream
        // and list on every check
        RandomSource random = AreaTemplates.randomSource(Mth.getSeed(pos));
        int size = directions.size();
        Direction[] list = size <= 64 ? SCRATCH.get() : new Direction[size];
        for (int i = 0; i < size; i++) list[i] = directions.get(i);
        for (int i = size; i > 1; i--) {
            int j = random.nextInt(i);
            Direction d = list[i - 1];
            list[i - 1] = list[j];
            list[j] = d;
        }

        for (int i = 0; i < size; i++) {
            BlockPos p = pos.relative(list[i]);
            BlockState state = level.getBlockState(p);
            if (mustHavePredicate.test(state, random)) count += 1;
            else if (mustNotHavePredicate != AlwaysTrueTest.INSTANCE && mustNotHavePredicate.test(state, random))
                return false;
            if (count >= this.requiredAmount) return true;
        }
        return false;
    }

    /** Room for the shuffled directions (a list may name a direction more than once). */
    private static final ThreadLocal<Direction[]> SCRATCH = ThreadLocal.withInitial(() -> new Direction[64]);

    @Override
    public int getMaxRange() {
        return 1;
    }
}
