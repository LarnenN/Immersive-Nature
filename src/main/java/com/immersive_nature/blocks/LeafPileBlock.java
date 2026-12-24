package com.immersive_nature.blocks;

import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.entities.FallingLayerEntity;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.trees.Leaves;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

public class LeafPileBlock extends LayerBlock implements BonemealableBlock {

    private static final int FIRE_SPREAD = 30;
    private static final int FLAMMABILITY = 60;

    public static final IntegerProperty LAYERS = ModBlockProperties.LEAF_LAYERS;
    public static final IntegerProperty AGE = ModBlockProperties.AGE;


    private static final VoxelShape[] SHAPE_BY_LAYER_L = new VoxelShape[8 + 1];

    static {
        Arrays.setAll(SHAPE_BY_LAYER_L, l -> Block.box(0.0D, 0.0D, 0.0D, 16.0D, l * 2, 16.0D));
        SHAPE_BY_LAYER_L[0] = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1f, 16.0D);
    }

    private static final float[] COLLISIONS = new float[]{1, 0.999f, 0.998f, 0.997f, 0.996f, 0.994f, 0.993f, 0.992f};

    private final boolean canBeBonemealed; //if it can be boneMealed
    private final boolean hasThorns; //if it can hurt

    /** the leaves this is a pile of */
    private final Leaves leaves;

    // the pile of the same tree in flower (azalea and flowering azalea, oak and Biomes O' Plenty's flowering oak):
    // the two stack on each other, and the pile that lies there keeps its kind
    @Nullable
    private LeafPileBlock pairedPile;

    public LeafPileBlock(Properties settings, Leaves leaves) {
        super(settings);
        this.leaves = leaves;
        this.registerDefaultState(this.stateDefinition.any().setValue(LAYERS, 1).setValue(AGE, 0));
        String name = leaves.id().getPath();
        this.canBeBonemealed = name.contains("flower");
        this.hasThorns = name.equals("spruce");
        ((FireBlock) Blocks.FIRE).setFlammable(this, FIRE_SPREAD, FLAMMABILITY);
    }

    /**
     * Piles are turned four ways, by chance (block states). The place decides it, not the height: a pile looks the same
     * way however thick it gets, and also while it falls and where it lands.
     */
    @Override
    public long getSeed(BlockState state, BlockPos pos) {
        return Mth.getSeed(pos.getX(), 0, pos.getZ());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AGE);
    }

    public Leaves getLeaves() {
        return leaves;
    }

    public static void pair(LeafPileBlock plain, LeafPileBlock flowering) {
        plain.pairedPile = flowering;
        flowering.pairedPile = plain;
    }

    /** Whether a pile of the given block makes this pile grow instead of replacing it. */
    public boolean stacksWith(Block other) {
        return other == this || (other != null && other == this.pairedPile);
    }
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return FIRE_SPREAD;
    }
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return FLAMMABILITY;
    }

    @Override
    public int getLayers(BlockState state) {
        return state.getValue(LAYERS);
    }

    @Override
    public IntegerProperty layerProperty() {
        return LAYERS;
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    public VoxelShape getDefaultShape(BlockState state) {
        return SHAPE_BY_LAYER_L[state.getValue(LAYERS)];
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        int layers = this.getLayers(state);

        if (layers > 3) {
            if (CommonConfigs.Hot.leafPilesSlow && entity instanceof LivingEntity && !(entity instanceof Fox || entity instanceof Bee || EnchantmentHelper.getEnchantmentLevel(Enchantments.DEPTH_STRIDER, (LivingEntity) entity) > 0)) {
                float stuck = COLLISIONS[Math.max(0, layers - 1)];
                entity.makeStuckInBlock(state, new Vec3(stuck, 1, stuck));

                if (layers >= 6 && this.hasThorns) {
                    if (!level.isClientSide && (entity.xOld != entity.getX() || entity.zOld != entity.getZ())) {
                        if (!(entity instanceof Player player) || player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()) {

                            double d = Math.abs(entity.getX() - entity.xOld);
                            double e = Math.abs(entity.getZ() - entity.zOld);
                            if (d >= 0.003000000026077032D || e >= 0.003000000026077032D) {
                                entity.hurt(level.damageSources().sweetBerryBush(), 0.5F * (layers - 5));
                            }
                        }
                    }
                }
            }
        }

        // leaves rustle up when something walks through the pile
        if (layers > 0 && level.isClientSide && entity instanceof LivingEntity && (entity.xOld != entity.getX() || entity.zOld != entity.getZ())) {
            RandomSource random = level.getRandom();
            if (random.nextBoolean()) {
                double y = pos.getY() + SHAPE_BY_LAYER_L[layers].max(net.minecraft.core.Direction.Axis.Y) + 0.0625;
                BlockState leaf = this.leaves.block().defaultBlockState();
                level.addParticle(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, leaf),
                        entity.getX() + net.minecraft.util.Mth.randomBetween(random, -0.2F, 0.2F), y,
                        entity.getZ() + net.minecraft.util.Mth.randomBetween(random, -0.2F, 0.2F),
                        net.minecraft.util.Mth.randomBetween(random, -0.05F, 0.05F),
                        0.08 + random.nextFloat() * 0.08,
                        net.minecraft.util.Mth.randomBetween(random, -0.05F, 0.05F));
            }
        }
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext c) {
            var e = c.getEntity();
            if (e instanceof FallingLayerEntity) {
                return SHAPE_BY_LAYER_L[state.getValue(LAYERS)];
            }
        }
        return Shapes.empty();
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE_BY_LAYER_L[getLayers(state)];
    }


    //just used for placement by blockItem
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState bottomState = level.getBlockState(pos.below());
        if(bottomState.getBlock() instanceof LeavesBlock)return true;
        if (state.getValue(LAYERS) != 0 && !bottomState.isFaceSturdy(level, pos.below(), Direction.UP)) return false;
        return !shouldFall(state, level.getBlockState(pos.below()));
    }


    @Override
    public boolean shouldFall(BlockState state, BlockState belowState) {
        if ((state.getValue(LAYERS) == 0 && belowState.is(Blocks.WATER)) || belowState.is(ModTags.LEAF_PILES))
            return false;
        return super.shouldFall(state, belowState);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && state.getValue(LAYERS) <= 1) {
            state = state.setValue(LAYERS, neighborState.is(Blocks.WATER) ? 0 : 1);
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        int i = state.getValue(LAYERS);
        if (context.getItemInHand().getItem() instanceof BlockItem item && this.stacksWith(item.getBlock()) && i < 8 && i > 0) {
            return true;
        } else {
            return i < 3;
        }
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState blockState = ctx.getLevel().getBlockState(ctx.getClickedPos());
        if (this.stacksWith(blockState.getBlock())) { // the pile that lies there grows and keeps its kind
            int i = blockState.getValue(LAYERS);
            return blockState.setValue(LAYERS, Math.min(8, i + 1));
        } else {
            if (blockState.getFluidState().is(Fluids.WATER)) return null;
            BlockState below = ctx.getLevel().getBlockState(ctx.getClickedPos().below());
            if (below.getFluidState().is(Fluids.WATER)) {
                if (!blockState.isAir()) return null;
                return this.defaultBlockState().setValue(LAYERS, 0);
            }
            return super.getStateForPlacement(ctx);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean isClient) {
        return this.canBeBonemealed;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return this.canBeBonemealed;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        // the blocks around flower like this pile: azalea or oak (Biomes O' Plenty's flowering oak)
        com.immersive_nature.util.Flowering flowering = com.immersive_nature.util.Flowering.of(this);
        if (flowering == null) flowering = com.immersive_nature.util.Flowering.AZALEA;
        for (var direction : Direction.values()) {
            if (random.nextFloat() > 0.5f) {
                var targetPos = pos.relative(direction);
                BlockState targetBlock = level.getBlockState(targetPos);
                flowering.flowering(targetBlock).ifPresent(s ->
                        level.setBlockAndUpdate(targetPos, s)
                );
            }
        }
    }


    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        int age = state.getValue(AGE);
        int layers = state.getValue(LAYERS);
        if (age == 10) level.destroyBlock(pos, true);
        else if (age > 0 && level.random.nextBoolean()) {
            if (level.random.nextFloat() > 0.8 && level.getBlockState(pos.below()).is(ModTags.DIRT_BASE_BLOCKS)) {
                if (state.is(ModTags.LEAFY_LEAVES)) level.setBlockAndUpdate(pos.below(), ModBlocks.LOAM.get().defaultBlockState());
                else if (state.is(ModTags.PINE_LEAVES)) level.setBlockAndUpdate(pos.below(), Blocks.PODZOL.defaultBlockState());
            }

            if (layers <= 1) {
                // only the age changes: the shape stays, so no neighbour updates, but players must get it (the pile
                // turns brown with age)
                level.setBlock(pos, state.setValue(AGE, age + 1), Block.UPDATE_CLIENTS);
            } else {
                level.setBlockAndUpdate(pos, state.setValue(AGE, age + 1).setValue(LAYERS, layers - 1));
            }
        }
    }

}
