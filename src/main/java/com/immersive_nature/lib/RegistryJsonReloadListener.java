// Ported from Moonlight Lib's RegistryAccessJsonReloadListener by MehVahdJukaar
// (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
package com.immersive_nature.lib;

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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Data files (block growths, fluid generators) that need the registries and tags of the world to be read: the files
 * are loaded with the data packs and read once the tags are ready (TagsUpdatedEvent).
 */
public abstract class RegistryJsonReloadListener extends SimpleJsonResourceReloadListener {

    private static final List<RegistryJsonReloadListener> INSTANCES = Collections.synchronizedList(new ArrayList<>());

    @Nullable
    private Map<ResourceLocation, JsonElement> jsonMap;

    protected RegistryJsonReloadListener(Gson gson, String directory) {
        super(gson, directory);
        INSTANCES.add(this);
    }

    /** adds every listener to the server data reload, once */
    public static void init() {
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> INSTANCES.forEach(event::addListener));
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> runReloads(event.getRegistryAccess()));
    }

    private static void runReloads(RegistryAccess access) {
        for (var v : INSTANCES) {
            if (v.jsonMap != null) {
                v.parse(v.jsonMap, access);
                v.jsonMap = null;
            }
        }
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> object, ResourceManager resourceManager, ProfilerFiller profiler) {
        this.jsonMap = object;
    }

    public abstract void parse(Map<ResourceLocation, JsonElement> jsonMap, RegistryAccess access);
}
