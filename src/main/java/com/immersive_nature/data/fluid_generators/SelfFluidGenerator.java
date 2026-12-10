package com.immersive_nature.data.fluid_generators;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.immersive_nature.data.position_tests.IPositionRuleTest;
import com.immersive_nature.util.StrOpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.material.Fluid;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public class SelfFluidGenerator implements IFluidGenerator {

    public static final Codec<SelfFluidGenerator> CODEC = RecordCodecBuilder.<SelfFluidGenerator>create(
            instance -> instance.group(
                    BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(SelfFluidGenerator::getFluid),
                    StrOpt.of(FluidType.CODEC, "fluid_type", FluidType.BOTH).forGetter(SelfFluidGenerator::getFluidType),
                    BlockState.CODEC.fieldOf("generate").forGetter(SelfFluidGenerator::getGrowth),
                    AdjacentBlocks.CODEC.fieldOf("adjacent_blocks").forGetter(SelfFluidGenerator::getAdjacentBlocksCondition),
                    StrOpt.of(IPositionRuleTest.CODEC, "additional_target_check").forGetter(SelfFluidGenerator::getPositionTests),
                    StrOpt.of(Codec.INT, "priority", 0).forGetter(SelfFluidGenerator::getPriority)
            ).apply(instance, SelfFluidGenerator::new));

    public static final IFluidGenerator.Type<SelfFluidGenerator> TYPE = new Type<>(CODEC, "target_self");

    private final Fluid fluid;
    private final FluidType fluidType;
    private final BlockState growth;
    private final Optional<IPositionRuleTest> positionTests;
    private final int priority;
    private final AdjacentBlocks adjacentBlocksCondition;

    public SelfFluidGenerator(Fluid fluid, FluidType fluidType, BlockState growth,
                              AdjacentBlocks adjacentBlocks,
                              Optional<IPositionRuleTest> positionRuleTests, int priority) {
        this.fluid = fluid;
        this.fluidType = fluidType;
        this.growth = growth;
        this.adjacentBlocksCondition = adjacentBlocks;
        this.positionTests = positionRuleTests;
        this.priority = priority;
    }

    @Override
    public FluidType getFluidType() {
        return fluidType;
    }

    @Override
    public Type<?> getType() {
        return TYPE;
    }

    @Override
    public Fluid getFluid() {
        return fluid;
    }

    public BlockState getGrowth() {
        return growth;
    }

    public Optional<IPositionRuleTest> getPositionTests() {
        return positionTests;
    }

    @Override
    public int getPriority() {
        return priority;
    }

    public AdjacentBlocks getAdjacentBlocksCondition() {
        return adjacentBlocksCondition;
    }

    @Override
    public boolean usesWater() {
        return adjacentBlocksCondition.usesWater();
    }

    @Override
    public java.util.function.Predicate<BlockState> trigger() {
        return adjacentBlocksCondition.trigger();
    }

    @Override
    public Optional<BlockPos> tryGenerating(List<Direction> possibleFlowDir, BlockPos pos, Level level, BlockState[] neighborCache) {

        if (!adjacentBlocksCondition.isMet(possibleFlowDir, pos, level, neighborCache, positionTests))
            return Optional.empty();

        if (pos != null) {
            level.setBlockAndUpdate(pos, this.growth);
            return Optional.of(pos);
        }
        return Optional.empty();
    }


    public static class AdjacentBlocks {

        public static final Codec<AdjacentBlocks> CODEC = RecordCodecBuilder.<AdjacentBlocks>create(
                instance -> instance.group(
                        StrOpt.of(RuleTest.CODEC.listOf(), "sides", List.of()).forGetter(a -> a.sidesBlocks),
                        StrOpt.of(RuleTest.CODEC.listOf(), "any", List.of()).forGetter(a -> a.anyBlocks),
                        StrOpt.of(RuleTest.CODEC, "up").forGetter(a -> Optional.ofNullable(a.upBlock)),
                        StrOpt.of(RuleTest.CODEC, "down").forGetter(a -> Optional.ofNullable(a.downBlock))

                ).apply(instance, AdjacentBlocks::new)).comapFlatMap(arg -> {
            if (arg.sidesBlocks.isEmpty() && arg.anyBlocks.isEmpty() && arg.upBlock == null && arg.downBlock == null) {
                return DataResult.error(() -> "Adjacent Blocks must contain at least one predicate");
            }
            return DataResult.success(arg);
        }, Function.identity());

        private final List<RuleTest> anyBlocks;
        private final List<RuleTest> sidesBlocks;
        private final RuleTest upBlock;
        private final RuleTest downBlock;

        public AdjacentBlocks(List<RuleTest> sidesBlocks,
                              List<RuleTest> anyBlocks,
                              Optional<RuleTest> upBlock,
                              Optional<RuleTest> downBlock) {
            this.sidesBlocks = sidesBlocks;
            this.anyBlocks = anyBlocks;
            this.upBlock = upBlock.orElse(null);
            this.downBlock = downBlock.orElse(null);

        }

        /** The blocks around that can meet one of the conditions (each needs one of them), or null if unknown. */
        @org.jetbrains.annotations.Nullable
        public java.util.function.Predicate<BlockState> trigger() {
            List<java.util.function.Predicate<BlockState>> all = new java.util.ArrayList<>();
            List<RuleTest> tests = new java.util.ArrayList<>(anyBlocks);
            tests.addAll(sidesBlocks);
            if (upBlock != null) tests.add(upBlock);
            if (downBlock != null) tests.add(downBlock);
            for (RuleTest t : tests) {
                var p = IFluidGenerator.couldPass(t);
                if (p == null) return null;
                all.add(p);
            }
            return s -> {
                for (var p : all) if (p.test(s)) return true;
                return false;
            };
        }

        /** One of the conditions is "water next to it". */
        public boolean usesWater() {
            for (var r : anyBlocks) if (isWater(r)) return true;
            for (var r : sidesBlocks) if (isWater(r)) return true;
            return isWater(upBlock) || isWater(downBlock);
        }

        private static boolean isWater(@org.jetbrains.annotations.Nullable RuleTest test) {
            return test instanceof com.immersive_nature.data.rule_tests.FluidMatchTest fluidTest && fluidTest.matchesWater();
        }

        public boolean isMet(List<Direction> possibleFlowDir, BlockPos pos, Level level,
                             BlockState[] neighborCache, Optional<IPositionRuleTest> extraCheck) {

            Supplier<Holder<Biome>> b = extraCheck.isPresent() ? Suppliers.memoize(() -> com.immersive_nature.util.TickingChunk.biome(level, pos)) : null;
            for (var r : anyBlocks) {
                boolean atLeastOnceSuccess = false;

                for (var d : Direction.values()) {
                    BlockState state = IFluidGenerator.neighbor(neighborCache, level, pos, d);
                    if (r.test(state, level.random)) {
                        if (extraCheck.isPresent() && !extraCheck.get().test(b, pos.relative(d), level)) continue;
                        atLeastOnceSuccess = true;
                        break;
                    }
                }
                if (!atLeastOnceSuccess) return false;
            }

            for (var r : sidesBlocks) {
                boolean atLeastOnceSuccess = false;
                for (var d : possibleFlowDir) {
                    if (d.getAxis().isHorizontal()) {
                        BlockState state = IFluidGenerator.neighbor(neighborCache, level, pos, d);
                        if (r.test(state, level.random)) {
                            if (extraCheck.isPresent() && !extraCheck.get().test(b, pos.relative(d), level)) continue;
                            atLeastOnceSuccess = true;
                            break;
                        }
                    }
                }
                if (!atLeastOnceSuccess) return false;
            }

            if (upBlock != null) {
                if (testFails(upBlock, pos, level, neighborCache, extraCheck, b, Direction.UP)) return false;
            }

            if (downBlock != null) {
                if (testFails(downBlock, pos, level, neighborCache, extraCheck, b, Direction.DOWN)) return false;
            }

            return true;
        }

        private boolean testFails(RuleTest test, BlockPos pos, Level level, BlockState[] neighborCache,
                                  Optional<IPositionRuleTest> extraCheck, Supplier<Holder<Biome>> biome, Direction dir) {
            BlockState state = IFluidGenerator.neighbor(neighborCache, level, pos, dir);
            if (!test.test(state, level.random)) return true;
            return extraCheck.isPresent() && !extraCheck.get().test(biome, pos.relative(dir), level);
        }

    }
}
