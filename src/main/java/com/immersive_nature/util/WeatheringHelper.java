package com.immersive_nature.util;

import com.google.common.base.Suppliers;
import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import com.immersive_nature.blocks.LeafPileBlock;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModItems;
import com.immersive_nature.trees.Trees;
import com.immersive_nature.trees.Wood;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class WeatheringHelper {

    public static final BlockPairs FLOWERY_BLOCKS = new BlockPairs(pairs -> {
        pairs
                .put(Blocks.FLOWERING_AZALEA, Blocks.AZALEA)
                .put(Blocks.FLOWERING_AZALEA_LEAVES, Blocks.AZALEA_LEAVES)
                .put(pileOf("minecraft", "flowering_azalea"), pileOf("minecraft", "azalea"));
        BlockPairs.addOptional(pairs, "quark:flowering_azalea_hedge", "quark:azalea_hedge");
        BlockPairs.addOptional(pairs, "quark:flowering_azalea_leaf_carpet", "quark:azalea_leaf_carpet");
    });


    // Biomes O' Plenty's flowering oak: oak flowers make oak leaves, the oak leaf pile and the oak sapling flower
    public static final BlockPairs FLOWERY_OAK_BLOCKS = new BlockPairs(pairs -> {
        BlockPairs.addOptional(pairs, "biomesoplenty:flowering_oak_leaves", "minecraft:oak_leaves");
        BlockPairs.addOptional(pairs, "biomesoplenty:flowering_oak_sapling", "minecraft:oak_sapling");
        LeafPileBlock floweringPile = pileOf("biomesoplenty", "flowering_oak");
        LeafPileBlock oakPile = pileOf("minecraft", "oak");
        if (floweringPile != null && oakPile != null) pairs.put(floweringPile, oakPile);
    });

    @Nullable
    private static LeafPileBlock pileOf(String mod, String tree) {
        return ModBlocks.LEAF_PILES.get(Trees.leaves(new ResourceLocation(mod, tree)));
    }

    public static final Supplier<Map<Block, LeafPileBlock>> LEAVES_TO_PILES = Suppliers.memoize(() -> {
        var b = ImmutableMap.<Block, LeafPileBlock>builder();
        ModBlocks.LEAF_PILES.forEach((leaves, pile) -> b.put(leaves.block(), pile));
        return b.build();
    });

    /** The pile that falls from these leaves. makesNoPiles says whether it may. */
    public static Optional<Block> getFallenLeafPile(BlockState state) {
        Block b = state.getBlock();
        LeafPileBlock pile = LEAVES_TO_PILES.get().get(b);
        if (pile != null) return Optional.of(pile);
        return MODDED_LEAVES_TO_PILES.computeIfAbsent(b, WeatheringHelper::findModdedLeafPile);
    }

    /**
     * True for the trees of leaf_piles.leaf_piles_blacklist. Dynamic Trees leaves count as the tree their pile belongs
     * to, and also under their own name.
     */
    public static boolean makesNoPiles(Block leaves, Block pile) {
        return !CommonConfigs.Hot.treesWithoutPiles.isEmpty() && (makesNoPiles(BuiltInRegistries.BLOCK.getKey(leaves))
                || pile instanceof LeafPileBlock p && makesNoPiles(p.getLeaves().id()));
    }

    /** The same for the id of a tree, of its leaves or of its leaf pile. */
    public static boolean makesNoPiles(ResourceLocation id) {
        var trees = CommonConfigs.Hot.treesWithoutPiles;
        if (trees.isEmpty()) return false;
        String tree = CommonConfigs.treeName(id.toString());
        return trees.contains(tree) || trees.contains(tree.substring(tree.indexOf(':') + 1));
    }

    // leaves from other mods (Dynamic Trees and its addons) map to the pile of their primitive leaves
    private static final Map<Block, Optional<Block>> MODDED_LEAVES_TO_PILES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final TagKey<Block> DT_BRANCHES = TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            new ResourceLocation("dynamictrees", "branches"));

    private static Optional<Block> findModdedLeafPile(Block block) {
        Map<Block, LeafPileBlock> map = LEAVES_TO_PILES.get();
        try {
            if (com.immersive_nature.integrations.DynamicTreesCompat.isDynamicLeaves(block)) {
                Object props = com.immersive_nature.integrations.DynamicTreesCompat.ask(block, "getProperties");
                if (props != null && com.immersive_nature.integrations.DynamicTreesCompat.ask(props, "getPrimitiveLeaves") instanceof BlockState ps) {
                    LeafPileBlock pile = map.get(ps.getBlock());
                    if (pile != null) return Optional.of(pile);
                }
            }
        } catch (Exception | LinkageError e) {
            OnceLog.warn("dt:leaf-pile", "Dynamic Trees: could not read the primitive leaves of " + OnceLog.id(block)
                    + ", matching its leaf pile by name instead", e);
        }
        if (!block.defaultBlockState().is(BlockTags.LEAVES)) return Optional.empty();
        String path = BuiltInRegistries.BLOCK.getKey(block).getPath().replace("_undergrowth", "");
        Block found = null;
        for (var e : map.entrySet()) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(e.getKey());
            if (id.getPath().equals(path) && (found == null || id.getNamespace().equals("minecraft"))) {
                found = e.getValue();
            }
        }
        return Optional.ofNullable(found);
    }

    public static boolean isDynamicBranch(BlockState state) {
        return state.is(DT_BRANCHES);
    }

    /** The bark of a wood: its own, or the generic bark (config) for woods without one. */
    @Nullable
    private static Item barkOf(Wood wood) {
        Item own = ModItems.BARK.get(wood);
        if (own != null) return own;
        ResourceLocation generic = ResourceLocation.tryParse(CommonConfigs.GENERIC_BARK.get());
        return generic == null ? null : BuiltInRegistries.ITEM.getOptional(generic).orElse(null);
    }

    /** The bark that comes off when an axe strips this log. */
    @Nullable
    public static Item getBarkToStrip(BlockState log) {
        Wood wood = Trees.woodOf(log.getBlock());
        return wood != null && wood.strip(log.getBlock()) != null ? barkOf(wood) : null;
    }

    /** The bark this stripped log takes, and the block it becomes with it. */
    public static Optional<Pair<Item, Block>> getBarkForStrippedLog(BlockState stripped) {
        Wood wood = Trees.woodOf(stripped.getBlock());
        return wood == null ? Optional.empty() : withBark(wood, wood.unstrip(stripped.getBlock()));
    }

    /** The bark a log takes to become the block with bark on all sides, and that block. */
    public static Optional<Pair<Item, Block>> getWoodFromLog(BlockState log) {
        Wood wood = Trees.woodOf(log.getBlock());
        return wood == null || wood.log() != log.getBlock() ? Optional.empty() : withBark(wood, wood.wood());
    }

    private static Optional<Pair<Item, Block>> withBark(Wood wood, @Nullable Block result) {
        Item bark = result == null ? null : barkOf(wood);
        return bark == null ? Optional.empty() : Optional.of(Pair.of(bark, result));
    }

    /** Bare soils and what they are with grass on them. */
    public static final BlockPairs SOILS = new BlockPairs(pairs -> pairs
            .put(ModBlocks.SANDY_DIRT.get(), ModBlocks.GRASSY_SANDY_DIRT.get())
            .put(ModBlocks.EARTHEN_CLAY.get(), ModBlocks.GRASSY_EARTHEN_CLAY.get())
            .put(ModBlocks.SILT.get(), ModBlocks.GRASSY_SILT.get())
            .put(ModBlocks.PERMAFROST.get(), ModBlocks.GRASSY_PERMAFROST.get())
            .put(Blocks.ROOTED_DIRT, ModBlocks.ROOTED_GRASS_BLOCK.get())
            .put(Blocks.DIRT, Blocks.GRASS_BLOCK));

    /**
     * optimized version of BlockPos.withinManhattanStream / BlockPos.expandOutwards that tries to limit level.getBlockState calls
     * Remember to call  "if (!level.isAreaLoaded(pos, radius)) return" before calling this
     *
     * @param blockPredicate type of target block
     * @param requiredAmount maximum amount of blocks that we want around this
     * @return true if blocks around that match the given predicate exceed(inclusive) the maximum size given
     */
    public static boolean hasEnoughBlocksAround(BlockPos centerPos, int radiusX, int radiusY, int radiusZ, Level level,
                                                Predicate<BlockState> blockPredicate, int requiredAmount) {

        // Immersive Nature: same random order as the original Immersive Weathering code, without building a new list
        int[] count = {0};
        return AreaTemplates.forEachRandomly(centerPos, radiusX, radiusY, radiusZ, pos -> {
            if (blockPredicate.test(level.getBlockState(pos))) count[0] += 1;
            return count[0] >= requiredAmount;
        });
    }



    public static boolean isLog(BlockState state) {
        if (isDynamicBranch(state)) return true;
        return state.is(BlockTags.LOGS) && (!state.hasProperty(RotatedPillarBlock.AXIS) ||
                state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y) &&
                !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().contains("stripped");
    }

    public static boolean isIciclePos(BlockPos pos) {
        int rarity = CommonConfigs.ICICLE_RARITY.get();
        if (rarity <= 0) return false;
        Random posRandom = AreaTemplates.random(Mth.getSeed(pos));
        return posRandom.nextInt(rarity) == 0;
    }

    /**
     * @return used to randomize weathering in certain position. 1/6 on average will be true
     */
    public static boolean isRandomWeatheringPos(BlockPos pos) {
        return AreaTemplates.random(Mth.getSeed(pos)).nextInt(6) == 0;
    }

    public static final Supplier<Map<TagKey<Block>, Block>> WOOD_TO_CHARRED = Suppliers.memoize(() ->
        ImmutableMap.<TagKey<Block>, Block>builder()
            .put(BlockTags.WOODEN_FENCES, ModBlocks.CHARRED_FENCE.get())
            .put(BlockTags.FENCE_GATES, ModBlocks.CHARRED_FENCE_GATE.get())
            .put(BlockTags.WOODEN_SLABS, ModBlocks.CHARRED_SLAB.get())
            .put(BlockTags.WOODEN_STAIRS, ModBlocks.CHARRED_STAIRS.get())
            .put(BlockTags.PLANKS, ModBlocks.CHARRED_PLANKS.get())
            .put(BlockTags.LOGS_THAT_BURN, ModBlocks.CHARRED_LOG.get())
            .build());

    @Nullable
    public static BlockState getCharredState(BlockState state) {
        for (var wood : WOOD_TO_CHARRED.get().entrySet()) {
            if (state.is(wood.getKey())) return wood.getValue().withPropertiesOf(state);
        }
        return null;
    }

    public static void growHangingRoots(ServerLevel level, RandomSource random, BlockPos pos) {
        Direction dir = Direction.values()[1 + random.nextInt(5)].getOpposite();
        BlockPos targetPos = pos.relative(dir);
        BlockState targetState = level.getBlockState(targetPos);
        FluidState fluidState = level.getFluidState(targetPos);
        boolean bl = fluidState.is(Fluids.WATER);
        if (targetState.canBeReplaced()) {
            BlockState newState = dir == Direction.DOWN ?
                Blocks.HANGING_ROOTS.defaultBlockState() :
                ModBlocks.HANGING_ROOTS_WALL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            level.setBlockAndUpdate(targetPos, newState.setValue(BlockStateProperties.WATERLOGGED, bl));
        }
    }

    /**
     * May what was thrown or shot change this block? Not where its player may not build (spawn protection, claims of other
     * mods), and that of a mob only where mobs may change blocks (mobGriefing).
     */
    public static boolean mayChange(Projectile projectile, ServerLevel level, BlockPos pos, Direction side) {
        Entity owner = projectile.getOwner();
        return projectile.mayInteract(level, pos)
                && (owner == null || !ForgeEventFactory.onBlockPlace(owner, BlockSnapshot.create(level.dimension(), level, pos), side));
    }
}
