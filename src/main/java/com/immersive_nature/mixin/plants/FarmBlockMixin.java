package com.immersive_nature.mixin.plants;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.immersive_nature.fluids.FFFluidUtils;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Farmland: dries out faster in summer, and the water that keeps it wet slowly drains away (finite water). */
@Mixin(FarmBlock.class)
public abstract class FarmBlockMixin {

    /** in summer farmland dries out faster (config seasons.summer_farmland_drying) */
    @Inject(method = "randomTick", at = @At("TAIL"))
    private void immersiveNature$summerDrying(BlockState before, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        com.immersive_nature.seasons.SeasonalGrowth.dryFarmlandMore(before, level, pos);
    }

    // Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
    /** the water found next to the farmland loses a level now and then (config fluids: farmland drain chance) */
    @Inject(method = "isNearWater", at = @At(value = "RETURN", ordinal = 0))
    private static void ff$drainWater(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir, @Local(ordinal = 1) BlockPos blockPos) {
        if (FiniteFluids.enableMod
                && FiniteFluids.farmlandDrainWaterChance > 0.0F
                && FiniteFluids.isWaterAllowed()
                && level instanceof ServerLevel serverLevel
                && !FiniteFluids.dontTickAtLocation(blockPos, serverLevel)
                && serverLevel.random.nextFloat() <= FiniteFluids.farmlandDrainWaterChance) {
            FFFluidUtils.removeAmountFromFluidAtPosWithRemainder(serverLevel, blockPos, Fluids.WATER, 1);
        }
    }
}
