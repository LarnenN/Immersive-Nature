package com.immersive_nature.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Bees stay in their hive where it is cold enough to snow, as they do at night and in the rain (config
 * seasons.bees_stay_home_in_cold). A broken or burning hive still lets them out.
 */
@Mixin(BeehiveBlockEntity.class)
public abstract class BeehiveBlockEntityMixin {

    @WrapOperation(method = "releaseOccupant", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isRaining()Z"))
    private static boolean immersiveNature$stayInCold(Level level, Operation<Boolean> original, @Local(argsOnly = true, ordinal = 0) BlockPos pos) {
        return original.call(level) || com.immersive_nature.seasons.SeasonalAnimals.beesStayHome(level, pos);
    }
}
