package com.immersive_nature.mixin.plants;

import com.immersive_nature.fluids.FFFluidUtils;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Bone meal puts new sea pickles only into full blocks of water: they hold all 8 levels. */
@Mixin(SeaPickleBlock.class)
public abstract class SeaPickleBlockMixin {
    @WrapOperation(method = "performBonemeal", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean immersiveNature$fullWater(BlockState state, Block water, Operation<Boolean> original) {
        return original.call(state, water) && FFFluidUtils.holdsPlant(state.getFluidState());
    }
}
