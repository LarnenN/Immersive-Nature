package com.immersive_nature.blocks.stone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/**
 * How moss and cracks go from stone to stone in patches. Each stone listens to the blocks on its six sides, how much is
 * decided by its place (the same place always listens in the same way):
 * <ul>
 *     <li>every side: strong reasons (water, lava, a moss source...);</li>
 *     <li>some sides (sidesThatListen): also to a neighbour that has it already (moss goes on from stone to stone, cracks don't);</li>
 *     <li>some of those (looseness): also to one that only has a reason to weather itself, so patches appear that don't touch.</li>
 * </ul>
 */
abstract class Spreading {

    /** What a neighbour does to a stone. */
    protected enum Effect {NONE, WEATHER, PREVENT}

    private static final Direction[] SIDES = Direction.values();
    /** The share of places where nothing comes although there is a reason. */
    private static final double NEVER = 0.4;

    private final double sidesThatListen;
    private final double looseness;
    private final boolean needsAir;

    protected Spreading(double sidesThatListen, double looseness, boolean needsAir) {
        this.sidesThatListen = sidesThatListen;
        this.looseness = looseness;
        this.needsAir = needsAir;
    }

    /** Turned on in the settings. */
    protected abstract boolean isOn();

    protected abstract boolean canHappenTo(Stone.Kind kind);

    /** A block that has it and passes it on. */
    protected abstract boolean hasIt(BlockState state);

    /** What water, lava, fire and the like do to a stone next to them. */
    protected abstract Effect strongEffect(BlockState state);

    /** There is a reason for it to come to the stone at this place. */
    boolean comesTo(Level level, BlockPos pos) {
        return isOn() && comes(false, level, pos, 2);
    }

    /** It comes with this random tick. */
    boolean comesNow(Level level, BlockPos pos) {
        return comes(true, level, pos, 2);
    }

    // called on every neighbour update of a stone and again for its neighbours: arrays instead of maps and lists
    private boolean comes(boolean now, Level level, BlockPos pos, int depth) {
        Random random = new Random(Mth.getSeed(pos));
        int[] listens = howSidesListen(random);
        boolean needsAir = this.needsAir, hasAir = false, comes = false;
        BlockPos.MutableBlockPos side = new BlockPos.MutableBlockPos();
        for (Direction direction : SIDES) {
            side.setWithOffset(pos, direction);
            BlockState state = level.getBlockState(side);
            if (!hasAir && needsAir) hasAir = !state.isRedstoneConductor(level, pos);
            int listening = listens[direction.ordinal()];
            Effect effect = Effect.NONE;
            if (listening == 3 && depth > 0 && Stone.isWeathering(state) && canHappenTo(((Stone) state.getBlock()).kind())
                    && comes(false, level, side.immutable(), depth - 1)) {
                effect = Effect.WEATHER;
            } else if (listening >= 2 && hasIt(state)) {
                effect = Effect.WEATHER;
            } else {
                effect = strongEffect(state);
                if (effect == Effect.WEATHER) needsAir = false; // it comes, air or not
            }
            // what prevents it (lava for moss) wins over everything else: nothing more to look at
            if (effect == Effect.PREVENT) return false;
            if (effect == Effect.WEATHER) comes = true;
        }
        if (needsAir && !hasAir) return false;
        return comes && !(now && random.nextFloat() < NEVER);
    }

    /** By Direction.ordinal(): 1 = only to strong effects, 2 = also to neighbours that pass it on, 3 = also to weathering ones. */
    private int[] howSidesListen(Random random) {
        int many = howMany(random.nextFloat(), (float) sidesThatListen);
        Direction[] sides = Direction.values();
        // what Collections.shuffle does on a list of 6
        for (int i = sides.length; i > 1; i--) {
            int j = random.nextInt(i);
            Direction last = sides[i - 1];
            sides[i - 1] = sides[j];
            sides[j] = last;
        }
        int[] listens = new int[6];
        for (int i = 0; i < 6; i++) listens[sides[i].ordinal()] = i >= many ? 1 : random.nextFloat() < looseness ? 3 : 2;
        return listens;
    }

    /** How many of the six sides listen: more or fewer around this share of them. */
    private static int howMany(float random, float share) {
        final int n = 6;
        for (int x = 0; x <= n; x++) {
            float value = (-1f / (n * (n + 1f))) * (x * (2 * n * share - 2 * share - 2 * n + 1) + x * x * (1 - 2 * share) + (2 * share * n - 2 * n));
            if (random < value) return x;
        }
        return 0;
    }
}
