package com.immersive_nature.mixins;

import com.immersive_nature.data.block_growths.GrowthCacheHolder;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Block.class)
public abstract class BlockGrowthCacheMixin implements GrowthCacheHolder {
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
}
