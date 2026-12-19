package com.immersive_nature.mixin.world;

import com.immersive_nature.util.TickingChunk;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Immersive Nature: when the biomes of a loaded chunk change (/fillbiome), the one-biome sections known are forgotten. */
@Mixin(ChunkAccess.class)
public abstract class ChunkBiomesMixin {

    @Inject(method = "fillBiomesFromNoise", at = @At("TAIL"))
    private void immersiveNature$biomesChanged(BiomeResolver resolver, Climate.Sampler sampler, CallbackInfo ci) {
        if ((Object) this instanceof LevelChunk chunk) {
            TickingChunk.biomesChanged(chunk);
        }
    }
}
