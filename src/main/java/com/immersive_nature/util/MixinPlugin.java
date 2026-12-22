package com.immersive_nature.util;

import com.llamalad7.mixinextras.MixinExtrasBootstrap;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** The plugin of immersive_nature.mixins.json: starts MixinExtras (@WrapOperation, @Local...) before any mixin is applied. */
public class MixinPlugin implements IMixinConfigPlugin {

    @Override
    public void onLoad(String mixinPackage) {
        MixinExtrasBootstrap.init();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    /** compat mixins (package part -> mod ids): applied only when one of the mods is installed, so no class lookup errors */
    private static final String[][] COMPAT = {
            {".compat.create.", "create"},
            {".compat.biomesoplenty.", "biomesoplenty"},
            {".compat.dynamictrees.", "dynamictrees"},
            {".compat.weather2.", "weather2"},
            {".compat.sereneseasons.", "sereneseasons"},
            {".client.embeddium.", "embeddium", "rubidium"},
    };

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        for (String[] compat : COMPAT) {
            if (mixinClassName.contains(compat[0])) {
                for (int i = 1; i < compat.length; i++) {
                    if (isModLoaded(compat[i])) {
                        return true;
                    }
                }
                return false;
            }
        }
        return true;
    }

    private static boolean isModLoaded(String modId) {
        var mods = net.minecraftforge.fml.loading.LoadingModList.get();
        // no mod list yet (should not happen): apply, as before
        return mods == null || mods.getModFileById(modId) != null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
