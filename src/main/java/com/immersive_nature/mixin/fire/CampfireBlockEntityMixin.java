package com.immersive_nature.mixin.fire;

import com.immersive_nature.blocks.campfire.CampfireFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Campfire fuel: kept with the campfire in the world file (no fuel saved = never goes out). */
@Mixin(CampfireBlockEntity.class)
public abstract class CampfireBlockEntityMixin implements CampfireFuel.Holder {

    @Unique
    private static final String immersiveNature$FUEL = "immersive_nature:fuel";

    @Unique
    private int immersiveNature$fuel = CampfireFuel.INFINITE;

    @Unique
    private long immersiveNature$sleepBurnt = -1;

    @Override
    public long immersiveNature$getSleepBurnt() {
        return immersiveNature$sleepBurnt;
    }

    @Override
    public void immersiveNature$setSleepBurnt(long sleep) {
        immersiveNature$sleepBurnt = sleep;
    }

    @Override
    public int immersiveNature$getFuel() {
        return immersiveNature$fuel;
    }

    @Override
    public void immersiveNature$setFuel(int fuel) {
        immersiveNature$fuel = fuel;
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void immersiveNature$loadFuel(CompoundTag tag, CallbackInfo ci) {
        immersiveNature$fuel = tag.contains(immersiveNature$FUEL) ? tag.getInt(immersiveNature$FUEL) : CampfireFuel.INFINITE;
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void immersiveNature$saveFuel(CompoundTag tag, CallbackInfo ci) {
        if (immersiveNature$fuel >= 0) tag.putInt(immersiveNature$FUEL, immersiveNature$fuel);
    }

    /** The players know whether a campfire takes fuel and whether it is full. */
    @Inject(method = "getUpdateTag", at = @At("RETURN"))
    private void immersiveNature$sendFuel(CallbackInfoReturnable<CompoundTag> cir) {
        if (immersiveNature$fuel >= 0) cir.getReturnValue().putInt(immersiveNature$FUEL, immersiveNature$fuel);
    }

    /** A lit campfire burns its fuel; with none left it turns into ash. */
    @Inject(method = "cookTick", at = @At("HEAD"), cancellable = true)
    private static void immersiveNature$burnFuel(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire, CallbackInfo ci) {
        if (!CampfireFuel.burn(level, pos, state, campfire)) ci.cancel();
    }

    @Inject(method = "cooldownTick", at = @At("HEAD"))
    private static void immersiveNature$unlit(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire, CallbackInfo ci) {
        CampfireFuel.unlitTick(level, campfire);
    }
}
