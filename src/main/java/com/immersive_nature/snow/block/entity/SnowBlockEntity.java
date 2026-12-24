package com.immersive_nature.snow.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import com.immersive_nature.reg.ModSnow;
import com.immersive_nature.snow.block.SnowVariant;

/** The block or plant that stands in the snow: snow layers on a plant, stairs or a fence with snow on them. */
public class SnowBlockEntity extends BlockEntity {

	public static class Options {
		public boolean renderOverlay;

		public boolean update(boolean ro) {
			boolean changed = ro != renderOverlay;
			renderOverlay = ro;
			return changed;
		}
	}

	public Options options = new Options();
	public static final ModelProperty<Options> OPTIONS = new ModelProperty<>();
	public static final ModelProperty<BlockState> BLOCKSTATE = new ModelProperty<>();
	protected BlockState state = Blocks.AIR.defaultBlockState();
	protected ModelData modelData;

	public SnowBlockEntity(BlockPos pos, BlockState state) {
		this(ModSnow.TILE.get(), pos, state);
	}

	public SnowBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public BlockState getContainedState() {
		return state;
	}

	public void setContainedState(BlockState state) {
		setContainedState(state, true);
	}

	public boolean setContainedState(BlockState state, boolean update) {
		if (state == null) {
			state = Blocks.AIR.defaultBlockState();
		}
		if (this.state == state || state.getBlock() instanceof SnowVariant) {
			return false;
		}
		this.state = state;
		if (hasLevel()) {
			if (level.isClientSide) {
				modelData = getModelData().derive().with(BLOCKSTATE, state).build();
				onStateChanged();
			}
			if (update) {
				saveAndShow();
			}
		}
		return true;
	}

	/** Something in the snow is different now: it is saved, and everyone around sees it. */
	public void saveAndShow() {
		if (level == null) return;
		setChanged();
		level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL_IMMEDIATE);
	}

	/** what a player gets with a new chunk */
	@Override
	public CompoundTag getUpdateTag() {
		CompoundTag data = new CompoundTag();
		saveState(data);
		return data;
	}

	/** what the players get who look at the block when it changes */
	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public void onDataPacket(Connection server, ClientboundBlockEntityDataPacket packet) {
		if (packet.getTag() != null) loadState(packet.getTag(), true);
	}

	@Override
	public void load(CompoundTag compound) {
		super.load(compound);
		loadState(compound, false);
	}

	/** @param network the block is in sight and has to be drawn again */
	public void loadState(CompoundTag data, boolean network) {
		boolean changed = false;
		if (data.contains("RO")) {
			changed = options.update(data.getBoolean("RO"));
			if (changed && network && hasLevel() && level.isClientSide) {
				requestModelDataUpdate();
			}
		}
		if (data.contains("Block")) {
			ResourceLocation id = ResourceLocation.tryParse(data.getString("Block"));
			Block block = BuiltInRegistries.BLOCK.get(id);
			if (block != null && block != Blocks.AIR) {
				changed |= setContainedState(block.defaultBlockState(), network);
			}
		} else {
			changed |= setContainedState(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), data.getCompound("State")), network);
		}
		if (changed && network) {
			saveAndShow();
		}
	}

	public void saveState(CompoundTag data) {
		if (getContainedState() == getContainedState().getBlock().defaultBlockState()) {
			data.putString("Block", BuiltInRegistries.BLOCK.getKey(getContainedState().getBlock()).toString());
		} else {
			data.put("State", NbtUtils.writeBlockState(getContainedState()));
		}
		if (options.renderOverlay) {
			data.putBoolean("RO", options.renderOverlay);
		}
	}

	@Override
	public void saveAdditional(CompoundTag compound) {
		super.saveAdditional(compound);
		saveState(compound);
	}

	@Override
	public AABB getRenderBoundingBox() {
		return new AABB(worldPosition);
	}

	@Override
	public ModelData getModelData() {
		if (modelData == null) {
			modelData = ModelData.builder().with(BLOCKSTATE, state).with(OPTIONS, options).build();
		}
		return modelData;
	}

	// only run in client!
	public void onStateChanged() {
		requestModelDataUpdate();
	}
}
