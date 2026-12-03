package com.immersive_nature.util;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

public interface PatchSpreader<T extends Enum<?>> {

    Class<T> getType();

    //how much the given face is influenced by other blocks
    enum Susceptibility {
        LOW(1), //ideally this should make so the block has no influence on this but can be used
        MEDIUM(2), //can only be influenced by already weathered blocks
        HIGH(3); //can also be influenced by WEATHERING blocks

        private final int value;

        Susceptibility(int effect) {
            this.value = effect;
        }
    }

    enum WeatheringAgent {
        NONE, //do nothing
        WEATHER, //allow the block to weather
        PREVENT_WEATHERING //stops it from weathering
    }

    /**
     * @return determines if a certain block should gain the WEATHERING state
     * Should be called on block placement or to refresh the state
     */
    default boolean getWantedWeatheringState(boolean hasTicked, BlockPos pos, Level level, int maxRecursion) {
        // Called on every neighbor update of a weatherable block and recursively for its neighbors, so it avoids
        // maps and lists; the results and the use of posRandom are the same as with getInfluenceForDirections.
        Random posRandom = new Random(Mth.getSeed(pos));
        Susceptibility[] directions = influenceByDirection(posRandom, pos, level);

        boolean needsAir = this.needsAirToSpread(level, pos);
        boolean hasAir = false;
        boolean oneSuccess = false;
        BlockPos.MutableBlockPos facingPos = new BlockPos.MutableBlockPos();
        for (Direction d : ALL_DIRECTIONS) {
            facingPos.setWithOffset(pos, d);
            BlockState facingState = level.getBlockState(facingPos);
            if (!hasAir && needsAir) {
                hasAir = !facingState.isRedstoneConductor(level, pos);
            }
            Susceptibility sus = directions[d.ordinal()];
            // same as getBlockWeatheringEffect, without the Pair
            WeatheringAgent effect = WeatheringAgent.NONE;
            if (sus.value >= Susceptibility.HIGH.value) {
                effect = getLowInfluenceWeatheringEffect(facingState, level, facingPos.immutable(), maxRecursion);
            }
            if (effect == WeatheringAgent.NONE && sus.value >= Susceptibility.MEDIUM.value) {
                effect = getWeatheringEffect(facingState, level, facingPos);
            }
            if (effect == WeatheringAgent.NONE && sus.value >= Susceptibility.LOW.value) {
                effect = getHighInfluenceWeatheringEffect(facingState, level, facingPos);
                if (effect == WeatheringAgent.WEATHER) needsAir = false; // always weathers, air or not
            }
            // a preventing neighbor (lava for moss) wins over everything else: nothing more to look at
            if (effect == WeatheringAgent.PREVENT_WEATHERING) return false;
            if (effect == WeatheringAgent.WEATHER) oneSuccess = true;
        }

        if (needsAir && !hasAir) {
            return false;
        }
        // a block that already weathered once may stop weathering with its unweatherable chance
        if (hasTicked && posRandom.nextFloat() < this.getUnWeatherableChance(level, pos)) {
            return false;
        }
        return oneSuccess;
    }

    Direction[] ALL_DIRECTIONS = Direction.values();

    /** getInfluenceForDirections as an array indexed by Direction.ordinal(), with the same use of posRandom. */
    private Susceptibility[] influenceByDirection(Random posRandom, BlockPos pos, Level level) {
        double directionChance = this.getInterestForDirection(level, pos);
        double highInterestChance = this.getDisjointGrowthChance(level, pos);
        int wantedDirs = getDirectionCount(posRandom, (float) directionChance);
        Direction[] dirs = Direction.values();
        // what Collections.shuffle does on a list of 6
        for (int i = dirs.length; i > 1; i--) {
            int j = posRandom.nextInt(i);
            Direction t = dirs[i - 1];
            dirs[i - 1] = dirs[j];
            dirs[j] = t;
        }
        Susceptibility[] result = new Susceptibility[6];
        for (int i = 0; i < dirs.length; i++) {
            result[dirs[i].ordinal()] = i < wantedDirs
                    ? (posRandom.nextFloat() < highInterestChance ? Susceptibility.HIGH : Susceptibility.MEDIUM)
                    : Susceptibility.LOW;
        }
        return result;
    }

    default boolean getWantedWeatheringState(boolean hasTicked, BlockPos pos, Level level) {
        return getWantedWeatheringState(hasTicked, pos, level, 2);
    }

    @Deprecated
    default Map<Direction, Susceptibility> getInfluenceForDirectionsOld(BlockPos pos, Level level) {
        Random posRandom = new Random(Mth.getSeed(pos));
        Map<Direction, Susceptibility> directions = new HashMap<>();
        double directionChance = this.getInterestForDirection(level, pos);
        double highInterestChange = this.getDisjointGrowthChance(level, pos);
        for (Direction d : Direction.values()) {
            if (posRandom.nextFloat() < directionChance) {
                Susceptibility in = posRandom.nextFloat() < highInterestChange ? Susceptibility.HIGH : Susceptibility.MEDIUM;
                directions.put(d, in);
            }
        }
        return directions;
    }

    default Map<Direction, Susceptibility> getInfluenceForDirections(Random posRandom, BlockPos pos, Level level) {

        Map<Direction, Susceptibility> directions = new HashMap<>();
        double directionChance = this.getInterestForDirection(level, pos);
        double highInterestChance = this.getDisjointGrowthChance(level, pos);
        int wantedDirs = getDirectionCount(posRandom, (float)directionChance);
        List<Direction> dirs = new ArrayList<>(List.of(Direction.values()));
        Collections.shuffle(dirs, posRandom);

        for (int i = 0; i < dirs.size(); i++) {
            Susceptibility sus;
            if (i < wantedDirs) {
                //med and high Susceptibility for these directions
                sus = posRandom.nextFloat() < highInterestChance ? Susceptibility.HIGH : Susceptibility.MEDIUM;
            } else {
                //low Susceptibility
                sus = Susceptibility.LOW;
            }
            directions.put(dirs.get(i), sus);
        }
        return directions;
    }


    default int getDirectionCount(Random random, float a) {
        final int n = 6;
        float r = random.nextFloat();
        for (int x = 0; x <= n; x++) {
            float value = (-1f / (n * (n + 1f))) * (x * (2 * n * a - 2 * a - 2 * n + 1) + x * x * (1 - 2 * a) + (2 * a * n - 2 * n));
            if (r < value) return x;
        }
        return 0;
    }

    /**
     * @return The change that a certain direction will influence this block
     */
    double getInterestForDirection(Level level, BlockPos pos);

    /**
     * @return The chance that this block will accept WEATHERING blocks instead of only fully weathered ones
     * By default this causes the spreading to appear in different places that dont touch at once
     */
    double getDisjointGrowthChance(Level level, BlockPos pos);

    /**
     * gets the weathering effect that this block has on the current block. Override for more control
     *
     * @param sus   previously defined "influence". Just used as a param to allow more block spreading and variety
     * @param state target blockState
     * @param level level
     * @param pos   target position
     * @return weathering effect of the target block, boolean if it was caused by high influence
     */
    default Pair<WeatheringAgent, Boolean> getBlockWeatheringEffect(Susceptibility sus, BlockState state, Level level, BlockPos pos, int maxRecursion) {
        //if high influence it can be affected by weathering blocks
        WeatheringAgent effect = WeatheringAgent.NONE;
        boolean alwaysWeather = false;
        if (sus.value >= Susceptibility.HIGH.value) {
            effect = getLowInfluenceWeatheringEffect(state, level, pos, maxRecursion);
        }
        if (effect == WeatheringAgent.NONE && sus.value >= Susceptibility.MEDIUM.value) {
            effect = getWeatheringEffect(state, level, pos);
        }
        if (effect == WeatheringAgent.NONE && sus.value >= Susceptibility.LOW.value) {
            effect = getHighInfluenceWeatheringEffect(state, level, pos);
            if (effect == WeatheringAgent.WEATHER) alwaysWeather = true;
        }

        return Pair.of(effect, alwaysWeather);
    }

    /**
     * This gets called for each side since each side has at least a Low Susceptibility level
     * be very careful when using because overusing it will in the worst case convert every single block
     * Intended for High influence bocks like water sources for mossy blocks that will convert them 100% of the times
     *
     * @return effect that this block has
     */
    default WeatheringAgent getHighInfluenceWeatheringEffect(BlockState state, Level level, BlockPos pos) {
        return WeatheringAgent.NONE;
    }

    /**
     * gets called more rarely since it requires the given direction has at least a HIGHSusceptibility level
     * Dy default checks if the given block belongs to the same weathering family & it itself is weathering
     *
     * @return effect that this block has
     */
    default WeatheringAgent getLowInfluenceWeatheringEffect(BlockState state, Level level, BlockPos pos, int maxRecursion) {
        Block b = state.getBlock();
        if (maxRecursion > 0 && b instanceof Weatherable w && w.isWeathering(state)) {
            var p = w.getPatchSpreader(this.getType()).orElse(null);
            if (p != null) {
                if (p.getWantedWeatheringState(false, pos, level, maxRecursion - 1)) {
                    return WeatheringAgent.WEATHER;
                }
            }
        }
        return WeatheringAgent.NONE;
    }

    /**
     * if this block can influence this on Low and high influence levels. Usually just checks if it is a fully weathered block
     *
     * @param state neighbouring state
     * @param level level
     * @param pos   neighbour position
     * @return weathering effect that this block has on the current block. Dictates if the block should be allowed to weather or not
     */
    WeatheringAgent getWeatheringEffect(BlockState state, Level level, BlockPos pos);

    /**
     * Chance that this block will outright not be able to weather through LOW and MEDIUM influence blocks
     */
    double getUnWeatherableChance(Level level, BlockPos pos);

    /**
     * @return true if this block can not age when surrounded by full blocks
     */
    default boolean needsAirToSpread(Level level, BlockPos pos) {
        return false;
    }


}
