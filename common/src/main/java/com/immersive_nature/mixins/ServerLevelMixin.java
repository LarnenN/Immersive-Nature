package com.immersive_nature.mixins;

import com.immersive_nature.data.block_growths.BlockGrowthHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(ServerLevel.class)
// does not extend Level: javac would add a synthetic getChunk bridge to this class, and Mixin compares such a bridge
// with the one in ServerLevel instruction by instruction, which fails in production when the debug info differs
public abstract class ServerLevelMixin implements com.immersive_nature.util.TickingChunk.Holder {

    /** The chunk whose random ticks run right now (see TickingChunk), null outside of tickChunk. */
    @org.spongepowered.asm.mixin.Unique
    private LevelChunk immersiveNature$tickingChunk;

    @Override
    public LevelChunk immersiveNature$tickingChunk() {
        return this.immersiveNature$tickingChunk;
    }

    @Inject(method = "tickChunk", at = @At("HEAD"))
    private void immersiveNature$enterChunk(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        this.immersiveNature$tickingChunk = chunk;
    }

    @Inject(method = "tickChunk", at = @At("RETURN"))
    private void immersiveNature$leaveChunk(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        this.immersiveNature$tickingChunk = null;
    }

    @Inject(method = "tickChunk",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;"),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=randomTick"
                    )
            ),
            locals = LocalCapture.CAPTURE_FAILHARD,
            require = 1
    )
    private void immersiveNature$weatheringTick(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci, ChunkPos chunkPos,
                                   boolean bl, int i, int j, ProfilerFiller profilerFiller, LevelChunkSection[] levelChunkSections, int m, LevelChunkSection levelChunkSection, int k, int n, int l, BlockPos blockPos3, BlockState blockState4) {
        // the block's own random tick (just before) may have changed it, so read it again; a block that does not
        // tick randomly can't have changed, and most picked blocks are like that (stone, dirt, air)
        BlockState newState = blockState4.isRandomlyTicking()
                ? levelChunkSection.getBlockState(blockPos3.getX() - i, blockPos3.getY() - n, blockPos3.getZ() - j)
                : blockState4;

        BlockGrowthHandler.onRandomTick(((ServerLevel) ((Object) this)), blockPos3, newState);
    }

    @Inject(method = "tickChunk",
            require = 0,
            at = @At(value = "TAIL"))
    private void precipitationTick(LevelChunk levelChunk, int randomTickSpeed, CallbackInfo ci) {
        var p = ((ServerLevel) (Object) this).getProfiler();
        p.push("ImmersiveNatureExtraRandomTicks");
        BlockGrowthHandler.performSkyAccessTick((ServerLevel) (Object) this, levelChunk, randomTickSpeed);
        p.pop();
    }

}
