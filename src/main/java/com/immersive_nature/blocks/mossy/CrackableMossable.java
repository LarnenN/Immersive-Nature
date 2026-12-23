package com.immersive_nature.blocks.mossy;

import com.immersive_nature.blocks.cracked.Crackable;
import com.immersive_nature.util.PatchSpreader;
import com.immersive_nature.util.Weatherable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

public interface CrackableMossable extends Mossable, Crackable {

    @Override
    default <T extends Enum<?>> Optional<PatchSpreader<T>> getPatchSpreader(Class<T> weatheringClass) {
        if (weatheringClass == MossLevel.class) {
            return Optional.of((PatchSpreader<T>) getMossSpreader());
        } else if (weatheringClass == CrackLevel.class) {
            return Optional.of((PatchSpreader<T>) getCrackSpreader());
        }
        return Optional.empty();
    }

    @Override
    default boolean shouldWeather(BlockState state, BlockPos pos, Level level) {
        return Mossable.super.shouldWeather(state, pos, level) ||
                Crackable.super.shouldWeather(state, pos, level);
    }

    @Override
    default void tryWeather(BlockState state, ServerLevel serverLevel, BlockPos pos, RandomSource random) {
        float base = this.getWeatherChanceSpeed();
        float roll = random.nextFloat();
        float moss = Mossable.mossChance(base, serverLevel, pos);
        float crack = Crackable.crackChance(base);
        if (roll < Math.max(moss, crack) && !com.immersive_nature.util.BuildingWeathering.slowed(serverLevel, pos, random)) {
            boolean isMoss = roll < moss && !Mossable.mossStopsInCold(serverLevel, pos, random) && this.getMossSpreader().getWantedWeatheringState(true, pos, serverLevel);
            Optional<BlockState> opt = Optional.empty();
            if (isMoss) {
                opt = this.getNextMossy(state);
            } else if (roll < crack) {
                if (this.getCrackSpreader().getWantedWeatheringState(true, pos, serverLevel)) {
                    opt = this.getNextCracked(state);
                } else if (roll >= moss) {
                    // only the crack chance was hit (moss spreads slower, config mossy_blocks.spread_speed) and no
                    // crack came: nothing changes, moss may still come later
                    return;
                }
            } else {
                // only the moss chance (raised by rain) was hit and no moss came: nothing changes
                return;
            }
            BlockState newState = opt.orElse(state.setValue(Weatherable.WEATHERABLE, WeatheringState.FALSE));
            if(newState != state) {
                serverLevel.setBlock(pos, newState, opt.isPresent() ? Block.UPDATE_CLIENTS : UNSEEN);
                //schedule block event in 1 tick
                if (!newState.hasProperty(Weatherable.WEATHERABLE)) {
                    serverLevel.scheduleTick(pos, state.getBlock(), 1);
                }
            }
        }
    }
}
