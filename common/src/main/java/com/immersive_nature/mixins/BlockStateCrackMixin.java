package com.immersive_nature.mixins;

import com.immersive_nature.blocks.cracked.Crackable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Uncracked crackable blocks (bricks, stone bricks, tiles... and their stairs, slabs and walls) slowly crack when
 * they touch air (config cracked_blocks.crack_next_to_air_minutes). They get random ticks for that; a state that
 * did not tick before only runs this check, not the block's own random tick.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateCrackMixin {

    @Shadow
    @Final
    @Mutable
    private boolean isRandomlyTicking;

    @Shadow
    public abstract Block getBlock();

    @Shadow
    protected abstract BlockState asState();

    /** Uncracked crackable block: may crack next to air. */
    @Unique
    private boolean immersiveNature$airCracks;
    /** ...and it only ticks randomly for that. */
    @Unique
    private boolean immersiveNature$onlyAirCracks;

    @Inject(method = "initCache", at = @At("TAIL"))
    private void immersiveNature$airCrackTicks(CallbackInfo ci) {
        immersiveNature$airCracks = getBlock() instanceof Crackable c && c.getCrackLevel() == Crackable.CrackLevel.UNCRACKED;
        immersiveNature$onlyAirCracks = immersiveNature$airCracks && !isRandomlyTicking;
        if (immersiveNature$airCracks) isRandomlyTicking = true;
    }

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$airCrack(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (!immersiveNature$airCracks) return;
        Crackable.crackNextToAir(asState(), level, pos, random);
        if (immersiveNature$onlyAirCracks) ci.cancel();
    }
}
