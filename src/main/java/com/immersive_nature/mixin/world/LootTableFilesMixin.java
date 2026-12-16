package com.immersive_nature.mixin.world;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.immersive_nature.dynamicpack.DefaultLootTables;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/** after the loot table files are read: adds the plain loot tables of Immersive Nature that no data pack has */
@Mixin(SimpleJsonResourceReloadListener.class)
public abstract class LootTableFilesMixin {

    @Inject(method = "scanDirectory", at = @At("TAIL"))
    private static void immersive_nature$addDefaultLootTables(ResourceManager manager, String directory, Gson gson,
                                                              Map<ResourceLocation, JsonElement> output, CallbackInfo ci) {
        if ("loot_tables".equals(directory)) DefaultLootTables.addMissing(output);
    }
}
