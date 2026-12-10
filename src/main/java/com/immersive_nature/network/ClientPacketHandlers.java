package com.immersive_nature.network;

import com.immersive_nature.configs.ClientConfigs;
import com.immersive_nature.snow.network.SLavaSmokeEffectPacket;
import com.immersive_nature.snow.network.SSnowLandEffectPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/** What the players' game does with the packets of {@link ModNetwork}. Client only. */
public final class ClientPacketHandlers {

    private static final RandomSource RANDOM = RandomSource.create();

    private ClientPacketHandlers() {
    }

    public static void customParticles(SendCustomParticlesPacket msg) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        ClientLevel level = (ClientLevel) player.level();
        BlockPos pos = msg.pos();
        if (msg.type() == SendCustomParticlesPacket.EventType.DECAY_LEAVES) {
            if (ClientConfigs.LEAF_DECAY_PARTICLES.get()) {
                BlockState state = Block.stateById(msg.extraData());
                var leafParticle = new BlockParticleOption(ParticleTypes.BLOCK, state);
                int color = Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0);

                for (int i = 0; i < 20; i++) {
                    double d = pos.getX() + level.random.nextDouble();
                    double e = pos.getY() - 0.05;
                    double f = pos.getZ() + level.random.nextDouble();
                    level.addParticle(leafParticle, d, e, f, 0.0, color, 0.0);
                }
            }

            if (ClientConfigs.LEAF_DECAY_SOUND.get()) {
                level.playSound(player, pos, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
        }
    }

    public static void snowLand(SSnowLandEffectPacket msg) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        BlockPos pos = msg.pos();
        double offsetY = msg.originLayers() / 8D;
        int times = msg.layers() * 10;
        for (int i = 0; i < times; ++i) {
            double d0 = RANDOM.nextGaussian() * 0.1D;
            double d1 = RANDOM.nextGaussian() * 0.02D;
            double d2 = RANDOM.nextGaussian() * 0.1D;
            level.addParticle(
                    ParticleTypes.SNOWFLAKE,
                    pos.getX() + RANDOM.nextFloat(),
                    pos.getY() + offsetY,
                    pos.getZ() + RANDOM.nextFloat(),
                    d0,
                    d1,
                    d2);
        }
        level.playLocalSound(
                pos,
                SoundType.SNOW.getPlaceSound(),
                SoundSource.BLOCKS,
                (SoundType.SNOW.getVolume() + 1) / 2F,
                SoundType.SNOW.getPitch() * 0.8F,
                false);
    }

    public static void lavaSmoke(SLavaSmokeEffectPacket msg) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        BlockPos pos = msg.pos();
        for (int i = 0; i < 10; ++i) {
            double d0 = RANDOM.nextGaussian() * 0.02D;
            double d1 = RANDOM.nextGaussian() * 0.02D;
            double d2 = RANDOM.nextGaussian() * 0.02D;
            level.addParticle(
                    ParticleTypes.SMOKE,
                    pos.getX() + RANDOM.nextFloat(),
                    pos.getY(),
                    pos.getZ() + RANDOM.nextFloat(),
                    d0,
                    d1,
                    d2);
        }
        level.playLocalSound(pos, SoundEvents.LAVA_AMBIENT, SoundSource.AMBIENT, 0.8F, 0.8F, false);
    }
}
