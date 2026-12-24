package com.immersive_nature.mixin.fire;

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

@Mixin(FireBlock.class)
public abstract class FireBlockMixin extends BaseFireBlock {

    protected FireBlockMixin(Properties settings, float damage) {
        super(settings, damage);
    }

    /** soot doesn't stop fire: it spreads there as into an empty place and burns the soot away */
    @WrapOperation(method = "getIgniteOdds(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)I", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelReader;isEmptyBlock(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean immersiveNature$spreadOverSoot(LevelReader level, BlockPos pos, Operation<Boolean> original) {
        return original.call(level, pos) || com.immersive_nature.events.FireEvents.isFreeForFire(level.getBlockState(pos));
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

    /** what fire burns away leaves charred wood or ash */
    @WrapOperation(method = "tryCatchFire", remap = false, require = 0,
            at = @At(value = "INVOKE", remap = true,
                    target = "Lnet/minecraft/world/level/Level;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean immersiveNature$leaveCharredWood(Level level, BlockPos pos, boolean moving, Operation<Boolean> remove, @Local BlockState burnt) {
        BlockState left = level instanceof ServerLevel server ? com.immersive_nature.events.ModEvents.leftByFire(server, pos, burnt) : null;
        return left != null ? level.setBlockAndUpdate(pos, left) : remove.call(level, pos, moving);
    }
}
