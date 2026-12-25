package com.immersive_nature.blocks.stone;

import com.immersive_nature.blocks.ModStairBlock;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A flight of stairs of stone that is mossy or cracked, see {@link Stone}. */
public class StoneStairsBlock extends ModStairBlock implements Stone {

    private final Kind kind;

    public StoneStairsBlock(Kind kind, Supplier<Block> base, Properties settings) {
        super(base, settings);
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
