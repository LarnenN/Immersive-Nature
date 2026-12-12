package com.immersive_nature.mixin.plants;

import com.immersive_nature.reg.ModTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Crops grow as fast on the fertile soils as on farmland. */
@Mixin(CropBlock.class)
public abstract class CropBlockMixin {

    @WrapOperation(method = "getGrowthSpeed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z",
            ordinal = 0))
    private static boolean immersiveNature$fertileBlocks(BlockState instance, Block block, Operation<Boolean> original) {
        if (instance.is(ModTags.FERTILE_BLOCKS)) {
            return true;
        }
        return original.call(instance, block);
    }
}
