package com.immersive_nature.mixin.block;

import com.immersive_nature.data.block_growths.GrowthCacheHolder;
import com.immersive_nature.snow.block.SnowVariant;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class BlockMixin implements GrowthCacheHolder {

    // block growths cache
    @Unique
    private Object immersiveNature$growthCache;

    @Override
    public Object immersiveNature$getGrowthCache() {
        return immersiveNature$growthCache;
    }

    @Override
    public void immersiveNature$setGrowthCache(Object cache) {
        immersiveNature$growthCache = cache;
    }

    // snow: snow layers connect like full blocks; snow variants start with one layer
    @Shadow
    private BlockState defaultBlockState;

    @Inject(at = @At("HEAD"), method = "isExceptionForConnection", cancellable = true)
    private static void srm_isExceptionForConnection(BlockState state, CallbackInfoReturnable<Boolean> ci) {
        if (state.getBlock() instanceof SnowLayerBlock) {
            ci.setReturnValue(true);
        }
    }

    @Inject(method = "registerDefaultState", at = @At("RETURN"))
    private void srm_registerDefaultState(BlockState state, CallbackInfo ci) {
        if (state.hasProperty(SnowVariant.OPTIONAL_LAYERS) && (Object) this instanceof SnowVariant) {
            defaultBlockState = state.setValue(SnowVariant.OPTIONAL_LAYERS, 1);
        }
    }
}
