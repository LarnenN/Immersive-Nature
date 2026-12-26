package com.immersive_nature.events;

import com.immersive_nature.blocks.campfire.CampfireFuel;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.util.WeatheringHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;

/**
 * Fire and the player:
 * a water bottle puts fire out (idea from Better Burning by Darkhax, LGPL-2.1),
 * putting fire out with the hand hurts,
 * a burning arrow sets the place it hits on fire (idea from Fire Arrows by Mars, MIT),
 * campfires take fuel (see CampfireFuel).
 */
public final class FireEvents {

    private FireEvents() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(FireEvents::onRightClickBlock);
        MinecraftForge.EVENT_BUS.addListener(FireEvents::onBlockBreak);
        MinecraftForge.EVENT_BUS.addListener(FireEvents::onProjectileImpact);
        MinecraftForge.EVENT_BUS.addListener(FireEvents::onCampfireFuel);
        MinecraftForge.EVENT_BUS.addListener(FireEvents::onBlockPlaced);
        CampfireFuel.init();
    }

    /** A water bottle used on fire puts it out and becomes an empty bottle. */
    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!CommonConfigs.WATER_BOTTLE_EXTINGUISHES.get()) return;
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.POTION) || PotionUtils.getPotion(stack) != Potions.WATER) return;
        Player player = event.getEntity();
        if (!player.getAbilities().mayBuild) return;
        Level level = event.getLevel();
        // the fire itself, or the fire on the side of the block that was clicked
        BlockPos pos = event.getPos();
        if (!(level.getBlockState(pos).getBlock() instanceof BaseFireBlock)) {
            pos = pos.relative(event.getFace() != null ? event.getFace() : Direction.UP);
            if (!(level.getBlockState(pos).getBlock() instanceof BaseFireBlock)) return;
        }
        if (!level.isClientSide) {
            level.removeBlock(pos, false);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F);
            ((ServerLevel) level).sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                    pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, 8, 0.25, 0.1, 0.25, 0.01);
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }

    /** Putting fire out with a punch hurts (1 health point by default) (fire resistance protects, as from any fire). */
    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getState().getBlock() instanceof BaseFireBlock)) return;
        Player player = event.getPlayer();
        if (player == null || player.isCreative() || player.isSpectator()) return;
        float damage = CommonConfigs.PUNCH_FIRE_DAMAGE.get().floatValue();
        if (damage > 0) player.hurt(player.damageSources().inFire(), damage);
    }

    /** Fire can burn here: nothing is in the way, or only soot, which burns away. */
    public static boolean isFreeForFire(BlockState state) {
        return state.isAir() || state.is(ModTags.FIRE_REPLACEABLE);
    }

    /** A burning arrow sets the side of the block it hits on fire, burning away grass in the way. */
    private static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!CommonConfigs.FIRE_ARROWS.get()) return;
        if (!(event.getProjectile() instanceof AbstractArrow arrow) || !arrow.isOnFire()) return;
        if (!(arrow.level() instanceof ServerLevel level)) return;
        if (!(event.getRayTraceResult() instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;

        BlockPos firePos = hit.getBlockPos().relative(hit.getDirection());
        BlockState there = level.getBlockState(firePos);
        boolean burnsAway = there.is(ModTags.BURNED_BY_FIRE_ARROWS);
        if (!burnsAway && !isFreeForFire(there) || !WeatheringHelper.mayChange(arrow, level, firePos, hit.getDirection())) return;
        if (burnsAway) level.destroyBlock(firePos, false);
        BlockState fire = BaseFireBlock.getState(level, firePos);
        if (fire.canSurvive(level, firePos)) level.setBlock(firePos, fire, Block.UPDATE_ALL_IMMEDIATE);
    }

    /** A burnable item used on a campfire (lit or not) goes in as fuel, one at a time. */
    private static void onCampfireFuel(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!CampfireFuel.isFuel(stack) || event.getEntity().isSpectator()) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CampfireBlock)) return;
        if (!(level.getBlockEntity(pos) instanceof CampfireBlockEntity campfire)) return;
        // food that can be cooked here goes on the campfire as usual
        if (campfire.getCookableRecipe(stack).isPresent()) return;
        if (((CampfireFuel.Holder) campfire).immersiveNature$getFuel() < 0) return;

        if (!level.isClientSide) {
            if (!CampfireFuel.addFuel(level, pos, state, campfire)) return;
            if (!event.getEntity().getAbilities().instabuild) stack.shrink(1);
            level.playSound(null, pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
        } else if (((CampfireFuel.Holder) campfire).immersiveNature$getFuel() >= CampfireFuel.maxFuel()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }

    /** A campfire placed by a player starts with its fuel from the config. */
    private static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        if (!(event.getPlacedBlock().getBlock() instanceof CampfireBlock)) return;
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof CampfireBlockEntity campfire) {
            ((CampfireFuel.Holder) campfire).immersiveNature$setFuel(CampfireFuel.startFuel());
            campfire.setChanged();
            if (event.getLevel() instanceof Level level) level.sendBlockUpdated(event.getPos(), event.getPlacedBlock(), event.getPlacedBlock(), Block.UPDATE_ALL);
        }
    }
}
