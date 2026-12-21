package com.immersive_nature.events;

import com.mojang.datafixers.util.Pair;
import com.immersive_nature.blocks.AshLayerBlock;
import com.immersive_nature.blocks.LayerBlock;
import com.immersive_nature.blocks.ModBlockProperties;
import com.immersive_nature.blocks.charred.CharredBlock;
import com.immersive_nature.blocks.cracked.Crackable;
import com.immersive_nature.blocks.mossy.Mossable;
import com.immersive_nature.blocks.rusty.Rustable;
import com.immersive_nature.blocks.sandy.Sandy;
import com.immersive_nature.blocks.snowy.Snowy;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.data.block_growths.BlockGrowthHandler;
import com.immersive_nature.data.block_growths.TickSource;
import com.immersive_nature.reg.*;
import com.immersive_nature.util.Weatherable;
import com.immersive_nature.util.WeatheringHelper;
import com.immersive_nature.util.ParticleUtil;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


public class ModEvents {

    @FunctionalInterface
    public interface InteractionEvent {
        InteractionResult run(Item i, ItemStack stack,
                              BlockPos pos,
                              BlockState state,
                              Player player, Level level,
                              InteractionHand hand,
                              BlockHitResult hit);
    }

    private static final List<InteractionEvent> EVENTS = new ArrayList<>();

    static {
        EVENTS.add(ModEvents::pickaxeCracking);
        EVENTS.add(ModEvents::brickRepair);
        EVENTS.add(ModEvents::burnMoss);
        EVENTS.add(ModEvents::shearShearing);
        EVENTS.add(ModEvents::axeStripping);
        EVENTS.add(ModEvents::barkRepairing);
        EVENTS.add(ModEvents::rustScraping);
        EVENTS.add(ModEvents::rustSponging);
        EVENTS.add(ModEvents::blockSanding);
        EVENTS.add(ModEvents::blockSnowing);
    }


    public static InteractionResult onBlockCLicked(ItemStack stack, Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.isEmpty()) return InteractionResult.PASS;
        Item i = stack.getItem();
        BlockPos pos = hitResult.getBlockPos();
        BlockState state = level.getBlockState(pos);
        for (var event : EVENTS) {
            var result = event.run(i, stack, pos, state, player, level, hand, hitResult);
            if (result != InteractionResult.PASS) return result;
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult rustSponging(Item item, ItemStack stack, BlockPos pos, BlockState state,
                                                  Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (item == Items.WET_SPONGE && CommonConfigs.SPONGE_RUSTING.get()) {
            if (state.getBlock() instanceof Rustable rustable) {
                var rusted = rustable.getNext(state);

                if (rusted.isPresent()) {
                    level.playSound(player, pos, SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.BLOCKS, 1.0f, 1.0f);
                    ParticleUtils.spawnParticlesOnBlockFaces(level, pos, ModParticles.SCRAPE_RUST.get(), UniformInt.of(3, 5));
                    ParticleUtils.spawnParticlesOnBlockFaces(level, pos, ParticleTypes.SPLASH, UniformInt.of(3, 5));
                    if (player instanceof ServerPlayer serverPlayer) {
                        if (CommonConfigs.SPONGE_RUST_DRYING.get()) {
                            ItemStack itemStack2 = ItemUtils.createFilledResult(stack, player, Items.SPONGE.getDefaultInstance());
                            player.setItemInHand(hand, itemStack2);
                        }
                        CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
                        level.setBlockAndUpdate(pos, rusted.get());
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
            }
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult rustScraping(Item item, ItemStack stack, BlockPos pos, BlockState state,
                                                  Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (CommonConfigs.AXE_SCRAPING.get()) {

            if (item instanceof AxeItem && state.getBlock() instanceof Rustable rustable && !state.is(ModTags.WAXED_BLOCKS)) {
                Rustable.RustLevel rustLevel = rustable.getAge();
                if (!rustLevel.canScrape()) {
                    level.playSound(player, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0f, 1.0f);
                    level.playSound(player, pos, SoundEvents.SHIELD_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
                    ParticleUtils.spawnParticlesOnBlockFaces(level, pos, ModParticles.SCRAPE_RUST.get(), UniformInt.of(3, 5));
                    if (level.isClientSide()) ParticleUtil.spawnParticlesOnBlockFaces(level, pos, ParticleTypes.SMOKE, UniformInt.of(3, 5), -0.05f, 0.05f, false);
                    if (player instanceof ServerPlayer serverPlayer) {
                        stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
                        player.awardStat(Stats.ITEM_USED.get(item));
                        CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger( serverPlayer, pos, stack);
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }

                if (rustLevel != Rustable.RustLevel.UNAFFECTED) {
                    ParticleUtils.spawnParticlesOnBlockFaces(level, pos, ModParticles.SCRAPE_RUST.get(), UniformInt.of(3, 5));
                    level.playSound(player, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0f, 1.0f);

                    if (player instanceof ServerPlayer serverPlayer) {
                        stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
                        player.awardStat(Stats.ITEM_USED.get(item));
                        level.setBlockAndUpdate(pos, rustable.getPrevious(state).get());
                        CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
            } else if (item == ModItems.STEEL_WOOL.get()) {
                if (state.getBlock() instanceof Rustable rustable && !state.is(ModTags.WAXED_BLOCKS)) {
                    Rustable.RustLevel rustLevel = rustable.getAge();
                    if (rustLevel != Rustable.RustLevel.UNAFFECTED) {
                        level.playSound(player, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0f, 1.0f);
                        ParticleUtils.spawnParticlesOnBlockFaces(level, pos, ModParticles.SCRAPE_RUST.get(), UniformInt.of(3, 5));
                        if (player instanceof ServerPlayer serverPlayer) {
                            stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
                            CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
                            player.awardStat(Stats.ITEM_USED.get(item));
                            level.setBlockAndUpdate(pos, rustable.getPrevious(state).get());
                        }
                        return InteractionResult.sidedSuccess(level.isClientSide);
                    }
                }

                if (state.is(ModTags.WAXED_BLOCKS)) {
                    level.playSound(player, pos, SoundEvents.AXE_WAX_OFF, SoundSource.BLOCKS, 1.0f, 1.0f);
                    ParticleUtils.spawnParticlesOnBlockFaces(level, pos, ParticleTypes.WAX_OFF, UniformInt.of(3, 5));
                    if (player instanceof ServerPlayer serverPlayer) {
                        stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
                        CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
                        player.awardStat(Stats.ITEM_USED.get(item));
                        level.setBlockAndUpdate(pos, Objects.requireNonNull(ModWaxables.getUnWaxed(state).orElse(null)));
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
                if (state.is(ModTags.COPPER)) {
                    level.playSound(player, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0f, 1.0f);
                    ParticleUtils.spawnParticlesOnBlockFaces(level, pos, ParticleTypes.SCRAPE, UniformInt.of(3, 5));
                    if (player instanceof ServerPlayer serverPlayer) {
                        stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
                        CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
                        player.awardStat(Stats.ITEM_USED.get(item));
                        WeatheringCopper.getPrevious(state).ifPresent(o -> level.setBlockAndUpdate(pos, o));
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
            }
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult shearShearing(Item item, ItemStack stack, BlockPos pos, BlockState state,
                                                   Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (item instanceof ShearsItem) {
            //azalea and oak flowers shearing
            BlockState newState = null;
            com.immersive_nature.util.Flowering flowering = com.immersive_nature.util.Flowering.of(state.getBlock());
            if (CommonConfigs.AZALEA_SHEARING.get() && flowering != null) {
                newState = flowering.sheared(state).orElse(null);
                if (newState != null) {
                    if (level.isClientSide) {
                        ParticleUtils.spawnParticlesOnBlockFaces(level, pos, flowering.particle(), UniformInt.of(4, 6));
                    } else {
                        CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger((ServerPlayer) player, pos, stack);
                        {
                            Block.popResourceFromFace(level, pos, hitResult.getDirection(), new ItemStack(flowering.flowers()));
                        }
                    }
                }
            }
            //moss shearing
            if (newState == null && CommonConfigs.MOSS_SHEARING.get()) {
                newState = Mossable.getUnaffectedMossBlock(state);
                if (newState != state) {
                    if (level.isClientSide) {
                        ParticleUtils.spawnParticlesOnBlockFaces(level, pos, ModParticles.MOSS.get(), UniformInt.of(3, 5));
                    } else {
                        CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger((ServerPlayer) player, pos, stack);
                        {
                            Block.popResourceFromFace(level, pos, hitResult.getDirection(), new ItemStack(ModItems.MOSS_CLUMP.get()));
                        }
                    }
                } else newState = null;
            }
            //common logic
            if (newState != null) {
                level.playSound(player, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1.0f, 1.0f);
                level.setBlockAndUpdate(pos, newState);

                stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));

                if (player instanceof ServerPlayer serverPlayer) {
                    CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger( serverPlayer, pos, stack);
                    level.gameEvent(player, GameEvent.SHEAR, pos);
                    player.awardStat(Stats.ITEM_USED.get(item));
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }


    private static InteractionResult burnMoss(Item item, ItemStack stack, BlockPos pos, BlockState state,
                                              Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {

        if (item instanceof FlintAndSteelItem && CommonConfigs.MOSS_BURNING.get()) {
            BlockState newBlock = Mossable.getUnaffectedMossBlock(state);
            if (newBlock != state) {
                newBlock = Weatherable.setStable(newBlock);
                if (level.isClientSide) {
                    ParticleUtil.spawnParticlesOnBlockFaces(level, pos, ParticleTypes.FLAME, UniformInt.of(3, 5), -0.05f, 0.05f, false);
                    level.playSound(player, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
                } else {
                    CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger((ServerPlayer) player, pos, stack);
                    stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
                    player.awardStat(Stats.ITEM_USED.get(item));
                    level.setBlockAndUpdate(pos, newBlock);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }


    private static InteractionResult pickaxeCracking(Item item, ItemStack stack, BlockPos pos, BlockState state,
                                                     Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (item instanceof PickaxeItem && CommonConfigs.PICKAXE_CRACKING.get()) {
            if (!player.isSecondaryUseActive() && CommonConfigs.PICKAXE_CRACKING_SHIFT.get())
                return InteractionResult.PASS;

            BlockState newBlock = Crackable.getCrackedBlock(state);
            if (newBlock != state) {
                if (level.isClientSide) {
                    ParticleUtils.spawnParticlesOnBlockFaces(level, pos, new BlockParticleOption(ParticleTypes.BLOCK, state), UniformInt.of(3, 5));
                    level.playSound(player, pos, newBlock.getSoundType().getHitSound(), SoundSource.BLOCKS, 1.0f, 1.0f);
                } else {
                    CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger((ServerPlayer) player, pos, stack);
                    if (state.getBlock() instanceof Crackable crackable) {
                        stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
                        player.awardStat(Stats.ITEM_USED.get(item));
                        level.setBlockAndUpdate(pos, newBlock);
                        {
                            if (CommonConfigs.CRACKING_DROPS_BRICK.get()) Block.popResourceFromFace(level, pos, hitResult.getDirection(), crackable.getRepairItem(state).getDefaultInstance());
                        }
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }


    private static InteractionResult brickRepair(Item item, ItemStack stack, BlockPos pos, BlockState state, Player
        player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (state.getBlock() instanceof Crackable crackable && state.is(ModTags.CRACKED) && (crackable.getRepairItem(state) == item || item.getDefaultInstance().is(ModItems.MORTAR.get()))) {
            BlockState newBlock = Crackable.getUncrackedCrackBlock(state);
            if (newBlock != null) {
                newBlock = Weatherable.setStable(newBlock);
                if (level.isClientSide) {
                    level.playSound(player, pos, newBlock.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0f, 1.0f);
                } else {
                    CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger((ServerPlayer) player, pos, stack);
                    player.awardStat(Stats.ITEM_USED.get(item));
                    level.setBlockAndUpdate(pos, newBlock);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }


    private static InteractionResult axeStripping(Item item, ItemStack stack, BlockPos pos, BlockState state,
                                                  Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        // bits of bark flying off a log being stripped (client). The bark item itself drops when the log is really
        // stripped (see the axe strip tool event of the platform), never on a click that strips nothing.
        if (item instanceof AxeItem && level.isClientSide && CommonConfigs.AXE_STRIPPING.get() && WeatheringHelper.getBarkToStrip(state) != null) {
            ParticleUtils.spawnParticlesOnBlockFaces(level, pos, new BlockParticleOption(ParticleTypes.BLOCK, state), UniformInt.of(3, 5));
        }
        return InteractionResult.PASS;
    }

    /**
     * An axe really stripped a log (server): its bark drops on the clicked side.
     * Called from the platform's tool modification event, after other mods could cancel it.
     */
    public static void onLogStripped(Level level, BlockPos pos, BlockState log, @org.jetbrains.annotations.Nullable Player player, Direction face) {
        if (level.isClientSide || !CommonConfigs.AXE_STRIPPING.get()) return;
        Item bark = WeatheringHelper.getBarkToStrip(log);
        if (bark != null) Block.popResourceFromFace(level, pos, face, bark.getDefaultInstance());
    }


    private static InteractionResult barkRepairing(Item item, ItemStack stack, BlockPos pos, BlockState state, Player
        player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.is(ModTags.BARK)) {
            Pair<Item, Block> fixedLog = WeatheringHelper.getBarkForStrippedLog(state).orElse(null);
            Pair<Item, Block> woodFromLog = WeatheringHelper.getWoodFromLog(state).orElse(null);

            if (fixedLog != null && stack.getItem() == fixedLog.getFirst()) {
                BlockState newBlock = fixedLog.getSecond().withPropertiesOf(state);
                if (level.isClientSide) {
                    level.playSound(player, pos, newBlock.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0f, 1.0f);
                } else {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger((ServerPlayer) player, pos, stack);
                    player.awardStat(Stats.ITEM_USED.get(item));
                    level.setBlockAndUpdate(pos, newBlock);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            else if (woodFromLog != null && stack.getItem() == woodFromLog.getFirst()) {
                if (state.hasProperty(BlockStateProperties.AXIS) && hitResult.getDirection().getAxis() == state.getValue(BlockStateProperties.AXIS)) {
                    BlockState newBlock = woodFromLog.getSecond().withPropertiesOf(state);
                    if (level.isClientSide) {
                        level.playSound(player, pos, newBlock.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0f, 1.0f);
                    } else {
                        if (!player.getAbilities().instabuild) stack.shrink(1);
                        CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger((ServerPlayer) player, pos, stack);
                        player.awardStat(Stats.ITEM_USED.get(item));
                        level.setBlockAndUpdate(pos, newBlock);
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);

                }
            }
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult blockSanding(Item item, ItemStack stack, BlockPos pos, BlockState state, Player
        player, Level level, InteractionHand hand, BlockHitResult hitResult) {

        var sandy = Sandy.getSandy(state);
        if (stack.is(ModBlocks.SAND_LAYER_BLOCK.get().asItem()) && (sandy.isPresent() ||
            (state.getBlock() instanceof Sandy && state.getValue(ModBlockProperties.SANDINESS) == 0))) {
            level.playSound(player, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
            ParticleUtils.spawnParticlesOnBlockFaces(level, pos, new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), UniformInt.of(3, 5));
            stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
            if (player instanceof ServerPlayer serverPlayer) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
                if (sandy.isPresent()) {
                    level.setBlockAndUpdate(pos, sandy.get());
                } else {
                    level.setBlockAndUpdate(pos, state.setValue(ModBlockProperties.SANDINESS, 1));
                }
                player.awardStat(Stats.ITEM_USED.get(item));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult blockSnowing(Item item, ItemStack stack, BlockPos pos, BlockState state, Player
        player, Level level, InteractionHand hand, BlockHitResult hitResult) {

        var snowy = Snowy.getSnowy(state);
        if (stack.is(Items.SNOWBALL) && snowy.isPresent()) {
            level.playSound(player, pos, SoundEvents.SNOW_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
            ParticleUtils.spawnParticlesOnBlockFaces(level, pos, new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SNOW_BLOCK.defaultBlockState()), UniformInt.of(3, 5));
            stack.hurtAndBreak(1, player, (l) -> l.broadcastBreakEvent(hand));
            if (player instanceof ServerPlayer serverPlayer) {
                CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level.setBlockAndUpdate(pos, snowy.get());
                player.awardStat(Stats.ITEM_USED.get(item));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    /** lightning struck the block at blockPos (LightningBoltMixin) */
    public static void onLightningHit(ServerLevel level, BlockPos blockPos) {
        BlockState blockState = level.getBlockState(blockPos);
        BlockGrowthHandler.tickBlock(TickSource.LIGHTNING, blockState, level, blockPos);
    }

    /**
     * Water that just arrived at pos (flowing water, a puddle, rain water, a bucket) puts out
     * what it touches right away: smoldering charred blocks and branches go out with a hiss, fire goes out.
     */
    private static final Direction[] WATER_TOUCH_DIRECTIONS = Direction.values();

    public static void waterTouches(ServerLevel level, BlockPos pos, BlockState state) {
        if (!CommonConfigs.WATER_EXTINGUISHES.get()) return;
        boolean hissed = false;
        BlockState water = state;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (Direction dir : WATER_TOUCH_DIRECTIONS) {
            BlockState n = level.getBlockState(m.setWithOffset(pos, dir));
            if (n.isAir()) continue;
            BlockPos p = m.immutable();
            BlockState out = null;
            if (n.getBlock() instanceof com.immersive_nature.blocks.charred.Charred charred && charred.isLitUp(n)) {
                out = charred.toggleLitState(n, false);
            } else if (com.immersive_nature.integrations.DynamicTreesCompat.isSmolderingBranch(n.getBlock())) {
                out = com.immersive_nature.integrations.DynamicTreesCompat.withSmoldering(n, false);
            } else if (n.is(net.minecraft.tags.BlockTags.FIRE)) {
                out = Blocks.AIR.defaultBlockState();
            }
            if (out == null || out == n) continue;
            level.setBlock(p, out, 3);
            if (!hissed) {
                // the vanilla "lava meets water" hiss and smoke
                level.levelEvent(1501, p, 0);
                hissed = true;
            }
            // putting out a fire or a burning block uses up one level of the water (water is finite)
            water = useWaterLevel(level, pos, water);
            if (water == null) return; // the water is all used up
        }
    }

    /**
     * Takes one level from the water block at pos: returns the water left, or null if none is left. Falling water
     * (it keeps coming from above) and water inside waterlogged blocks are not used up. Used when water puts out fire
     * and when lava hardens against water.
     */
    public static BlockState useWaterLevel(net.minecraft.world.level.Level level, BlockPos pos, BlockState water) {
        if (!(water.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock)) return water;
        int lvl = water.getValue(net.minecraft.world.level.block.LiquidBlock.LEVEL);
        if (lvl >= 8) return water;
        if (lvl == 7) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            return null;
        }
        // level 0 = 8 water levels, level n = 8 - n levels: one level less
        BlockState less = water.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, lvl + 1);
        level.setBlock(pos, less, 3);
        return less;
    }

    /**
     * Called after fire burned the block at pos into newState (removed it, replaced it with fire, charred it or
     * left ash). A burning leaf pile throws fire around itself, and wood that charred into a smoldering log or
     * Dynamic Trees branch sets fire to blocks on several of its sides.
     */
    public static void afterBurn(ServerLevel level, BlockPos pos, BlockState oldState, BlockState newState) {
        if (com.immersive_nature.integrations.DynamicTreesCompat.isCharredBranch(newState.getBlock())) {
            com.immersive_nature.integrations.DynamicTreesCompat.charSurroundedBranches(level, pos,
                    com.immersive_nature.integrations.DynamicTreesCompat.isSmolderingBranch(newState.getBlock()));
        }
        // Biomes O' Plenty's leaf piles burn like ours
        if (oldState.getBlock() instanceof com.immersive_nature.blocks.LeafPileBlock
                || com.immersive_nature.integrations.BopLeafPiles.isBopLeafPile(oldState)) {
            int fires = CommonConfigs.LEAF_PILE_FIRES.get();
            if (fires > 0) spawnFiresNear(level, pos, fires);
        } else if (isSmolderingWood(newState)) {
            int fires = CommonConfigs.SMOLDERING_LOG_FIRES.get();
            if (fires > 0) spawnFiresOnSides(level, pos, fires);
        }
    }

    private static boolean isSmolderingWood(BlockState state) {
        if (state.getBlock() instanceof com.immersive_nature.blocks.charred.CharredPillarBlock pillar) return pillar.isLitUp(state);
        return com.immersive_nature.integrations.DynamicTreesCompat.isSmolderingBranch(state.getBlock());
    }

    private static <T> void shuffle(java.util.List<T> list, net.minecraft.util.RandomSource random) {
        for (int i = list.size() - 1; i > 0; i--) java.util.Collections.swap(list, i, random.nextInt(i + 1));
    }

    private static boolean tryPlaceFire(ServerLevel level, BlockPos p) {
        if (!level.getBlockState(p).isAir()) return false;
        BlockState fire = net.minecraft.world.level.block.BaseFireBlock.getState(level, p);
        if (!fire.canSurvive(level, p)) return false;
        return level.setBlock(p, fire, 11);
    }

    // fire on up to count random free spots right around pos (the 3x3x3 around it)
    private static void spawnFiresNear(ServerLevel level, BlockPos pos, int count) {
        java.util.List<BlockPos> spots = new java.util.ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (!p.equals(pos)) spots.add(p.immutable());
        }
        shuffle(spots, level.random);
        int placed = 0;
        for (BlockPos p : spots) {
            if (placed >= count) break;
            if (tryPlaceFire(level, p)) placed++;
        }
    }

    // fire next to pos on up to count different sides
    private static void spawnFiresOnSides(ServerLevel level, BlockPos pos, int count) {
        java.util.List<Direction> dirs = new java.util.ArrayList<>(java.util.List.of(Direction.values()));
        shuffle(dirs, level.random);
        int placed = 0;
        for (Direction d : dirs) {
            if (placed >= count) break;
            if (tryPlaceFire(level, pos.relative(d))) placed++;
        }
    }

    /**
     * Fire can also burn a block by putting fire in its place instead of removing it (that way has no fire consume
     * event). Wood still chars that way, with the same chances; returns the charred state or null if it burns.
     */
    @org.jetbrains.annotations.Nullable
    public static BlockState charInsteadOfFire(ServerLevel level, BlockPos pos, BlockState state) {
        // a shell of a thick Dynamic Trees trunk: the trunk chars, the shell stays
        if (com.immersive_nature.integrations.DynamicTreesCompat.isTrunkShell(state)
                && com.immersive_nature.integrations.DynamicTreesCompat.burnShell(level, pos, state)) {
            return state;
        }
        BlockState branch = com.immersive_nature.integrations.DynamicTreesCompat.tryCharBranch(level, pos, state);
        if (branch != null) return branch;
        BlockState charred = WeatheringHelper.getCharredState(state);
        double charChance = CommonConfigs.FIRE_CHARS_WOOD_CHANCE.get();
        if (charred == null || charChance <= 0 || level.random.nextFloat() >= charChance) return null;
        return charred.setValue(CharredBlock.SMOLDERING, level.random.nextBoolean());
    }

    /** fire burnt a block away (FireCharBranchMixin) */
    public static void onFireConsume(FireConsumeEvent event) {
        var level = event.getLevel();
        if (level instanceof ServerLevel serverLevel) {

            var state = event.getState();
            // a shell of a thick Dynamic Trees trunk: the trunk chars, the shell stays
            if (com.immersive_nature.integrations.DynamicTreesCompat.isTrunkShell(state)
                    && com.immersive_nature.integrations.DynamicTreesCompat.burnShell(serverLevel, event.getPos(), state)) {
                event.setFinalState(state);
                return;
            }
            double charChance = CommonConfigs.FIRE_CHARS_WOOD_CHANCE.get();
            // Dynamic Trees: a burning branch turns into a charred branch of the same thickness
            BlockState charredBranch = com.immersive_nature.integrations.DynamicTreesCompat.getCharredBranch(state);
            if (charredBranch != null) {
                BlockState charredNow = com.immersive_nature.integrations.DynamicTreesCompat.tryCharBranch(serverLevel, event.getPos(), state);
                if (charredNow != null) {
                    event.setFinalState(charredNow);
                    afterBurn(serverLevel, event.getPos(), state, charredNow);
                }
                return;
            }
            BlockState charred = WeatheringHelper.getCharredState(state);
            if (charred == null) {
                double ashChance = CommonConfigs.ASH_SPAWN_CHANCE.get();
                if (ashChance > 0 && serverLevel.random.nextFloat() < ashChance && !state.isAir() && state.getFluidState().isEmpty()) {
                    event.setFinalState(ModBlocks.ASH_LAYER_BLOCK.get().defaultBlockState()
                            .setValue(AshLayerBlock.SMOLDERING, true)
                            .setValue(LayerBlock.LAYERS_8, 1 + serverLevel.random.nextInt(2)));
                }
                afterBurn(serverLevel, event.getPos(), state, Blocks.AIR.defaultBlockState());
                return;
            }
            if (charChance == 0) return;

            if (serverLevel.random.nextFloat() < charChance) {
                BlockState result = charred.setValue(CharredBlock.SMOLDERING, serverLevel.random.nextBoolean());
                event.setFinalState(result);
                afterBurn(serverLevel, event.getPos(), state, result);
            }

        }
    }

}