package com.immersive_nature.blocks.campfire;

import com.immersive_nature.blocks.LayerBlock;
import com.immersive_nature.reg.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.common.ForgeHooks;

/**
 * Campfires burn fuel (idea from Unlit Campfire by Cech12, MIT).
 * A campfire placed by a player starts unlit with 4000 ticks of fuel; every burnable item thrown in adds 500 ticks, up
 * to 8000. A lit campfire uses 1 tick of fuel per tick, 2 in the rain. Over its last 1000 ticks it slowly gets darker,
 * and with no fuel left it turns into a layer of ash. Campfires that were not placed by a player (villages and other
 * structures, old worlds, commands) have no fuel count and never go out.
 */
public final class CampfireFuel {

    /** How bright a lit campfire is: 7 = full light, lower = the last 1000 ticks of fuel. */
    public static final IntegerProperty FLAME = IntegerProperty.create("flame", 0, 7);
    public static final int FULL_FLAME = 7;

    public static final int START_FUEL = 4000;
    public static final int MAX_FUEL = 8000;
    public static final int FUEL_PER_ITEM = 500;
    /** Over the last this many ticks the campfire gets darker. */
    public static final int FADE_TICKS = 1000;
    /** No fuel count: the campfire never goes out. */
    public static final int INFINITE = -1;

    private CampfireFuel() {
    }

    /** Implemented by CampfireBlockEntity. */
    public interface Holder {
        int immersiveNature$getFuel();

        void immersiveNature$setFuel(int fuel);
    }

    public static int flameFor(int fuel) {
        if (fuel < 0 || fuel >= FADE_TICKS) return FULL_FLAME;
        return fuel * (FULL_FLAME + 1) / FADE_TICKS;
    }

    /** Light of a lit campfire at this flame: full light at 7, about half at 0 (15 -> 7, soul 10 -> 5). */
    public static int lightFor(int fullLight, int flame) {
        return Math.max(1, Math.round(fullLight * (0.4f + 0.6f * (flame + 1) / (FULL_FLAME + 1))));
    }

    /** A burnable item that can go into a campfire: not a tool and nothing is left of it (no lava bucket). */
    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && !stack.isDamageableItem() && !stack.hasCraftingRemainingItem()
                && ForgeHooks.getBurnTime(stack, null) > 0;
    }

    /** Called every tick while the campfire is lit, on the server. Returns false if it burnt out. */
    public static boolean burn(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire) {
        Holder holder = (Holder) campfire;
        int fuel = holder.immersiveNature$getFuel();
        if (fuel < 0 || !state.hasProperty(FLAME)) return true;
        // the rain makes it burn twice as fast
        fuel -= level.isRainingAt(pos.above()) ? 2 : 1;
        if (fuel <= 0) {
            holder.immersiveNature$setFuel(0);
            Containers.dropContents(level, pos, campfire.getItems());
            level.setBlock(pos, ModBlocks.ASH_LAYER_BLOCK.get().defaultBlockState().setValue(LayerBlock.LAYERS_8, 1), Block.UPDATE_ALL);
            return false;
        }
        holder.immersiveNature$setFuel(fuel);
        updateFlame(level, pos, state, fuel);
        return true;
    }

    /** Adds the fuel of one item; false if the campfire has no fuel count or is full. */
    public static boolean addFuel(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire) {
        Holder holder = (Holder) campfire;
        int fuel = holder.immersiveNature$getFuel();
        if (fuel < 0 || fuel >= MAX_FUEL || !state.hasProperty(FLAME)) return false;
        fuel = Math.min(MAX_FUEL, fuel + FUEL_PER_ITEM);
        holder.immersiveNature$setFuel(fuel);
        campfire.setChanged();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        updateFlame(level, pos, state, fuel);
        return true;
    }

    private static void updateFlame(Level level, BlockPos pos, BlockState state, int fuel) {
        int flame = flameFor(fuel);
        if (state.getValue(FLAME) != flame) level.setBlock(pos, state.setValue(FLAME, flame), Block.UPDATE_ALL);
    }

    public static boolean isLit(BlockState state) {
        return state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT);
    }
}
