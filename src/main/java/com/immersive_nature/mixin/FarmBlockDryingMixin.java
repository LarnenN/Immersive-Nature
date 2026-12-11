package com.immersive_nature.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Immersive Nature: in summer farmland dries out faster (config seasons.summer_farmland_drying). */
@Mixin(FarmBlock.class)
public abstract class FarmBlockDryingMixin {

    @Inject(method = "randomTick", at = @At("TAIL"))
    private void immersiveNature$summerDrying(BlockState before, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        com.immersive_nature.seasons.SeasonalGrowth.dryFarmlandMore(before, level, pos);
    }
}
