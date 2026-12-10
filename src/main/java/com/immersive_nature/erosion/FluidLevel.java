/*
 * Ported from Water Erosion by 13rac1 (https://github.com/13rac1/Minecraft-Water-Erosion)
 * Licensed under GPL-3.0. Modified for Immersive Nature: config moved into Immersive Nature's
 * common config and adapted to Flowing Fluids' finite water.
 */
package com.immersive_nature.erosion;

// https://minecraft.gamepedia.com/Water#Block_states
public class FluidLevel {
  // Water source block.
  public static final int SOURCE = 0;

  // The distance from a water source or falling water block.
  public static final int FLOW1 = 1;
  public static final int FLOW2 = 2;
  public static final int FLOW3 = 3;
  public static final int FLOW4 = 4;
  public static final int FLOW5 = 5;
  public static final int FLOW6 = 6;
  public static final int FLOW7 = 7;

  // Falling water.
  // This level is equal to the falling water above, and if it's non-falling,
  // equal to 8 plus the level of the non-falling water above it.
  public static final int FALLING0 = 8;
  public static final int FALLING1 = 9;
  public static final int FALLING2 = 10;
  public static final int FALLING3 = 11;
  public static final int FALLING4 = 12;
  public static final int FALLING5 = 13;
  public static final int FALLING6 = 14;
  public static final int FALLING7 = 15;
}
