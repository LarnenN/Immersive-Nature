package com.immersive_nature.data.block_growths.growths;

import com.immersive_nature.data.rule_tests.FluidMatchTest;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.immersive_nature.data.block_growths.BlockPair;
import com.immersive_nature.data.block_growths.TickSource;
import com.immersive_nature.data.block_growths.area_condition.AreaCondition;
import com.immersive_nature.data.position_tests.IPositionRuleTest;
import com.immersive_nature.util.StrOpt;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.reg.ModTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Author: MehVahdJukaar
 */
@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
public class ConfigurableBlockGrowth implements IBlockGrowth {

    public static final Codec<ConfigurableBlockGrowth> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            StrOpt.of(TickSource.CODEC.listOf(), "tick_sources", List.of(TickSource.BLOCK_TICK)).forGetter(ConfigurableBlockGrowth::getTickSources),
            Codec.FLOAT.fieldOf("growth_chance").forGetter(ConfigurableBlockGrowth::getGrowthChance),
            RuleTest.CODEC.fieldOf("replacing_target").forGetter(ConfigurableBlockGrowth::getTargetPredicate),
            StrOpt.of(AreaCondition.CODEC, "area_condition", AreaCondition.EMPTY).forGetter(ConfigurableBlockGrowth::getAreaCondition),
            DirectionalList.CODEC.listOf().fieldOf("growth_for_face").forGetter(ConfigurableBlockGrowth::encodeRandomLists),
            StrOpt.of(RegistryCodecs.homogeneousList(Registries.BLOCK),"owners").forGetter(b -> Optional.ofNullable(b.owners)),
            StrOpt.of(IPositionRuleTest.CODEC.listOf(),"position_predicates", List.of()).forGetter(ConfigurableBlockGrowth::getPositionTests),
            StrOpt.of(Codec.BOOL, "target_self", false).forGetter(ConfigurableBlockGrowth::targetSelf),
            StrOpt.of(Codec.BOOL, "destroy_target", false).forGetter(ConfigurableBlockGrowth::destroyTarget)
    ).apply(instance, ConfigurableBlockGrowth::new));

    @Nullable //null for universal ones
    private final HolderSet<Block> owners;
    private final List<TickSource> tickSources;
    private final float growthChance;
    private final RuleTest targetPredicate;
    private final SimpleWeightedRandomList<Direction> growthForDirection;
    private final Map<Direction, SimpleWeightedRandomList<BlockPair>> blockGrowths;
    private final Set<Block> possibleBlocks;
    private final List<IPositionRuleTest> positionTests;
    private final boolean targetSelf;
    /** The side it grows to, if there is only one (frost and plants: up). */
    @Nullable
    private final Direction onlySide;
    private final boolean destroyTarget;

    private final int maxRange;
    private final AreaCondition areaCondition;

    public ConfigurableBlockGrowth(List<TickSource> sources, float growthChance,
                                   RuleTest targetPredicate, AreaCondition areaCheck,
                                   List<DirectionalList> growthForDirection,
                                   Optional<HolderSet<Block>> owners, List<IPositionRuleTest> biomePredicates,
                                   Boolean targetSelf, Boolean destroyTarget) {
        this.tickSources = sources;
        this.growthChance = growthChance;
        this.owners = owners.orElse(null);
        this.positionTests = cheapFirst(biomePredicates);
        this.targetPredicate = targetPredicate;

        SimpleWeightedRandomList.Builder<Direction> dirBuilder = SimpleWeightedRandomList.builder();
        ImmutableMap.Builder<Direction, SimpleWeightedRandomList<BlockPair>> growthBuilder = new ImmutableMap.Builder<>();
        ImmutableSet.Builder<Block> blockBuilder = new ImmutableSet.Builder<>();
        for (var randomBlockList : growthForDirection) {
            //if direction is null it means if is for all directions
            if (randomBlockList.direction.isEmpty()) {//hackery
                dirBuilder = SimpleWeightedRandomList.builder();
                growthBuilder = new ImmutableMap.Builder<>();
                blockBuilder = new ImmutableSet.Builder<>();
                decodeRandomList(Direction.UP, dirBuilder, growthBuilder, blockBuilder, randomBlockList);
                for (Direction d : Direction.values()) {
                    if (d != Direction.UP) {
                        growthBuilder.put(d, randomBlockList.randomList);
                        dirBuilder.add(d, 1);
                    }
                }
                break;
            } else {
                decodeRandomList(randomBlockList.direction.get(), dirBuilder, growthBuilder, blockBuilder, randomBlockList);
            }
        }
        this.growthForDirection = dirBuilder.build();
        this.blockGrowths = growthBuilder.build();
        this.possibleBlocks = blockBuilder.build();

        this.areaCondition = areaCheck;
        this.maxRange = areaCondition.getMaxRange();
        this.targetSelf = targetSelf;
        this.destroyTarget = destroyTarget;
        this.onlySide = !targetSelf && this.blockGrowths.size() == 1 ? this.blockGrowths.keySet().iterator().next() : null;
    }

    private void decodeRandomList(Direction direction, SimpleWeightedRandomList.Builder<Direction> dirBuilder, ImmutableMap.Builder<Direction,
            SimpleWeightedRandomList<BlockPair>> growthBuilder, ImmutableSet.Builder<Block> blockBuilder, DirectionalList v) {
        int weight = v.weight.orElse(1);
        dirBuilder.add(direction, weight);
        growthBuilder.put(direction, v.randomList);
        v.randomList.unwrap().stream().map(WeightedEntry.Wrapper::getData).forEach(o -> {
            BlockState f = o.getFirst();
            if (f != null) blockBuilder.add(f.getBlock());
            BlockState s = o.getSecond();
            if (s != null) blockBuilder.add(s.getBlock());
        });
    }

    public List<DirectionalList> encodeRandomLists() {
        List<DirectionalList> list = new ArrayList<>();
        for (var e : growthForDirection.unwrap()) {
            Optional<Direction> dir;
            Optional<Integer> weight;
            if (growthForDirection.unwrap().size() == 1) {
                dir = Optional.empty();
                weight = Optional.empty();
            } else {
                dir = Optional.of(e.getData());
                weight = Optional.of(e.getWeight().asInt());
            }
            list.add(new DirectionalList(dir, weight, blockGrowths.get(e.getData())));
        }
        return list;
    }

    public RuleTest getTargetPredicate() {
        return targetPredicate;
    }

    public AreaCondition getAreaCondition() {
        return areaCondition;
    }

    public Set<Block> getPossibleBlocks() {
        return this.possibleBlocks;
    }

    public boolean targetSelf() {
        return targetSelf;
    }

    public boolean destroyTarget() {
        return destroyTarget;
    }

    public List<IPositionRuleTest> getPositionTests() {
        return this.positionTests;
    }

    @Override
    public List<TickSource> getTickSources() {
        return tickSources;
    }

    // Immersive Nature: plant growth on grass (grass, ferns, flowers...) can be sped up from the config
    private Boolean immersiveNature$plantGrowth = null;

    private boolean immersiveNature$isPlantGrowth() {
        if (immersiveNature$plantGrowth == null) {
            boolean plant = false;
            if (owners != null) {
                for (Holder<Block> h : owners) {
                    BlockState s = h.value().defaultBlockState();
                    if (s.is(ModTags.GRASSY_BLOCKS) || s.is(net.minecraft.world.level.block.Blocks.GRASS)
                            || s.is(net.minecraft.world.level.block.Blocks.FERN)) {
                        plant = true;
                        break;
                    }
                }
            }
            immersiveNature$plantGrowth = plant;
        }
        return immersiveNature$plantGrowth;
    }

    private Boolean immersiveNature$stopsInCold = null;

    /** Plants: growth on grass, or growth that makes plants (bushes, flowers, saplings, mushrooms, vines, moss), not underwater ones and not cold-only growths (frost). */
    private boolean immersiveNature$stopsInCold() {
        if (immersiveNature$stopsInCold == null) {
            boolean coldOnly = false;
            for (IPositionRuleTest t : this.positionTests) {
                if (com.immersive_nature.data.position_tests.ModPositionRuleTests.requiresCold(t)) {
                    coldOnly = true;
                    break;
                }
            }
            boolean plant = immersiveNature$isPlantGrowth();
            if (!plant) {
                for (Block b : this.possibleBlocks) {
                    if (b instanceof net.minecraft.world.level.block.LiquidBlockContainer && !(b instanceof net.minecraft.world.level.block.SaplingBlock)) {
                        continue;
                    }
                    if (b instanceof net.minecraft.world.level.block.BushBlock || b instanceof net.minecraft.world.level.block.VineBlock
                            || b instanceof net.minecraft.world.level.block.GrowingPlantBlock || b instanceof net.minecraft.world.level.block.MossBlock
                            || b instanceof net.minecraft.world.level.block.HugeMushroomBlock || b == net.minecraft.world.level.block.Blocks.MOSS_CARPET
                            || b instanceof com.immersive_nature.blocks.MossMultifaceBlock) {
                        plant = true;
                        break;
                    }
                }
            }
            // growths that only run while it snows (frost on grass and ferns in snowfall) are cold weather, not plants
            boolean snowOnly = !this.tickSources.isEmpty() && this.tickSources.stream().allMatch(s -> s == TickSource.SNOW);
            immersiveNature$stopsInCold = plant && !coldOnly && !snowOnly;
        }
        return immersiveNature$stopsInCold;
    }

    /**
     * Immersive Nature: the highest chance this growth can have with the current config (BlockGrowthHandler then
     * makes one roll for all such growths of a block and passes it to tryGrowingRolled), or -1 if it can't be rolled
     * that way.
     */
    public float rollBound() {
        if (getClass() != ConfigurableBlockGrowth.class || this.growthChance <= 0) return -1;
        float bound = this.growthChance;
        if (immersiveNature$isPlantGrowth()) {
            bound *= CommonConfigs.Growth.plantMultiplier * CommonConfigs.Growth.mostSeasonal;
        }
        return bound < 1 ? bound : -1;
    }

    /** preRolled: the chance roll already made by BlockGrowthHandler (below rollBound()), NaN to roll here. */
    private boolean canGrow(BlockPos pos, Level level, Supplier<Holder<Biome>> biome, float preRolled) {
        if (this.growthChance == 0) return false;
        float chance = this.growthChance;
        float roll = Float.isNaN(preRolled) ? level.random.nextFloat() : preRolled;
        if (immersiveNature$isPlantGrowth()) {
            chance *= CommonConfigs.Growth.plantMultiplier;
            // Immersive Nature: plants grow faster in summer (in the wet season in tropical biomes); the season is
            // only looked up when the roll could succeed with the largest of these speeds
            float most = CommonConfigs.Growth.mostSeasonal;
            if (roll >= chance * most) return false;
            chance *= com.immersive_nature.seasons.SeasonalGrowth.plantGrowth(level, biome.get());
        }
        // Immersive Nature: plants don't grow in the frost (config seasons.cold_plant_growth)
        // (not in caves and other places no daylight reaches: the frost doesn't get there)
        if (roll < chance && immersiveNature$stopsInCold() && level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos.above()) > 0
                && com.immersive_nature.seasons.Climate.isCold(level, pos, biome.get())) {
            chance *= CommonConfigs.Growth.cold;
        }
        if (roll < chance) {
            for (IPositionRuleTest positionTest : this.positionTests) {
                //they all need to be true
                if (!positionTest.test(biome, pos, level)) return false;
            }
            return level.isAreaLoaded(pos, maxRange);
        }
        return false;
    }

    /**
     * Immersive Nature: the position tests in the order cheapest first: the time of day and blocks, then light, then
     * the biome and its temperature. All of them must pass, so the order changes only how much is worked out, e.g.
     * frost growths (only at night) no longer look up the temperature in the daytime.
     */
    private static List<IPositionRuleTest> cheapFirst(List<IPositionRuleTest> tests) {
        if (tests.size() < 2) return tests;
        List<IPositionRuleTest> sorted = new ArrayList<>(tests);
        sorted.sort(Comparator.comparingInt(IPositionRuleTest::cost)); // stable: equal costs keep their order
        return Collections.unmodifiableList(sorted);
    }

    public float getGrowthChance() {
        return growthChance;
    }

    @Nullable
    @Override
    public Iterable<Block> getOwners() {
        if (owners == null) return null;
        return this.owners.stream().map(Holder::value).collect(Collectors.toList());
    }

    @Override
    public void tryGrowing(BlockPos pos, BlockState self, ServerLevel level, Supplier<Holder<Biome>> biome) {
        tryGrowingRolled(pos, self, level, biome, Float.NaN);
    }

    /** Immersive Nature: tryGrowing with the chance roll already made (see rollBound), NaN to roll here. */
    public void tryGrowingRolled(BlockPos pos, BlockState self, ServerLevel level, Supplier<Holder<Biome>> biome, float preRolled) {

        // is there room? One look at the block above tells, and for all the stone deep in the ground there is none: the
        // light and the climate were worked out for it all the same (the roll of the room is the same as below)
        if (this.onlySide != null && !Float.isNaN(preRolled) && !targetPredicate.test(com.immersive_nature.util.TickingChunk.state(level, pos.relative(this.onlySide)),
                com.immersive_nature.util.AreaTemplates.randomSource(Mth.getSeed(pos)))) return;

        if (this.canGrow(pos, level, biome, preRolled)) {
            Direction dir = this.growthForDirection.getRandomValue(level.random).orElse(Direction.UP);

            // the per-thread random of AreaTemplates, seeded the same (it is done with before the area check below uses it)
            RandomSource seed = com.immersive_nature.util.AreaTemplates.randomSource(Mth.getSeed(pos));
            BlockPos targetPos = targetSelf ? pos : pos.relative(dir);
            BlockState target = com.immersive_nature.util.TickingChunk.state(level, targetPos);

            if (targetSelf || targetPredicate.test(target, seed) && isOpen(target)) {
                if (targetSelf && targetPredicate instanceof net.minecraft.world.level.levelgen.structure.templatesystem.RandomBlockMatchTest rbm) {
                    //hack to get a probability here for self target
                    if ((seed.nextFloat() >= rbm.probability)) return;
                }
                var l = blockGrowths.get(dir);
                if (l != null) {
                    var toPlace = l.getRandomValue(level.random).orElse(null);
                    if (toPlace != null && toPlace.getFirst().canSurvive(level, targetPos)) {
                        BlockPos targetPos2 = null;
                        BlockState target2 = null;
                        boolean db = toPlace.isDouble();
                        if (db) {
                            targetPos2 = targetPos.relative(dir);
                            target2 = com.immersive_nature.util.TickingChunk.state(level, targetPos2);
                            seed = com.immersive_nature.util.AreaTemplates.randomSource(Mth.getSeed(pos));
                            if (!targetPredicate.test(target2, seed) || !isOpen(target2)) {
                                return;
                            }
                        }

                        if (areaCondition.test(pos, level, this)) {

                            if (destroyTarget) {
                                level.destroyBlock(targetPos, true);
                            }
                            BlockState placedState = getStateToPlace(toPlace.getFirst(), target, level, targetPos);
                            level.setBlockAndUpdate(targetPos, placedState);
                            com.immersive_nature.integrations.DynamicTreesCompat.onBlockGrown(level, targetPos, placedState);
                            if (db) {
                                if (destroyTarget) level.destroyBlock(targetPos2, true);
                                level.setBlockAndUpdate(targetPos2, getStateToPlace(toPlace.getSecond(), target2, level, targetPos2));
                            }
                        }
                    }
                }
            }
        }
    }

    /** What grows over a fluid (thin ice) takes open water only, not the fences, slabs, chests... that stand in it. */
    private boolean isOpen(BlockState target) {
        return !(targetPredicate instanceof FluidMatchTest) || target.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock;
    }

    //builtin waterlogged support
    private BlockState getStateToPlace(BlockState toPlace, BlockState target, Level level, BlockPos pos) {
        // (only a full block of water: less of it is pushed aside)
        if (toPlace.hasProperty(BlockStateProperties.WATERLOGGED) && target.getFluidState().isSourceOfType(Fluids.WATER)) {
            return toPlace.setValue(BlockStateProperties.WATERLOGGED, true);
        }
        BlockState shaped = Block.updateFromNeighbourShapes(toPlace, level, pos);
        // Immersive Nature: one half of a tall plant (tall grass, large fern, sunflower, tall seagrass...) looks
        // invalid until its other half is there, and the shape update turned it into air: the plant it grew from
        // vanished instead of growing tall. Such a half is placed as it is; the other half follows right after.
        if (shaped.isAir() && !toPlace.isAir()) return toPlace;
        return shaped;
    }


    public record DirectionalList(Optional<Direction> direction, Optional<Integer> weight,
                                  SimpleWeightedRandomList<BlockPair> randomList) {

        public static final Codec<DirectionalList> CODEC = RecordCodecBuilder.create(instance -> instance.group(
               StrOpt.of(Direction.CODEC, "direction").forGetter(DirectionalList::direction),
                StrOpt.of(Codec.INT,"weight").forGetter(DirectionalList::weight),
                SimpleWeightedRandomList.wrappedCodec(BlockPair.CODEC).fieldOf("growth").forGetter(DirectionalList::randomList)
        ).apply(instance, DirectionalList::new));
    }


}