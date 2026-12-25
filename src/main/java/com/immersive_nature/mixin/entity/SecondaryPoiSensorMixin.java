package com.immersive_nature.mixin.entity;

import com.google.common.collect.ImmutableSet;
import com.immersive_nature.blocks.soil_types.SoilFarmlandBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.ai.sensing.SecondaryPoiSensor;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Farmers work on fields of our farmlands too: they look for the blocks of their work around them. */
@Mixin(SecondaryPoiSensor.class)
public abstract class SecondaryPoiSensorMixin {

    @WrapOperation(method = "doTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/Villager;)V",
            at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableSet;contains(Ljava/lang/Object;)Z", remap = false))
    private boolean immersiveNature$allFarmland(ImmutableSet<?> work, Object block, Operation<Boolean> original) {
        return original.call(work, block) || block instanceof SoilFarmlandBlock && work.contains(Blocks.FARMLAND);
    }
}
