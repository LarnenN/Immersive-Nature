package com.immersive_nature.seasons;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * The config lists seasons.tropical_biomes and seasons.normal_season_biomes: when the biome tags are built (world
 * start and /reload), their biomes are added to or taken out of Serene Seasons' tag sereneseasons:tropical_biomes.
 * Serene Seasons, Immersive Nature and every other mod then see the same tropical biomes.
 */
public final class TropicalBiomes {
    private TropicalBiomes() {
    }

    private static final ResourceLocation TAG = new ResourceLocation("sereneseasons", "tropical_biomes");

    /** Called with the biome tags just built (TagLoaderMixin): tag id -> its biomes; lookup finds a biome by id. */
    public static <T> void apply(Map<ResourceLocation, Collection<T>> tags, Function<ResourceLocation, Optional<? extends T>> lookup) {
        List<String> tropical = CommonConfigs.TROPICAL_BIOMES.get();
        List<String> normal = CommonConfigs.NORMAL_SEASON_BIOMES.get();
        if (tropical.isEmpty() && normal.isEmpty()) {
            return;
        }
        Set<T> biomes = new LinkedHashSet<>(tags.getOrDefault(TAG, List.of()));
        biomes.addAll(resolve(tropical, tags, lookup, "tropical_biomes"));
        biomes.removeAll(resolve(normal, tags, lookup, "normal_season_biomes"));
        tags.put(TAG, Collections.unmodifiableList(new ArrayList<>(biomes)));
    }

    private static <T> List<T> resolve(List<String> entries, Map<ResourceLocation, Collection<T>> tags,
                                       Function<ResourceLocation, Optional<? extends T>> lookup, String option) {
        List<T> out = new ArrayList<>();
        for (String raw : entries) {
            String entry = raw.trim();
            if (entry.isEmpty()) continue;
            boolean isTag = entry.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(isTag ? entry.substring(1) : entry);
            if (id == null) {
                ImmersiveNature.LOGGER.warn("Immersive Nature config seasons.{}: \"{}\" is not a biome id or #tag", option, entry);
                continue;
            }
            if (isTag) {
                Collection<T> tag = tags.get(id);
                if (tag == null) {
                    ImmersiveNature.LOGGER.warn("Immersive Nature config seasons.{}: there is no biome tag #{}", option, id);
                } else {
                    out.addAll(tag);
                }
            } else {
                Optional<? extends T> biome = lookup.apply(id);
                if (biome.isPresent()) {
                    out.add(biome.get());
                } else {
                    ImmersiveNature.LOGGER.warn("Immersive Nature config seasons.{}: there is no biome {}", option, id);
                }
            }
        }
        return out;
    }
}
