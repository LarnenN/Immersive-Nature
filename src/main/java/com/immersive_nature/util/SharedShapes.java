package com.immersive_nature.util;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Immersive Nature: one copy of each block shape. Many of our blocks (snowy walls and fences, stairs and slabs with
 * snow or sand on them...) make a new shape object for every state, even where the shape is the same. When a state is
 * set up, the game cuts its occlusion shape into 6 face slices and keeps them, so every copy also cost 6 slices: about
 * 20-30 MB in all. Shapes are only read, never changed, so states with the same shape can share one object.
 */
public final class SharedShapes {
    private static final Map<List<AABB>, VoxelShape> SHAPES = new HashMap<>();

    private SharedShapes() {
    }

    private static final Map<List<VoxelShape>, VoxelShape[]> FACES = new HashMap<>();
    private static final Map<Long, boolean[]> STURDY = new HashMap<>();

    /** The shared copy of a state's 6 face shapes (the shapes themselves are shared already, so they compare by identity). */
    public static synchronized VoxelShape[] shareFaces(VoxelShape[] faces) {
        for (VoxelShape face : faces) if (face == null) return faces;
        return FACES.computeIfAbsent(List.of(faces), k -> faces);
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
