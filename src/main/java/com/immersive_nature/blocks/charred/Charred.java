package com.immersive_nature.blocks.charred;

import com.immersive_nature.blocks.ModBlockProperties;
import com.immersive_nature.reg.ModParticles;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.util.ParticleUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.extensions.IForgeBlock;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

public interface Charred extends Fallable, IForgeBlock {

    BooleanProperty SMOLDERING = ModBlockProperties.SMOLDERING;
    /** what other mods count as flint and steel */
    TagKey<Item> FLINT_AND_STEELS = ItemTags.create(new ResourceLocation("forge", "tools/flint_and_steel"));

    /** Mobs go around what smolders, as around magma and campfires. */
    @Override
    @Nullable
    default BlockPathTypes getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        return state.getValue(SMOLDERING) ? BlockPathTypes.DAMAGE_FIRE : null;
    }

    default void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int temperature = 0;
        boolean isTouchingWater = false;
        boolean wetBiome = com.immersive_nature.util.TickingChunk.biome(level, pos).is(ModTags.WET);
        for (Direction direction : Direction.values()) {
            var targetPos = pos.relative(direction);
            BlockState neighborState = level.getBlockState(targetPos);
            boolean wet = level.isRainingAt(targetPos) || neighborState.getFluidState().getType() == Fluids.FLOWING_WATER || neighborState.getFluidState().getType() == Fluids.WATER;
            if (wet) {
                isTouchingWater = true;
            }
            if (wet || wetBiome) {
                temperature--;
            } else if (neighborState.is(ModTags.MAGMA_SOURCE) || neighborState.is(BlockTags.FIRE)) {
                temperature++;
            }
        }
        if (temperature < 0 || isTouchingWater) {
            if (state.getValue(SMOLDERING)) {
                level.setBlockAndUpdate(pos, state.setValue(SMOLDERING, false));
            }
        } else if (temperature > 0 && !state.getValue(SMOLDERING)) {
            level.setBlockAndUpdate(pos, state.setValue(SMOLDERING, true));
        }
    }

    default void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(16) == 0 && FallingBlock.isFree(level.getBlockState(pos.below()))) {
            double d = (double) pos.getX() + random.nextDouble();
            double e = (double) pos.getY() - 0.05;
            double f = (double) pos.getZ() + random.nextDouble();
            level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), d, e, f, 0.0, 0.0, 0.0);
        }
        if (state.getValue(SMOLDERING)) {
            int i = pos.getX();
            int j = pos.getY();
            int k = pos.getZ();
            double d = (double) i + random.nextDouble();
            double e = (double) j + random.nextDouble();
            double f = (double) k + random.nextDouble();
            level.addParticle(ModParticles.EMBERSPARK.get(), d, e, f, 0.1D, 3D, 0.1D);
        }
    }

    default void onEntityStepOn(BlockState state, Entity entity) {
        if (state.getValue(SMOLDERING)) {
            if (!entity.fireImmune() && entity instanceof LivingEntity && !EnchantmentHelper.hasFrostWalker((LivingEntity) entity)) {
                entity.hurt(entity.damageSources().hotFloor(), 1.0F);
            }
        }
    }

    /** a water bottle that flies through the block (a fence, stairs) puts it out */
    default void onTouched(BlockState state, BlockPos pos, Entity entity) {
        if (entity instanceof ThrownPotion bottle && PotionUtils.getPotion(bottle.getItem()) == Potions.WATER) splash(state, pos, bottle);
    }

    /** the water of a thrown bottle puts the block out; a bottle thrown by a mob only where mobs may change blocks */
    default void splash(BlockState state, BlockPos pos, ThrownPotion bottle) {
        if (!state.getValue(SMOLDERING) || !(bottle.level() instanceof ServerLevel level)) return;
        Entity thrower = bottle.getOwner();
        if (thrower != null && !(thrower instanceof Player) && !ForgeEventFactory.getMobGriefingEvent(level, thrower)) return;
        level.setBlockAndUpdate(pos, state.setValue(SMOLDERING, false));
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.5F);
        level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 10, 0.15, 0.15, 0.15, 0.005);
        level.gameEvent(bottle, GameEvent.BLOCK_CHANGE, pos);
    }

    IntegerProperty OVERHANG = ModBlockProperties.OVERHANG;

    default int getOverhang(Level level, BlockPos pos) {
        int overhang = 2;
        for (var dir : Direction.values()) {
            if (dir == Direction.DOWN) {
                var free = FallingBlock.isFree(level.getBlockState(pos.below())) && pos.getY() >= level.getMinBuildHeight();
                if (!free) {
                    overhang = 0;
                    break;
                }
            }
            else if (dir != Direction.UP) {
                BlockPos neighborPos = pos.relative(dir);
                var neighbor = level.getBlockState(neighborPos);
                if (neighbor.hasProperty(OVERHANG)) {
                    if(neighbor.getValue(OVERHANG) == 0){
                        overhang = 1;
                        break;
                    }
                }
                else if(neighbor.isFaceSturdy(level, neighborPos, dir.getOpposite())){
                    overhang = 1;
                    break;
                }
            }
        }
        return overhang;
    }

    default void updateOverhang(BlockState state, Level level, BlockPos pos) {
        int supported = getOverhang(level, pos);
        if (supported != state.getValue(OVERHANG)) {
            level.setBlockAndUpdate(pos, state.setValue(OVERHANG, supported));
        }
        if (supported==2) {
            level.scheduleTick(pos, state.getBlock(), 1);
        }
    }


    @Override
    default void onLand(Level level, BlockPos pos, BlockState blockState, BlockState blockState2, FallingBlockEntity fallingBlock) {
    }

    default InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (state.getValue(SMOLDERING)) {
            level.playSound(player, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 1.0f);
            if (level.isClientSide()) {
                ParticleUtils.spawnParticlesOnBlockFaces(level, pos, ModParticles.EMBERSPARK.get(), UniformInt.of(3, 5));
                ParticleUtil.drift(level, pos, ParticleTypes.SMOKE);
            } else {
                level.setBlockAndUpdate(pos, state.setValue(SMOLDERING, Boolean.FALSE));
            }
            return InteractionResult.SUCCESS;
        }
        return light(level, pos, state.setValue(SMOLDERING, Boolean.TRUE), player, hand) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    /**
     * Flint and steel or a fire charge in the hand makes charred wood smolder: the blocks and the branches of Dynamic
     * Trees.
     *
     * @param lit what the block is when it smolders
     * @return false when the player holds neither of them
     */
    static boolean light(Level level, BlockPos pos, BlockState lit, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Item item = stack.getItem();
        boolean charge = item instanceof FireChargeItem;
        if (!charge && !(item instanceof FlintAndSteelItem) && !stack.is(FLINT_AND_STEELS)) return false;
        level.playSound(player, pos, charge ? SoundEvents.FIRECHARGE_USE : SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
        ParticleUtils.spawnParticlesOnBlockFaces(level, pos, ModParticles.EMBERSPARK.get(), UniformInt.of(3, 5));
        if (!player.getAbilities().instabuild) {
            if (charge) stack.shrink(1);
            else stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, lit);
            player.awardStat(Stats.ITEM_USED.get(item));
        }
        return true;
    }
}
