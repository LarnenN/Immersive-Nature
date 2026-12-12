package com.immersive_nature.reg;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.configs.CommonConfigs.Snow;
import com.immersive_nature.snow.block.EntitySnowLayerBlock;
import com.immersive_nature.snow.block.SnowFenceBlock;
import com.immersive_nature.snow.block.SnowFenceGateBlock;
import com.immersive_nature.snow.block.SnowSlabBlock;
import com.immersive_nature.snow.block.SnowStairsBlock;
import com.immersive_nature.snow.block.SnowWallBlock;
import com.immersive_nature.snow.block.entity.SnowBlockEntity;
import com.immersive_nature.snow.block.entity.SnowCoveredBlockEntity;
import com.immersive_nature.snow.entity.FallingSnowEntity;
import com.immersive_nature.snow.loot.NormalizeLoot;
import com.immersive_nature.util.Registered;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Supplier;

/**
 * The snow part (based on Snow! Real Magic): the snow layer that can hold a plant, the snow-covered fences, stairs,
 * slabs, gates and walls, their block entities, the falling snow entity and the loot entry of snow. Registered like
 * everything else through {@link Registration}.
 */
public final class ModSnow {

    public static final Registered<EntitySnowLayerBlock> TILE_BLOCK = block("snow_layer", () -> new EntitySnowLayerBlock(copy(Blocks.SNOW).dynamicShape()));

    public static final Registered<Block> FENCE = block("snowy_fence", () -> new SnowFenceBlock(copy(Blocks.OAK_FENCE).mapColor(MapColor.SNOW)
            .sound(SoundType.SNOW)
            .randomTicks()));

    public static final Registered<Block> FENCE2 = block("snowy_fence2", () -> new SnowFenceBlock(copy(Blocks.NETHER_BRICK_FENCE).mapColor(MapColor.SNOW)
            .sound(SoundType.SNOW)
            .randomTicks()));

    public static final Registered<Block> STAIRS = block("snowy_stairs", () -> new SnowStairsBlock(copy(Blocks.OAK_STAIRS).mapColor(MapColor.SNOW)
            .sound(SoundType.SNOW)
            .randomTicks()));

    public static final Registered<Block> SLAB = block("snowy_slab", () -> new SnowSlabBlock(copy(Blocks.OAK_SLAB).mapColor(MapColor.SNOW)
            .sound(SoundType.SNOW)
            .randomTicks()));

    public static final Registered<Block> FENCE_GATE = block("snowy_fence_gate", () -> new SnowFenceGateBlock(copy(Blocks.OAK_FENCE_GATE).mapColor(MapColor.SNOW)
            .sound(SoundType.SNOW)
            .randomTicks()));

    public static final Registered<Block> WALL = block("snowy_wall", () -> new SnowWallBlock(copy(Blocks.COBBLESTONE_WALL).mapColor(MapColor.SNOW)
            .sound(SoundType.SNOW)
            .randomTicks()));

    public static final Registered<BlockEntityType<SnowBlockEntity>> TILE = new Registered<>(Registration.blockEntity("snow_layer",
            () -> BlockEntityType.Builder.of(SnowBlockEntity::new, TILE_BLOCK.get()).build(null)));

    public static final Registered<BlockEntityType<SnowCoveredBlockEntity>> TEXTURE_TILE = new Registered<>(Registration.blockEntity("snow_covered_block",
            () -> BlockEntityType.Builder.of(SnowCoveredBlockEntity::new,
                    FENCE.get(), FENCE2.get(), STAIRS.get(), SLAB.get(), FENCE_GATE.get(), WALL.get()).build(null)));

    public static final Registered<EntityType<FallingSnowEntity>> ENTITY = new Registered<>(Registration.register("falling_snow",
            () -> EntityType.Builder.<FallingSnowEntity>of(
                            FallingSnowEntity::new,
                            MobCategory.MISC)
                    .setCustomClientFactory((spawnEntity, world) -> new FallingSnowEntity(world))
                    .sized(0.98F, 0.001F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .build(ImmersiveNature.MOD_ID + ".falling_snow"), ForgeRegistries.Keys.ENTITY_TYPES));

    public static final Registered<LootPoolEntryType> NORMALIZE = new Registered<>(Registration.register("snow_normalize",
            () -> new LootPoolEntryType(new NormalizeLoot.Serializer()), Registries.LOOT_POOL_ENTRY_TYPE));

    private ModSnow() {
    }

    /** loads the class, so everything above is queued before the registers go to the mod bus */
    public static void init() {
    }

    /** common setup: mobs spawn on snow only up to the configured depth (vanilla snow and the snow layer) */
    public static void setup() {
        BlockBehaviour.StateArgumentPredicate<EntityType<?>> predicate = (blockState, blockGetter, blockPos, entityType) -> {
            final var below = blockPos.below();
            return blockState.getValue(BlockStateProperties.LAYERS) <= Snow.mobSpawningMaxLayers &&
                    blockGetter.getBlockState(below).isValidSpawn(blockGetter, below, entityType);
        };
        Blocks.SNOW.properties.isValidSpawn(predicate);
        TILE_BLOCK.get().properties.isValidSpawn(predicate);
    }

    private static BlockBehaviour.Properties copy(Block copyFrom) {
        return BlockBehaviour.Properties.copy(copyFrom);
    }

    private static <T extends Block> Registered<T> block(String name, Supplier<T> factory) {
        return new Registered<>(Registration.block(name, factory));
    }
}
