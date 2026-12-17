package com.immersive_nature.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An effect the server asks the players around to show (particles and sound, handled in ClientPacketHandlers): what
 * happened, where, and one number for the details.
 */
public record EffectPacket(Type type, BlockPos pos, int data) {

    public enum Type {
        /** Leaves falling apart; data = the leaves' block state. */
        DECAY_LEAVES,
        /** Snow landing on snow; data = the layers it lands on (high byte) and the layers that land (low byte). */
        SNOW_LAND,
        /** Falling snow melting in lava; no data. */
        LAVA_SMOKE
    }

    public static EffectPacket read(FriendlyByteBuf buf) {
        return new EffectPacket(Type.values()[buf.readByte()], buf.readBlockPos(), buf.readInt());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeByte(type.ordinal());
        buf.writeBlockPos(pos);
        buf.writeInt(data);
    }

    public static void decayLeaves(Level level, BlockPos pos, BlockState leaves) {
        ModNetwork.sendAround(level, pos, 32, new EffectPacket(Type.DECAY_LEAVES, pos, Block.getId(leaves)));
    }

    public static void snowLand(Level level, BlockPos pos, int originLayers, int layers) {
        ModNetwork.sendAround(level, pos, 16, new EffectPacket(Type.SNOW_LAND, pos, (originLayers & 0xFF) << 8 | (layers & 0xFF)));
    }

    public static void lavaSmoke(Level level, BlockPos pos) {
        ModNetwork.sendAround(level, pos, 16, new EffectPacket(Type.LAVA_SMOKE, pos, 0));
    }
}
