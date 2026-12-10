package com.immersive_nature.network;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.fluids.networking.FFConfigPacket;
import com.immersive_nature.snow.network.SLavaSmokeEffectPacket;
import com.immersive_nature.snow.network.SSnowLandEffectPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** The one network channel of Immersive Nature: everything the server sends to the players. */
public final class ModNetwork {

    private static final String VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ImmersiveNature.res("main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private ModNetwork() {
    }

    public static void init() {
        int id = 0;
        // leaves falling apart: particles and sound
        CHANNEL.messageBuilder(SendCustomParticlesPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SendCustomParticlesPacket::write)
                .decoder(SendCustomParticlesPacket::read)
                .consumerMainThread((msg, ctx) -> ClientPacketHandlers.customParticles(msg))
                .add();
        // snow landing: snowflakes and sound
        CHANNEL.messageBuilder(SSnowLandEffectPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SSnowLandEffectPacket::write)
                .decoder(SSnowLandEffectPacket::read)
                .consumerMainThread((msg, ctx) -> ClientPacketHandlers.snowLand(msg))
                .add();
        // falling snow melting in lava: smoke and sound
        CHANNEL.messageBuilder(SLavaSmokeEffectPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SLavaSmokeEffectPacket::write)
                .decoder(SLavaSmokeEffectPacket::read)
                .consumerMainThread((msg, ctx) -> ClientPacketHandlers.lavaSmoke(msg))
                .add();
        // the common config file of the server, for the players
        CHANNEL.messageBuilder(com.immersive_nature.configs.ConfigFile.SyncConfigPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(com.immersive_nature.configs.ConfigFile.SyncConfigPacket::write)
                .decoder(com.immersive_nature.configs.ConfigFile.SyncConfigPacket::read)
                .consumerMainThread((msg, ctx) -> msg.handle())
                .add();
        // the water and lava settings of the server, for the players
        CHANNEL.messageBuilder(FFConfigPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FFConfigPacket::encoder)
                .decoder(FFConfigPacket::decoder)
                .consumerNetworkThread(FFConfigPacket::messageConsumer)
                .add();
    }

    /** to every player in this level within radius blocks of pos */
    public static void sendAround(Level level, BlockPos pos, double radius, Object message) {
        if (level.isClientSide) return;
        CHANNEL.send(PacketDistributor.NEAR.with(() ->
                new PacketDistributor.TargetPoint(pos.getX(), pos.getY(), pos.getZ(), radius, level.dimension())), message);
    }

    public static void sendTo(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
