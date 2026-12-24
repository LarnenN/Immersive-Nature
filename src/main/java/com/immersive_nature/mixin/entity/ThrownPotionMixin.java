package com.immersive_nature.mixin.entity;

import com.immersive_nature.blocks.charred.Charred;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where a water bottle breaks, it puts out the fires around: smoldering charred blocks too. */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionMixin {

    @Inject(method = "dowseFire", at = @At("HEAD"))
    private void immersiveNature$putOutCharredWood(BlockPos pos, CallbackInfo ci) {
        ThrownPotion bottle = (ThrownPotion) (Object) this;
        BlockState state = bottle.level().getBlockState(pos);
        if (state.getBlock() instanceof Charred charred) charred.splash(state, pos, bottle);
    }
}
