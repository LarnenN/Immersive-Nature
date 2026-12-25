package com.immersive_nature.blocks.stone;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A block of stone that is mossy or cracked, see {@link Stone}. */
public class StoneBlock extends Block implements Stone {

    private final Kind kind;

    public StoneBlock(Kind kind, Properties settings) {
        super(settings);
        this.kind = kind;
    }

    @Override
    public Kind kind() {
        return kind;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return Stone.isWeathering(state);
    }
}
