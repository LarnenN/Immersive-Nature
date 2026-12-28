package com.immersive_nature.mixin.snow;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

@Mixin(LevelChunk.class)
public class LevelChunkMixin implements com.immersive_nature.snow.memory.ChunkSnow.Holder, com.immersive_nature.util.TickingChunk.BiomeSections, com.immersive_nature.util.RandomTicks.Chunk {
	@org.spongepowered.asm.mixin.Unique
	private com.immersive_nature.snow.memory.ChunkSnow immersiveNature$snow;
	@org.spongepowered.asm.mixin.Unique
	private Object[] immersiveNature$uniformBiomes;
	@org.spongepowered.asm.mixin.Unique
	private com.immersive_nature.util.RandomTicks immersiveNature$randomTicks;

	@Override
	public com.immersive_nature.util.RandomTicks immersiveNature$randomTicks() {
		if (immersiveNature$randomTicks == null) immersiveNature$randomTicks = new com.immersive_nature.util.RandomTicks((LevelChunk) (Object) this);
		return immersiveNature$randomTicks;
	}

	@Override
	public Object[] immersiveNature$uniformBiomes() {
		return immersiveNature$uniformBiomes;
	}

	@Override
	public void immersiveNature$setUniformBiomes(Object[] sections) {
		immersiveNature$uniformBiomes = sections;
	}

	@Override
	public com.immersive_nature.snow.memory.ChunkSnow immersiveNature$snow() {
		return immersiveNature$snow;
	}

	@Override
	public void immersiveNature$setSnow(com.immersive_nature.snow.memory.ChunkSnow snow) {
		immersiveNature$snow = snow;
	}

	@Inject(
			method = "promotePendingBlockEntity", at = @At(
			value = "INVOKE",
			target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V",
			remap = false,
			ordinal = 0), locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true)
	private void snow$cancelPendingBlockEntityLogSpam(
			BlockPos pos, CompoundTag tag, CallbackInfoReturnable<BlockEntity> cir, BlockState blockstate, BlockEntity blockentity) {
		if (blockstate.is(Blocks.SNOW)) {
			cir.setReturnValue(null);
		}
	}
}
