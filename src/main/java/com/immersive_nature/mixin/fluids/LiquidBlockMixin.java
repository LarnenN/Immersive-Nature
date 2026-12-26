// The parts marked "fluids" are from Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0.
package com.immersive_nature.mixin.fluids;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.immersive_nature.erosion.WaterErosion;
import com.immersive_nature.erosion.WaterSoaking;
import com.immersive_nature.fluids.FFFluidUtils;
import com.immersive_nature.fluids.FluidTriggers;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LiquidBlock.class)
public abstract class LiquidBlockMixin extends Block implements BucketPickup {

    // water erosion and soaking
    protected LiquidBlockMixin(Properties settings) {
        super(settings);
    }

    // Fluid generators (basalt, tuff, granite...) run in Forge's fluid interaction check, FluidInteractionRegistryMixin:
    // Forge never calls LiquidBlock#shouldSpreadLiquid, so they are not hooked here.

    // water ticks at random: it washes the land around it and soaks into the ground
    @Inject(method = "isRandomlyTicking", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$waterTicks(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state.getBlock() == Blocks.WATER) cir.setReturnValue(true);
    }

    @Inject(method = "randomTick", at = @At("HEAD"))
    private void immersiveNature$erode(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (state.getBlock() == Blocks.WATER) {
            long t = com.immersive_nature.util.Stats.start();
            WaterErosion.tick(level, state, pos, random);
            BlockState now = com.immersive_nature.util.TickingChunk.state(level, pos);
            if (now.getBlock() == Blocks.WATER) WaterSoaking.tick(now, level, pos, random);
            com.immersive_nature.util.Stats.end(com.immersive_nature.util.Stats.Part.EROSION, t);
        }
    }

    // striders walk on lava that is at least half full too
    @ModifyExpressionValue(method = "getCollisionShape", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getValue(Lnet/minecraft/world/level/block/state/properties/Property;)Ljava/lang/Comparable;"))
    private Comparable<?> immersiveNature$anyLevel(Comparable<?> level, @Local(argsOnly = true) BlockState state) {
        return FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(this.fluid) && state.getFluidState().getAmount() >= 4 ? (Comparable<?>) 0 : level;
    }

    // fluid interactions only for the block that changed
    @WrapOperation(method = "neighborChanged", require = 0,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraftforge/fluids/FluidInteractionRegistry;canInteract(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean immersiveNature$onlyCheckWhatChanged(Level level, BlockPos pos, Operation<Boolean> original,
                                                        @Local(argsOnly = true) BlockState state,
                                                        @Local(argsOnly = true, ordinal = 1) BlockPos fromPos) {
        if (!FluidTriggers.mayInteract(state.getFluidState(), level.getBlockState(fromPos))) return false;
        return original.call(level, pos);
    }

    // fluids (Flowing Fluids): a bucket takes up connected water levels
    @Shadow
    @Final
    protected FlowingFluid fluid;


    // Immersive Nature: Forge never calls LiquidBlock#shouldSpreadLiquid (it asks FluidInteractionRegistry instead), so
    // the lava-meets-water rules live in FluidInteractionRegistryMixin and LavaMeetsWater.

    @Inject(
        method = {"pickupBlock"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void ff$modifyBucket(
        CallbackInfoReturnable<ItemStack> cir,
        @Local(argsOnly = true,ordinal = 0) LevelAccessor levelAccessor,
        @Local(argsOnly = true,ordinal = 0) BlockPos blockPos
    ) {
        if (((ItemStack)cir.getReturnValue()).isEmpty() && FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(this.fluid)) {
            int level = FFFluidUtils.collectConnectedFluidAmountAndRemove(levelAccessor, blockPos, 1, 8, this.fluid);
            if (level > 0) {
                if (level >= 8) {
                    cir.setReturnValue(new ItemStack(this.fluid.getBucket()));
                } else {
                    ItemStack stack = new ItemStack(this.fluid.getBucket());
                    stack.setDamageValue(8 - level);
                    cir.setReturnValue(stack);
                }
            }
        }
    }
}
