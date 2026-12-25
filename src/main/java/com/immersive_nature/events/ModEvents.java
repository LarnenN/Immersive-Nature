package com.immersive_nature.events;

import com.immersive_nature.blocks.stone.Cracks;
import com.immersive_nature.blocks.stone.Moss;
import com.immersive_nature.blocks.stone.Stone;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.ItemLike;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.particles.ParticleOptions;
import com.immersive_nature.util.Flowering;
import com.immersive_nature.blocks.AshLayerBlock;
import com.immersive_nature.blocks.LayerBlock;
import com.immersive_nature.blocks.ModBlockProperties;
import com.immersive_nature.blocks.charred.CharredBlock;
import com.immersive_nature.blocks.rusty.Rustable;
import com.immersive_nature.blocks.sandy.Sandy;
import com.immersive_nature.blocks.snowy.Snowy;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.data.block_growths.BlockGrowthHandler;
import com.immersive_nature.data.block_growths.TickSource;
import com.immersive_nature.reg.*;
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


public class ModEvents {

    private static final UniformInt SOME = UniformInt.of(3, 5);

    /** Asked in this order: the first one that has something to do with the item and the block does it. */
    private static final List<Use> USES = List.of(ModEvents::crackWithPickaxe, ModEvents::repairBricks, ModEvents::burnMoss, ModEvents::shear,
            ModEvents::stripBark, ModEvents::putBarkBack, ModEvents::scrapeRust, ModEvents::rustWithSponge, ModEvents::putSand, ModEvents::putSnow);

    @FunctionalInterface
    private interface Use {
        /** What the item in the hand did to the block, null for nothing. */
        @Nullable
        InteractionResult on(Click click);
    }

    /** A player uses the item in the hand on a block (on the client and on the server). */
    private record Click(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand, ItemStack stack, Direction side) {

        boolean isItem(Item item) {
            return stack.is(item);
        }

        void petals(ParticleOptions particle) {
            ParticleUtils.spawnParticlesOnBlockFaces(level, pos, particle, SOME);
        }

        /** It worked: the block changes (if it does), a tool wears a little, anything else is used up by one. */
        InteractionResult done(BlockState now, SoundEvent sound, boolean tool) {
            level.playSound(player, pos, sound, SoundSource.BLOCKS, 1.0f, 1.0f);
            if (player instanceof ServerPlayer serverPlayer) {
                CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
                player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
                if (tool) stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                else if (!player.getAbilities().instabuild) stack.shrink(1);
                if (now != state) level.setBlockAndUpdate(pos, now);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        /** Something falls off the side of the block that was clicked. */
        void drops(ItemLike item) {
            if (!level.isClientSide) Block.popResourceFromFace(level, pos, side, new ItemStack(item));
        }
    }

    public static InteractionResult onBlockCLicked(ItemStack stack, Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return InteractionResult.PASS;
        Click click = new Click(level, hit.getBlockPos(), level.getBlockState(hit.getBlockPos()), player, hand, stack, hit.getDirection());
        for (Use use : USES) {
            InteractionResult result = use.on(click);
            if (result != null) return result;
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult rustWithSponge(Click c) {
        if (!c.isItem(Items.WET_SPONGE) || !CommonConfigs.SPONGE_RUSTING.get() || !(c.state.getBlock() instanceof Rustable rustable)) return null;
        BlockState rusted = rustable.getNext(c.state).orElse(null);
        if (rusted == null) return null;
        c.petals(ModParticles.SCRAPE_RUST.get());
        c.petals(ParticleTypes.SPLASH);
        if (c.player instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, c.pos, c.stack);
            if (CommonConfigs.SPONGE_RUST_DRYING.get()) c.player.setItemInHand(c.hand, ItemUtils.createFilledResult(c.stack, c.player, new ItemStack(Items.SPONGE)));
            c.level.setBlockAndUpdate(c.pos, rusted);
        }
        c.level.playSound(c.player, c.pos, SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.BLOCKS, 1.0f, 1.0f);
        return InteractionResult.sidedSuccess(c.level.isClientSide);
    }

    /** An axe or steel wool takes rust off iron, steel wool also wax and the green of copper. */
    private static InteractionResult scrapeRust(Click c) {
        boolean wool = c.isItem(ModItems.STEEL_WOOL.get());
        if (!CommonConfigs.AXE_SCRAPING.get() || !wool && !(c.stack.getItem() instanceof AxeItem)) return null;
        boolean waxed = c.state.is(ModTags.WAXED_BLOCKS);
        if (!waxed && c.state.getBlock() instanceof Rustable rustable && rustable.getAge() != Rustable.RustLevel.UNAFFECTED) {
            c.petals(ModParticles.SCRAPE_RUST.get());
            if (!wool && !rustable.getAge().canScrape()) {
                // rusted through: the axe only slips off
                c.level.playSound(c.player, c.pos, SoundEvents.SHIELD_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
                if (c.level.isClientSide()) ParticleUtil.drift(c.level, c.pos, ParticleTypes.SMOKE);
                return c.done(c.state, SoundEvents.AXE_SCRAPE, true);
            }
            return c.done(rustable.getPrevious(c.state).orElse(c.state), SoundEvents.AXE_SCRAPE, true);
        }
        if (!wool) return null;
        if (waxed) {
            c.petals(ParticleTypes.WAX_OFF);
            return c.done(ModWaxables.getUnWaxed(c.state).orElse(c.state), SoundEvents.AXE_WAX_OFF, true);
        }
        if (!c.state.is(ModTags.COPPER)) return null;
        c.petals(ParticleTypes.SCRAPE);
        return c.done(WeatheringCopper.getPrevious(c.state).orElse(c.state), SoundEvents.AXE_SCRAPE, true);
    }

    /** Shears take the flowers off leaves and the moss off stone. */
    private static InteractionResult shear(Click c) {
        if (!(c.stack.getItem() instanceof ShearsItem)) return null;
        Flowering flowering = CommonConfigs.AZALEA_SHEARING.get() ? Flowering.of(c.state.getBlock()) : null;
        BlockState now = flowering != null ? flowering.sheared(c.state).orElse(c.state) : c.state;
        if (now != c.state) {
            ParticleUtils.spawnParticlesOnBlockFaces(c.level, c.pos, flowering.particle(), UniformInt.of(4, 6));
            c.drops(flowering.flowers());
        } else if (CommonConfigs.MOSS_SHEARING.get()) {
            now = Moss.clean(c.state);
            if (now == c.state) return null;
            c.petals(ModParticles.MOSS.get());
            c.drops(ModItems.MOSS_CLUMP.get());
        } else {
            return null;
        }
        if (!c.level.isClientSide) c.level.gameEvent(c.player, GameEvent.SHEAR, c.pos);
        return c.done(now, SoundEvents.GROWING_PLANT_CROP, true);
    }

    private static InteractionResult burnMoss(Click c) {
        if (!(c.stack.getItem() instanceof FlintAndSteelItem) || !CommonConfigs.MOSS_BURNING.get()) return null;
        BlockState clean = Moss.clean(c.state);
        if (clean == c.state) return null;
        if (c.level.isClientSide) ParticleUtil.drift(c.level, c.pos, ParticleTypes.FLAME);
        return c.done(Stone.stable(clean), SoundEvents.FLINTANDSTEEL_USE, true);
    }

    private static InteractionResult crackWithPickaxe(Click c) {
        if (!(c.stack.getItem() instanceof PickaxeItem) || !CommonConfigs.PICKAXE_CRACKING.get()
                || CommonConfigs.PICKAXE_CRACKING_SHIFT.get() && !c.player.isSecondaryUseActive()) return null;
        BlockState cracked = Cracks.cracked(c.state);
        if (cracked == c.state) return null;
        c.petals(new BlockParticleOption(ParticleTypes.BLOCK, c.state));
        Item brick = Stone.brickOf(c.state.getBlock());
        if (brick != null && CommonConfigs.CRACKING_DROPS_BRICK.get()) c.drops(brick);
        return c.done(cracked, cracked.getSoundType().getHitSound(), true);
    }

    /** Its own brick or mortar mends a cracked block. */
    private static InteractionResult repairBricks(Click c) {
        Item brick = Stone.brickOf(c.state.getBlock());
        if (brick == null || !c.state.is(ModTags.CRACKED) || !c.isItem(brick) && !c.isItem(ModItems.MORTAR.get())) return null;
        BlockState whole = Stone.stable(Cracks.whole(c.state));
        return c.done(whole, whole.getSoundType().getPlaceSound(), false);
    }

    /**
     * Bits of bark flying off a log being stripped (client). The bark item itself drops when the log is really stripped
     * (onLogStripped), never on a click that strips nothing.
     */
    private static InteractionResult stripBark(Click c) {
        if (c.stack.getItem() instanceof AxeItem && c.level.isClientSide && CommonConfigs.AXE_STRIPPING.get() && WeatheringHelper.getBarkToStrip(c.state) != null) {
            c.petals(new BlockParticleOption(ParticleTypes.BLOCK, c.state));
        }
        return null;
    }

    /**
     * An axe really stripped a log (server): its bark drops on the clicked side.
     * Called from the platform's tool modification event, after other mods could cancel it.
     */
    public static void onLogStripped(Level level, BlockPos pos, BlockState log, @Nullable Player player, Direction face) {
        if (level.isClientSide || !CommonConfigs.AXE_STRIPPING.get()) return;
        Item bark = WeatheringHelper.getBarkToStrip(log);
        if (bark != null) Block.popResourceFromFace(level, pos, face, bark.getDefaultInstance());
    }

    /** Bark on a stripped log makes it whole again, on the cut end of a log it covers that too. */
    private static InteractionResult putBarkBack(Click c) {
        if (!c.stack.is(ModTags.BARK)) return null;
        var barked = WeatheringHelper.getBarkForStrippedLog(c.state).filter(bark -> c.isItem(bark.getFirst()))
                .or(() -> WeatheringHelper.getWoodFromLog(c.state).filter(bark -> c.isItem(bark.getFirst())
                        && c.state.hasProperty(BlockStateProperties.AXIS) && c.side.getAxis() == c.state.getValue(BlockStateProperties.AXIS)));
        if (barked.isEmpty()) return null;
        BlockState now = barked.get().getSecond().withPropertiesOf(c.state);
        return c.done(now, now.getSoundType().getPlaceSound(), false);
    }

    private static InteractionResult putSand(Click c) {
        if (!c.isItem(ModBlocks.SAND_LAYER_BLOCK.get().asItem())) return null;
        BlockState sandy = Sandy.getSandy(c.state).orElse(c.state);
        if (sandy == c.state) {
            if (!(c.state.getBlock() instanceof Sandy) || c.state.getValue(ModBlockProperties.SANDINESS) != 0) return null;
            sandy = c.state.setValue(ModBlockProperties.SANDINESS, 1);
        }
        c.petals(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()));
        return c.done(sandy, SoundEvents.SAND_PLACE, false);
    }

    private static InteractionResult putSnow(Click c) {
        BlockState snowy = c.isItem(Items.SNOWBALL) ? Snowy.getSnowy(c.state).orElse(null) : null;
        if (snowy == null) return null;
        c.petals(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SNOW_BLOCK.defaultBlockState()));
        return c.done(snowy, SoundEvents.SNOW_PLACE, false);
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
            if (n.getBlock() instanceof com.immersive_nature.blocks.charred.Charred && n.getValue(CharredBlock.SMOLDERING)) {
                out = n.setValue(CharredBlock.SMOLDERING, false);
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
        if (state.getBlock() instanceof com.immersive_nature.blocks.charred.CharredPillarBlock) return state.getValue(CharredBlock.SMOLDERING);
        return com.immersive_nature.integrations.DynamicTreesCompat.isSmolderingBranch(state.getBlock());
    }

    private static <T> void shuffle(java.util.List<T> list, net.minecraft.util.RandomSource random) {
        for (int i = list.size() - 1; i > 0; i--) java.util.Collections.swap(list, i, random.nextInt(i + 1));
    }

    private static boolean tryPlaceFire(ServerLevel level, BlockPos p) {
        if (!FireEvents.isFreeForFire(level.getBlockState(p))) return false;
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
    @Nullable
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

    /** Fire burnt a block away: the charred wood or the ash it leaves behind, null for nothing (FireBlockMixin). */
    @Nullable
    public static BlockState leftByFire(ServerLevel level, BlockPos pos, BlockState burnt) {
        // a shell of a thick Dynamic Trees trunk: the trunk chars, the shell stays
        if (com.immersive_nature.integrations.DynamicTreesCompat.isTrunkShell(burnt)
                && com.immersive_nature.integrations.DynamicTreesCompat.burnShell(level, pos, burnt)) return burnt;
        BlockState charred = WeatheringHelper.getCharredState(burnt), left = null;
        if (com.immersive_nature.integrations.DynamicTreesCompat.getCharredBranch(burnt) != null) {
            // Dynamic Trees: a branch turns into a charred branch of the same thickness
            left = com.immersive_nature.integrations.DynamicTreesCompat.tryCharBranch(level, pos, burnt);
            if (left == null) return null;
        } else if (charred != null) {
            if (level.random.nextFloat() >= CommonConfigs.FIRE_CHARS_WOOD_CHANCE.get()) return null;
            left = charred.setValue(CharredBlock.SMOLDERING, level.random.nextBoolean());
        } else if (level.random.nextFloat() < CommonConfigs.ASH_SPAWN_CHANCE.get() && !burnt.isAir() && burnt.getFluidState().isEmpty()) {
            BlockState ash = ModBlocks.ASH_LAYER_BLOCK.get().defaultBlockState()
                    .setValue(AshLayerBlock.SMOLDERING, true).setValue(LayerBlock.LAYERS_8, 1 + level.random.nextInt(2));
            afterBurn(level, pos, burnt, Blocks.AIR.defaultBlockState());
            return ash;
        }
        afterBurn(level, pos, burnt, left != null ? left : Blocks.AIR.defaultBlockState());
        return left;
    }

}
