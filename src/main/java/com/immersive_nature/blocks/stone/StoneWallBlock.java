package com.immersive_nature.blocks.stone;

import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A wall of stone that is mossy or cracked, see {@link Stone}. */
public class StoneWallBlock extends WallBlock implements Stone {

    private final Kind kind;

    public StoneWallBlock(Kind kind, Properties settings) {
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
