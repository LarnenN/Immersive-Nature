package com.immersive_nature.blocks.rusty;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.gameevent.GameEvent;

//affected by rust but cannot rust itself (waxed)
public class RustAffectedTrapdoorBlock extends TrapDoorBlock {
    private final Rustable.RustLevel rustLevel;

    public RustAffectedTrapdoorBlock(Rustable.RustLevel rustLevel, Properties properties, BlockSetType type) {
        super(properties, type);
        this.rustLevel = rustLevel;
    }

    public void playOpenCloseSound(Level level, BlockPos pos, boolean open) {
        level.levelEvent(null, open ? 1011 : 1006, pos, 0);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean notify) {
        boolean hasPower = level.hasNeighborSignal(pos);
        if (hasPower != state.getValue(POWERED)) { // checks if redstone input has changed
            Rustable.RustLevel age = this.getAge();
            if (age == Rustable.RustLevel.UNAFFECTED) {
                if (!this.defaultBlockState().is(block) && hasPower != state.getValue(POWERED)) {
                    if (hasPower != state.getValue(OPEN)) {
                        this.playOpenCloseSound(level, pos, hasPower);
                        level.gameEvent(null, hasPower ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
                    }
                    level.setBlock(pos, state.setValue(POWERED, hasPower).setValue(OPEN, hasPower), 2);
                }
            } else if (age != Rustable.RustLevel.RUSTED) {
                // opens in the next tick, closes after 0.5 seconds (exposed) or 1 second (weathered)
                level.scheduleTick(pos, this, hasPower ? 1 : age == Rustable.RustLevel.EXPOSED ? 10 : 20);
                level.setBlock(pos, state.setValue(POWERED, hasPower), Block.UPDATE_CLIENTS);
            } else {
                if (hasPower && !state.getValue(POWERED)) { // if its recieving power but the blockstate says unpowered, that means it has just been powered on this tick
                    state = state.cycle(OPEN);
                    this.playOpenCloseSound(level, pos, state.getValue(OPEN));
                    level.gameEvent(null, state.getValue(OPEN) ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
                }
                level.setBlock(pos, state.setValue(POWERED, hasPower).setValue(OPEN, state.getValue(OPEN)), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (this.getAge() == Rustable.RustLevel.EXPOSED || this.getAge() == Rustable.RustLevel.WEATHERED) {
            state = state.cycle(OPEN);
            this.playOpenCloseSound(level, pos, state.getValue(OPEN)); // if it is powered, play open sound, else play close sound
            level.gameEvent(null, state.getValue(OPEN) ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos); // same principle here
            level.setBlock(pos, state.setValue(OPEN, state.getValue(OPEN)), Block.UPDATE_CLIENTS); // set open to match the powered state (powered true, open true)
        }
    }

    public Rustable.RustLevel getAge() {
        return this.rustLevel;
    }

}
