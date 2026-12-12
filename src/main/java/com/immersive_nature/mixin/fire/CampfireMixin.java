package com.immersive_nature.mixin.fire;

import com.immersive_nature.blocks.campfire.CampfireFuel;
import com.immersive_nature.reg.ModTags;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CampfireBlock.class)
public abstract class CampfireMixin extends BaseEntityBlock {

    protected CampfireMixin(Properties settings) {
        super(settings);
    }

    @Inject(method = "isSmokeSource", at = @At("HEAD"), cancellable = true)
    private void isSmokeSource(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state.is(ModTags.SMOKEY_BLOCKS)) cir.setReturnValue(true);
    }

    // campfire fuel: how bright the flame is (full unless the fuel runs low)
    @Inject(method = "createBlockStateDefinition", at = @At("TAIL"))
    private void immersiveNature$addFlame(StateDefinition.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(CampfireFuel.FLAME);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void immersiveNature$fullFlame(CallbackInfo ci) {
        if (defaultBlockState().hasProperty(CampfireFuel.FLAME)) {
            registerDefaultState(defaultBlockState().setValue(CampfireFuel.FLAME, CampfireFuel.FULL_FLAME));
        }
    }

    /** A placed campfire is not lit. */
    @Inject(method = "getStateForPlacement", at = @At("RETURN"), cancellable = true)
    private void immersiveNature$placeUnlit(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
        BlockState state = cir.getReturnValue();
        if (state != null) cir.setReturnValue(state.setValue(CampfireBlock.LIT, false));
    }
}
