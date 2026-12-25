package com.immersive_nature.data.fluid_generators.builtin;

import com.mojang.serialization.Codec;
import com.immersive_nature.blocks.mossy.Mossable;
import com.immersive_nature.data.fluid_generators.IFluidGenerator;
import com.immersive_nature.util.Weatherable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.List;
import java.util.Optional;

public class BurnMossGenerator implements IFluidGenerator {


    public static final BurnMossGenerator INSTANCE = new BurnMossGenerator();

    public static final Codec<BurnMossGenerator> CODEC = Codec.unit(() -> INSTANCE);

    public static final IFluidGenerator.Type<BurnMossGenerator> TYPE = new IFluidGenerator.Type<>(CODEC, "burn_moss");


    @Override
    public Optional<BlockPos> tryGenerating(List<Direction> possibleFlowDir, BlockPos pos, Level level,
                                            BlockState[] neighborCache) {

        for (Direction d : possibleFlowDir) {
            BlockState state = IFluidGenerator.neighbor(neighborCache, level, pos, d);
            var s = Mossable.getUnaffectedMossBlock(state);
            if (s != state) {
                BlockPos p = pos.relative(d);
                // (the vertical slabs of Quark have no such property: the game stopped here)
                level.setBlockAndUpdate(p, s.hasProperty(Mossable.WEATHERABLE) ? s.setValue(Mossable.WEATHERABLE, Weatherable.WeatheringState.STABLE) : s);
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    @Override
    public java.util.function.Predicate<BlockState> trigger() {
        return state -> Mossable.getUnaffectedMossBlock(state) != state;
    }

    @Override
    public Fluid getFluid() {
        return Fluids.LAVA;
    }

    @Override
    public FluidType getFluidType() {
        return FluidType.BOTH;
    }

    @Override
    public Type<?> getType() {
        return TYPE;
    }

    @Override
    public int getPriority() {
        return 0;
    }
}
