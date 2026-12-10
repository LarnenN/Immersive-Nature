package com.immersive_nature.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

/** Effects the server asks the players to show: for now leaves falling apart (particles and sound). */
public record SendCustomParticlesPacket(EventType type, BlockPos pos, int extraData) {

    public static SendCustomParticlesPacket read(FriendlyByteBuf buf) {
        return new SendCustomParticlesPacket(EventType.values()[buf.readByte()], buf.readBlockPos(), buf.readInt());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeByte(type.ordinal());
        buf.writeBlockPos(pos);
        buf.writeInt(extraData);
    }

    public enum EventType {
        DECAY_LEAVES
    }
}
