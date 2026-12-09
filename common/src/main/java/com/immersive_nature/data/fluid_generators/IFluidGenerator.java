package com.immersive_nature.data.fluid_generators;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public interface IFluidGenerator extends Comparable<IFluidGenerator> {

    Codec<IFluidGenerator> CODEC = Type.CODEC.dispatch("type", IFluidGenerator::getType, Type::codec);


    Optional<BlockPos> tryGenerating(List<Direction> possibleFlowDir, BlockPos pos, Level level, BlockState[] neighborCache);

    /** The block next to pos on side d, read once per generator run (neighborCache has one slot per direction). */
    static BlockState neighbor(BlockState[] neighborCache, Level level, BlockPos pos, Direction d) {
        BlockState state = neighborCache[d.ordinal()];
        if (state == null) {
            state = level.getBlockState(pos.relative(d));
            neighborCache[d.ordinal()] = state;
        }
        return state;
    }

    Fluid getFluid();

    FluidType getFluidType();

    Type<?> getType();

    int getPriority();

    /**
     * Which blocks next to the fluid can make this generator work: if none of the blocks around the fluid passes it,
     * the generator does nothing. Null if that can't be told from the block alone (a test of an unknown kind).
     */
    @org.jetbrains.annotations.Nullable
    default java.util.function.Predicate<BlockState> trigger() {
        return null;
    }

    /** The blocks a rule test can pass (ignoring its random chance), or null for tests of other kinds. */
    @org.jetbrains.annotations.Nullable
    static java.util.function.Predicate<BlockState> couldPass(@org.jetbrains.annotations.Nullable net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest test) {
        if (test == null) return s -> false;
        if (test instanceof net.minecraft.world.level.levelgen.structure.templatesystem.AlwaysTrueTest) return s -> true;
        if (test instanceof com.immersive_nature.data.rule_tests.FluidMatchTest fluidTest) return fluidTest::couldPass;
        if (test instanceof net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest
                || test instanceof net.minecraft.world.level.levelgen.structure.templatesystem.BlockStateMatchTest
                || test instanceof net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest) {
            // these only look at the block (the random is not used)
            return s -> test.test(s, NO_RANDOM);
        }
        return null;
    }

    net.minecraft.util.RandomSource NO_RANDOM = net.minecraft.util.RandomSource.create(0);

    /** True if water next to the fluid can be what makes this generator work (lava hardening against water). */
    default boolean usesWater() {
        return false;
    }


    default int compareTo(@NotNull IFluidGenerator o) {
        return Integer.compare(this.getPriority(), o.getPriority());
    }


    record Type<T extends IFluidGenerator>(Codec<T> codec, String name) {
        
        private static final Codec<Type<?>> CODEC = Codec.STRING.flatXmap(
                (name) -> ModFluidGenerators.get(name).map(DataResult::success).orElseGet(
                        () -> DataResult.error(() -> "Unknown Fluid Generator type: " + name)),
                (t) -> DataResult.success(t.name()));

    }

    enum FluidType implements StringRepresentable {
        BOTH("both"),
        FLOWING("flowing"),
        STILL("still");

        public static final Codec<FluidType> CODEC = StringRepresentable.fromEnum(FluidType::values);

        private final String name;

        FluidType(String name) {
            this.name = name;
        }

        public String getName() {
            return this.name;
        }


        @Override
        public String getSerializedName() {
            return this.name;
        }

        public boolean isStill() {
        return this != FLOWING;
        }
        public boolean isFlowing() {
            return this != STILL;
        }
    }
}
