package com.immersive_nature.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;
import java.util.Optional;

//a block that can weather
public interface Weatherable {

    EnumProperty<WeatheringState> WEATHERABLE = EnumProperty.create("weathering", WeatheringState.class);



    enum WeatheringState implements StringRepresentable {
        FALSE,
        TRUE,
        STABLE;

        public boolean isWeathering() {
            return this == TRUE;
        }

        public boolean isStable() {
            return this == STABLE;
        }

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    boolean shouldWeather(BlockState state, BlockPos pos, Level level);

    boolean isWeathering(BlockState state);

    <T extends Enum<?>> Optional<PatchSpreader<T>> getPatchSpreader(Class<T> weatheringClass);

    default float getWeatherChanceSpeed(){
        return 0.1f;
    }

    //call this with random tick
    void tryWeather(BlockState state, ServerLevel serverLevel, BlockPos pos, RandomSource random);

    //call on
    default BlockState getWeatheredStateForPlacement(BlockState state, BlockPos pos, Level level){
        if (state != null) {
            WeatheringState weathering = this.shouldWeather(state, pos, level) ? WeatheringState.TRUE : WeatheringState.FALSE;
            if (state.hasProperty(WEATHERABLE))
                state = state.setValue(WEATHERABLE, weathering);
        }
        return state;
    }

    //call on neighbor changed
    default void updateWeatheredStateOnNeighborChanged(BlockState state, Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            WeatheringState current = state.getValue(WEATHERABLE);
            if(!current.isStable()) {
                var wantedState = WeatherAgents.around(serverLevel, pos) && this.shouldWeather(state, pos, serverLevel)
                        ? WeatheringState.TRUE : WeatheringState.FALSE;
                if (state.getValue(WEATHERABLE) != wantedState) {
                    //update weathering state
                    NatureSaves.nature(serverLevel, () -> serverLevel.setBlock(pos, state.setValue(WEATHERABLE, wantedState), UNSEEN));
                    //schedule block event in 1 tick
                    if(wantedState==WeatheringState.TRUE) {
                        level.scheduleTick(pos, state.getBlock(), 1);
                    }
                }
            }
        }
    }

    /**
     * How to change a block when only its weathering state changes: nobody can see that, so observers must not fire. They
     * fire when the block itself changes (it gets mossy, cracked...): that is set with Block.UPDATE_CLIENTS.
     */
    int UNSEEN = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /**
     * Call this with the scheduled tick: a stone that began to weather tells the stones around it, they may begin now
     * too. Nothing else is told: a piston waiting for an update would move.
     */
    default void tellStonesAround(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos side = pos.relative(direction);
            if (level.getBlockState(side).getBlock() instanceof Weatherable) {
                level.neighborChanged(side, (Block) this, pos);
            }
        }
    }

    static BlockState setStable(BlockState state){
        if(state.hasProperty(Weatherable.WEATHERABLE)){
            state = state.setValue(Weatherable.WEATHERABLE, WeatheringState.STABLE);
        }
        return state;
    }
}
