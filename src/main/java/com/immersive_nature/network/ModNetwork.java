package com.immersive_nature.network;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** The one network channel of Immersive Nature: everything the server sends to the players. */
public final class ModNetwork {

    private static final String VERSION = "2";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ImmersiveNature.res("main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private ModNetwork() {
    }

    public static void init() {
        int id = 0;
        // effects (particles and sound): leaves falling apart, snow landing, falling snow melting in lava
        CHANNEL.messageBuilder(EffectPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(EffectPacket::write)
                .decoder(EffectPacket::read)
                .consumerMainThread((msg, ctx) -> ClientPacketHandlers.effect(msg))
                .add();
        // the common config file of the server, for the players
        CHANNEL.messageBuilder(com.immersive_nature.configs.ConfigFile.SyncConfigPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(com.immersive_nature.configs.ConfigFile.SyncConfigPacket::write)
                .decoder(com.immersive_nature.configs.ConfigFile.SyncConfigPacket::read)
                .consumerMainThread((msg, ctx) -> msg.handle())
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
