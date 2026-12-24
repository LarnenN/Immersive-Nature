package com.immersive_nature.entities;

import com.immersive_nature.reg.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class FallingPropaguleEntity extends FallingNatureEntity {

    public FallingPropaguleEntity(EntityType<? extends FallingBlockEntity> type, Level level) {
        super(type, level);
    }

    /** it still looks like one that hangs on the tree */
    @Override
    protected BlockState whileFalling(BlockState block) {
        BlockState falling = super.whileFalling(block);
        return falling.hasProperty(BlockStateProperties.HANGING) ? falling.setValue(BlockStateProperties.HANGING, true) : falling;
    }

    private FallingPropaguleEntity(Level level, BlockPos pos, BlockState state) {
        super(ModEntities.FALLING_PROPAGULE.get(), level, pos, state);
    }

    public static FallingPropaguleEntity fall(Level level, BlockPos pos, BlockState state) {
        return start(new FallingPropaguleEntity(level, pos, state), pos, state);
    }
}
