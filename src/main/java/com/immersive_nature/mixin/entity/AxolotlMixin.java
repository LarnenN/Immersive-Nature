package com.immersive_nature.mixin.entity;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** An axolotl eats the fish out of its bucket: as much water stays in it as there was with the fish. */
@Mixin(Axolotl.class)
public abstract class AxolotlMixin {

    @ModifyArg(method = "usePlayerItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;setItemInHand(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)V"), index = 1)
    private ItemStack immersiveNature$sameWater(ItemStack water, @Local(argsOnly = true) ItemStack fish) {
        if (fish.isDamaged()) water.setDamageValue(fish.getDamageValue());
        return water;
    }
}
