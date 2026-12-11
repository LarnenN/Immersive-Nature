package com.immersive_nature.seasons;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * A config list of numbers per biome, as "biome_id=value" or "#biome_tag=value" (the first entry that fits wins).
 * Read once per biome and remembered until the list changes.
 */
public final class BiomeValues {

    private final Supplier<List<String>> source;
    private volatile List<String> parsedFrom;
    private volatile Map<ResourceLocation, Float> ids = Map.of();
    private volatile List<Map.Entry<TagKey<Biome>, Float>> tags = List.of();
    private volatile float max = Float.NaN;
    private final Map<Holder<Biome>, Float> cache = new ConcurrentHashMap<>();

    public BiomeValues(Supplier<List<String>> source) {
        this.source = source;
    }

    private void refresh() {
        List<String> list = source.get();
        if (list == parsedFrom) {
            return;
        }
        synchronized (this) {
            if (list == parsedFrom) {
                return;
            }
            Map<ResourceLocation, Float> newIds = new HashMap<>();
            List<Map.Entry<TagKey<Biome>, Float>> newTags = new ArrayList<>();
            float newMax = Float.NaN;
            for (String entry : list) {
                int eq = entry.lastIndexOf('=');
                if (eq <= 0) {
                    ImmersiveNature.LOGGER.warn("Immersive Nature config: '{}' is not biome=value", entry);
                    continue;
                }
                String key = entry.substring(0, eq).trim();
                float value;
                try {
                    value = Float.parseFloat(entry.substring(eq + 1).trim());
                } catch (NumberFormatException e) {
                    ImmersiveNature.LOGGER.warn("Immersive Nature config: '{}' has no number after =", entry);
                    continue;
                }
                ResourceLocation id = ResourceLocation.tryParse(key.startsWith("#") ? key.substring(1) : key);
                if (id == null) {
                    ImmersiveNature.LOGGER.warn("Immersive Nature config: '{}' is not a biome id or #tag", entry);
                    continue;
                }
                if (key.startsWith("#")) {
                    newTags.add(Map.entry(TagKey.create(Registries.BIOME, id), value));
                } else {
                    newIds.putIfAbsent(id, value);
                }
                newMax = Float.isNaN(newMax) ? value : Math.max(newMax, value);
            }
            ids = newIds;
            tags = newTags;
            max = newMax;
            cache.clear();
            parsedFrom = list;
        }
    }

    /** The value for this biome, or NaN if the list says nothing about it. */
    public float get(Holder<Biome> biome) {
        refresh();
        Float cached = cache.get(biome);
        if (cached != null) {
            return cached;
        }
        float value = Float.NaN;
        ResourceLocation id = biome.unwrapKey().map(k -> k.location()).orElse(null);
        if (id != null && ids.containsKey(id)) {
            value = ids.get(id);
        } else {
            for (Map.Entry<TagKey<Biome>, Float> e : tags) {
                if (biome.is(e.getKey())) {
                    value = e.getValue();
                    break;
                }
            }
        }
        cache.put(biome, value);
        return value;
    }

    /** The largest value in the list, NaN if it is empty. */
    public float max() {
        refresh();
        return max;
    }

    /** Forget the remembered biomes (after /reload: tags may have changed). */
    public void clearCache() {
        cache.clear();
    }
}
