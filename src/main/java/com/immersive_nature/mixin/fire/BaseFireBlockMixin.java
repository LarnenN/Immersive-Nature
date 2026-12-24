package com.immersive_nature.mixin.fire;

import com.immersive_nature.events.FireEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Flint and steel, fire charges and dispensers light a fire where soot lies. */
@Mixin(BaseFireBlock.class)
public abstract class BaseFireBlockMixin {
    @WrapOperation(method = "canBePlacedAt", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isAir()Z"))
    private static boolean immersiveNature$overSoot(BlockState state, Operation<Boolean> original) {
        return original.call(state) || FireEvents.isFreeForFire(state);
    }
}
