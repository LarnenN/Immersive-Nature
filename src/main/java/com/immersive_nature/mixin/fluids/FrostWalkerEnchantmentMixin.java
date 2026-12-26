package com.immersive_nature.mixin.fluids;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.enchantment.FrostWalkerEnchantment;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Frost Walker freezes water of as many levels as frost does (config min_water_level_for_ice), not only full blocks. */
@Mixin(FrostWalkerEnchantment.class)
public abstract class FrostWalkerEnchantmentMixin {
    @ModifyExpressionValue(method = "onEntityMoved", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState immersiveNature$anyLevel(BlockState state) {
        return state.is(Blocks.WATER) && FiniteFluids.enableMod && FiniteFluids.isWaterAllowed() && state.getFluidState().getAmount() >= FiniteFluids.minWaterLevelForIce
                ? Blocks.WATER.defaultBlockState() : state;
    }
}
