package com.immersive_nature.blocks.frosted;

import com.immersive_nature.util.BlockPairs;
import com.immersive_nature.blocks.ModBlockProperties;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.util.ParticleUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;


public interface Frosty {

    /** Blocks and what they are with frost on them (in the air it is a block of its own). */
    BlockPairs CLEAN_AND_FROSTY = new BlockPairs(pairs -> pairs
            .put(Blocks.AIR, ModBlocks.FROST.get())
            .put(Blocks.GLASS, ModBlocks.FROSTY_GLASS.get())
            .put(Blocks.FERN, ModBlocks.FROSTY_FERN.get())
            .put(Blocks.GRASS, ModBlocks.FROSTY_GRASS.get())
            .put(Blocks.GLASS_PANE, ModBlocks.FROSTY_GLASS_PANE.get()));

    private static BlockState withoutFrost(BlockState state) {
        return CLEAN_AND_FROSTY.previous(state).orElse(state);
    }

    BooleanProperty NATURAL = ModBlockProperties.NATURAL;

    default void tryUnFrost(BlockState state, ServerLevel level, BlockPos pos) {
        if (!state.getValue(NATURAL)) {
            return;
        }
        // heat, the Nether and rain falling on it melt it right away
        if (level.dimensionType().ultraWarm() || level.isRainingAt(pos) || level.isRainingAt(pos.above())
                || level.getBrightness(LightLayer.BLOCK, pos) > 7 - state.getLightBlock(level, pos)) {
            level.setBlockAndUpdate(pos, withoutFrost(state));
            return;
        }
        if (!level.isDay()) {
            return;
        }
        // Immersive Nature: in the day it melts through the morning, a little after sunrise and all of it by noon,
        // so mornings are white and days are not. Where it is cold enough to snow (winter) it stays in the shade
        // and indoors; there only the midday sun melts some of it.
        long time = level.getDayTime() % 24000; // 0 = sunrise, 6000 = noon, 12000 = sunset
        if (com.immersive_nature.seasons.Climate.isCold(level, pos)) {
            if (time >= 6000 && time < 12000 && level.canSeeSky(pos) && level.random.nextFloat() < 0.25f) {
                level.setBlockAndUpdate(pos, withoutFrost(state));
            }
            return;
        }
        float chance = time >= 18000 ? 0.1f : time < 6000 ? Math.max(0.1f, time / 6000f) : 1;
        if (level.random.nextFloat() < chance) {
            level.setBlockAndUpdate(pos, withoutFrost(state));
        }
    }

    default InteractionResult interactWithPlayer(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        net.minecraft.world.item.Item usedItem = stack.getItem(); // the stack may be used up below

        if (stack.getItem() instanceof FlintAndSteelItem) {
            level.playSound(player, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
            if (level.isClientSide()) ParticleUtil.drift(level, pos, ParticleTypes.SMOKE);
            if (player instanceof ServerPlayer) {
                if (!player.getAbilities().instabuild) stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
                level.setBlockAndUpdate(pos, withoutFrost(state));
                level.gameEvent(player, GameEvent.SHEAR, pos);
                player.awardStat(Stats.ITEM_USED.get(usedItem));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

}
