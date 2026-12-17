package com.immersive_nature.mixin.world;

import com.immersive_nature.seasons.TropicalBiomes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** After the biome tags are built: the config's tropical and normal-season biomes (see TropicalBiomes). */
@Mixin(TagLoader.class)
public abstract class TagLoaderMixin<T> {

    @Shadow
    @Final
    private String directory;

    @Shadow
    @Final
    Function<ResourceLocation, Optional<? extends T>> idToValue;

    @Inject(method = "build(Ljava/util/Map;)Ljava/util/Map;", at = @At("RETURN"))
    private void immersiveNature$tropicalBiomes(Map<ResourceLocation, ?> entries, CallbackInfoReturnable<Map<ResourceLocation, Collection<T>>> cir) {
        if ("tags/worldgen/biome".equals(this.directory)) {
            TropicalBiomes.apply(cir.getReturnValue(), this.idToValue);
        }
    }
}
