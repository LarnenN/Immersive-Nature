package com.immersive_nature.mixin.fluids;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.MobBucketItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/** A fish caught with a bucket that is not full of water is in as much water, not in a full bucket. */
@Mixin({AbstractFish.class, Axolotl.class, Tadpole.class})
public abstract class BucketableMixin {
    @WrapOperation(method = "mobInteract", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/Bucketable;bucketMobPickup(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Optional;"))
    private Optional<InteractionResult> immersiveNature$inAsMuchWater(Player player, InteractionHand hand, LivingEntity fish, Operation<Optional<InteractionResult>> original) {
        int missing = player.getItemInHand(hand).getDamageValue();
        Optional<InteractionResult> caught = original.call(player, hand, fish);
        if (missing > 0 && player.getItemInHand(hand).getItem() instanceof MobBucketItem) player.getItemInHand(hand).setDamageValue(missing);
        return caught;
    }
}
