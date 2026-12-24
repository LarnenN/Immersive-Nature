package com.immersive_nature.mixin.world;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.dynamicpack.OwnFiles;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.resource.PathPackResources;
import net.minecraftforge.resource.ResourcePackLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Immersive Nature: the mod's own files come through {@link OwnFiles}. */
@Mixin(value = ResourcePackLoader.class, remap = false)
public abstract class OwnFilesMixin {
    @Inject(method = "createPackForMod", at = @At("HEAD"), cancellable = true)
    private static void immersiveNature$ownFiles(IModFileInfo mod, CallbackInfoReturnable<PathPackResources> cir) {
        if (mod.getMods().stream().anyMatch(m -> m.getModId().equals(ImmersiveNature.MOD_ID))) cir.setReturnValue(new OwnFiles(mod.getFile()));
    }
}
