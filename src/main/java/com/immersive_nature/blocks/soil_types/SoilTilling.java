package com.immersive_nature.blocks.soil_types;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** The hoe on one of our soils: the same sound, tool wear and statistic as a vanilla hoe on dirt. */
public final class SoilTilling {
    private SoilTilling() {
    }

    /** With a hoe in hand the soil becomes the farmland given (worked out only on the server); null without a hoe. */
    @Nullable
    public static InteractionResult till(Level level, BlockPos pos, Player player, InteractionHand hand, Supplier<BlockState> farmland) {
        ItemStack stack = player.getItemInHand(hand);
        Item item = stack.getItem();
        if (!(item instanceof HoeItem)) {
            return null;
        }
        level.playSound(player, pos, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 1.0f, 1.0f);
        stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
        if (player instanceof ServerPlayer) {
            level.setBlockAndUpdate(pos, farmland.get());
            player.awardStat(Stats.ITEM_USED.get(item));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
