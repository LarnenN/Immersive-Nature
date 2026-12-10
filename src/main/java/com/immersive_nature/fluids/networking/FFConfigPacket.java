// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.fluids.networking;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent.Context;
import com.immersive_nature.fluids.FlowingFluids;
import com.immersive_nature.fluids.config.FFConfig;

/** The water and lava settings of the server, sent to each player who joins (channel: ModNetwork). */
public class FFConfigPacket extends FFConfig {
   private transient boolean is_valid;

   public FFConfigPacket() {
   }

   public FFConfigPacket(FriendlyByteBuf buffer) {
      super(buffer);
   }

   public static FFConfigPacket decoder(FriendlyByteBuf buffer) {
      FFConfigPacket packet;
      if (FMLEnvironment.dist == Dist.CLIENT) {
         try {
            FlowingFluids.info("- Server Config packet received");
            packet = new FFConfigPacket(buffer);
            packet.is_valid = true;
         } catch (Exception var3) {
            FlowingFluids.error("- Server Config packet decoding failed because:\n" + var3);
            var3.printStackTrace();
            packet = new FFConfigPacket();
            packet.is_valid = false;
         }
      } else {
         packet = new FFConfigPacket(buffer);
         packet.is_valid = false;
      }

      return packet;
   }

   public void messageConsumer(Supplier<Context> ctx) {
      if (this.is_valid) {
         FlowingFluids.config = this;
         FlowingFluids.info("- Server Config data received and synced");
         ctx.get().setPacketHandled(true);
      } else {
         FlowingFluids.error("- Server Config data received and failed to sync");
         throw new RuntimeException("[Flowing Fluids] - Server Config data received and failed to sync");
      }
   }

   public void encoder(FriendlyByteBuf buffer) {
      FlowingFluids.config.encodeToByteBuffer(buffer);
   }
}
