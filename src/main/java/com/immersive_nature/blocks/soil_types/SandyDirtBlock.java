package com.immersive_nature.blocks.soil_types;

import com.immersive_nature.reg.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class SandyDirtBlock extends FallingBlock {
    public SandyDirtBlock(Properties properties) {
        super(properties);
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        InteractionResult tilled = SoilTilling.till(level, pos, player, hand, () -> ModBlocks.SANDY_FARMLAND.get().withPropertiesOf(state));
        if (tilled != null) return tilled;
        return super.use(state, level, pos, player, hand, hitResult);
    }

    public int getDustColor(BlockState state, BlockGetter level, BlockPos pos) {
        return 0xd3b893;
    }
}
