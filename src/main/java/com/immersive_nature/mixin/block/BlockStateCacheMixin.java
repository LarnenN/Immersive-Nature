package com.immersive_nature.mixin.block;

import com.immersive_nature.util.SharedShapes;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Immersive Nature: our blocks' states share equal occlusion shapes, so their face slices are kept once (SharedShapes). */
@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase$Cache")
public abstract class BlockStateCacheMixin {
    // (targets given by name: the build doesn't remap these, so the runtime names are given as aliases)
    @Shadow(aliases = "f_60849_") @Final @Mutable
    VoxelShape[] occlusionShapes;
    @Shadow(aliases = "f_60850_") @Final @Mutable
    private boolean[] faceSturdy;

    /** Immersive Nature: states of our blocks with the same occlusion shape share its face slices, and states with the same sturdy sides share those. */
    @Inject(method = "<init>", at = @At("RETURN"))
    private void immersiveNature$shareArrays(BlockState state, CallbackInfo ci) {
        if (!SharedShapes.isOurs(state.getBlock()) && !com.immersive_nature.configs.CommonConfigs.Hot.shareAllShapes) return;
        if (this.occlusionShapes != null) this.occlusionShapes = SharedShapes.shareFaces(this.occlusionShapes);
        else SharedShapes.doneSettingUp();
        this.faceSturdy = SharedShapes.shareSturdy(this.faceSturdy);
    }

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getOcclusionShape(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private VoxelShape immersiveNature$shareOcclusionShape(Block block, BlockState state, BlockGetter level, BlockPos pos, Operation<VoxelShape> original) {
        VoxelShape shape = original.call(block, state, level, pos);
        if (!SharedShapes.isOurs(block) && !com.immersive_nature.configs.CommonConfigs.Hot.shareAllShapes) return shape;
        VoxelShape shared = SharedShapes.share(shape);
        SharedShapes.settingUp(shared); // the faces cut from it are shared at the end of the setup (see above)
        return shared;
    }
}
