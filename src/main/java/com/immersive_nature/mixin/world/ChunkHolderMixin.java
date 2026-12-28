package com.immersive_nature.mixin.world;

import com.immersive_nature.util.Bundles;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.BitSet;
import java.util.List;

/** Changes nobody can see, small ones far away and the light at the edge of view are sent to the players later (see Bundles). */
@Mixin(ChunkHolder.class)
public abstract class ChunkHolderMixin implements Bundles.Sender {
    @Shadow
    @Final
    private BitSet blockChangedLightSectionFilter;
    @Shadow
    @Final
    private BitSet skyChangedLightSectionFilter;
    @Shadow
    @Final
    private LevelHeightAccessor levelHeightAccessor;
    @Shadow
    @Final
    private ChunkHolder.PlayerProvider playerProvider;

    @Unique
    private Bundles immersiveNature$bundles;

    @Shadow
    public abstract LevelChunk getTickingChunk();

    @Shadow
    private void broadcast(List<ServerPlayer> players, Packet<?> packet) {
    }

    @Override
    public void immersiveNature$send(List<ServerPlayer> players, Packet<?> packet) {
        this.broadcast(players, packet);
    }

    @Unique
    private Bundles immersiveNature$bundles(ServerLevel level) {
        if (this.immersiveNature$bundles == null) this.immersiveNature$bundles = new Bundles(level, (ChunkHolder) (Object) this);
        return this.immersiveNature$bundles;
    }

    @Inject(method = "blockChanged", at = @At("HEAD"), cancellable = true, require = 0)
    private void immersiveNature$blockWaits(BlockPos pos, CallbackInfo ci) {
        if (this.levelHeightAccessor instanceof ServerLevel level && Bundles.mayWait(level) && this.getTickingChunk() != null
                && this.immersiveNature$bundles(level).blockWaits(pos)) ci.cancel();
    }

    @Inject(method = "broadcastChanges", at = @At("HEAD"), require = 0)
    private void immersiveNature$lightWaits(LevelChunk chunk, CallbackInfo ci) {
        BitSet sky = this.skyChangedLightSectionFilter, block = this.blockChangedLightSectionFilter;
        if (sky.isEmpty() && block.isEmpty() || !(chunk.getLevel() instanceof ServerLevel level)) return;
        List<ServerPlayer> edge = this.playerProvider.getPlayers(chunk.getPos(), true);
        if (!edge.isEmpty()) this.immersiveNature$bundles(level).lightWaits(edge, sky, block);
        sky.clear();
        block.clear();
    }
}
