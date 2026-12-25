package com.immersive_nature.erosion;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * What running water can carry away.
 *
 * @param hold how firmly it sits: the water gets it loose once in this many tries
 * @param rest what it turns into, null = nothing is left of it
 */
record Washable(int hold, @Nullable Block rest) {

    private static final Washable LOOSE = new Washable(1, null);
    /** Of sand that is washed away clay stays behind once in this many times. */
    private static final int CLAY_IS_RARE = 20;
    private static final Map<Block, Washable> BLOCKS = new IdentityHashMap<>();

    /** Stonework that moss grows on beside water; what water leaves of it is the mossy block. */
    private static final Set<Block> GETS_MOSSY = Set.of(
            Blocks.COBBLESTONE, Blocks.COBBLESTONE_SLAB, Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_WALL,
            Blocks.STONE_BRICKS, Blocks.STONE_BRICK_SLAB, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_WALL);

    static {
        // soil washes down to ever finer soil, and a path is overgrown first
        put(6, Blocks.GRASS_BLOCK, Blocks.DIRT_PATH);
        put(6, Blocks.DIRT, Blocks.GRASS_BLOCK);
        put(4, Blocks.COARSE_DIRT, Blocks.DIRT, Blocks.PODZOL, Blocks.FARMLAND);
        put(4, Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.MUD); // (mud itself only forms where water soaks in: WaterSoaking)
        put(2, Blocks.SAND, Blocks.GRAVEL);
        put(1, Blocks.CLAY, Blocks.SAND, Blocks.RED_SAND);
        put(5, null, Blocks.CLAY);
        put(6, null, Blocks.GRASS);

        // stonework stands long: whole blocks crumble to gravel, of the smaller shapes nothing is left in the end
        put(25, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS);
        put(25, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS);
        put(25, Blocks.COBBLESTONE, Blocks.CRACKED_STONE_BRICKS);
        put(20, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE);
        put(20, Blocks.GRAVEL, Blocks.MOSSY_COBBLESTONE);
        put(20, Blocks.MUD, Blocks.MUD_BRICKS);
        Block[][] shapes = {
                {Blocks.STONE_BRICK_SLAB, Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.COBBLESTONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.MUD_BRICK_SLAB},
                {Blocks.STONE_BRICK_STAIRS, Blocks.MOSSY_STONE_BRICK_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.MUD_BRICK_STAIRS},
                {Blocks.STONE_BRICK_WALL, Blocks.MOSSY_STONE_BRICK_WALL, Blocks.COBBLESTONE_WALL, Blocks.MOSSY_COBBLESTONE_WALL, Blocks.MUD_BRICK_WALL}};
        for (Block[] shape : shapes) {
            put(25, shape[1], shape[0]);
            put(25, shape[3], shape[1]);
            put(20, shape[3], shape[2]);
            put(20, null, shape[3], shape[4]);
        }
    }

    private static void put(int hold, @Nullable Block rest, Block... blocks) {
        for (Block block : blocks) BLOCKS.put(block, new Washable(hold, rest));
    }

    /** What water can do to this block, null = nothing at all. */
    @Nullable
    static Washable of(BlockState state) {
        Washable washable = BLOCKS.get(state.getBlock());
        if (washable != null) {
            return state.is(Blocks.FARMLAND) && !CommonConfigs.WATER_EROSION_FARMLAND.get() ? null : washable;
        }
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.SAND) || state.is(BlockTags.WOOL) ? LOOSE : null;
    }

    /** Whether the rest stays when a stream washes it out: clay only now and then; paths, mossy and cracked bricks go as a whole. */
    boolean leavesRest(RandomSource random) {
        if (rest == null || rest == Blocks.GRASS_BLOCK || rest == Blocks.CRACKED_STONE_BRICKS || rest == Blocks.COBBLESTONE) return false;
        return rest != Blocks.CLAY || random.nextInt(CLAY_IS_RARE) == 0;
    }

    static boolean getsMossy(BlockState state) {
        return GETS_MOSSY.contains(state.getBlock());
    }

    /** Whether water makes the second block of the first one sooner or later. */
    static boolean leadsTo(Block from, Block to) {
        for (Washable w = BLOCKS.get(from); w != null && w.rest != null; w = BLOCKS.get(w.rest)) {
            if (w.rest == to) return true;
        }
        return false;
    }
}
