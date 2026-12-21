package com.immersive_nature.snow.loot;

import java.util.function.Consumer;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import com.immersive_nature.reg.ModSnow;
import com.immersive_nature.snow.block.entity.SnowBlockEntity;

public class NormalizeLoot extends LootPoolSingletonContainer {

	private NormalizeLoot(int weightIn, int qualityIn, LootItemCondition[] conditionsIn, LootItemFunction[] functionsIn) {
		super(weightIn, qualityIn, conditionsIn, functionsIn);
	}

	public static LootPoolSingletonContainer.Builder<?> builder() {
		return simpleBuilder(NormalizeLoot::new);
	}

	@Override
	protected void createItemStack(Consumer<ItemStack> consumer, LootContext context) {
		// snow lying on a plant drops what Minecraft's snow of the same height drops (snowballs, the layers with
		// silk touch)
		BlockState broken = context.getParamOrNull(LootContextParams.BLOCK_STATE);
		if (broken != null && broken.getBlock() instanceof SnowLayerBlock && broken.hasProperty(SnowLayerBlock.LAYERS)) {
			drop(Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, broken.getValue(SnowLayerBlock.LAYERS)), context, consumer);
		}
		BlockEntity tile = context.getParamOrNull(LootContextParams.BLOCK_ENTITY);
		if (tile instanceof SnowBlockEntity) {
			BlockState state = ((SnowBlockEntity) tile).getContainedState();
			// the block under the snow drops only when it is gone: a player breaking snow on a plant leaves the plant
			// standing (EntitySnowLayerBlock.onDestroyedByPlayer), so dropping it too would copy it
			Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
			boolean stillThere = origin != null && context.getLevel().getBlockState(BlockPos.containing(origin)) == state;
			if (!state.isAir() && !stillThere) {
				drop(state, context, consumer);
			}
		}
	}

	/** the drops of another block state, with the tool, player and explosion of this break */
	private static void drop(BlockState state, LootContext context, Consumer<ItemStack> consumer) {
		ResourceLocation resourcelocation = state.getBlock().getLootTable();
		if (resourcelocation == BuiltInLootTables.EMPTY) {
			return;
		}
		LootParams.Builder builder = new LootParams.Builder(context.getLevel());
		builder.withParameter(LootContextParams.BLOCK_STATE, state);
		context.params.params.forEach((p, v) -> {
			if (p != LootContextParams.BLOCK_STATE && p != LootContextParams.BLOCK_ENTITY) {
				builder.withOptionalParameter((LootContextParam<Object>) p, v);
			}
		});
		builder.withLuck(context.getLuck());
		state.getDrops(builder).forEach(consumer);
	}

	@Override
	public LootPoolEntryType getType() {
		return ModSnow.NORMALIZE.get();
	}

	public static class Serializer extends LootPoolSingletonContainer.Serializer<NormalizeLoot> {
		@Override
		protected NormalizeLoot deserialize(
				JsonObject json,
				JsonDeserializationContext context,
				int weightIn,
				int qualityIn,
				LootItemCondition[] conditionsIn,
				LootItemFunction[] functionsIn) {
			return new NormalizeLoot(weightIn, qualityIn, conditionsIn, functionsIn);
		}
	}
}
