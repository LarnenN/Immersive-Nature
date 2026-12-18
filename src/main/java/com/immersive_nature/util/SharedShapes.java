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
