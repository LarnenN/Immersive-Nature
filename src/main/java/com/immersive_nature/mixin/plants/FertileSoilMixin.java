package com.immersive_nature.mixin.plants;

import com.immersive_nature.reg.ModTags;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Crops and melon/pumpkin stems can be planted on the fertile soils (tag immersive_nature:fertile_blocks). */
@Mixin({CropBlock.class, PitcherCropBlock.class, StemBlock.class, AttachedStemBlock.class})
public abstract class FertileSoilMixin {

    @Inject(method = "mayPlaceOn", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$fertileSoil(BlockState floor, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (floor.is(ModTags.FERTILE_BLOCKS)) {
            cir.setReturnValue(true);
        }
    }
}
