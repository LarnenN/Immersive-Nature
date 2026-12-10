package com.immersive_nature.data.block_growths;

/**
 * Added to every Block by BlockGrowthCacheMixin: a slot where BlockGrowthHandler keeps the growths of this block,
 * so a random tick finds them with one field read instead of map lookups.
 */
public interface GrowthCacheHolder {
    Object immersiveNature$getGrowthCache();

    void immersiveNature$setGrowthCache(Object cache);
}
