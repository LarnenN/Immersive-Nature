package com.immersive_nature.blocks.soil_types;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Supplier;

/**
 * A grassy soil: the grass dies back to its bare soil where grass can't live (as on a grass block), and a hoe turns it
 * into the soil's farmland. Grassy silt: silt, silty farmland.
 */
public class GrassySoilBlock extends BaseSoilBlock {
    private final Supplier<? extends Block> bare;
    private final Supplier<? extends Block> farmland;

    public GrassySoilBlock(Properties properties, Supplier<? extends Block> bare, Supplier<? extends Block> farmland) {
        super(properties);
        this.bare = bare;
        this.farmland = farmland;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canBeGrass(state, level, pos)) {
            level.setBlockAndUpdate(pos, this.bare.get().defaultBlockState());
        }
        super.randomTick(state, level, pos, random);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        InteractionResult tilled = SoilTilling.till(level, pos, player, hand, () -> this.farmland.get().withPropertiesOf(state));
        return tilled != null ? tilled : super.use(state, level, pos, player, hand, hitResult);
    }
}
