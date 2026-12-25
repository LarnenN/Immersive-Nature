package com.immersive_nature.blocks;

/** A block with water or lava inside that stays there: it flows nowhere, and nobody can take it out from outside (a bucket used on the water next to it, farmland). */
public interface KeepsFluid {
    /** How many levels are in it. */
    default int levelsInside() {
        return 8;
    }
}
