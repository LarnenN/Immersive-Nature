package com.immersive_nature.util;

import com.google.common.base.Suppliers;
import com.google.common.collect.BiMap;
import com.google.common.collect.ImmutableBiMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Blocks and what they turn into (stone and mossy stone, iron and rusty iron...), both ways. What turns keeps its properties. */
public final class BlockPairs {

    private final Supplier<BiMap<Block, Block>> pairs;

    /** The pairs are written down when they are first asked for: all blocks are registered by then. */
    public BlockPairs(Consumer<ImmutableBiMap.Builder<Block, Block>> pairs) {
        this.pairs = Suppliers.memoize(() -> {
            var builder = ImmutableBiMap.<Block, Block>builder();
            pairs.accept(builder);
            return builder.build();
        });
    }

    /** A pair of blocks of other mods, if they are there. */
    public static void addOptional(ImmutableBiMap.Builder<Block, Block> pairs, String from, String to) {
        var a = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(from));
        var b = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(to));
        if (a.isPresent() && b.isPresent()) pairs.put(a.get(), b.get());
    }

    public BiMap<Block, Block> map() {
        return pairs.get();
    }

    /** What this block turns into. */
    public Optional<BlockState> next(BlockState state) {
        return find(map(), state);
    }

    /** What this block was before. */
    public Optional<BlockState> previous(BlockState state) {
        return find(map().inverse(), state);
    }

    private static Optional<BlockState> find(Map<Block, Block> pairs, BlockState state) {
        Block block = pairs.get(state.getBlock());
        return block == null ? Optional.empty() : Optional.of(block.withPropertiesOf(state));
    }
}
