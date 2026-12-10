package com.immersive_nature.snow.network;

import com.immersive_nature.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;

/** Falling snow melting in lava: the players around see smoke and hear it (handled in ClientPacketHandlers). */
public record SLavaSmokeEffectPacket(BlockPos pos) {

	public static SLavaSmokeEffectPacket read(FriendlyByteBuf buf) {
		return new SLavaSmokeEffectPacket(buf.readBlockPos());
	}

	public void write(FriendlyByteBuf buf) {
		buf.writeBlockPos(pos);
	}

	public static void send(ServerLevel serverLevel, BlockPos pos) {
		ModNetwork.sendAround(serverLevel, pos, 16, new SLavaSmokeEffectPacket(pos));
	}
}
