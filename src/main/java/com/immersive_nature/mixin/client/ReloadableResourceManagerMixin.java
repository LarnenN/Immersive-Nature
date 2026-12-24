package com.immersive_nature.mixin.client;

import com.immersive_nature.dynamicpack.ClientDynamicResourcesHandler;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The game (re)loads its resources (start, F3+T, other resource packs): it has just opened the packs and read nothing yet.
 * Now the leaf piles and barks of other mods' trees get their models and pictures.
 */
@Mixin(ReloadableResourceManager.class)
public abstract class ReloadableResourceManagerMixin implements ResourceManager {

    @Shadow
    @Final
    private PackType type;

    @Inject(method = "createReload", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/server/packs/resources/ReloadableResourceManager;resources:Lnet/minecraft/server/packs/resources/CloseableResourceManager;"))
    private void immersiveNature$packsAreOpen(CallbackInfoReturnable<ReloadInstance> cir) {
        if (type == PackType.CLIENT_RESOURCES) ClientDynamicResourcesHandler.onReload(this);
    }
}
