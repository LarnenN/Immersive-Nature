package com.immersive_nature.dynamicpack;

import com.mojang.blaze3d.platform.NativeImage;

/** Draws the pictures of leaf piles and barks from the textures of leaves and logs. */
final class TreePictures {

    private TreePictures() {
    }

    /** The leaves of a thick pile: what was see-through becomes dark. */
    static void closeHoles(NativeImage leaves) {
        Shades shades = new Shades(leaves.getPixelsRGBA());
        if (shades.arePlain()) return; // only the holes show that these are leaves
        // the darkest color of the leaves; where there is much of it already, a darker one
        int dark = shades.darkestPixels() > 5 ? shades.darker() : shades.darkest();
        for (int x = 0; x < leaves.getWidth(); x++) {
            for (int y = 0; y < leaves.getHeight(); y++) {
                int color = leaves.getPixelRGBA(x, y);
                leaves.setPixelRGBA(x, y, color >>> 24 == 0 ? dark : color | 0xFF000000);
            }
        }
    }

    /** A bark: the log where the template is see-through, a dark edge around it, nothing where the template is white. A log with a smaller picture is repeated. */
    static NativeImage bark(NativeImage template, NativeImage log) {
        int edge = new Shades(log.getPixelsRGBA()).darker();
        NativeImage bark = new NativeImage(template.getWidth(), template.getHeight(), false);
        for (int x = 0; x < bark.getWidth(); x++) {
            for (int y = 0; y < bark.getHeight(); y++) {
                int color = template.getPixelRGBA(x, y);
                bark.setPixelRGBA(x, y, color == -1 ? 0 : color >>> 24 == 0 ? log.getPixelRGBA(x % log.getWidth(), y % log.getHeight()) : edge);
            }
        }
        return bark;
    }
}
