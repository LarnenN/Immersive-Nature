package com.immersive_nature.mixin.block;

import com.immersive_nature.blocks.stone.Cracks;
import com.immersive_nature.blocks.stone.Stone;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.snow.block.WaterLoggableSnowVariant;
import com.immersive_nature.util.RandomTicks;
import com.immersive_nature.util.WeatherAgents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import com.immersive_nature.blocks.campfire.CampfireFuel;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.TorchBlock;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin implements WeatherAgents.Known, RandomTicks.Weighed {

    // cracking next to air
    @Shadow
    @Final
    @Mutable
    private boolean isRandomlyTicking;

    @Shadow
    @Final
    @Mutable
    private int lightEmission;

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

    /**
     * Blocks that tick randomly only for our growths: fire sources (torches, campfires, furnaces, candles) set blocks
     * around them on fire, leaves fall, cobwebs appear next to planks. Minecraft passes over a chunk section (16 blocks
     * high) without a single ticking block: in a wooden attic or a treetop alone in its section nothing ever happened.
     * Their own random tick, which they never had, is skipped.
     */
    @Unique
    private boolean immersiveNature$onlyGrows;

    /** Whether this block makes stones next to it weather (WeatherAgents). */
    @Unique
    private byte immersiveNature$weatherAgent;

    @Override
    public byte immersiveNature$weatherAgent() {
        return immersiveNature$weatherAgent;
    }

    @Override
    public void immersiveNature$weatherAgent(byte answer) {
        immersiveNature$weatherAgent = answer;
    }

    /** What a random tick does to this block (RandomTicks). */
    @Unique
    private long immersiveNature$weight;

    @Override
    public long immersiveNature$weight() {
        return immersiveNature$weight;
    }

    @Override
    public void immersiveNature$weight(long weight) {
        immersiveNature$weight = weight;
    }

    @Inject(method = "initCache", at = @At("TAIL"))
    private void immersiveNature$airCrackTicks(CallbackInfo ci) {
        immersiveNature$airCracks = getBlock() instanceof Stone stone && stone.kind().cracks();
        immersiveNature$onlyAirCracks = immersiveNature$airCracks && !isRandomlyTicking;
        if (immersiveNature$airCracks) isRandomlyTicking = true;

        Block block = getBlock();
        boolean fireSource = (block instanceof TorchBlock && !(block instanceof RedstoneTorchBlock))
                || block instanceof CampfireBlock || block instanceof AbstractFurnaceBlock || block instanceof CandleBlock;
        // (the tags are there when a world loads: initCache runs again then)
        boolean grows = fireSource || block instanceof LeavesBlock || asState().is(ModTags.TICKS_FOR_GROWTHS);
        immersiveNature$onlyGrows = grows && !isRandomlyTicking;
        if (grows) isRandomlyTicking = true;
    }

    /** Campfire fuel: a lit campfire running out of fuel gets darker. Once per state: initCache runs again on every /reload. */
    @Inject(method = "<init>", at = @At("TAIL"))
    private void immersiveNature$campfireLight(CallbackInfo ci) {
        if (getBlock() instanceof CampfireBlock) {
            BlockState state = asState();
            if (state.hasProperty(CampfireFuel.FLAME) && state.getValue(CampfireBlock.LIT)) {
                lightEmission = CampfireFuel.lightFor(lightEmission, state.getValue(CampfireFuel.FLAME));
            }
        }
    }

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$airCrack(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (immersiveNature$onlyGrows) {
            ci.cancel();
            return;
        }
        if (!immersiveNature$airCracks) return;
        Cracks.nextToAir(asState(), level, pos, random);
        if (immersiveNature$onlyAirCracks) ci.cancel();
    }

    // snow: snow-covered blocks break as fast as the block inside
    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void srm_getDestroySpeed(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        BlockState blockState = asState();
        if (blockState.getBlock() instanceof WaterLoggableSnowVariant snowVariant) {
            cir.setReturnValue(snowVariant.getRaw(blockState, level, pos).getDestroySpeed(level, pos));
        }
    }
}
