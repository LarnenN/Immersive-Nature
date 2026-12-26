package com.immersive_nature.mixin.compat.biomesoplenty;

import com.immersive_nature.snow.block.EntitySnowLayerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** High grass and sea oats of Biomes O' Plenty: what sticks out of the snow stays while the rest of the plant is inside it. */
@Pseudo
@Mixin(targets = {"biomesoplenty.block.HighGrassBlock", "biomesoplenty.block.HighGrassPlantBlock", "biomesoplenty.block.SeaOatsBlock"}, remap = false)
public abstract class BopTallPlantMixin {
    // canSurvive
    @Inject(method = "m_7898_", remap = false, require = 0, cancellable = true, at = @At("HEAD"))
    private void immersiveNature$overSnow(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BlockState below = level.getBlockState(pos.below());
        if (!(below.getBlock() instanceof EntitySnowLayerBlock snow)) return;
        BlockState inside = snow.getRaw(below, level, pos.below());
        if (inside.is(state.getBlock()) || inside.getBlock() instanceof GrowingPlantBlock && state.getBlock() instanceof GrowingPlantBlock) cir.setReturnValue(true);
    }
}
