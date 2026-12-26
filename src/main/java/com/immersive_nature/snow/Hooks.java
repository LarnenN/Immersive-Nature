package com.immersive_nature.snow;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.blocks.SootBlock;
import com.immersive_nature.blocks.frosted.FrostBlock;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.reg.ModSnow;
import com.immersive_nature.configs.CommonConfigs.Snow;
import java.util.Map;
import java.util.function.BiPredicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.lighting.LightEngine;
import com.immersive_nature.util.Registered;
import com.immersive_nature.snow.block.SnowFenceBlock;
import com.immersive_nature.snow.block.SnowVariant;
import com.immersive_nature.snow.block.entity.SnowBlockEntity;
import com.immersive_nature.network.EffectPacket;
import com.immersive_nature.snow.SnowRules;
import net.minecraftforge.common.IPlantable;

public final class Hooks {
	private Hooks() {
	}

	public static boolean canGrassSurvive(BlockState blockState, LevelReader level, BlockPos blockPos) {
		BlockPos blockPos2 = blockPos.above();
		// Immersive Nature: read straight from the chunk being random-ticked when it is in it (TickingChunk), same block
		BlockState blockState2 = com.immersive_nature.util.TickingChunk.state(level, blockPos2);
		if (blockState2.is(ModTags.SNOWY_SETTING)) {
			if (blockState2.getBlock() instanceof SnowVariant snowVariant) {
				return Snow.sustainGrassIfLayerMoreThanOne || snowVariant.layers(blockState2, level, blockPos2) <= 1;
			}
			return true;
		} else if (blockState2.getFluidState().getAmount() == 8) {
			return false; // (as in the game: grass drowns under a full block of water)
		} else {
			int i = LightEngine.getLightBlockInto(
					level,
					blockState,
					blockPos,
					blockState2,
					blockPos2,
					Direction.UP,
					blockState2.getLightBlock(level, blockPos2));
			return i < level.getMaxLightLevel();
		}
	}

	public static boolean placeFeature(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
		WorldGenLevel worldgenlevel = ctx.level();
		BlockPos origin = ctx.origin();
		MutableBlockPos pos = new MutableBlockPos();
		MutableBlockPos belowPos = new MutableBlockPos();

		for (int i = 0; i < 16; ++i) {
			for (int j = 0; j < 16; ++j) {
				int k = origin.getX() + i;
				int l = origin.getZ() + j;
				int i1 = worldgenlevel.getHeight(Heightmap.Types.MOTION_BLOCKING, k, l);
				pos.set(k, i1, l);
				belowPos.set(pos).move(Direction.DOWN);
				Holder<Biome> biomeHolder = worldgenlevel.getBiome(pos);
				Biome biome = biomeHolder.value();
				if (biome.shouldFreeze(worldgenlevel, belowPos, false)) {
					worldgenlevel.setBlock(belowPos, Blocks.ICE.defaultBlockState(), 2);
				}

				if (biome.shouldSnow(worldgenlevel, pos)) {
					worldgenlevel.setBlock(pos, Blocks.SNOW.defaultBlockState(), 2);
					BlockState blockstate = worldgenlevel.getBlockState(belowPos);
					if (blockstate.hasProperty(SnowyDirtBlock.SNOWY)) {
						worldgenlevel.setBlock(belowPos, blockstate.setValue(SnowyDirtBlock.SNOWY, true), 2);
					}
				} else if (Snow.replaceWorldFeature && Snow.placeSnowOnBlockNaturally &&
						Snow.canPlaceSnowInBlock()) {
					if (biome.warmEnoughToRain(pos)) {
						continue;
					}
					if (!Blocks.SNOW.defaultBlockState().canSurvive(worldgenlevel, pos)) {
						pos.move(Direction.DOWN);
						belowPos.move(Direction.DOWN);
					}
					BlockState blockstate = worldgenlevel.getBlockState(pos);
					if (blockstate.getBlock().getClass() == MushroomBlock.class) {
						continue; // related to MC-228895? mushroom can be generated at any light level, and it will be removed instantly if we place snow on it
					}
					if (!Hooks.canContainState(blockstate)) {
						continue;
					}
					if (!blockstate.canSurvive(worldgenlevel, pos)) {
						blockstate = Blocks.AIR.defaultBlockState();
					}
					if (convert(worldgenlevel, pos, blockstate, 1, Block.UPDATE_CLIENTS, true)) {
						blockstate = worldgenlevel.getBlockState(belowPos);
						if (blockstate.hasProperty(SnowyDirtBlock.SNOWY)) {
							worldgenlevel.setBlock(belowPos, blockstate.setValue(SnowyDirtBlock.SNOWY, true), Block.UPDATE_CLIENTS);
						}
					}
				}
			}
		}

		return true;
	}

	public static boolean canSnowSurvive(BlockState state, BlockGetter level, BlockPos pos) {
		pos = pos.below();
		BlockState blockstate = level.getBlockState(pos);
		if (blockstate.is(BlockTags.SNOW_LAYER_CANNOT_SURVIVE_ON)) {
			return false;
		} else if (blockstate.is(BlockTags.SNOW_LAYER_CAN_SURVIVE_ON)) {
			return true;
		} else {
			return Block.isFaceFull(blockstate.getCollisionShape(level, pos), Direction.UP);
		}
	}

	/** Falling and spreading snow lies around these (a player can still put snow in their place). */
	private static boolean snowGoesAround(Block block) {
		return block instanceof IPlantable || block instanceof GrowingPlantBlock || block instanceof VineBlock || block instanceof LightBlock
				|| block instanceof MultifaceBlock && !(block instanceof FrostBlock || block instanceof SootBlock);
	}

	/** Plants that stay inside the snow and come out again when it melts. */
	public static boolean isPlantInSnow(BlockState state) {
		Block block = state.getBlock();
		return state.is(ModTags.CONTAINABLES) || block instanceof TallGrassBlock || block instanceof DoublePlantBlock ||
				block instanceof FlowerBlock || block instanceof SaplingBlock || block instanceof MushroomBlock ||
				block instanceof SweetBerryBushBlock || block instanceof BushBlock && state.canBeReplaced();
	}

	public static boolean canContainState(BlockState state) {
		if (!Snow.canPlaceSnowInBlock() || state.hasBlockEntity() || !state.getFluidState().isEmpty()) {
			return false;
		}
		Block block = state.getBlock();
		if (state.is(ModTags.NOT_CONTAINABLES)) {
			return false;
		}
		if (isPlantInSnow(state)) {
			return true;
		}
		if (block instanceof FenceBlock) {
			return hasAllProperties(state, ModSnow.FENCE.defaultBlockState());
		}
		if (block instanceof FenceGateBlock) {
			return hasAllProperties(state, ModSnow.FENCE_GATE.defaultBlockState());
		}
		if (block instanceof WallBlock) {
			return hasAllProperties(state, ModSnow.WALL.defaultBlockState());
		}
		if (block instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM) {
			return true;
		}
		if (block instanceof StairBlock && state.getValue(StairBlock.HALF) == Half.BOTTOM) {
			return hasAllProperties(state, ModSnow.STAIRS.defaultBlockState());
		}
		return false;
	}

	public static boolean convert(LevelAccessor level, BlockPos pos, BlockState state, int layers, int flags, boolean canConvert) {
		if (state.isAir()) {
			placeNormalSnow(level, pos, layers, flags);
			return true;
		}
		if (!Snow.canPlaceSnowInBlock() || state.hasBlockEntity()) {
			return false;
		}
		if (!canConvert) {
			return false;
		}
		Block block = state.getBlock();
		if (isPlantInSnow(state)) {
			level.setBlock(pos, ModSnow.TILE_BLOCK.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers), flags);
			if (level.getBlockEntity(pos) instanceof SnowBlockEntity snowBlockEntity) {
				snowBlockEntity.setContainedState(state);
			}
			return true;
		}

		BlockPos posDown = pos.below();
		BlockState stateDown = level.getBlockState(posDown);
		if (block instanceof StairBlock && !ModSnow.STAIRS.is(state)) {
			BlockState newState = ModSnow.STAIRS.defaultBlockState();
			newState = copyProperties(state, newState);
			level.setBlock(pos, newState, flags);
		} else if (block instanceof SlabBlock && !ModSnow.SLAB.is(state) && state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM) {
			// can't copy properties as this doesn't extend vanilla slabs
			level.setBlock(pos, ModSnow.SLAB.defaultBlockState(), flags);
		} else if (block instanceof FenceBlock && block.getClass() != SnowFenceBlock.class) {
			Registered<Block> newBlock =
					state.is(BlockTags.WOODEN_FENCES) || state.getSoundType() == SoundType.WOOD ? ModSnow.FENCE : ModSnow.FENCE2;
			BlockState newState = newBlock.defaultBlockState();
			newState = copyProperties(state, newState).setValue(SnowVariant.OPTIONAL_LAYERS, layers);
			newState = newState.updateShape(Direction.DOWN, stateDown, level, pos, posDown);
			level.setBlock(pos, newState, flags);
		} else if (block instanceof FenceGateBlock && !ModSnow.FENCE_GATE.is(state)) {
			BlockState newState = ModSnow.FENCE_GATE.defaultBlockState();
			newState = copyProperties(state, newState).setValue(SnowVariant.OPTIONAL_LAYERS, layers);
			newState = newState.updateShape(Direction.DOWN, stateDown, level, pos, posDown);
			level.setBlock(pos, newState, flags);
		} else if (block instanceof WallBlock && !ModSnow.WALL.is(state)) {
			BlockState newState = ModSnow.WALL.defaultBlockState();
			newState = copyProperties(state, newState).setValue(SnowVariant.OPTIONAL_LAYERS, layers);
			newState = newState.updateShape(Direction.DOWN, stateDown, level, pos, posDown);
			level.setBlock(pos, newState, flags);
		} else {
			return false;
		}

		BlockEntity tile = level.getBlockEntity(pos);
		if (tile instanceof SnowBlockEntity) {
			((SnowBlockEntity) tile).setContainedState(state);
		}
		return true;
	}

	@SuppressWarnings("unchecked")
	private static <T extends Comparable<T>> boolean hasAllProperties(BlockState oldState, BlockState newState) {
		for (Map.Entry<Property<?>, Comparable<?>> entry : newState.getValues().entrySet()) {
			Property<T> property = (Property<T>) entry.getKey();
			if (property == SnowVariant.OPTIONAL_LAYERS) {
				continue;
			}
			if (!oldState.hasProperty(property)) {
				return false;
			}
		}
		return true;
	}

	@SuppressWarnings("unchecked")
	public static <T extends Comparable<T>> BlockState copyProperties(BlockState oldState, BlockState newState) {
		for (Map.Entry<Property<?>, Comparable<?>> entry : oldState.getValues().entrySet()) {
			Property<T> property = (Property<T>) entry.getKey();
			if (!newState.hasProperty(property)) {
				continue;
			}
			newState = newState.setValue(property, property.getValueClass().cast(entry.getValue()));
		}
		return newState;
	}

	@SuppressWarnings("deprecation")
	public static boolean placeLayersOn(
			Level level,
			BlockPos pos,
			int layers,
			boolean fallingEffect,
			BlockPlaceContext useContext,
			boolean playSound,
			boolean canConvert) {
		// Immersive Nature: snow replaces leaf piles and never merges into other mods' layered blocks
		if (LeafSnow.prePlace(level, pos)) {
			return false;
		}
		layers = Mth.clamp(layers, 1, 8);
		BlockState state = level.getBlockState(pos);
		int originLayers = 0;
		if (hasSnowLayers(state, SnowLayerBlock.LAYERS)) {
			originLayers = state.getValue(SnowLayerBlock.LAYERS);
			level.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, Mth.clamp(originLayers + layers, 1, 8)));
		} else if (hasSnowLayers(state, SnowVariant.OPTIONAL_LAYERS)) {
			originLayers = state.getValue(SnowVariant.OPTIONAL_LAYERS);
			if (originLayers == 0 && !canSnowSurvive(state, level, pos)) {
				return false;
			}
			level.setBlockAndUpdate(pos, state.setValue(SnowVariant.OPTIONAL_LAYERS, Mth.clamp(originLayers + layers, 1, 8)));
		} else if (canConvert && canContainState(state) && state.canSurvive(level, pos)
				// (the top half of a plant that stands in water has no ground under it: in the snow it was gone, and the plant died)
				&& (!isPlantInSnow(state) || canSnowSurvive(state, level, pos))) {
			convert(level, pos, state, Mth.clamp(layers, 1, 8), 3, canConvert);
		} else if (canSnowSurvive(state, level, pos) && state.canBeReplaced(useContext)
				&& (useContext.getPlayer() != null || !snowGoesAround(state.getBlock()))) {
			placeNormalSnow(level, pos, layers, 3);
		} else {
			return false;
		}
		BlockState newState = level.getBlockState(pos);
		Block.pushEntitiesUp(state, newState, level, pos);
		if (fallingEffect) {
			EffectPacket.snowLand(level, pos, originLayers, layers);
		} else if (playSound) {
			SoundType soundtype = Blocks.SNOW.getSoundType(Blocks.SNOW.defaultBlockState());
			level.playSound(
					null,
					pos,
					soundtype.getPlaceSound(),
					SoundSource.BLOCKS,
					(soundtype.getVolume() + 1) / 2F,
					soundtype.getPitch() * 0.8F);
		}
		if (originLayers + layers > 8) {
			pos = pos.above();
			newState = level.getBlockState(pos);
			useContext = BlockPlaceContext.at(useContext, pos, Direction.UP);
			if (canSnowSurvive(Blocks.SNOW.defaultBlockState(), level, pos) && newState.canBeReplaced(useContext)) {
				placeLayersOn(level, pos, layers - (8 - originLayers), fallingEffect, useContext, playSound, canConvert);
			}
		}
		return true;
	}

	public static void placeNormalSnow(LevelAccessor level, BlockPos pos, int layers, int flags) {
		BlockState stateBelow = level.getBlockState(pos.below());
		Block block = stateBelow.getBlock() instanceof SlabBlock ?
				ModSnow.TILE_BLOCK.get() :
				Blocks.SNOW;
		stateBelow = block.defaultBlockState().setValue(SnowLayerBlock.LAYERS, Mth.clamp(layers, 1, 8));
		level.setBlock(pos, stateBelow, flags);
		if (ModSnow.TILE_BLOCK.is(block)) {
			setPlacedBy(level, pos, stateBelow);
		}
	}

	public static void setPlacedBy(LevelAccessor level, BlockPos pos, BlockState state) {
		if (level.getBlockEntity(pos) instanceof SnowBlockEntity blockEntity && blockEntity.getContainedState().isAir()) {
			blockEntity.options.update(true);
		}
	}

	public static boolean canFallThrough(BlockState state, Level level, BlockPos pos) {
		if (state.getBlock() instanceof SnowVariant snow) {
			if (snow.maxLayers(state, level, pos) == 8 && snow.layers(state, level, pos) < 8) {
				return true;
			}
		}
		if (FallingBlock.isFree(state) && state.getCollisionShape(level, pos).isEmpty()) {
			return true;
		}
		return false;
	}

	public static void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		randomTick(state, level, pos, random, 0.125f);
	}

	public static void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, float chance) {
		// Immersive Nature: rain melts snow. While rain (not snow) falls on it, every random tick takes one layer off,
		// so thin snow is gone within a minute or two and a full stack within a rain. This is the only rain rule for
		// snow (the old Immersive Weathering one removed the whole stack and fought with this tick).
		if (!Snow.snowNeverMelt && level.isRainingAt(pos.above())) {
			SnowVariant snow = (SnowVariant) state.getBlock();
			if (snow.layers(state, level, pos) > 0) {
				level.setBlockAndUpdate(pos, snow.decreaseLayer(state, level, pos, false));
				return;
			}
		}
		if (chance != 1 && random.nextFloat() > chance) {
			return;
		}
		Holder<Biome> biome = com.immersive_nature.util.TickingChunk.biome(level, pos);
		SnowVariant snow = (SnowVariant) state.getBlock();
		int layers = snow.layers(state, level, pos);
		boolean meltByTemperature = false;
		boolean meltByBrightness = false;

		// If snow should melt, get if it can melt based on the temperature OR the light level.
		if (!Snow.snowNeverMelt) {
			if (layers == 8) {
				BlockPos above = pos.above();
				BlockState upState = level.getBlockState(above);
				if (upState.getBlock() instanceof SnowVariant s && s.layers(upState, level, above) > 0) {
					return;
				}
				meltByBrightness = SnowRules.blockLightEnoughToMelt(level, above);
			} else {
				meltByBrightness = SnowRules.blockLightEnoughToMelt(level, pos);
			}
			// (the light check is cheap, the temperature check is not: only needed when the light doesn't melt it)
			meltByTemperature = !meltByBrightness && SnowRules.shouldMeltByTemperature(level, pos, biome, layers);
		}

		boolean melt = meltByTemperature || meltByBrightness;
		boolean accumulate = false;
		if (!meltByBrightness && SnowRules.coldEnoughToSnow(
				level,
				pos,
				biome)) {
			accumulate = SnowRules.snowAccumulationNow(level, pos);
		}

		// Immersive Nature: config snow.accumulation.snowfall_amount (the weather tick uses it too)
		if (accumulate && Snow.snowfallAmount < 1 && random.nextFloat() >= Snow.snowfallAmount) {
			return;
		}
		if (accumulate) {
			if (!level.getBlockState(pos.below()).is(ModTags.CANNOT_ACCUMULATE_ON)) {
				accumulate(
						level,
						pos,
						state,
						(w, p) -> {
							// Immersive Nature: no snow piles up next to heat (it would melt right away)
							if (w.getBrightness(LightLayer.BLOCK, p) > Snow.snowPersistMaxLightLevel) {
								return false;
							}
							return SnowRules.coldEnoughToSnow(w, p, com.immersive_nature.util.TickingChunk.biome(w, p));
						},
						true);
			}
		} else if (melt) {
			// Immersive Nature: warm weather melts snow at the climate speed (config climate.snow_melt_speed, the
			// temperature and the season); heat from torches, fire and lava still melts it right away. The weather
			// tick (chance 1) has applied the climate speed already (WorldTickHandler.doMelt)
			if (!meltByBrightness && chance != 1) {
				float speed = com.immersive_nature.seasons.Climate.snowMelt(level, pos, biome);
				if (speed < 1 && random.nextFloat() >= speed) {
					return;
				}
			}
			accumulate(level, pos, state, (w, p) -> !(w.getBlockState(p.above()).getBlock() instanceof SnowLayerBlock), false);
		}
	}

	private static void accumulate(
			ServerLevel level,
			BlockPos pos,
			BlockState centerState,
			BiPredicate<LevelAccessor, BlockPos> filter,
			boolean accumulate) {
		SnowVariant centerSnowVariant = (SnowVariant) centerState.getBlock();
		int i = centerSnowVariant.layers(centerState, level, pos);
		MutableBlockPos pos2 = pos.mutable();
		for (int j = 0; j < 8; j++) {
			int k = j / 2;
			Direction direction = Direction.from2DDataValue(k);
			pos2.setWithOffset(pos, direction);
			if (j % 2 == 1) {
				pos2.move(direction);
			}
			if (!level.isLoaded(pos2) || !filter.test(level, pos2)) {
				continue;
			}
			BlockState state = level.getBlockState(pos2);
			BlockPos height = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos2);
			if (height.getY() != pos2.getY()) {
				if (height.getY() != pos2.getY() + 1 || !(state.getBlock() instanceof SnowVariant)) {
					continue;
				}
			}

			if (!canSnowSurvive(state, level, pos2)) {
				continue;
			}
			int l;
			if (state.getBlock() instanceof SnowVariant snowVariant) {
				l = snowVariant.layers(state, level, pos2);
				if (accumulate) {
					if (l >= snowVariant.maxLayers(state, level, pos2)) {
						continue;
					}
					if (level.getBlockState(pos2.move(Direction.DOWN)).is(ModTags.CANNOT_ACCUMULATE_ON)) {
						continue;
					}
					pos2.move(Direction.UP);
				}
			} else {
				l = 0;
			}
			if (accumulate ? i > l : i < l) {
				if (accumulate) {
					placeLayersOn(
							level,
							pos2,
							1,
							false,
							new DirectionalPlaceContext(level, pos2, Direction.UP, ItemStack.EMPTY, Direction.DOWN),
							false,
							Snow.placeSnowOnBlockNaturally);
				} else {
					SnowVariant snowVariant = (SnowVariant) state.getBlock();
					level.setBlockAndUpdate(pos2, snowVariant.decreaseLayer(state, level, pos2, false));
					com.immersive_nature.snow.Meltwater.afterLayerMelted(level, pos2.immutable());
				}
				return;
			}
		}
		if (accumulate) {
			placeLayersOn(
					level,
					pos,
					1,
					false,
					new DirectionalPlaceContext(level, pos, Direction.UP, ItemStack.EMPTY, Direction.DOWN),
					false,
					Snow.placeSnowOnBlockNaturally);
		} else {
			level.setBlockAndUpdate(pos, centerSnowVariant.decreaseLayer(centerState, level, pos, false));
			com.immersive_nature.snow.Meltwater.afterLayerMelted(level, pos);
		}
	}

	public static boolean isSnowySetting(BlockState state) {
		if (state.is(ModTags.SNOWY_SETTING)) {
			return !state.hasProperty(SnowVariant.OPTIONAL_LAYERS) || state.getValue(SnowVariant.OPTIONAL_LAYERS) != 0;
		}
		return false;
	}

	public static boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		if (!context.getItemInHand().is(Items.SNOW) || !context.replacingClickedOnBlock()) {
			return false;
		}
		int i = state.getValue(SnowVariant.OPTIONAL_LAYERS);
		if (i == 8) {
			return false;
		}
		return i > 0 || canSnowSurvive(state, context.getLevel(), context.getClickedPos());
	}

	public static BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = context.getLevel().getBlockState(context.getClickedPos());
		if (hasSnowLayers(state, SnowLayerBlock.LAYERS)) {
			int i = state.getValue(SnowLayerBlock.LAYERS);
			return state.setValue(SnowLayerBlock.LAYERS, Math.min(8, i + 1));
		} else if (hasSnowLayers(state, SnowVariant.OPTIONAL_LAYERS)) {
			int i = state.getValue(SnowVariant.OPTIONAL_LAYERS);
			return state.setValue(SnowVariant.OPTIONAL_LAYERS, Math.min(8, i + 1));
		}
		ItemStack stack = context.getItemInHand();
		CompoundTag tag = BlockItem.getBlockEntityData(stack);
		if (tag != null && ((ImmersiveNature.MOD_ID + ":snow_layer").equals(tag.getString("id")) || "snowrealmagic:snow".equals(tag.getString("id")))) {
			return ModSnow.TILE_BLOCK.defaultBlockState();
		}
		if (context.getLevel().getBlockState(context.getClickedPos().below()).getBlock() instanceof SlabBlock) {
			return ModSnow.TILE_BLOCK.defaultBlockState();
		}
		return Blocks.SNOW.defaultBlockState();
	}

	public static boolean isFallable(BlockState blockState) {
		return (blockState.is(Blocks.SNOW) || ModSnow.TILE_BLOCK.is(blockState));
	}

	// Immersive Nature: only Snow! Real Magic's own blocks count as snow layers
	public static boolean hasSnowLayers(BlockState state, Property<?> property) {
		return state.hasProperty(property) && state.getBlock() instanceof SnowVariant;
	}

	public static boolean isForeignLayered(BlockState state) {
		return !(state.getBlock() instanceof SnowVariant)
				&& (state.hasProperty(SnowLayerBlock.LAYERS) || state.hasProperty(SnowVariant.OPTIONAL_LAYERS));
	}
}
