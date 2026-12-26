package com.immersive_nature.mixin.fluids;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.immersive_nature.fluids.FFFluidUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.wrappers.BucketPickupHandlerWrapper;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * What the pumps and tanks of other mods get out of water and lava in the world: 125 mB for each level. Forge asks for
 * a whole bucket of "flowing water", gets a bucket of water and drops it: the water was gone and the tank still empty.
 */
@Mixin(value = BucketPickupHandlerWrapper.class, remap = false)
public abstract class BucketPickupHandlerWrapperMixin {
    @Shadow
    @Final
    protected Level world;
    @Shadow
    @Final
    protected BlockPos blockPos;

    @Shadow
    public abstract FluidStack drain(int maxDrain, FluidAction action);

    /** What is there, or null where Forge goes on as usual (fluids that flow as in vanilla, water in slabs...). */
    @Unique
    @Nullable
    private FluidStack immersiveNature$there() {
        BlockState state = world.getBlockState(blockPos);
        if (!(state.getBlock() instanceof LiquidBlock) || !FiniteFluids.enableMod || !(state.getFluidState().getType() instanceof FlowingFluid fluid)
                || !FiniteFluids.isFluidAllowed(fluid)) return null;
        return new FluidStack(fluid.getSource(), 125 * state.getFluidState().getAmount());
    }

    @Inject(method = "getFluidInTank", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$look(int tank, CallbackInfoReturnable<FluidStack> cir) {
        FluidStack there = immersiveNature$there();
        if (there != null) cir.setReturnValue(there);
    }

    @Inject(method = "drain(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/minecraftforge/fluids/FluidStack;", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$take(FluidStack wanted, FluidAction action, CallbackInfoReturnable<FluidStack> cir) {
        FluidStack there = immersiveNature$there();
        if (there != null) cir.setReturnValue(there.isFluidEqual(wanted) ? drain(wanted.getAmount(), action) : FluidStack.EMPTY);
    }

    @Inject(method = "drain(ILnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/minecraftforge/fluids/FluidStack;", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$take(int most, FluidAction action, CallbackInfoReturnable<FluidStack> cir) {
        FluidStack there = immersiveNature$there();
        if (there == null) return;
        int levels = Math.min(there.getAmount(), most) / 125;
        if (levels > 0 && action.execute()) FFFluidUtils.removeAmountFromFluidAtPosWithRemainder(world, blockPos, there.getFluid(), levels);
        cir.setReturnValue(levels > 0 ? new FluidStack(there, levels * 125) : FluidStack.EMPTY);
    }
}
