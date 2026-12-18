package com.immersive_nature.mixin.block;

import com.immersive_nature.util.SharedShapes;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Immersive Nature: our blocks' states share equal occlusion shapes, so their face slices are kept once (SharedShapes). */
@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase$Cache")
public abstract class BlockStateCacheMixin {

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getOcclusionShape(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private VoxelShape immersiveNature$shareOcclusionShape(Block block, BlockState state, BlockGetter level, BlockPos pos, Operation<VoxelShape> original) {
        VoxelShape shape = original.call(block, state, level, pos);
        return SharedShapes.isOurs(block) ? SharedShapes.share(shape) : shape;
    }
}
