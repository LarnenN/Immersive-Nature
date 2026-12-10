package com.immersive_nature.forge.mixins;

import com.immersive_nature.lib.Lightable;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.ForgeEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A splash water bottle puts out smoldering charred blocks around where it lands, like it puts out fire. */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionMixin {

    @Inject(method = "dowseFire", at = @At("TAIL"))
    private void immersiveNature$extinguishLightables(BlockPos pos, CallbackInfo ci, @Local BlockState state) {
        if (state.getBlock() instanceof Lightable l) {
            ThrownPotion potion = (ThrownPotion) (Object) this;
            Entity owner = potion.getOwner();
            if (owner == null || owner instanceof Player || ForgeEventFactory.getMobGriefingEvent(potion.level(), owner)) {
                l.extinguish(potion, state, pos, potion.level());
            }
        }
    }
}
