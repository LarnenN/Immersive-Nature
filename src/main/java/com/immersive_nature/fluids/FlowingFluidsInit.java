// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.fluids;

/** Fluids setup, called from ImmersiveNatureForge. */
public class FlowingFluidsInit {
   public FlowingFluidsInit() {
      FlowingFluids.start();
      // fluid settings are changed in game with /immersive_nature config (ConfigCommand)
      AutoPerformance.init();
   }
}
