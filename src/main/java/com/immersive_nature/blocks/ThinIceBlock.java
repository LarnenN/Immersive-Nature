package com.immersive_nature.blocks;

import com.immersive_nature.data.block_growths.growths.builtin.IceGrowth;
import com.immersive_nature.reg.ModSoundEvents;
import com.immersive_nature.reg.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ThinIceBlock extends IceBlock implements LiquidBlockContainer, KeepsFluid {

    protected static final VoxelShape SHAPE = Block.box(0.0, 12.0, 0.0, 16.0, 16.0, 16.0);

    public static final IntegerProperty CRACKED = ModBlockProperties.CRACKED;
    public static final BooleanProperty CAN_EXPAND = ModBlockProperties.CAN_EXPAND;

    public ThinIceBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.stateDefinition.any().setValue(CRACKED, 0).setValue(CAN_EXPAND, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(CRACKED, CAN_EXPAND);
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    //block growth always calls can survive before placing so this gets called
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!isDimEnoughToForm(state, level, pos)) return false;
        BlockState upState = level.getBlockState(pos.above());
        return state.getFluidState().is(Fluids.WATER) && !upState.getFluidState().is(Fluids.WATER);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext blockPlaceContext) {
        Level level = blockPlaceContext.getLevel();
        BlockPos pos = blockPlaceContext.getClickedPos();
        return getPlacement(level, pos);
    }

    private BlockState getPlacement(Level level, BlockPos pos) {

        boolean hasIce = false;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (canExpand(level, pos.relative(dir))) {
                hasIce = true;
                break;
            }
        }
        return this.defaultBlockState().setValue(CAN_EXPAND, hasIce);
    }

    public boolean canExpand(Level level, BlockPos pos){
        return level.getBlockState(pos).is(ModTags.ICE) && com.immersive_nature.seasons.Climate.isCold(level, pos);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // in the Nether it goes up in steam like all ice there
        if (level.dimensionType().ultraWarm()) {
            IceGrowth.steam(level, pos);
            level.setBlockAndUpdate(pos, under(level));
            return;
        }

        if (level.getBrightness(LightLayer.BLOCK, pos) > 11 - state.getLightBlock(level, pos)) {
            this.melt(state, level, pos);
        }

        // thin ice melts on warm (not freezing) days without rain, and where it is too bright
        boolean warmDay = !level.isRaining() && level.isDay() && !com.immersive_nature.seasons.Climate.isCold(level, pos);
        if (warmDay || !isDimEnoughToForm(state, level, pos)) {
            level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        }
    }

    /** What is left where thin ice breaks or melts: the water under it, in the Nether nothing. */
    private static BlockState under(Level level) {
        return (level.dimensionType().ultraWarm() ? Blocks.AIR : Blocks.WATER).defaultBlockState();
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, under(level).getFluidState());
    }

    private boolean isDimEnoughToForm(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBrightness(LightLayer.BLOCK, pos) < 7 - state.getLightBlock(level, pos);
    }


    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        int i = state.getValue(CRACKED);
        // Feather Falling lands softly: the ice holds (the fall itself hurts as on any block)
        boolean soft = !(entity instanceof LivingEntity living) || EnchantmentHelper.getEnchantmentLevel(Enchantments.FALL_PROTECTION, living) > 0;
        if (!soft && !level.isClientSide && level.random.nextFloat() < fallDistance - 0.5f && (entity instanceof Player || level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) && entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight() > 0.512f) {
            if (level.random.nextBoolean()) {
                level.setBlockAndUpdate(pos, ThinIceBlock.pushEntitiesUp(state, under(level), level, pos));
                level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
            } else if (i < 3) {
                level.setBlockAndUpdate(pos, state.setValue(CRACKED, i + 1));
                level.playSound(null, pos, ModSoundEvents.ICICLE_CRACK.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            } else if (i == 3) {
                level.setBlockAndUpdate(pos, ThinIceBlock.pushEntitiesUp(state, under(level), level, pos));
                level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
        }
        // the server decides which neighbours crack (done on the client too, its random cracks stayed on screen)
        if (!level.isClientSide) for (Direction direction : Direction.values()) {
            BlockState targetState = level.getBlockState(pos.relative(direction));
            if (targetState.is(this)) {
                int j = targetState.getValue(CRACKED);
                if (level.random.nextBoolean() && j < 3) {
                    level.setBlockAndUpdate(pos.relative(direction), this.withPropertiesOf(targetState).setValue(CRACKED, j + 1));
                }
            }
        }
        super.fallOn(level, state, pos, entity, fallDistance);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!(entity instanceof LivingEntity) || EnchantmentHelper.getEnchantmentLevel(Enchantments.FALL_PROTECTION, (LivingEntity) entity) > 0) {
            return;
        }
        if (!level.isClientSide && (entity instanceof Player || level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) && entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight() > 0.512f) {
            if (level.random.nextInt(15) == 0) {
                int i = state.getValue(CRACKED);
                if (i < 3) {
                    level.setBlockAndUpdate(pos, state.setValue(CRACKED, i + 1));
                    level.playSound(null, pos, ModSoundEvents.ICICLE_CRACK.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
                } else if (i == 3) {
                    level.setBlockAndUpdate(pos, ThinIceBlock.pushEntitiesUp(state, under(level), level, pos));
                    level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
                }
            }
        }
        super.stepOn(level, pos, state, entity);
    }

    /** The water drawn under the ice. It stays there until the ice breaks: it doesn't flow and no bucket gets it. */
    @Override
    public FluidState getFluidState(BlockState blockState) {
        return Fluids.WATER.getSource(false);
    }

    @Override
    public boolean canPlaceLiquid(BlockGetter blockGetter, BlockPos blockPos, BlockState blockState, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor levelAccessor, BlockPos blockPos, BlockState blockState, FluidState fluidState) {
        return false;
    }
}
