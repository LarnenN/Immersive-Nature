package com.immersive_nature.mixin.compat.dynamictrees;

import com.immersive_nature.util.NatureSaves;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.ferreusveritas.dynamictrees.block.leaves.DynamicLeavesBlock", remap = false)
public abstract class DTLeavesMixin {

    // leaves that grow and dry out are nature's work (see NatureSaves)
    // tick
    @WrapMethod(method = "m_213897_(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V",
            remap = false, require = 0)
    private void immersiveNature$nature(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, Operation<Void> original) {
        NatureSaves.nature(level, () -> original.call(state, level, pos, random));
    }
}
