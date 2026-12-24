package com.immersive_nature.blocks.campfire;

import com.immersive_nature.blocks.AshLayerBlock;
import com.immersive_nature.blocks.LayerBlock;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.reg.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Campfires burn fuel (idea from Unlit Campfire by Cech12, MIT).
 * A campfire placed by a player starts unlit with some fuel (config "campfires", 6000 ticks by default); every burnable
 * item thrown in adds more (500), up to a limit (20000). Soul campfires burn the same. A lit campfire
 * uses 1 tick of fuel per tick, 2 in the rain (config), and also the time skipped by sleeping. Over its last 1000 ticks it slowly
 * gets darker, and with no fuel left it turns into a layer of glowing ash; the food on it burns too. Campfires that were not
 * placed by a player (villages and other structures, old worlds, commands) have no fuel count and never go out.
 */
public final class CampfireFuel {

    /** How bright a lit campfire is: 7 = full light, lower = the last 1000 ticks of fuel. */
    public static final IntegerProperty FLAME = IntegerProperty.create("flame", 0, 7);
    public static final int FULL_FLAME = 7;

    /** Over the last this many ticks the campfire gets darker. */
    public static final int FADE_TICKS = 1000;
    /** The light left at the very end, before only glowing ash is left. */
    public static final int LAST_LIGHT = 5;
    /** No fuel count: the campfire never goes out. */
    public static final int INFINITE = -1;

    private CampfireFuel() {
    }

    /** Implemented by CampfireBlockEntity. */
    public interface Holder {
        int immersiveNature$getFuel();

        void immersiveNature$setFuel(int fuel);

        /** The sleep time of its dimension this campfire has already burnt (-1 = not known yet). */
        long immersiveNature$getSleepBurnt();

        void immersiveNature$setSleepBurnt(long sleep);
    }

    /** Ticks skipped by sleeping in each dimension since the server started (server only). */
    private static final Map<ResourceKey<Level>, Long> SLEEP_SKIPPED = new ConcurrentHashMap<>();

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, (SleepFinishedTimeEvent event) -> {
            if (!(event.getLevel() instanceof ServerLevel level)) return;
            long skipped = event.getNewTime() - level.getDayTime();
            if (skipped > 0) SLEEP_SKIPPED.merge(level.dimension(), skipped, Long::sum);
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> SLEEP_SKIPPED.clear());
        // burning alone does not mark the chunk as changed: a chunk where nothing else happened was not saved when it
        // unloaded, and the campfire had its burnt fuel back afterwards
        MinecraftForge.EVENT_BUS.addListener((ChunkEvent.Unload event) -> {
            if (!(event.getChunk() instanceof LevelChunk chunk) || chunk.getLevel().isClientSide()) return;
            for (BlockEntity entity : chunk.getBlockEntities().values()) {
                if (entity instanceof Holder campfire && campfire.immersiveNature$getFuel() >= 0 && CampfireBlock.isLitCampfire(entity.getBlockState())) {
                    chunk.setUnsaved(true);
                    return;
                }
            }
        });
    }

    // (campfires and soul campfires burn the same)

    public static int startFuel() {
        return CommonConfigs.CAMPFIRE_START_FUEL.get();
    }

    public static int fuelPerItem() {
        return CommonConfigs.CAMPFIRE_FUEL_PER_ITEM.get();
    }

    public static int maxFuel() {
        return CommonConfigs.CAMPFIRE_MAX_FUEL.get();
    }

    public static int flameFor(int fuel) {
        if (fuel < 0 || fuel >= FADE_TICKS) return FULL_FLAME;
        return fuel * (FULL_FLAME + 1) / FADE_TICKS;
    }

    /** Light of a lit campfire at this flame: full light at 7, LAST_LIGHT at 0. */
    public static int lightFor(int fullLight, int flame) {
        return fullLight <= LAST_LIGHT ? fullLight : LAST_LIGHT + Math.round((fullLight - LAST_LIGHT) * flame / (float) FULL_FLAME);
    }

    /** A burnable item that can go into a campfire: not a tool and nothing is left of it (no lava bucket). */
    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && !stack.isDamageableItem() && !stack.hasCraftingRemainingItem()
                && ForgeHooks.getBurnTime(stack, null) > 0;
    }

    /** How fast a campfire burns its fuel in this moment's weather: rain or snow falling on it makes it burn faster (config campfires.rain_fuel_multiplier). */
    private static double burnSpeed(Level level, BlockPos pos) {
        BlockPos above = pos.above();
        return level.isRainingAt(above) || com.immersive_nature.seasons.Climate.snowsOn(level, above) ? CommonConfigs.CAMPFIRE_RAIN_FUEL.get() : 1;
    }

    /** For how many more seconds this fuel burns here if the weather stays as it is now. */
    public static int secondsLeft(Level level, BlockPos pos, int fuel) {
        double speed = burnSpeed(level, pos);
        return (int) Math.ceil(fuel / (speed > 0 ? speed : 1) / 20);
    }

    /** Called every tick while the campfire is lit, on the server. Returns false if it burnt out. */
    public static boolean burn(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire) {
        Holder holder = (Holder) campfire;
        int fuel = holder.immersiveNature$getFuel();
        if (fuel < 0 || !state.hasProperty(FLAME)) return true;
        double speed = burnSpeed(level, pos);
        int whole = (int) speed;
        fuel -= whole + (speed > whole && level.random.nextDouble() < speed - whole ? 1 : 0);
        // the time skipped by sleeping
        long skipped = SLEEP_SKIPPED.getOrDefault(level.dimension(), 0L);
        long burnt = holder.immersiveNature$getSleepBurnt();
        holder.immersiveNature$setSleepBurnt(skipped);
        if (burnt >= 0 && skipped > burnt && CommonConfigs.CAMPFIRE_COUNT_SLEEP.get()) {
            fuel = (int) Math.max(0, fuel - (skipped - burnt));
        }
        if (fuel <= 0) {
            // the food on it burns with it
            holder.immersiveNature$setFuel(0);
            campfire.getItems().clear();
            level.setBlock(pos, ModBlocks.ASH_LAYER_BLOCK.get().defaultBlockState()
                    .setValue(LayerBlock.LAYERS_8, 1).setValue(AshLayerBlock.SMOLDERING, true), Block.UPDATE_ALL);
            return false;
        }
        holder.immersiveNature$setFuel(fuel);
        updateFlame(level, pos, state, fuel);
        return true;
    }

    /** Called every tick while the campfire is not lit: sleeping while it is out costs no fuel. */
    public static void unlitTick(Level level, CampfireBlockEntity campfire) {
        ((Holder) campfire).immersiveNature$setSleepBurnt(SLEEP_SKIPPED.getOrDefault(level.dimension(), 0L));
    }

    /** Adds the fuel of one item; false if the campfire has no fuel count or is full. */
    public static boolean addFuel(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire) {
        Holder holder = (Holder) campfire;
        int fuel = holder.immersiveNature$getFuel();
        int max = maxFuel();
        if (fuel < 0 || fuel >= max || !state.hasProperty(FLAME)) return false;
        fuel = (int) Math.min(max, (long) fuel + fuelPerItem());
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
}
