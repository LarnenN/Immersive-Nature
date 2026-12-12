package com.immersive_nature.mixin.client;

import com.immersive_nature.dynamicpack.ClientDynamicResourcesHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Unit;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Right before the game reloads its resources (start, F3+T, resource packs changed): the leaf pile and bark assets
 * for other mods' trees are made from the new resources first, so the models and textures read next include them.
 */
@Mixin(ReloadableResourceManager.class)
public abstract class ReloadableResourceManagerMixin {

    @Shadow
    @Final
    private PackType type;

    @Shadow
    private CloseableResourceManager resources;

    @WrapOperation(method = "createReload", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/SimpleReloadInstance;create(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;Ljava/util/concurrent/CompletableFuture;Z)Lnet/minecraft/server/packs/resources/ReloadInstance;"))
    private ReloadInstance immersiveNature$generateAssets(ResourceManager resourceManager, List<PreparableReloadListener> listeners,
                                                          Executor backgroundExecutor, Executor gameExecutor,
                                                          CompletableFuture<Unit> alsoWaitedFor, boolean profiled,
                                                          Operation<ReloadInstance> original) {
        if (type == PackType.CLIENT_RESOURCES) {
            ClientDynamicResourcesHandler.INSTANCE.onReload(this.resources);
        }
        return original.call(resourceManager, listeners, backgroundExecutor, gameExecutor, alsoWaitedFor, profiled);
    }
}
