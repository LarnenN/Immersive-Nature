package com.immersive_nature.entities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A block of nature that falls in its own way, not like sand: icicles, layers (leaves, ash), mangrove propagules. */
public abstract class FallingNatureEntity extends FallingBlockEntity {

    protected FallingNatureEntity(EntityType<? extends FallingBlockEntity> type, Level level) {
        super(type, level);
    }

    /** A block that starts to fall from this place. */
    protected FallingNatureEntity(EntityType<? extends FallingBlockEntity> type, Level level, BlockPos pos, BlockState block) {
        this(type, level);
        this.blocksBuilding = true;
        this.blockState = whileFalling(block);
        this.setPos(pos.getX() + 0.5, pos.getY() + (1 - this.getBbHeight()) / 2, pos.getZ() + 0.5);
        this.setStartPos(this.blockPosition());
        this.setOldPosAndRot();
    }

    /** What the block looks like in the air: it takes no water with it. */
    protected BlockState whileFalling(BlockState block) {
        return block.hasProperty(BlockStateProperties.WATERLOGGED) ? block.setValue(BlockStateProperties.WATERLOGGED, false) : block;
    }

    /** Takes the block out of the world (water stays) and lets it fall. */
    protected static <T extends FallingNatureEntity> T start(T falling, BlockPos pos, BlockState block) {
        falling.level().setBlock(pos, block.getFluidState().createLegacyBlock(), 3);
        falling.level().addFreshEntity(falling);
        return falling;
    }
}
