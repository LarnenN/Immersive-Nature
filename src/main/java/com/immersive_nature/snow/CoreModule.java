package com.immersive_nature.snow;

import com.immersive_nature.configs.CommonConfigs.Snow;
import java.util.function.Supplier;

import com.immersive_nature.util.Registered;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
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
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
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
import com.immersive_nature.snow.mixin.BlockAccess;

/** Blocks, block entities, the falling snow entity and the loot entry of the snow part (based on Snow! Real Magic). */
public final class CoreModule {

	private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, SnowRealMagic.MODID);
	private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SnowRealMagic.MODID);
	private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SnowRealMagic.MODID);
	private static final DeferredRegister<LootPoolEntryType> LOOT_ENTRIES = DeferredRegister.create(Registries.LOOT_POOL_ENTRY_TYPE, SnowRealMagic.MODID);

	public static final TagKey<Block> SNOWY_SETTING = blockTag(SnowRealMagic.MODID, "snowy_setting");

	public static final TagKey<Block> CONTAINABLES = blockTag(SnowRealMagic.MODID, "containables");

	public static final TagKey<Block> NOT_CONTAINABLES = blockTag(SnowRealMagic.MODID, "not_containables");

	public static final TagKey<Block> OFFSET_Y = blockTag(SnowRealMagic.MODID, "offset_y");

	public static final TagKey<Block> CANNOT_ACCUMULATE_ON = blockTag(SnowRealMagic.MODID, "cannot_accumulate_on");

	public static final TagKey<Block> ENTITY_INSIDE = blockTag(SnowRealMagic.MODID, "entity_inside");

	public static final Registered<EntitySnowLayerBlock> TILE_BLOCK = block("snow_layer", () -> new EntitySnowLayerBlock(blockProp(Blocks.SNOW).dynamicShape()));

	public static final Registered<Block> FENCE = block("snowy_fence", () -> new SnowFenceBlock(blockProp(Blocks.OAK_FENCE).mapColor(MapColor.SNOW)
			.sound(SoundType.SNOW)
			.randomTicks()));

	public static final Registered<Block> FENCE2 = block("snowy_fence2", () -> new SnowFenceBlock(blockProp(Blocks.NETHER_BRICK_FENCE).mapColor(MapColor.SNOW)
			.sound(SoundType.SNOW)
			.randomTicks()));

	public static final Registered<Block> STAIRS = block("snowy_stairs", () -> new SnowStairsBlock(blockProp(Blocks.OAK_STAIRS).mapColor(MapColor.SNOW)
			.sound(SoundType.SNOW)
			.randomTicks()));

	public static final Registered<Block> SLAB = block("snowy_slab", () -> new SnowSlabBlock(blockProp(Blocks.OAK_SLAB).mapColor(MapColor.SNOW)
			.sound(SoundType.SNOW)
			.randomTicks()));

	public static final Registered<Block> FENCE_GATE = block("snowy_fence_gate", () -> new SnowFenceGateBlock(blockProp(Blocks.OAK_FENCE_GATE).mapColor(MapColor.SNOW)
			.sound(SoundType.SNOW)
			.randomTicks()));

	public static final Registered<Block> WALL = block("snowy_wall", () -> new SnowWallBlock(blockProp(Blocks.COBBLESTONE_WALL).mapColor(MapColor.SNOW)
			.sound(SoundType.SNOW)
			.randomTicks()));

	public static final Registered<BlockEntityType<SnowBlockEntity>> TILE = new Registered<>(BLOCK_ENTITIES.register("snow_layer",
			() -> BlockEntityType.Builder.of(SnowBlockEntity::new, TILE_BLOCK.get()).build(null)));

	public static final Registered<BlockEntityType<SnowCoveredBlockEntity>> TEXTURE_TILE = new Registered<>(BLOCK_ENTITIES.register("snow_covered_block",
			() -> BlockEntityType.Builder.of(SnowCoveredBlockEntity::new,
					FENCE.get(), FENCE2.get(), STAIRS.get(), SLAB.get(), FENCE_GATE.get(), WALL.get()).build(null)));

	public static final Registered<EntityType<FallingSnowEntity>> ENTITY = new Registered<>(ENTITIES.register("falling_snow",
			() -> EntityType.Builder.<FallingSnowEntity>of(
							FallingSnowEntity::new,
							MobCategory.MISC)
					.setCustomClientFactory((spawnEntity, world) -> new FallingSnowEntity(world))
					.sized(0.98F, 0.001F)
					.clientTrackingRange(10)
					.updateInterval(20)
					.build(SnowRealMagic.MODID + ".falling_snow")));

	public static final Registered<LootPoolEntryType> NORMALIZE = new Registered<>(LOOT_ENTRIES.register("snow_normalize",
			() -> new LootPoolEntryType(new NormalizeLoot.Serializer())));

	private CoreModule() {
	}

	public static TagKey<Block> blockTag(String namespace, String path) {
		return TagKey.create(Registries.BLOCK, new ResourceLocation(namespace, path));
	}

	private static BlockBehaviour.Properties blockProp(Block copyFrom) {
		return BlockBehaviour.Properties.copy(copyFrom);
	}

	private static <T extends Block> Registered<T> block(String name, Supplier<T> factory) {
		return new Registered<>(BLOCKS.register(name, factory));
	}

	public static void register(IEventBus modBus) {
		BLOCKS.register(modBus);
		BLOCK_ENTITIES.register(modBus);
		ENTITIES.register(modBus);
		LOOT_ENTRIES.register(modBus);
		modBus.addListener(CoreModule::init);
	}

	private static void init(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			BlockBehaviour.StateArgumentPredicate<EntityType<?>> predicate = (blockState, blockGetter, blockPos, entityType) -> {
				final var below = blockPos.below();
				return blockState.getValue(BlockStateProperties.LAYERS) <= Snow.mobSpawningMaxLayers &&
						blockGetter.getBlockState(below).isValidSpawn(blockGetter, below, entityType);
			};
			((BlockAccess) Blocks.SNOW).getProperties().isValidSpawn(predicate);
			((BlockAccess) TILE_BLOCK.get()).getProperties().isValidSpawn(predicate);
		});
	}
}
