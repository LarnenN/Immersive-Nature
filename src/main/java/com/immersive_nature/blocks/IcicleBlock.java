package com.immersive_nature.blocks;

import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.entities.FallingIcicleEntity;
import com.immersive_nature.entities.IcicleBlockEntity;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.seasons.Climate;
import com.immersive_nature.util.AreaTemplates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.Random;
import java.util.function.Predicate;

public class IcicleBlock extends PointedDripstoneBlock implements EntityBlock {

    public IcicleBlock(Properties settings) {
        super(settings);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return makesBlockEntity(state) ? new IcicleBlockEntity(pos, state) : null;
    }

    /** Only the bottom tip of a hanging icicle has a block entity (it hears noises and makes the icicle fall). */
    public static boolean makesBlockEntity(BlockState state) {
        return state.getValue(TIP_DIRECTION) == Direction.DOWN && state.getValue(THICKNESS) == DripstoneThickness.TIP;
    }


    @Nullable
    @Override
    public <T extends BlockEntity> GameEventListener getListener(ServerLevel serverLevel, T blockEntity) {
        return blockEntity instanceof IcicleBlockEntity t ? t : null;
    }

    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hitResult, Projectile projectile) {
        BlockPos blockpos = hitResult.getBlockPos();
        if (!level.isClientSide && projectile.mayInteract(level, blockpos) && projectile.getDeltaMovement().length() > 0.6D) {
            level.destroyBlock(blockpos, true);
        }
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return isValidIciclePlacement(level, pos, state.getValue(TIP_DIRECTION));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        if (dir != Direction.UP && dir != Direction.DOWN) {
            return state;
        } else {
            Direction direction = state.getValue(TIP_DIRECTION);
            if (direction == Direction.DOWN && level.getBlockTicks().hasScheduledTick(pos, this)) {
                return state;
            } else if (dir == direction.getOpposite() && !this.canSurvive(state, level, pos)) {
                if (direction == Direction.DOWN) {
                    level.scheduleTick(pos, this, 2);
                } else {
                    level.scheduleTick(pos, this, 1);
                }

                return state;
            } else {
                boolean flag = state.getValue(THICKNESS) == DripstoneThickness.TIP_MERGE;
                DripstoneThickness dripstonethickness = calculateIcicleThickness(level, pos, direction, flag);
                return state.setValue(THICKNESS, dripstonethickness);
            }
        }
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if (state.getValue(TIP_DIRECTION) == Direction.UP && state.getValue(THICKNESS) == DripstoneThickness.TIP) {
            entity.causeFallDamage(fallDistance + 2.0F, 3.5F, level.damageSources().fall());

        } else {
            entity.causeFallDamage(fallDistance, 1.0F, level.damageSources().fall());
        }
    }



    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (canDrip(state)) {
            float f = random.nextFloat();
            if (!(f > 0.12F)) {
                var optional = getFluidAboveStalactite(level, pos, state);
                if (optional.filter(fluid -> (isValidDripFluid(fluid) ||
                        (!Climate.isCold(level, pos) && f < 0.02f))).isPresent()) {
                    spawnDripParticle(level, pos, state, optional.get());
                }
            }
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isIcicleFacingDirection(state, Direction.UP) && !this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        } else {
            spawnFallingIcicle(state, level, pos);
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isRoot(state, level, pos)) growHanging(level, pos, random);
        if (level.getBrightness(LightLayer.BLOCK, pos) > 13 - state.getLightBlock(level, pos) || level.dimension() == Level.NETHER) {
            level.removeBlock(pos, false);
        } else if (isTip(state, true) && level.isDay() && !level.isRaining() && !Climate.isCold(level, pos)) {
            // Immersive Nature: icicles melt on warm days, warm by the season (Serene Seasons), and from the tip:
            // long ones get shorter instead of crashing down
            level.removeBlock(pos, false);
        }
    }

    /** A piece that is no longer the hanging tip stops listening. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (newState.is(this) && makesBlockEntity(state) && !makesBlockEntity(newState)) level.removeBlockEntity(pos);
        super.onRemove(state, level, pos, newState, moving);
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        LevelAccessor levelAccess = ctx.getLevel();
        BlockPos blockPos = ctx.getClickedPos();
        Direction direction = ctx.getNearestLookingVerticalDirection().getOpposite();
        Direction direction2 = calculateTipDirection(levelAccess, blockPos, direction);
        if (direction2 == null) {
            return null;
        } else {
            boolean bl = !ctx.isSecondaryUseActive();
            DripstoneThickness thickness = calculateIcicleThickness(levelAccess, blockPos, direction2, bl);
            return thickness == null ? null : this.defaultBlockState().setValue(TIP_DIRECTION, direction2).setValue(THICKNESS, thickness).setValue(WATERLOGGED, levelAccess.getFluidState(blockPos).getType() == Fluids.WATER);
        }
    }

    @Override
    public void onBrokenAfterFall(Level level, BlockPos pos, FallingBlockEntity fallingBlockEntity) {
        if (!fallingBlockEntity.isSilent()) {
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(this.defaultBlockState()));
        }
    }

    private void spawnFallingIcicle(BlockState state, ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos mutable = pos.mutable();

        //check if it can fall first
        for (BlockState blockstate = state; isIcicle(blockstate); blockstate = level.getBlockState(mutable)) {
            if (!this.canSurvive(blockstate, level, mutable)) break;
            if (isTip(blockstate, true)) {
                if (!FallingBlock.isFree(level.getBlockState(mutable.below()))) return;
                break;
            }
            mutable.move(Direction.DOWN);
        }

        mutable = pos.mutable();

        for (BlockState blockstate = state; isIcicle(blockstate); blockstate = level.getBlockState(mutable)) {
            FallingBlockEntity fallingblockentity = FallingIcicleEntity.fall(level, mutable, blockstate);
            if (isTip(blockstate, true)) {
                int i = Math.max(1 + pos.getY() - mutable.getY(), 6);
                float f = (float) i;
                fallingblockentity.setHurtsEntities(f, 40);
                break;
            }

            mutable.move(Direction.DOWN);
        }
    }

    /** How often a hanging icicle grows on a random tick of its first piece (config ice.icicle_growth_speed 1). */
    private static final double GROWTH_CHANCE = 0.1;
    /** With water above the block it hangs from it grows this many times as fast... */
    private static final int WATER_SPEED = 4;
    /** ...and up to this long. */
    private static final int WATER_LENGTH = 8;

    /**
     * Immersive Nature: on clear cold days the sun melts a little of the snow and ice above, and hanging icicles grow at
     * the tip. Each grows to its own length, 1 to ice.icicle_max_length by its place, and leaves room to walk below it.
     * With water above the block it hangs from an icicle grows faster and longer, down to the ground, and its drops build
     * a standing one below.
     */
    private static void growHanging(ServerLevel level, BlockPos root, RandomSource random) {
        double chance = GROWTH_CHANCE * CommonConfigs.ICICLE_GROWTH_SPEED.get();
        float roll = random.nextFloat();
        if (roll >= chance * WATER_SPEED) return;
        boolean water = level.getFluidState(root.above(2)).is(FluidTags.WATER);
        if (!water && roll >= chance) return;
        if (!level.isDay() || level.isRaining() || level.isThundering() || !Climate.isCold(level, root)) return;

        int most = CommonConfigs.ICICLE_MAX_LENGTH.get();
        most = water ? Math.max(most, WATER_LENGTH) : lengthAt(root, most);
        BlockPos tip = root;
        while (isIcicle(level.getBlockState(tip.below()))) tip = tip.below();
        if (root.getY() - tip.getY() + 1 >= most) return;
        BlockState state = level.getBlockState(tip);
        if (!canDrip(state) || !canTipGrow(state, level, tip)) return;
        if (water) {
            if (random.nextInt(WATER_SPEED) == 0) growStalagmiteBelow(level, tip);
        } else if (!level.isEmptyBlock(tip.below()) || !level.isEmptyBlock(tip.below(2)) || !level.isEmptyBlock(tip.below(3))) {
            return;
        }
        grow(level, tip, Direction.DOWN);
    }

    /** The length an icicle at this place grows to: 1 to most, always the same for the same place. */
    private static int lengthAt(BlockPos root, int most) {
        Random random = AreaTemplates.random(Mth.getSeed(root));
        random.nextInt(); // (used by WeatheringHelper.isIciclePos to pick the place)
        random.nextInt();
        return 1 + random.nextInt(most);
    }

    private static void growStalagmiteBelow(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos mutable = pos.mutable();

        for (int i = 0; i < 10; ++i) {
            mutable.move(Direction.DOWN);
            BlockState blockState = level.getBlockState(mutable);
            if (!blockState.getFluidState().isEmpty()) {
                return;
            }

            if (isUnmergedTipWithDirection(blockState, Direction.UP) && canTipGrow(blockState, level, mutable)) {
                grow(level, mutable, Direction.UP);
                return;
            }

            if (isValidIciclePlacement(level, mutable, Direction.UP) && !level.isWaterAt(mutable.below())) {
                grow(level, mutable.below(), Direction.UP);
                return;
            }
        }

    }

    private static void grow(ServerLevel level, BlockPos pos, Direction direction) {
        BlockPos blockPos = pos.relative(direction);
        BlockState blockState = level.getBlockState(blockPos);
        if (isUnmergedTipWithDirection(blockState, direction.getOpposite())) {
            createMergedTips(blockState, level, blockPos);
        } else if (blockState.isAir() || blockState.is(Blocks.WATER)) {
            createIcicle(level, blockPos, direction, DripstoneThickness.TIP);
        }

    }

    private static void createIcicle(LevelAccessor level, BlockPos pos, Direction direction, DripstoneThickness thickness) {
        BlockState blockState = ModBlocks.ICICLE.get().defaultBlockState().setValue(TIP_DIRECTION, direction).setValue(THICKNESS, thickness).setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        level.setBlock(pos, blockState, 3);
    }

    private static void createMergedTips(BlockState state, LevelAccessor level, BlockPos pos) {
        BlockPos blockPos2;
        BlockPos blockPos;
        if (state.getValue(TIP_DIRECTION) == Direction.UP) {
            blockPos = pos;
            blockPos2 = pos.above();
        } else {
            blockPos2 = pos;
            blockPos = pos.below();
        }

        createIcicle(level, blockPos2, Direction.DOWN, DripstoneThickness.TIP_MERGE);
        createIcicle(level, blockPos, Direction.UP, DripstoneThickness.TIP_MERGE);
    }

    private static void spawnDripParticle(Level level, BlockPos pos, BlockState state, Fluid fluid) {
        Vec3 vec3d = state.getOffset(level, pos);
        double e = pos.getX() + 0.5D + vec3d.x;
        double f = pos.getY() + 0;
        double g = pos.getZ() + 0.5D + vec3d.z;
        ParticleOptions particleEffect = ParticleTypes.DRIPPING_DRIPSTONE_WATER;
        level.addParticle(particleEffect, e, f, g, 0.0D, 0.0D, 0.0D);
    }

    @Nullable
    private static Direction calculateTipDirection(LevelReader level, BlockPos pos, Direction direction) {
        Direction direction2;
        if (isValidIciclePlacement(level, pos, direction)) {
            direction2 = direction;
        } else {
            if (!isValidIciclePlacement(level, pos, direction.getOpposite())) {
                return null;
            }

            direction2 = direction.getOpposite();
        }

        return direction2;
    }

    private static DripstoneThickness calculateIcicleThickness(LevelReader level, BlockPos pos, Direction direction, boolean tryMerge) {
        Direction direction2 = direction.getOpposite();
        BlockState blockState = level.getBlockState(pos.relative(direction));
        if (isIcicleFacingDirection(blockState, direction2)) {
            return !tryMerge && blockState.getValue(THICKNESS) != DripstoneThickness.TIP_MERGE ? DripstoneThickness.TIP : DripstoneThickness.TIP_MERGE;
        } else if (!isIcicleFacingDirection(blockState, direction)) {
            return DripstoneThickness.TIP;
        } else {
            DripstoneThickness thickness = blockState.getValue(THICKNESS);
            if (thickness != DripstoneThickness.TIP && thickness != DripstoneThickness.TIP_MERGE) {
                BlockState blockState2 = level.getBlockState(pos.relative(direction2));
                return !isIcicleFacingDirection(blockState2, direction) ? DripstoneThickness.BASE : DripstoneThickness.MIDDLE;
            } else {
                return DripstoneThickness.FRUSTUM;
            }
        }
    }

    public static boolean canDrip(BlockState state) {
        return isIcicle(state) && state.getValue(THICKNESS) == DripstoneThickness.TIP && !(Boolean) state.getValue(WATERLOGGED);
    }

    private static boolean canTipGrow(BlockState state, ServerLevel level, BlockPos pos) {
        Direction direction = state.getValue(TIP_DIRECTION);
        BlockPos blockPos = pos.relative(direction);
        BlockState blockState = level.getBlockState(blockPos);
        if (!blockState.getFluidState().isEmpty()) {
            return false;
        } else {
            return blockState.isAir() || isUnmergedTipWithDirection(blockState, direction.getOpposite());
        }
    }

    private static Optional<BlockPos> getSupportingPos(Level level, BlockPos pos, BlockState state) {
        Direction direction = state.getValue(TIP_DIRECTION);
        Predicate<BlockState> predicate = (statex) -> statex.is(ModBlocks.ICICLE.get()) && statex.getValue(TIP_DIRECTION) == direction;
        return searchInDirection(level, pos, direction.getOpposite().getAxisDirection(), predicate, (statex) -> !statex.is(ModBlocks.ICICLE.get()), 11);
    }

    private static boolean isValidIciclePlacement(LevelReader level, BlockPos pos, Direction direction) {
        BlockPos blockPos = pos.relative(direction.getOpposite());
        BlockState blockState = level.getBlockState(blockPos);
        return (blockState.is(BlockTags.LEAVES) || canSupportCenter(level, blockPos, direction)) || isIcicleFacingDirection(blockState, direction);
    }

    private static boolean isTip(BlockState state, boolean allowMerged) {
        if (!state.is(ModBlocks.ICICLE.get())) {
            return false;
        } else {
            DripstoneThickness thickness = state.getValue(THICKNESS);
            return thickness == DripstoneThickness.TIP || allowMerged && thickness == DripstoneThickness.TIP_MERGE;
        }
    }

    private static boolean isUnmergedTipWithDirection(BlockState state, Direction direction) {
        return isTip(state, false) && state.getValue(TIP_DIRECTION) == direction;
    }

    private static boolean isIcicle(BlockState state) {
        return isIcicleFacingDirection(state, Direction.DOWN);
    }


    /** The first piece of a hanging icicle, right under its block. */
    private static boolean isRoot(BlockState state, LevelReader level, BlockPos pos) {
        return isIcicle(state) && !level.getBlockState(pos.above()).is(ModBlocks.ICICLE.get());
    }

    private static boolean isIcicleFacingDirection(BlockState state, Direction direction) {
        return state.is(ModBlocks.ICICLE.get()) && state.getValue(TIP_DIRECTION) == direction;
    }

    private static Optional<Fluid> getFluidAboveStalactite(Level level, BlockPos pos, BlockState state) {
        return !isIcicle(state) ? Optional.empty() : getSupportingPos(level, pos, state).map((posx) -> level.getFluidState(posx.above()).getType());
    }

    private static boolean isValidDripFluid(Fluid fluid) {
        return fluid == Fluids.WATER;
    }

    private static Optional<BlockPos> searchInDirection(LevelAccessor level, BlockPos pos, Direction.AxisDirection direction, Predicate<BlockState> continuePredicate, Predicate<BlockState> stopPredicate, int range) {
        Direction direction2 = Direction.get(direction, Direction.Axis.Y);
        BlockPos.MutableBlockPos mutable = pos.mutable();

        for (int i = 1; i < range; ++i) {
            mutable.move(direction2);
            BlockState blockState = level.getBlockState(mutable);
            if (stopPredicate.test(blockState)) {
                return Optional.of(mutable.immutable());
            }

            if (level.isOutsideBuildHeight(mutable.getY()) || !continuePredicate.test(blockState)) {
                return Optional.empty();
            }
        }

        return Optional.empty();
    }
}

