package com.immersive_nature.util;

import com.google.common.base.Suppliers;
import com.google.common.collect.BiMap;
import com.google.common.collect.ImmutableBiMap;
import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import com.immersive_nature.blocks.LeafPileBlock;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.lib.BlockTypes;
import com.immersive_nature.lib.WoodType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class WeatheringHelper {

    public static void addOptional(ImmutableBiMap.Builder<Block, Block> map,
                                   String moddedId, String moddedId2) {
        var o1 = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(moddedId));
        var o2 = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(moddedId2));
        if (o1.isPresent() && o2.isPresent()) {
            map.put(o1.get(), o2.get());
        }
    }

    public static final Supplier<BiMap<Block, Block>> FLOWERY_BLOCKS = Suppliers.memoize(() -> {
        var builder = ImmutableBiMap.<Block, Block>builder()
                .put(Blocks.FLOWERING_AZALEA, Blocks.AZALEA)
                .put(Blocks.FLOWERING_AZALEA_LEAVES, Blocks.AZALEA_LEAVES)
                .put(ModBlocks.LEAF_PILES.get(BlockTypes.LEAVES.get(new ResourceLocation("flowering_azalea"))),
                        ModBlocks.LEAF_PILES.get(BlockTypes.LEAVES.get(new ResourceLocation("azalea"))));
        addOptional(builder, "quark:flowering_azalea_hedge", "quark:azalea_hedge");
        addOptional(builder, "quark:flowering_azalea_leaf_carpet", "quark:azalea_leaf_carpet");
        return builder.build();
    });


    // Biomes O' Plenty's flowering oak: oak flowers make oak leaves, the oak leaf pile and the oak sapling flower
    public static final Supplier<BiMap<Block, Block>> FLOWERY_OAK_BLOCKS = Suppliers.memoize(() -> {
        var builder = ImmutableBiMap.<Block, Block>builder();
        addOptional(builder, "biomesoplenty:flowering_oak_leaves", "minecraft:oak_leaves");
        addOptional(builder, "biomesoplenty:flowering_oak_sapling", "minecraft:oak_sapling");
        LeafPileBlock floweringPile = ModBlocks.LEAF_PILES.get(BlockTypes.LEAVES.get(new ResourceLocation("biomesoplenty", "flowering_oak")));
        LeafPileBlock oakPile = ModBlocks.LEAF_PILES.get(BlockTypes.LEAVES.get(new ResourceLocation("oak")));
        if (floweringPile != null && oakPile != null) builder.put(floweringPile, oakPile);
        return builder.build();
    });

    public static final Supplier<Map<Block, LeafPileBlock>> LEAVES_TO_PILES = Suppliers.memoize(() -> {
                var b = ImmutableMap.<Block, LeafPileBlock>builder();
                ModBlocks.LEAF_PILES.forEach((key, value) -> b.put(key.leaves, value));
                return b.build();
            }
    );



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
                || pile instanceof LeafPileBlock p && makesNoPiles(p.getLeafType().id));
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
                Object props = block.getClass().getMethod("getProperties").invoke(block);
                if (props != null && props.getClass().getMethod("getPrimitiveLeaves").invoke(props) instanceof BlockState ps) {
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

    /** The bark of a wood: its own bark item, or the generic bark (config) for woods without one. */
    @Nullable
    private static Item barkOf(WoodType woodType) {
        Item own = woodType.getItemOfThis("immersive_nature:bark");
        if (own != null) return own;
        String s = CommonConfigs.GENERIC_BARK.get();
        if (s.isEmpty()) return null;
        return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(s)).orElse(null);
    }

    @Nullable
    public static Item getBarkToStrip(BlockState normalLog) {
        WoodType woodType = BlockTypes.getBlockTypeOf(normalLog.getBlock(), WoodType.class);
        if (woodType != null) {
            boolean log = false;

            String childKey = woodType.getChildKey(normalLog.getBlock());
            if (("log".equals(childKey) && woodType.getChild("stripped_log") != null)
                || ("wood".equals(childKey)  && woodType.getChild("stripped_wood") != null)) {
                log = true;
            }
            if (log) {
                return barkOf(woodType);
            }
        }
        return null;
    }

    public static Optional<Pair<Item, Block>> getBarkForStrippedLog(BlockState stripped) {
        WoodType woodType = BlockTypes.getBlockTypeOf(stripped.getBlock(), WoodType.class);
        if (woodType != null) {
            Object log = null;
            if (woodType.getChild("stripped_log") == stripped.getBlock()) {
                log = woodType.getChild("log");
            } else if (woodType.getChild("stripped_wood") == stripped.getBlock()) {
                log = woodType.getChild("wood");
            }
            if (log instanceof Block unStripped) {
                Item bark = barkOf(woodType);
                if (bark != null) return Optional.of(Pair.of(bark, unStripped));
            }
        }
        return Optional.empty();
    }

    public static Optional<Pair<Item, Block>> getWoodFromLog(BlockState sourceLog) {
        WoodType woodType = BlockTypes.getBlockTypeOf(sourceLog.getBlock(), WoodType.class);
        if (woodType != null) {
            Object log = null;
            if (woodType.getChild("log") == sourceLog.getBlock()) {
                log = woodType.getChild("wood");
            }
            if (log instanceof Block unStripped) {
                Item bark = barkOf(woodType);
                if (bark != null) return Optional.of(Pair.of(bark, unStripped));
            }
        }
        return Optional.empty();
    }

    public static final Supplier<Map<Block, Block>> SOIL_TO_GRASSY = Suppliers.memoize(() ->
            ImmutableMap.<Block, Block>builder()
                    .put(ModBlocks.SANDY_DIRT.get(), ModBlocks.GRASSY_SANDY_DIRT.get())
                    .put(ModBlocks.EARTHEN_CLAY.get(), ModBlocks.GRASSY_EARTHEN_CLAY.get())
                    .put(ModBlocks.SILT.get(), ModBlocks.GRASSY_SILT.get())
                    .put(ModBlocks.PERMAFROST.get(), ModBlocks.GRASSY_PERMAFROST.get())
                    .put(Blocks.ROOTED_DIRT, ModBlocks.ROOTED_GRASS_BLOCK.get())
                    .put(Blocks.DIRT, Blocks.GRASS_BLOCK)
                    .build());

    static Optional<Block> getGrassySoil(Block block) {
        return Optional.ofNullable(SOIL_TO_GRASSY.get().get(block));
    }

    public static Optional<BlockState> getGrassySoil(BlockState state) {
        return getGrassySoil(state.getBlock()).map(block -> block.withPropertiesOf(state));
    }

    public static final Supplier<BiMap<Block, Block>> RAW_TO_STRIPPED = Suppliers.memoize(() -> {
        var builder = ImmutableBiMap.<Block, Block>builder()
            .put(Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG)
            .put(Blocks.BIRCH_LOG, Blocks.STRIPPED_BIRCH_LOG)
            .put(Blocks.JUNGLE_LOG, Blocks.STRIPPED_JUNGLE_LOG)
            .put(Blocks.SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_LOG)
            .put(Blocks.ACACIA_LOG, Blocks.STRIPPED_ACACIA_LOG)
            .put(Blocks.DARK_OAK_LOG, Blocks.STRIPPED_DARK_OAK_LOG)
            .put(Blocks.MANGROVE_LOG, Blocks.STRIPPED_MANGROVE_LOG)
            .put(Blocks.CHERRY_LOG, Blocks.STRIPPED_CHERRY_LOG)
            .put(Blocks.BAMBOO_BLOCK, Blocks.STRIPPED_BAMBOO_BLOCK)
            .put(Blocks.CRIMSON_STEM, Blocks.STRIPPED_CRIMSON_STEM)
            .put(Blocks.WARPED_STEM, Blocks.STRIPPED_WARPED_STEM)
            .put(Blocks.OAK_WOOD, Blocks.STRIPPED_OAK_WOOD)
            .put(Blocks.BIRCH_WOOD, Blocks.STRIPPED_BIRCH_WOOD)
            .put(Blocks.JUNGLE_WOOD, Blocks.STRIPPED_JUNGLE_WOOD)
            .put(Blocks.SPRUCE_WOOD, Blocks.STRIPPED_SPRUCE_WOOD)
            .put(Blocks.ACACIA_WOOD, Blocks.STRIPPED_ACACIA_WOOD)
            .put(Blocks.DARK_OAK_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD)
            .put(Blocks.MANGROVE_WOOD, Blocks.STRIPPED_MANGROVE_WOOD)
            .put(Blocks.CHERRY_WOOD, Blocks.STRIPPED_CHERRY_WOOD)
            .put(Blocks.CRIMSON_HYPHAE, Blocks.STRIPPED_CRIMSON_HYPHAE)
            .put(Blocks.WARPED_HYPHAE, Blocks.STRIPPED_WARPED_HYPHAE);
        return builder.build();
    });

    public static final Supplier<BiMap<Block, Block>> STRIPPED_TO_RAW = Suppliers.memoize(() -> RAW_TO_STRIPPED.get().inverse());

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


    public static boolean hasEnoughBlocksAround(BlockPos centerPos, int radius, Level level,
                                                Predicate<BlockState> blockPredicate, int requiredAmount) {
        return hasEnoughBlocksAround(centerPos, radius, radius, radius, level, blockPredicate, requiredAmount);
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
        Block charred = null;
        if (state.is(BlockTags.WOODEN_FENCES)) {
            charred = ModBlocks.CHARRED_FENCE.get();
        } else if (state.is(BlockTags.FENCE_GATES)) {
            charred = ModBlocks.CHARRED_FENCE_GATE.get();
        } else if (state.is(BlockTags.WOODEN_SLABS)) {
            charred = ModBlocks.CHARRED_SLAB.get();
        } else if (state.is(BlockTags.WOODEN_STAIRS)) {
            charred = ModBlocks.CHARRED_STAIRS.get();
        } else if (state.is(BlockTags.PLANKS)) {
            charred = ModBlocks.CHARRED_PLANKS.get();
        } else if (state.is(BlockTags.LOGS_THAT_BURN)) {
            charred = ModBlocks.CHARRED_LOG.get();
        }
        if (charred == null) return null;
        return charred.withPropertiesOf(state);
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

}
