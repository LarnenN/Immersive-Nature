package com.immersive_nature.blocks.stone;

import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A slab of stone that is mossy or cracked, see {@link Stone}. */
public class StoneSlabBlock extends SlabBlock implements Stone {

    private final Kind kind;

    public StoneSlabBlock(Kind kind, Properties settings) {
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
