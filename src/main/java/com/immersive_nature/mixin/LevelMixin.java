// The parts marked "fluids" are from Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0.
package com.immersive_nature.mixin;

import com.immersive_nature.events.ModEvents;
import com.immersive_nature.fluids.FFFlowListenerLevel;
import com.immersive_nature.fluids.FFFluidUtils;
import com.immersive_nature.integrations.forge.Weather2Compat;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelMixin implements FFFlowListenerLevel {

    // Weather2 storms count as rain
    @Inject(method = "isRainingAt", at = @At("RETURN"), cancellable = true)
    private void immersiveNature$weather2Rain(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        Level self = (Level) (Object) this;
        if (!(self instanceof ServerLevel level) || !Weather2Compat.stormRainsAt(level, pos)) return;
        if (!level.canSeeSky(pos)) return;
        if (level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos).getY() > pos.getY()) return;
        // rain, not snow, by the Serene Seasons temperature of the current season
        net.minecraft.core.Holder<Biome> biome = com.immersive_nature.util.TickingChunk.biome(level, pos);
        if (biome.value().hasPrecipitation() && !com.immersive_nature.seasons.Climate.isCold(level, pos, biome)) cir.setReturnValue(true);
    }

    // water arriving at a block (WaterTouches)
    @Inject(method = "markAndNotifyBlock", at = @At("RETURN"), remap = false)
    private void immersiveNature$waterArrived(BlockPos pos, LevelChunk chunk, BlockState oldState, BlockState newState,
                                              int flags, int recursionLeft, CallbackInfo ci) {
        // this runs for every block change in the world: most of them have no fluid at all, so check that first
        FluidState arrived = newState.getFluidState();
        if (arrived.isEmpty() || !arrived.is(FluidTags.WATER)) return;
        FluidState before = oldState.getFluidState();
        if (!before.isEmpty() && before.is(FluidTags.WATER)) return;
        if (!((Object) this instanceof ServerLevel level)) return;
        if (level.getBlockState(pos) != newState) return; // something already changed it again
        ModEvents.waterTouches(level, pos, newState);
    }

    // fluids (Flowing Fluids): blocks placed into fluids push them aside; flow listeners
    @Unique
    Object2ObjectOpenHashMap<BlockPos, Set<BlockPos>> ff$flowListenerPositions = null;

    @Inject(
        method = {"setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
        )}
    )
    private void flowing_fluids$displaceFluids(
        BlockPos pos,
        BlockState state,
        int flags,
        int recursionLeft,
        CallbackInfoReturnable<Boolean> cir,
        @Local LevelChunk levelChunk,
        @Local(ordinal = 1) BlockState originalState
    ) {
        FFFluidUtils.displaceFluids((Level)(Object)this, pos, state, flags, levelChunk, originalState);
    }

    @Override
    public Map<BlockPos, Set<BlockPos>> ff$getFlowListenerPositions() {
        if (this.ff$flowListenerPositions == null) {
            this.ff$flowListenerPositions = new Object2ObjectOpenHashMap();
        }

        return this.ff$flowListenerPositions;
    }
}
