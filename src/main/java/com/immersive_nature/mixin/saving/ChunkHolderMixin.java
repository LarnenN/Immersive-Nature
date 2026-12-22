package com.immersive_nature.mixin.saving;

import com.immersive_nature.util.NatureSaves;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** New light marks a chunk as changed: it belongs to the change that made it, nature's or not (see NatureSaves). */
@Mixin(ChunkHolder.class)
public abstract class ChunkHolderMixin {
    @Shadow
    @Final
    private LevelHeightAccessor levelHeightAccessor;

    @Shadow
    @Final
    ChunkPos pos;

    @WrapMethod(method = "sectionLightChanged")
    private void immersiveNature$light(LightLayer layer, int sectionY, Operation<Void> original) {
        if (this.levelHeightAccessor instanceof ServerLevel level) {
            NatureSaves.light(level, this.pos, () -> original.call(layer, sectionY));
        } else {
            original.call(layer, sectionY);
        }
    }
}
