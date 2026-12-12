package com.immersive_nature.mixin.client;

import com.immersive_nature.dynamicpack.ClientDynamicResourcesHandler;
import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Map;

/** Names for the leaf piles and barks of other mods' trees ("Fir Bark"), added when a language is loaded. */
@Mixin(ClientLanguage.class)
public abstract class ClientLanguageMixin {

    @ModifyArg(method = "loadFrom", at = @At(value = "INVOKE",
            target = "Lcom/google/common/collect/ImmutableMap;copyOf(Ljava/util/Map;)Lcom/google/common/collect/ImmutableMap;"))
    private static Map<String, String> immersiveNature$addNames(Map<String, String> map) {
        ClientDynamicResourcesHandler.addTranslations(map);
        return map;
    }
}
