package com.immersive_nature.mixin.plants;

import com.immersive_nature.reg.ModTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Pumpkins and melons also grow over the farmlands of the mod, not only over vanilla farmland and dirt. */
@Mixin(StemBlock.class)
public abstract class StemBlockMixin {

    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean immersiveNature$allFarmland(BlockState floor, Block farmland, Operation<Boolean> original) {
        return original.call(floor, farmland) || floor.is(ModTags.FERTILE_BLOCKS);
    }
}
