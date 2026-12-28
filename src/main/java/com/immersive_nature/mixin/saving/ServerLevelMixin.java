package com.immersive_nature.mixin.saving;

import com.immersive_nature.fluids.FluidTimeLimit;
import com.immersive_nature.fluids.UnseenWater;
import com.immersive_nature.util.NatureSaves;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.LevelTicks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Nature at work (see NatureSaves): the random ticks and the weather of chunks, and flowing water and lava. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin implements NatureSaves.World, UnseenWater.World {
    @Unique
    private int immersiveNature$nature;
    @Unique
    private final List<UnseenWater> immersiveNature$unseen = new ArrayList<>();

    @Override
    public List<UnseenWater> immersiveNature$unseen() {
        return this.immersiveNature$unseen;
    }

    @Override
    public int immersiveNature$nature() {
        return this.immersiveNature$nature;
    }

    @Override
    public void immersiveNature$setNature(int nature) {
        this.immersiveNature$nature = nature;
    }

    @WrapMethod(method = "tickChunk")
    private void immersiveNature$chunkTick(LevelChunk chunk, int randomTickSpeed, Operation<Void> original) {
        NatureSaves.nature((ServerLevel) (Object) this, () -> original.call(chunk, randomTickSpeed));
    }

    @SuppressWarnings("unchecked")
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/ticks/LevelTicks;tick(JILjava/util/function/BiConsumer;)V"))
    private void immersiveNature$fluidTicks(LevelTicks<?> ticks, long time, int max, BiConsumer<BlockPos, ?> ticker, Operation<Void> original) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (ticks == level.getFluidTicks()) {
            NatureSaves.nature(level, () -> FluidTimeLimit.run(level, max, (BiConsumer<BlockPos, Fluid>) ticker, (most, step) -> original.call(ticks, time, most, step)));
            UnseenWater.levelTick(level); // (the chunks are sent later in this tick)
        } else {
            original.call(ticks, time, max, ticker);
        }
    }
}
