package com.immersive_nature.data.fluid_generators;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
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
import java.util.function.Supplier;

public class OtherFluidGenerator implements IFluidGenerator {

    public static final Codec<OtherFluidGenerator> CODEC = RecordCodecBuilder.<OtherFluidGenerator>create(
            instance -> instance.group(
                    BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(OtherFluidGenerator::getFluid),
                    StrOpt.of(FluidType.CODEC, "fluid_type", FluidType.BOTH).forGetter(OtherFluidGenerator::getFluidType),
                    BlockState.CODEC.fieldOf("generate").forGetter(OtherFluidGenerator::getGrowth),
                    RuleTest.CODEC.fieldOf("target").forGetter(OtherFluidGenerator::getTarget),
                    StrOpt.of(IPositionRuleTest.CODEC, "additional_target_check").forGetter(OtherFluidGenerator::getExtraCheck),
                    StrOpt.of(Codec.INT, "priority", 0).forGetter(OtherFluidGenerator::getPriority)
            ).apply(instance, OtherFluidGenerator::new));

    public static final IFluidGenerator.Type<OtherFluidGenerator> TYPE = new IFluidGenerator.Type<>(CODEC, "target_other");

    private final Fluid fluid;
    private final FluidType fluidType;
    private final BlockState growth;
    private final RuleTest target;
    private final Optional<IPositionRuleTest> extraCheck;
    private final int priority;

    public OtherFluidGenerator(Fluid fluid, FluidType fluidType, BlockState growth,
                               RuleTest target, Optional<IPositionRuleTest> positionRuleTests, int priority) {
        this.fluid = fluid;
        this.fluidType = fluidType;
        this.growth = growth;
        this.target = target;
        this.extraCheck = positionRuleTests;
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

    public Fluid getFluid() {
        return fluid;
    }

    public RuleTest getTarget() {
        return target;
    }

    public BlockState getGrowth() {
        return growth;
    }

    public Optional<IPositionRuleTest> getExtraCheck() {
        return extraCheck;
    }

    public int getPriority() {
        return priority;
    }

    @Override
    public java.util.function.Predicate<BlockState> trigger() {
        return IFluidGenerator.couldPass(target);
    }

    public Optional<BlockPos> tryGenerating(List<Direction> possibleFlowDir, BlockPos pos, Level level, BlockState[] neighborCache) {
        Supplier<Holder<Biome>> b = null;

        for (Direction d : possibleFlowDir) {
            BlockState state = IFluidGenerator.neighbor(neighborCache, level, pos, d);
            if (target.test(state, level.random)) {
                BlockPos p = pos.relative(d);
                if (extraCheck.isPresent()) {
                    if (b == null) b = Suppliers.memoize(() -> com.immersive_nature.util.TickingChunk.biome(level, pos));
                    if (!extraCheck.get().test(b, p, level)) continue;
                }
                level.setBlockAndUpdate(p, this.growth);
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

}
