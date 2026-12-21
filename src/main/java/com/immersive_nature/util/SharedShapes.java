package com.immersive_nature.util;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Immersive Nature: one copy of each block shape. Many of our blocks (snowy walls and fences, stairs and slabs with
 * snow or sand on them...) make a new shape object for every state, even where the shape is the same. When a state is
 * set up, the game cuts its occlusion shape into 6 face slices and keeps them, so every state also costs 6 slices.
 * Shapes and slices are only read, never changed, so states with the same shape can share one shape and one set of
 * slices.
 */
public final class SharedShapes {
    private static final Map<List<AABB>, VoxelShape> SHAPES = new HashMap<>();

    private SharedShapes() {
    }

    // the face slices of each shared shape, worked out once. The game makes 6 new slices for every state it sets up
    // (also again on every /reload), so slices can't be matched by identity: they are matched by the shared shape they
    // were cut from. One entry per shared shape, so this doesn't grow when the game sets the states up again.
    private static final Map<VoxelShape, VoxelShape[]> FACES = new IdentityHashMap<>();
    private static final Map<Long, boolean[]> STURDY = new HashMap<>();
    // the shared occlusion shape of the state being set up on this thread, from getOcclusionShape to the end of the setup
    private static final ThreadLocal<VoxelShape> SETTING_UP = new ThreadLocal<>();

    /** Remembers the shared occlusion shape of the state being set up on this thread. */
    public static void settingUp(VoxelShape shared) {
        SETTING_UP.set(shared);
    }

    /** The 6 face slices of the state just set up: the ones of the first state with the same shared shape. */
    public static synchronized VoxelShape[] shareFaces(VoxelShape[] faces) {
        VoxelShape shared = SETTING_UP.get();
        SETTING_UP.remove();
        if (shared == null || faces == null) return faces;
        for (VoxelShape face : faces) if (face == null) return faces;
        return FACES.computeIfAbsent(shared, k -> faces);
    }

    /** Forgets the remembered shape when a state had no occlusion faces to share. */
    public static void doneSettingUp() {
        SETTING_UP.remove();
    }

    /** The shared copy of a state's sturdy sides (direction x support type). */
    public static synchronized boolean[] shareSturdy(boolean[] sturdy) {
        if (sturdy.length > 63) return sturdy;
        long bits = sturdy.length;
        for (int i = 0; i < sturdy.length; i++) if (sturdy[i]) bits |= 1L << (i + 6);
        return STURDY.computeIfAbsent(bits, k -> sturdy);
    }

    /** Our blocks only (the other mods and vanilla are left as they are). */
    public static boolean isOurs(Block block) {
        return block.getClass().getName().startsWith("com.immersive_nature.");
    }

    /** The shared copy of a shape with exactly the same boxes. */
    public static synchronized VoxelShape share(VoxelShape shape) {
        if (shape.isEmpty() || shape == Shapes.block()) return shape;
        return SHAPES.computeIfAbsent(List.copyOf(shape.toAabbs()), k -> shape);
    }
}
