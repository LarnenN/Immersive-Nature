package com.immersive_nature.blocks.soil_types;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Supplier;

/** A plain soil that a hoe turns into its own farmland: loam into loamy farmland, silt into silty farmland. */
public class TillableSoilBlock extends Block {
    private final Supplier<? extends Block> farmland;

    public TillableSoilBlock(Properties properties, Supplier<? extends Block> farmland) {
        super(properties);
        this.farmland = farmland;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        InteractionResult tilled = SoilTilling.till(level, pos, player, hand, () -> this.farmland.get().withPropertiesOf(state));
        return tilled != null ? tilled : super.use(state, level, pos, player, hand, hitResult);
    }
}
