package com.immersive_nature.mixin.fluids;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.immersive_nature.fluids.FFBucketItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.wrappers.FluidBucketWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * What the tanks and machines of other mods get out of a bucket: 125 mB for each level in it. Forge takes every bucket
 * for a full one, so a bucket with a single level of lava filled a whole block of a tank.
 */
@Mixin(value = FluidBucketWrapper.class, remap = false)
public abstract class FluidBucketWrapperMixin {
    @Shadow
    protected ItemStack container;

    @Shadow
    public abstract FluidStack getFluid();

    @ModifyReturnValue(method = "getFluid", at = @At("RETURN"))
    private FluidStack immersiveNature$whatIsInIt(FluidStack fluid) {
        if (container.getDamageValue() > 0 && container.getItem() instanceof FFBucketItem bucket
                && FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(bucket.ff$getFluid())) {
            fluid.setAmount(125 * (8 - container.getDamageValue()));
        }
        return fluid;
    }

    /** All of it at once, also when that is less than a whole bucket. */
    @ModifyExpressionValue(method = "drain*", at = @At(value = "CONSTANT", args = "intValue=1000"))
    private int immersiveNature$atOnce(int wholeBucket) {
        int amount = getFluid().getAmount();
        return amount > 0 ? amount : wholeBucket;
    }
}
