package com.immersive_nature.events;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Fire burnt a block away (FireBlock.tryCatchFire): a listener may leave something else there instead of air. */
public final class FireConsumeEvent {
    private final BlockPos pos;
    private final Level level;
    private final BlockState state;
    private final Direction face;
    @Nullable
    private BlockState finalState;

    public FireConsumeEvent(BlockPos pos, Level level, BlockState state, Direction face) {
        this.pos = pos;
        this.level = level;
        this.state = state;
        this.face = face;
    }

    public BlockPos getPos() {
        return pos;
    }

    public Level getLevel() {
        return level;
    }

    public BlockState getState() {
        return state;
    }

    public Direction getFace() {
        return face;
    }

    public void setFinalState(BlockState state) {
        this.finalState = state;
    }

    @Nullable
    public BlockState getFinalState() {
        return finalState;
    }
}
