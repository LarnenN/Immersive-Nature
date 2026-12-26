package com.immersive_nature.data.block_growths.growths.builtin;

import com.immersive_nature.data.block_growths.TickSource;
import com.immersive_nature.desirepaths.DesirePaths;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Slow changes of the world, as block growths (ideas from Overgrowth by ldtteam, GPL-3.0, rewritten as growths).
 * How often each happens is its growth_chance per random tick; turn one off with general.block_growth_blacklist.
 * <ul>
 *     <li>spider_webs: cobwebs in the corners of rooms built of planks and stone bricks;</li>
 *     <li>farmland_decay: farmland nobody tends turns back into dirt, its crops wither;</li>
 *     <li>lava_cooling: small pools of lava cool into cobblestone;</li>
 *     <li>path_decay: dirt paths nobody walks on turn back into dirt (desire paths remember where people walk);</li>
 *     <li>mud_drying: mud away from water dries into dirt when it doesn't rain on it (not in swamps);</li>
 *     <li>nylium_spread: nylium spreads over netherrack next to it;</li>
 *     <li>farm_animals: cows, sheep, chickens or pigs now and then appear on grass far from any other mob.</li>
 * </ul>
 */
public class WorldChangeGrowth extends BuiltinBlockGrowth {

    private enum Kind { SPIDER_WEBS, FARMLAND_DECAY, LAVA_COOLING, PATH_DECAY, MUD_DRYING, NYLIUM_SPREAD, FARM_ANIMALS }

    private static final Direction[] DIRECTIONS = Direction.values();
    private final Kind kind;
    private final String seasonName;

    private WorldChangeGrowth(String name, @Nullable HolderSet<Block> owners, List<TickSource> sources, float chance, Kind kind) {
        super(name, owners, sources, chance);
        this.kind = kind;
        this.seasonName = kind.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static void registerAll() {
        for (Kind kind : Kind.values()) {
            String name = kind.name().toLowerCase(java.util.Locale.ROOT);
            BuiltinGrowthsRegistry.register(name, (n, owners, sources, chance) -> new WorldChangeGrowth(n, owners, sources, chance, kind));
        }
    }

    @Override
    public void tryGrowing(BlockPos pos, BlockState state, ServerLevel level, Supplier<Holder<Biome>> biome) {
        // the season makes it more or less often (config seasons.seasonal_world_changes)
        float roll = level.random.nextFloat();
        if (roll >= growthChance * com.immersive_nature.seasons.SeasonalGrowth.worldChangeMax(seasonName)) return;
        if (roll >= growthChance * com.immersive_nature.seasons.SeasonalGrowth.worldChange(level, biome.get(), seasonName)) return;
        switch (kind) {
            case SPIDER_WEBS -> spiderWebs(level, pos);
            case FARMLAND_DECAY -> farmlandDecay(level, pos, state);
            case LAVA_COOLING -> lavaCooling(level, pos);
            case PATH_DECAY -> {
                if (!DesirePaths.recentlyWalked(level, pos)) level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
            }
            case MUD_DRYING -> mudDrying(level, pos);
            case NYLIUM_SPREAD -> nyliumSpread(level, pos);
            case FARM_ANIMALS -> farmAnimals(level, pos);
        }
    }

    /** A cobweb in the air next to the block, in a corner (a full block beside or above it) with 2+ blocks of air below it: up under the ceiling of a room 3 blocks high or higher, above head height. */
    private static void spiderWebs(ServerLevel level, BlockPos pos) {
        for (Direction direction : DIRECTIONS) {
            BlockPos air = pos.relative(direction);
            if (!level.isLoaded(air) || !level.getBlockState(air).isAir()) continue;
            for (Direction other : DIRECTIONS) {
                if (other == direction.getOpposite() || other == Direction.DOWN) continue;
                BlockPos wall = air.relative(other);
                if (!level.isLoaded(wall) || !level.getBlockState(wall).isCollisionShapeFullBlock(level, wall)) continue;
                // no cobwebs in lit rooms (config lit_buildings.webs_need_darkness)
                if (com.immersive_nature.configs.CommonConfigs.WEBS_NEED_DARKNESS.get()
                        && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, air) >= com.immersive_nature.configs.CommonConfigs.LIT_LIGHT_LEVEL.get()) return;
                for (int i = 0; i <= 2; i++) {
                    BlockPos below = air.below(i);
                    if (!level.isLoaded(below) || !level.getBlockState(below).isAir()) return;
                }
                level.setBlock(air, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
                return;
            }
        }
    }

    /** Only empty farmland turns back into dirt: anything planted on it is left alone. */
    private static void farmlandDecay(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos.above()).isAir()) {
            FarmBlock.turnToDirt(null, state, level, pos);
        }
    }

    /** Lava with fewer than 5 lava or netherrack neighbours: a small pool. In the heat of the Nether it stays liquid. */
    private static void lavaCooling(ServerLevel level, BlockPos pos) {
        if (level.dimensionType().ultraWarm()) return;
        if (countAround(level, pos, Blocks.LAVA, Blocks.NETHERRACK) < 5) {
            level.setBlock(pos, Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    private static void mudDrying(ServerLevel level, BlockPos pos) {
        if (level.isRainingAt(pos.above())) return;
        if (com.immersive_nature.util.TickingChunk.biome(level, pos).is(com.immersive_nature.reg.ModTags.MUD_STAYS_WET)) return;
        if (countAround(level, pos, Blocks.WATER, Blocks.MUD) < 5) {
            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    private static int countAround(ServerLevel level, BlockPos pos, Block a, Block b) {
        int count = 0;
        for (Direction direction : DIRECTIONS) {
            BlockPos p = pos.relative(direction);
            if (!level.isLoaded(p)) {
                count++; // unknown counts as surrounded
                continue;
            }
            BlockState s = level.getBlockState(p);
            if (s.is(a) || s.is(b)) count++;
        }
        return count;
    }

    private static void nyliumSpread(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos.above()).isSolid()) return;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos p = pos.relative(direction);
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.CRIMSON_NYLIUM) || s.is(Blocks.WARPED_NYLIUM)) {
                level.setBlock(pos, s, Block.UPDATE_ALL_IMMEDIATE);
                return;
            }
        }
    }

    /** Two farm animals of one kind, only where no entity at all is within 3 chunks around and 4 sections up or down. */
    private static void farmAnimals(ServerLevel level, BlockPos pos) {
        SectionPos center = SectionPos.of(pos);
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) || !level.getServer().isSpawningAnimals()) return;
        if (!level.isNaturalSpawningAllowed(center.chunk())) return;
        if (!level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.above(2)).isAir()) return;
        EntitySectionStorage<Entity> storage = ((LevelEntityGetterAdapter<Entity>) level.entityManager.getEntityGetter()).sectionStorage;
        for (int x = center.x() - 3; x <= center.x() + 3; x++) {
            for (int z = center.z() - 3; z <= center.z() + 3; z++) {
                for (int y = center.y() - 4; y <= center.y() + 4; y++) {
                    EntitySection<Entity> section = storage.getSection(SectionPos.asLong(x, y, z));
                    if (section != null && !section.isEmpty()) return;
                }
            }
        }
        // an animal the biome spawns anyway, by its spawn weight in the current season (in winter cold animals are
        // more likely); none if the biome spawns no animals
        net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData data =
                com.immersive_nature.seasons.SeasonalAnimals.pick(level, com.immersive_nature.util.TickingChunk.biome(level, pos));
        if (data == null) return;
        EntityType<?> type = data.type;
        BlockPos at = pos.above();
        SpawnGroupData group = null; // (what makes sheep black or brown, horses all different...)
        for (int i = 0; i < 2; i++) {
            if (!(type.create(level) instanceof Mob animal)) return;
            animal.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            group = ForgeEventFactory.onFinalizeSpawn(animal, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, group, null);
            level.addFreshEntity(animal);
        }
    }
}
