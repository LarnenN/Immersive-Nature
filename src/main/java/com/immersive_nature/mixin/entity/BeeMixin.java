package com.immersive_nature.mixin.entity;

import com.immersive_nature.entities.FollowFlowerCrownGoal;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Bee.class)
public abstract class BeeMixin extends Animal {

    protected BeeMixin(EntityType<? extends Animal> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    protected void initGoals(CallbackInfo ci) {
        this.beeGoalHelper(this);
    }

    private void beeGoalHelper(Animal animal) {
        this.goalSelector.addGoal(3, new FollowFlowerCrownGoal(animal, 1D, false));
    }

    /** In the cold bees want to go home, as in the rain (config seasons.bees_stay_home_in_cold). */
    @WrapOperation(method = "wantsToEnterHive", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isRaining()Z"))
    private boolean immersiveNature$homeInCold(Level level, Operation<Boolean> original) {
        return original.call(level) || com.immersive_nature.seasons.SeasonalAnimals.beesStayHome(level, this.blockPosition());
    }
}
