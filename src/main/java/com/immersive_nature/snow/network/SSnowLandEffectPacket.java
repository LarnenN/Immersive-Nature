package com.immersive_nature.snow.network;

import com.immersive_nature.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;

/** Snow landing on snow: the players around see snowflakes and hear it (handled in ClientPacketHandlers). */
public record SSnowLandEffectPacket(BlockPos pos, byte originLayers, byte layers) {

	public static SSnowLandEffectPacket read(FriendlyByteBuf buf) {
		return new SSnowLandEffectPacket(buf.readBlockPos(), buf.readByte(), buf.readByte());
	}

	public void write(FriendlyByteBuf buf) {
		buf.writeBlockPos(pos);
		buf.writeByte(originLayers);
		buf.writeByte(layers);
	}

	public static void send(Level level, BlockPos pos, int originLayers, int layers) {
		ModNetwork.sendAround(level, pos, 16, new SSnowLandEffectPacket(pos, (byte) originLayers, (byte) layers));
	}
}
