// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.fluids;

import com.immersive_nature.fluids.networking.ForgePacketHandler;

/** Fluids setup, called from ImmersiveNatureForge. */
public class FlowingFluidsInit {
   public FlowingFluidsInit() {
      ForgePacketHandler.init();
      FlowingFluids.start();
      // fluid settings are changed in game with /immersive_nature config (ConfigCommand)
      AutoPerformance.init();
   }
}
