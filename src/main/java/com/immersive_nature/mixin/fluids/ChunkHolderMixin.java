package com.immersive_nature.mixin.fluids;

import com.immersive_nature.fluids.UnseenWater;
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

/** Flowing water nobody sees, and light at the edge of view, are not sent to the players every tick (see UnseenWater). */
@Mixin(ChunkHolder.class)
public abstract class ChunkHolderMixin implements UnseenWater.Sender {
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
    private UnseenWater immersiveNature$unseen;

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
    private UnseenWater immersiveNature$unseen(ServerLevel level) {
        if (this.immersiveNature$unseen == null) this.immersiveNature$unseen = new UnseenWater(level, (ChunkHolder) (Object) this);
        return this.immersiveNature$unseen;
    }

    @Inject(method = "blockChanged", at = @At("HEAD"), cancellable = true, require = 0)
    private void immersiveNature$waterWaits(BlockPos pos, CallbackInfo ci) {
        if (UnseenWater.flows && this.levelHeightAccessor instanceof ServerLevel level && this.getTickingChunk() != null
                && this.immersiveNature$unseen(level).waterWaits(pos)) ci.cancel();
    }

    @Inject(method = "broadcastChanges", at = @At("HEAD"), require = 0)
    private void immersiveNature$lightWaits(LevelChunk chunk, CallbackInfo ci) {
        BitSet sky = this.skyChangedLightSectionFilter, block = this.blockChangedLightSectionFilter;
        if (sky.isEmpty() && block.isEmpty() || !(chunk.getLevel() instanceof ServerLevel level)) return;
        List<ServerPlayer> edge = this.playerProvider.getPlayers(chunk.getPos(), true);
        if (!edge.isEmpty()) this.immersiveNature$unseen(level).lightWaits(edge, sky, block);
        sky.clear();
        block.clear();
    }
}
