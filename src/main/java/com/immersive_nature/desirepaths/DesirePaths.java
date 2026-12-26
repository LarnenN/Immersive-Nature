package com.immersive_nature.desirepaths;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.blocks.LayerBlock;
import com.immersive_nature.blocks.SandLayerBlock;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.util.BlockRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;

import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Desire paths: grass and podzol under walking feet slowly wear down into dirt and coarse dirt,
 * and sand piles (sand layers) get pressed down one layer at a time.
 * Each block remembers how much it was walked on (not which mob did it).
 * Immersive Nature's own implementation of the idea of the "Desire Paths" mod by Insane96MCP.
 */
public final class DesirePaths {
    /** Plants that get trampled when the ground under them wears down. */
    public static final TagKey<Block> TRAMPLED_PLANTS = TagKey.create(Registries.BLOCK, ImmersiveNature.res("desire_path_trampled"));
    /** Mobs that wear down paths when mobs_make_paths is off. Empty by default. */
    public static final TagKey<EntityType<?>> PATH_MOBS = TagKey.create(Registries.ENTITY_TYPE, ImmersiveNature.res("makes_desire_paths"));
    /** Mobs that never wear down paths when mobs_make_paths is on (sheep by default). */
    public static final TagKey<EntityType<?>> NO_PATH_MOBS = TagKey.create(Registries.ENTITY_TYPE, ImmersiveNature.res("no_desire_paths"));

    /** Normal walking moves about this many blocks per tick; used to scale the chance by speed. */
    private static final float WALK_SPEED = 0.12F;

    private static final BlockRules RULES = new BlockRules("Desire paths", () -> CommonConfigs.DESIRE_PATHS_TRANSFORMATIONS.get(), 1);

    private DesirePaths() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(DesirePaths::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(DesirePaths::onLivingTick);
    }

    private static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Player player = event.player;
        if (player.level().isClientSide || !player.onGround() || player.isSpectator()) return;
        if (CommonConfigs.Hot.desirePathsCrouchPrevents && player.isCrouching()) return;
        long t = com.immersive_nature.util.Stats.start();
        wearDown(player);
        com.immersive_nature.util.Stats.end(com.immersive_nature.util.Stats.Part.DESIRE_PATHS, t);
    }

    private static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player || entity.level().isClientSide || !entity.onGround()) return;
        // runs for every mob every tick: leave standing mobs and a switched off feature before the tag lookups
        if (entity.walkDist <= entity.walkDistO || !CommonConfigs.Hot.desirePaths) return;
        if (!entity.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        if (CommonConfigs.Hot.desirePathsMobs) {
            if (entity.getType().is(NO_PATH_MOBS)) return;
        } else if (!entity.getType().is(PATH_MOBS)) return;
        long t = com.immersive_nature.util.Stats.start();
        wearDown(entity);
        com.immersive_nature.util.Stats.end(com.immersive_nature.util.Stats.Part.DESIRE_PATHS, t);
    }

    /**
     * Wear remembered per block (not per mob): every tick someone walks on a block adds to its wear;
     * when it reaches the configured amount the block wears down one step and starts again.
     */
    private static final class Wear {
        final Long2FloatOpenHashMap amount = new Long2FloatOpenHashMap();
        final Long2LongOpenHashMap lastTouched = new Long2LongOpenHashMap();
        long nextCleanup = 0;
    }

    private static final Map<Level, Wear> WEAR = new WeakHashMap<>();

    /** Someone walked on this block within the last desire_paths.forget_after_minutes. */
    public static boolean recentlyWalked(Level level, BlockPos pos) {
        Wear w = WEAR.get(level);
        return w != null && w.lastTouched.containsKey(pos.asLong());
    }

    private static Wear wear(Level level) {
        Wear w = WEAR.computeIfAbsent(level, l -> new Wear());
        long time = level.getGameTime();
        if (time >= w.nextCleanup) {
            // forget blocks nobody walked on for a while, so the memory never grows without end
            long forget = CommonConfigs.DESIRE_PATHS_FORGET.get() * 1200L;
            var it = w.lastTouched.long2LongEntrySet().fastIterator();
            while (it.hasNext()) {
                var e = it.next();
                if (time - e.getLongValue() > forget) {
                    w.amount.remove(e.getLongKey());
                    it.remove();
                }
            }
            w.nextCleanup = time + 1200;
        }
        return w;
    }

    /**
     * What a sand block or sand pile becomes when it is walked down one step, or null if it can't be.
     * Full sand counts as 8 layers: sand -> pile of 7 -> 6 ... -> 1 -> gone (or stops at sand_min_layers).
     */
    @Nullable
    private static BlockState pressSand(BlockState ground) {
        Block block = ground.getBlock();
        int layers;
        SandLayerBlock pile;
        if (block == ModBlocks.SAND_LAYER_BLOCK.get() || block == ModBlocks.RED_SAND_LAYER_BLOCK.get()) {
            pile = (SandLayerBlock) block;
            layers = ground.getValue(LayerBlock.LAYERS_8);
        } else if (block == Blocks.SAND && CommonConfigs.DESIRE_PATHS_SAND_BLOCKS.get()) {
            pile = (SandLayerBlock) ModBlocks.SAND_LAYER_BLOCK.get();
            layers = 8;
        } else if (block == Blocks.RED_SAND && CommonConfigs.DESIRE_PATHS_SAND_BLOCKS.get()) {
            pile = (SandLayerBlock) ModBlocks.RED_SAND_LAYER_BLOCK.get();
            layers = 8;
        } else {
            return null;
        }
        int min = CommonConfigs.DESIRE_PATHS_SAND_MIN.get();
        if (min > 0 && layers <= min) return null;
        if (layers <= 1) return Blocks.AIR.defaultBlockState();
        return pile.defaultBlockState().setValue(LayerBlock.LAYERS_8, layers - 1);
    }

    /** One wear step of a block with its own options. needed == 0 means that step is turned off. */
    private record Step(@Nullable BlockState result, int needed, boolean isSand) {
        Step(@Nullable BlockState result, int needed) {
            this(result, needed, false);
        }
    }

    private static final Step NONE = null;

    /**
     * The built-in paths: grass block / podzol / loam -> dirt -> coarse dirt, grassy silt -> silt,
     * grassy sandy dirt -> sandy dirt, grassy earthen clay -> earthen clay -> dirt, and sand. Null if the block is none of them.
     */
    @Nullable
    private static Step builtinStep(BlockState ground) {
        Block block = ground.getBlock();
        if (block == Blocks.GRASS_BLOCK) return new Step(Blocks.DIRT.defaultBlockState(), CommonConfigs.DESIRE_PATHS_WEAR.get());
        if (block == Blocks.PODZOL) return new Step(Blocks.DIRT.defaultBlockState(), CommonConfigs.DESIRE_PATHS_WEAR.get());
        if (block == Blocks.DIRT) return new Step(Blocks.COARSE_DIRT.defaultBlockState(), CommonConfigs.DESIRE_PATHS_WEAR.get());
        if (block == ModBlocks.GRASSY_SILT.get()) return new Step(ModBlocks.SILT.get().defaultBlockState(), CommonConfigs.DESIRE_PATHS_WEAR.get());
        if (block == ModBlocks.GRASSY_SANDY_DIRT.get()) return new Step(ModBlocks.SANDY_DIRT.get().defaultBlockState(), CommonConfigs.DESIRE_PATHS_WEAR.get());
        if (block == ModBlocks.LOAM.get()) return new Step(Blocks.DIRT.defaultBlockState(), CommonConfigs.DESIRE_PATHS_WEAR.get());
        if (block == ModBlocks.GRASSY_EARTHEN_CLAY.get()) return new Step(ModBlocks.EARTHEN_CLAY.get().withPropertiesOf(ground), CommonConfigs.DESIRE_PATHS_WEAR.get());
        if (block == ModBlocks.EARTHEN_CLAY.get()) {
            // clay holding water stays as it is: dirt can't keep the water
            if (ground.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) return new Step(null, 0);
            return new Step(Blocks.DIRT.defaultBlockState(), CommonConfigs.DESIRE_PATHS_WEAR.get());
        }
        if (block == Blocks.SAND || block == Blocks.RED_SAND || block == ModBlocks.SAND_LAYER_BLOCK.get() || block == ModBlocks.RED_SAND_LAYER_BLOCK.get()) {
            BlockState pressed = CommonConfigs.DESIRE_PATHS_SAND.get() ? pressSand(ground) : null;
            return new Step(pressed, pressed == null ? 0 : CommonConfigs.DESIRE_PATHS_SAND_WEAR.get(), true);
        }
        return NONE;
    }

    /** Something stands on the sand (rails, redstone, a torch, a door...): it would lose its hold if the sand were pressed down. */
    private static boolean carries(BlockState above) {
        return !above.isAir() && !above.is(TRAMPLED_PLANTS) && !(above.getBlock() instanceof LiquidBlock);
    }

    private static void trample(Level level, BlockPos pos, LivingEntity entity) {
        if (CommonConfigs.DESIRE_PATHS_BREAK_TALL_GRASS.get()) {
            BlockPos above = pos.above();
            if (level.getBlockState(above).is(TRAMPLED_PLANTS)) {
                level.destroyBlock(above, false, entity);
            }
        }
    }

    private static void wearDown(LivingEntity entity) {
        if (!CommonConfigs.Hot.desirePaths) return;
        // standing still wears nothing
        float moved = entity.walkDist - entity.walkDistO;
        if (moved <= 0) return;
        List<BlockRules.Rule> rules = RULES.get();
        float add = -1; // worked out on the first block that can wear (most ground can't)
        Level level = entity.level();
        int extraNeeded = CommonConfigs.DESIRE_PATHS_WEAR.get();
        Wear wear = null;
        AABB box = entity.getBoundingBox().deflate(0.1);
        int y = Mth.floor(entity.getY() - 1.0E-5);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // every block column the entity is standing on
        for (int x = Mth.floor(box.minX); x < box.maxX; x++) {
            for (int z = Mth.floor(box.minZ); z < box.maxZ; z++) {
                pos.set(x, y, z);
                BlockState ground = level.getBlockState(pos);
                BlockState result = null;
                int needed;
                Step step = builtinStep(ground);
                if (ground.is(Blocks.DIRT_PATH)) {
                    // a dirt path that is walked on doesn't turn back into dirt (path_decay growth)
                    if (wear == null) wear = wear(level);
                    wear.lastTouched.put(pos.asLong(), level.getGameTime());
                    continue;
                }
                if (step != null) {
                    if (step.result() == null || step.needed() <= 0) continue; // turned off
                    if (step.isSand() && carries(level.getBlockState(pos.above()))) continue;
                    result = step.result();
                    needed = step.needed();
                } else {
                    for (BlockRules.Rule rule : rules) {
                        if (rule.matches(ground)) {
                            result = rule.result().defaultBlockState();
                            break;
                        }
                    }
                    if (result == null || extraNeeded <= 0) continue;
                    needed = extraNeeded;
                }
                if (add < 0) {
                    add = CommonConfigs.DESIRE_PATHS_SPEED_BASED.get() ? moved / WALK_SPEED : 1F;
                    int featherFalling = EnchantmentHelper.getEnchantmentLevel(Enchantments.FALL_PROTECTION, entity);
                    if (featherFalling > 0) {
                        add *= Math.max(0F, 1F - CommonConfigs.DESIRE_PATHS_FEATHER_FALLING.get().floatValue() * featherFalling);
                    }
                }
                if (add <= 0) return;
                if (wear == null) wear = wear(level);
                long key = pos.asLong();
                wear.lastTouched.put(key, level.getGameTime());
                if (wear.amount.addTo(key, add) + add < needed) continue;
                wear.amount.remove(key);
                wear.lastTouched.remove(key);
                level.setBlockAndUpdate(pos, result);
                if (!result.isAir()) trample(level, pos, entity);
            }
        }
    }
}
