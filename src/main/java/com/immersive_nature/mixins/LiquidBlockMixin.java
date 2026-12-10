package com.immersive_nature.mixins;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.immersive_nature.erosion.Tasks;
import com.immersive_nature.erosion.WaterSoaking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;

@Mixin(LiquidBlock.class)
public abstract class LiquidBlockMixin extends Block implements BucketPickup {

    protected LiquidBlockMixin(Properties settings) {
        super(settings);
    }

    // Fluid generators (basalt, tuff, granite...) run in Forge's fluid interaction check, FluidInteractionRegistryMixin:
    // Forge never calls LiquidBlock#shouldSpreadLiquid, so they are not hooked here.

    // Water Erosion: water blocks receive random ticks that erode the terrain around them
    @Inject(method = "isRandomlyTicking", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$waterTicks(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state.getBlock() == Blocks.WATER) cir.setReturnValue(true);
    }

    @Inject(method = "randomTick", at = @At("HEAD"))
    private void immersiveNature$erode(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (state.getBlock() == Blocks.WATER) {
            long t = com.immersive_nature.util.Stats.start();
            Tasks.INSTANCE.run(level, state, pos, random);
            BlockState now = com.immersive_nature.util.TickingChunk.state(level, pos);
            if (now.getBlock() == Blocks.WATER) WaterSoaking.tick(now, level, pos, random);
            com.immersive_nature.util.Stats.end(com.immersive_nature.util.Stats.Part.EROSION, t);
        }
    }

}
