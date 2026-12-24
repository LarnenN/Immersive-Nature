package com.immersive_nature.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Files of the data packs that speak of tags and biomes (block_growths, fluid_generators). The game reads them together
 * with the tags, so they wait here until the tags of the world are known.
 */
public abstract class WorldFiles extends SimpleJsonResourceReloadListener {

    @Nullable
    private Map<ResourceLocation, JsonElement> waiting;

    protected WorldFiles(Gson gson, String folder) {
        super(gson, folder);
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(this));
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> {
            // (a player's game hears of the tags of its server too: that is another registry)
            if (waiting == null || event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) return;
            Map<ResourceLocation, JsonElement> files = waiting;
            waiting = null;
            use(files, event.getRegistryAccess());
        });
    }

    @Override
    protected final void apply(Map<ResourceLocation, JsonElement> files, ResourceManager packs, ProfilerFiller profiler) {
        waiting = files;
    }

    /** Called after every start and every /reload with all files of the folder. */
    protected abstract void use(Map<ResourceLocation, JsonElement> files, RegistryAccess registries);
}
