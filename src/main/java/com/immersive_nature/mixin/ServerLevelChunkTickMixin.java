// The Overgrowth part is ported from Overgrowth by ldtteam (https://github.com/ldtteam/Overgrowth), GPL-3.0, and the
// snow weather part from Snow! Real Magic by Snownee (https://github.com/Snownee/SnowRealMagic); modified for Immersive Nature.
package com.immersive_nature.mixin;

import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.data.block_growths.BlockGrowthHandler;
import com.immersive_nature.forge.overgrowth.Overgrowth;
import com.immersive_nature.forge.overgrowth.handlers.ITransformationHandler;
import com.immersive_nature.snow.WorldTickHandler;
import com.immersive_nature.snow.util.CommonProxy;
import com.immersive_nature.util.Stats;
import com.immersive_nature.util.TickingChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeManager;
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
 *     <li>start: remember the chunk (TickingChunk) and run Overgrowth's changes;</li>
 *     <li>where vanilla picks a column for snow and ice: the snow weather (Snow! Real Magic);</li>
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

    /** Overgrowth's moving random value for picking blocks. */
    @Unique
    private int immersiveNature$overgrowthRand = RandomSource.create().nextInt();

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

    @Inject(method = "tickChunk", at = @At("HEAD"))
    private void immersiveNature$chunkTickStart(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        this.immersiveNature$chunkTickStart = Stats.start();
        this.immersiveNature$tickingChunk = chunk;
        long t = Stats.start();
        this.immersiveNature$overgrowth(chunk, randomTickSpeed);
        Stats.end(Stats.Part.OVERGROWTH, t);
    }

    /** When this chunk tick started, for /immersive_nature stats (0 when not measuring). */
    @Unique
    private long immersiveNature$chunkTickStart;
    @Unique
    private long immersiveNature$randomTickStart;

    // /immersive_nature stats: the time of each block's and each fluid's own random tick (vanilla's included)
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
        long t = Stats.start();
        com.immersive_nature.snow.memory.SnowMemory.onLiveChunk(level, chunk);
        CommonProxy.weatherTick(level, () -> WorldTickHandler.tick(level, chunk));
        Stats.end(Stats.Part.SNOW_WEATHER, t);
    }

    /** Snow memory: ice made by vanilla freezing is remembered, so the warm season can melt it again. */
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "tickChunk",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean immersiveNature$trackIce(net.minecraft.world.level.biome.Biome biome, net.minecraft.world.level.LevelReader level, BlockPos pos,
                                             com.llamalad7.mixinextras.injector.wrapoperation.Operation<Boolean> original) {
        boolean freeze = original.call(biome, level, pos);
        if (freeze) {
            com.immersive_nature.snow.memory.SnowMemory.trackIce((ServerLevel) (Object) this, pos);
        }
        return freeze;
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
        Stats.end(Stats.Part.CHUNK_RANDOM_TICKS, this.immersiveNature$chunkTickStart);
    }

    // ---------------------------------------------------------------- Overgrowth

    @Unique
    private void immersiveNature$overgrowth(LevelChunk chunk, int k) {
        int configValue = CommonConfigs.OVERGROWTH_GLOBAL_SPEED.get();
        // 0 turns Overgrowth off (Random.nextInt(0) would throw and crash the server tick)
        if (configValue <= 0) return;
        final net.minecraft.world.level.Level level = chunk.getLevel();
        final long gameTime = level.getGameTime();
        final RandomSource random = level.getRandom();
        if (k <= 0 || gameTime != 0 && random.nextInt(configValue) != 1) {
            return;
        }

        LevelChunkSection[] chunkSections = chunk.getSections();
        for (int sectionId = 0; sectionId < chunkSections.length; sectionId++) {
            LevelChunkSection levelchunksection = chunkSections[sectionId];
            // no Overgrowth handler works on air, so skip sections that are only air (the sky)
            if (levelchunksection.hasOnlyAir()) continue;

            for (int times = 0; times < k; times++) {
                if (random.nextInt(configValue) == 1) {
                    final BlockPos randomPos = this.immersiveNature$overgrowthRandomPos();
                    // read once; read again only after a handler changed something
                    BlockState randomState = levelchunksection.getBlockState(randomPos.getX(), randomPos.getY(), randomPos.getZ());
                    for (ITransformationHandler handler : ITransformationHandler.HANDLERS) {
                        if (handler.transforms(randomState) && handler.ready(gameTime + times, chunk)) {
                            try {
                                handler.transformBlock(randomPos, chunk, sectionId, randomState);
                            } catch (final Exception ex) {
                                Overgrowth.LOGGER.warn("Oopsy", ex);
                            }
                            randomState = levelchunksection.getBlockState(randomPos.getX(), randomPos.getY(), randomPos.getZ());
                        }
                    }
                }
            }
        }
    }

    /** A pseudo-random block position inside a section, like vanilla's. */
    @Unique
    private BlockPos immersiveNature$overgrowthRandomPos() {
        this.immersiveNature$overgrowthRand = this.immersiveNature$overgrowthRand * 3 + 1013904223;
        int i = this.immersiveNature$overgrowthRand >> 2;
        return new BlockPos((i & 15), (i >> 16 & 15), (i >> 8 & 15));
    }
}
