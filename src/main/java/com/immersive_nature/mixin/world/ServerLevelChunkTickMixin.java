// The snow weather part is from Snow! Real Magic by Snownee (https://github.com/Snownee/SnowRealMagic); modified for Immersive Nature.
package com.immersive_nature.mixin.world;

import com.immersive_nature.data.block_growths.BlockGrowthHandler;
import com.immersive_nature.snow.SnowRules;
import com.immersive_nature.util.RandomPicks;
import com.immersive_nature.util.Stats;
import com.immersive_nature.util.TickingChunk;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

/**
 * Everything Immersive Nature does in a chunk's tick (ServerLevel.tickChunk), in one place and in this order:
 * <ol>
 *     <li>start: remember the chunk (TickingChunk);</li>
 *     <li>where vanilla picks a column for snow and ice: the snow weather (Snow! Real Magic);</li>
 *     <li>where it goes through the sections: the picks of blocks for random ticks (RandomPicks);</li>
 *     <li>after each block's own random tick: block growths (moss, cracks, rust...);</li>
 *     <li>end: the growths of the topmost blocks under the sky, then forget the chunk.</li>
 * </ol>
 * Does not extend Level: javac would add a synthetic getChunk bridge to this class, and Mixin compares such a bridge
 * with the one in ServerLevel instruction by instruction, which fails in production when the debug info differs.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelChunkTickMixin implements TickingChunk.Holder {

    /** The chunk whose random ticks run right now (see TickingChunk), null outside of tickChunk. */
    @Unique
    private LevelChunk immersiveNature$tickingChunk;

    @Override
    public LevelChunk immersiveNature$tickingChunk() {
        return this.immersiveNature$tickingChunk;
    }

    /** The level's biome lookup, reading the biomes inside the ticked chunk from that chunk (see TickingChunk.biome). */
    @Unique
    private BiomeManager immersiveNature$tickBiomes;

    @Override
    public BiomeManager immersiveNature$tickBiomes() {
        BiomeManager biomes = this.immersiveNature$tickBiomes;
        if (biomes == null) {
            ServerLevel level = (ServerLevel) (Object) this;
            biomes = level.getBiomeManager().withDifferentSource((x, y, z) -> {
                LevelChunk chunk = this.immersiveNature$tickingChunk;
                if (chunk != null && QuartPos.toSection(x) == chunk.getPos().x && QuartPos.toSection(z) == chunk.getPos().z) {
                    return chunk.getNoiseBiome(x, y, z);
                }
                return level.getNoiseBiome(x, y, z);
            });
            this.immersiveNature$tickBiomes = biomes;
        }
        return biomes;
    }

    /** The thread ticking the chunk (the server thread). */
    @Unique
    private Thread immersiveNature$tickThread;

    @Override
    public boolean immersiveNature$onTickThread() {
        return Thread.currentThread() == this.immersiveNature$tickThread;
    }

    @Inject(method = "tickChunk", at = @At("HEAD"))
    private void immersiveNature$chunkTickStart(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        this.immersiveNature$chunkTickStart = Stats.start();
        this.immersiveNature$tickingChunk = chunk;
        this.immersiveNature$tickThread = Thread.currentThread();
    }

    /** When this chunk tick started, for /immersive stats (0 when not measuring). */
    @Unique
    private long immersiveNature$chunkTickStart;
    @Unique
    private long immersiveNature$randomTickStart;

    // /immersive stats: the time of each block's and each fluid's own random tick (vanilla's included)
    @Inject(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;randomTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"))
    private void immersiveNature$blockRandomTickStart(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        this.immersiveNature$randomTickStart = Stats.start();
    }

    @Inject(method = "tickChunk", at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/world/level/block/state/BlockState;randomTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"))
    private void immersiveNature$blockRandomTickEnd(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        Stats.end(Stats.Part.BLOCK_RANDOM_TICKS, this.immersiveNature$randomTickStart);
    }

    @Inject(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;randomTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"))
    private void immersiveNature$fluidRandomTickStart(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        this.immersiveNature$randomTickStart = Stats.start();
    }

    @Inject(method = "tickChunk", at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/world/level/material/FluidState;randomTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"))
    private void immersiveNature$fluidRandomTickEnd(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        Stats.end(Stats.Part.FLUID_RANDOM_TICKS, this.immersiveNature$randomTickStart);
    }

    /** Vanilla's snow and ice step is replaced: we don't inject into its body because the chance is ours to choose. */
    @Inject(method = "tickChunk",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"),
            slice = @Slice(
                    from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/horse/SkeletonHorse;setTrap(Z)V"),
                    to = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z")))
    private void immersiveNature$snowWeather(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (!SnowRules.hasTurn(level, chunk.getPos())) return;
        long t = Stats.start();
        com.immersive_nature.snow.memory.SnowMemory.onLiveChunk(level, chunk);
        SnowRules.weatherTick(level, chunk);
        Stats.end(Stats.Part.SNOW_WEATHER, t);
    }

    /** Snow memory: ice made by vanilla freezing is remembered, so the warm season can melt it again. */
    @WrapOperation(method = "tickChunk",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean immersiveNature$trackIce(net.minecraft.world.level.biome.Biome biome, net.minecraft.world.level.LevelReader level, BlockPos pos,
                                             Operation<Boolean> original) {
        boolean freeze = original.call(biome, level, pos);
        // oceans and rivers keep only a rim of ice along their shores, instead of the ice creeping over them
        if (freeze && !com.immersive_nature.seasons.Climate.mayFreezeHere(level, pos, TickingChunk.biome(level, pos))) {
            freeze = false;
        }
        if (freeze) {
            com.immersive_nature.snow.memory.SnowMemory.trackIce((ServerLevel) (Object) this, pos);
        }
        return freeze;
    }

    /** Random ticks go only to blocks that do something with them (see RandomTicks). */
    @Unique
    private final RandomPicks immersiveNature$picks = new RandomPicks();
    /** The block of the section that is picked now, -1 = none. */
    @Unique
    private int immersiveNature$picked;
    @Unique
    private static final LevelChunkSection[] immersiveNature$NOTHING_PICKED = {};

    @Override
    public float immersiveNature$growthRoll() {
        return this.immersiveNature$picks.growthRoll();
    }

    @WrapOperation(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;getSections()[Lnet/minecraft/world/level/chunk/LevelChunkSection;"))
    private LevelChunkSection[] immersiveNature$pick(LevelChunk chunk, Operation<LevelChunkSection[]> original, @Local(argsOnly = true) int randomTickSpeed) {
        return this.immersiveNature$picks.pick((ServerLevel) (Object) this, chunk, randomTickSpeed) ? original.call(chunk) : immersiveNature$NOTHING_PICKED;
    }

    @WrapOperation(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;isRandomlyTicking()Z"))
    private boolean immersiveNature$pickedInSection(LevelChunkSection section, Operation<Boolean> original) {
        return this.immersiveNature$picks.nextSection();
    }

    @WrapOperation(method = "tickChunk",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getBlockRandomPos(IIII)Lnet/minecraft/core/BlockPos;"),
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;isRandomlyTicking()Z")))
    private BlockPos immersiveNature$pickedPos(ServerLevel level, int x, int y, int z, int mask, Operation<BlockPos> original) {
        int picked = this.immersiveNature$picked = this.immersiveNature$picks.next();
        return picked < 0 ? original.call(level, x, y, z, mask) : new BlockPos(x + (picked & 15), y + (picked >> 8), z + (picked >> 4 & 15));
    }

    @WrapOperation(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState immersiveNature$pickedState(LevelChunkSection section, int x, int y, int z, Operation<BlockState> original) {
        return this.immersiveNature$picked < 0 ? Blocks.AIR.defaultBlockState() : original.call(section, x, y, z);
    }

    @Inject(method = "tickChunk",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;"),
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=randomTick")),
            locals = LocalCapture.CAPTURE_FAILHARD)
    private void immersiveNature$blockGrowths(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci, ChunkPos chunkPos,
                                              boolean bl, int i, int j, ProfilerFiller profilerFiller, LevelChunkSection[] levelChunkSections, int m, LevelChunkSection levelChunkSection, int k, int n, int l, BlockPos blockPos3, BlockState blockState4) {
        // the block's own random tick (just before) may have changed it, so read it again; a block that does not
        // tick randomly can't have changed, and most picked blocks are like that (stone, dirt, air)
        BlockState newState = blockState4.isRandomlyTicking()
                ? levelChunkSection.getBlockState(blockPos3.getX() - i, blockPos3.getY() - n, blockPos3.getZ() - j)
                : blockState4;
        long t = Stats.start();
        BlockGrowthHandler.onRandomTick((ServerLevel) (Object) this, blockPos3, newState);
        Stats.end(Stats.Part.GROWTHS, t);
    }

    @Inject(method = "tickChunk", at = @At("RETURN"))
    private void immersiveNature$chunkTickEnd(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        var p = level.getProfiler();
        p.push("ImmersiveNatureExtraRandomTicks");
        long t = Stats.start();
        BlockGrowthHandler.performSkyAccessTick(level, chunk, randomTickSpeed);
        Stats.end(Stats.Part.SKY_GROWTHS, t);
        p.pop();
        this.immersiveNature$tickingChunk = null;
        this.immersiveNature$tickThread = null;
        Stats.end(Stats.Part.CHUNK_RANDOM_TICKS, this.immersiveNature$chunkTickStart);
    }
}
