package com.immersive_nature.mixin.fire;

import com.immersive_nature.reg.ModTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FireBlock.class)
public abstract class FireBlockMixin extends BaseFireBlock {

    // fire can replace soot
    protected FireBlockMixin(Properties settings, float damage) {
        super(settings, damage);
    }


    //fire can replace soot
    @Inject(method = "getIgniteOdds(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)I",
            at = @At(value = "HEAD"), cancellable = true)
    private void canFireReplace(LevelReader reader, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (reader.getBlockState(pos).is(ModTags.FIRE_REPLACEABLE)) cir.setReturnValue(0);
    }

    // fire leaves charred blocks
    @WrapOperation(method = "tryCatchFire", remap = false, require = 0,
            at = @At(value = "INVOKE", remap = true,
                    target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean immersiveNature$charBranchInsteadOfFire(Level level, BlockPos pos, BlockState fire, int flags, Operation<Boolean> original) {
        if (level instanceof ServerLevel serverLevel) {
            BlockState old = level.getBlockState(pos);
            BlockState charred = com.immersive_nature.events.ModEvents.charInsteadOfFire(serverLevel, pos, old);
            boolean done = original.call(level, pos, charred != null ? charred : fire, flags);
            if (done) com.immersive_nature.events.ModEvents.afterBurn(serverLevel, pos, old, charred != null ? charred : fire);
            return done;
        }
        return original.call(level, pos, fire, flags);
    }

    /** Immersive Nature: fire burns and spreads faster when it is hot (summer, hot biomes), slower when it is cold */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"))
    private void immersiveNature$seasonalFireSpeed(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.Block block, int delay, Operation<Void> original) {
        float speed = com.immersive_nature.seasons.Climate.fireSpeed(level, pos);
        original.call(level, pos, block, net.minecraft.util.Mth.clamp(Math.round(delay / speed), 8, 120));
    }

    /** Immersive Nature: snowfall puts fire out like rain (Serene Seasons turns the rain into snow in the cold) */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/FireBlock;isNearRain(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean immersiveNature$snowPutsOutFire(FireBlock fire, Level level, BlockPos pos, Operation<Boolean> original) {
        return original.call(fire, level, pos) || com.immersive_nature.seasons.Climate.isSnowingNear(level, pos);
    }

    /** fire burnt the block away: ModEvents.onFireConsume may leave charred wood or ash instead of air */
    @WrapOperation(method = "tryCatchFire", remap = false, require = 0,
            at = @At(value = "INVOKE", remap = true,
                    target = "Lnet/minecraft/world/level/Level;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean immersiveNature$fireConsume(Level level, BlockPos pos, boolean isMoving, Operation<Boolean> original,
                                                @Local BlockState oldState, @Local(argsOnly = true) net.minecraft.core.Direction face) {
        var event = new com.immersive_nature.events.FireConsumeEvent(pos, level, oldState, face);
        com.immersive_nature.events.ModEvents.onFireConsume(event);
        BlockState newState = event.getFinalState();
        if (newState != null) return level.setBlockAndUpdate(pos, newState);
        return original.call(level, pos, isMoving);
    }
}
