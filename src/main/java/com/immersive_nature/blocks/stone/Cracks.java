package com.immersive_nature.blocks.stone;

import com.immersive_nature.util.BlockPairs;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.util.BuildingWeathering;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;


/** Cracks in bricks: near lava, fire and other crack sources, and slowly from the air. */
public final class Cracks extends Spreading {

    static final Cracks INSTANCE = new Cracks();

    /** Whole bricks and what they are with cracks. */
    public static final BlockPairs CRACKED = new BlockPairs(pairs -> pairs
            .put(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS)
            .put(Blocks.STONE_BRICK_STAIRS, ModBlocks.CRACKED_STONE_BRICK_STAIRS.get())
            .put(Blocks.STONE_BRICK_SLAB, ModBlocks.CRACKED_STONE_BRICK_SLAB.get())
            .put(Blocks.STONE_BRICK_WALL, ModBlocks.CRACKED_STONE_BRICK_WALL.get())
            .put(Blocks.BRICKS, ModBlocks.CRACKED_BRICKS.get())
            .put(Blocks.BRICK_STAIRS, ModBlocks.CRACKED_BRICK_STAIRS.get())
            .put(Blocks.BRICK_SLAB, ModBlocks.CRACKED_BRICK_SLAB.get())
            .put(Blocks.BRICK_WALL, ModBlocks.CRACKED_BRICK_WALL.get())
            .put(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)
            .put(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, ModBlocks.CRACKED_POLISHED_BLACKSTONE_BRICK_STAIRS.get())
            .put(Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, ModBlocks.CRACKED_POLISHED_BLACKSTONE_BRICK_SLAB.get())
            .put(Blocks.POLISHED_BLACKSTONE_BRICK_WALL, ModBlocks.CRACKED_POLISHED_BLACKSTONE_BRICK_WALL.get())
            .put(Blocks.NETHER_BRICKS, Blocks.CRACKED_NETHER_BRICKS)
            .put(Blocks.NETHER_BRICK_STAIRS, ModBlocks.CRACKED_NETHER_BRICK_STAIRS.get())
            .put(Blocks.NETHER_BRICK_SLAB, ModBlocks.CRACKED_NETHER_BRICK_SLAB.get())
            .put(Blocks.NETHER_BRICK_WALL, ModBlocks.CRACKED_NETHER_BRICK_WALL.get())
            .put(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS)
            .put(Blocks.DEEPSLATE_BRICK_STAIRS, ModBlocks.CRACKED_DEEPSLATE_BRICK_STAIRS.get())
            .put(Blocks.DEEPSLATE_BRICK_SLAB, ModBlocks.CRACKED_DEEPSLATE_BRICK_SLAB.get())
            .put(Blocks.DEEPSLATE_BRICK_WALL, ModBlocks.CRACKED_DEEPSLATE_BRICK_WALL.get())
            .put(Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES)
            .put(Blocks.DEEPSLATE_TILE_STAIRS, ModBlocks.CRACKED_DEEPSLATE_TILE_STAIRS.get())
            .put(Blocks.DEEPSLATE_TILE_SLAB, ModBlocks.CRACKED_DEEPSLATE_TILE_SLAB.get())
            .put(Blocks.DEEPSLATE_TILE_WALL, ModBlocks.CRACKED_DEEPSLATE_TILE_WALL.get())
            .put(Blocks.PRISMARINE_BRICKS, ModBlocks.CRACKED_PRISMARINE_BRICKS.get())
            .put(Blocks.PRISMARINE_BRICK_STAIRS, ModBlocks.CRACKED_PRISMARINE_BRICK_STAIRS.get())
            .put(Blocks.PRISMARINE_BRICK_SLAB, ModBlocks.CRACKED_PRISMARINE_BRICK_SLAB.get())
            .put(ModBlocks.PRISMARINE_BRICK_WALL.get(), ModBlocks.CRACKED_PRISMARINE_BRICK_WALL.get())
            .put(Blocks.END_STONE_BRICKS, ModBlocks.CRACKED_END_STONE_BRICKS.get())
            .put(Blocks.END_STONE_BRICK_STAIRS, ModBlocks.CRACKED_END_STONE_BRICK_STAIRS.get())
            .put(Blocks.END_STONE_BRICK_SLAB, ModBlocks.CRACKED_END_STONE_BRICK_SLAB.get())
            .put(Blocks.END_STONE_BRICK_WALL, ModBlocks.CRACKED_END_STONE_BRICK_WALL.get()));

    private Cracks() {
        super(0.6, 0.4, false);
    }

    @Override
    protected boolean isOn() {
        return CommonConfigs.CRACK_SPREADING_ENABLED.get();
    }

    @Override
    protected boolean canHappenTo(Stone.Kind kind) {
        return kind.cracks();
    }

    /** Cracks don't go on from a cracked brick: the few that come from the air would soon run through the whole wall. */
    @Override
    protected boolean hasIt(BlockState state) {
        return false;
    }

    @Override
    protected Effect strongEffect(BlockState state) {
        return state.getFluidState().is(FluidTags.LAVA) || state.getBlock() instanceof FireBlock || state.is(ModTags.CRACK_SOURCE)
                ? Effect.WEATHER : Effect.NONE;
    }

    /** The block with cracks, the same one if it can't crack. */
    public static BlockState cracked(BlockState state) {
        return CRACKED.next(state).orElse(state);
    }

    /** The block without its cracks, the same one if it has none. */
    public static BlockState whole(BlockState state) {
        return CRACKED.previous(state).orElse(state);
    }

    /** The chance per random tick (cracked_blocks.spread_speed). */
    static float chance() {
        return (float) Math.min(1.0, 0.1f * CommonConfigs.CRACK_SPREAD_SPEED.get());
    }

    /**
     * A random tick of bricks that can crack: next to air they do on average once in
     * cracked_blocks.crack_next_to_air_minutes of game time (at the default random tick speed of 3).
     */
    public static void nextToAir(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int minutes = CommonConfigs.CRACK_NEXT_TO_AIR_MINUTES.get();
        if (minutes <= 0 || !CommonConfigs.CRACK_SPREADING_ENABLED.get()) return;
        // a block gets a random tick every 4096 / 3 game ticks on average; one minute is 1200 game ticks
        if (random.nextFloat() >= 4096f / (3f * 1200f * minutes)) return;
        BlockState cracked = cracked(state);
        if (cracked == state) return;
        BlockPos.MutableBlockPos side = new BlockPos.MutableBlockPos();
        for (Direction direction : Direction.values()) {
            if (!level.getBlockState(side.setWithOffset(pos, direction)).isAir()) continue;
            if (!BuildingWeathering.slowed(level, pos, random)) level.setBlock(pos, cracked, 3);
            return;
        }
    }
}
