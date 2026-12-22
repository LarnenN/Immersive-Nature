package com.immersive_nature.mixin.compat.biomesoplenty;

import com.immersive_nature.util.WeatheringHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Biomes O' Plenty's own maple leaf piles aren't made in new chunks for the trees of leaf_piles.leaf_piles_blacklist. */
@Pseudo
@Mixin(targets = {
        "biomesoplenty.worldgen.feature.misc.RedMapleLeafPileFeature",
        "biomesoplenty.worldgen.feature.misc.OrangeMapleLeafPileFeature",
        "biomesoplenty.worldgen.feature.misc.YellowMapleLeafPileFeature"}, remap = false)
public abstract class BopLeafPileFeatureMixin {

    // place
    @Inject(method = "m_142674_(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void immersiveNature$noPiles(FeaturePlaceContext<?> context, CallbackInfoReturnable<Boolean> cir) {
        ResourceLocation id = BuiltInRegistries.FEATURE.getKey((Feature<?>) (Object) this); // biomesoplenty:red_maple_leaf_pile
        if (id != null && WeatheringHelper.makesNoPiles(id)) cir.setReturnValue(false);
    }
}
