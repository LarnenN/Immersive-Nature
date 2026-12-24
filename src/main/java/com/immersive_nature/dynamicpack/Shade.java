package com.immersive_nature.dynamicpack;

import net.minecraft.util.Mth;

import java.util.List;

/**
 * A color as the eye sees it (CIELAB): how light it is and where it lies between green and red and between blue and
 * yellow. Colors mixed, compared or darkened this way look natural, unlike with plain red, green and blue. As a number a
 * color is 0xAABBGGRR, like the pixels of a NativeImage.
 *
 * @param light  0 black to 1 white
 * @param red    below 0 green, above 0 red
 * @param yellow below 0 blue, above 0 yellow
 * @param alpha  0 to 1
 */
public record Shade(float light, float red, float yellow, float alpha) {

    // daylight as the standard's X and Z (its Y is 1)
    private static final float WHITE_X = 95.047f / 100f, WHITE_Z = 108.883f / 100f;

    public static Shade of(int color) {
        return of((color & 255) / 255f, (color >> 8 & 255) / 255f, (color >> 16 & 255) / 255f, (color >>> 24) / 255f);
    }

    private static Shade of(float r, float g, float b, float alpha) {
        double red = linear(r), green = linear(g), blue = linear(b);
        float x = root((float) (0.4124f * red + 0.3576f * green + 0.1805f * blue) / WHITE_X);
        float y = root((float) (0.2126f * red + 0.7152f * green + 0.0722f * blue));
        float z = root((float) (0.0193f * red + 0.1192f * green + 0.9505f * blue) / WHITE_Z);
        return new Shade((116 * y - 16) / 100, 500 * (x - y) / 255, 200 * (y - z) / 255, alpha);
    }

    public int toInt() {
        float[] rgb = rgb();
        return (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | (int) (rgb[2] * 255) << 16 | (int) (rgb[1] * 255) << 8 | (int) (rgb[0] * 255);
    }

    /** This color with a part of another one in it: 0 none, 1 only the other one. */
    public Shade mix(Shade other, float part) {
        float rest = 1 - part;
        return new Shade(light * rest + other.light * part, red * rest + other.red * part,
                yellow * rest + other.yellow * part, alpha * rest + other.alpha * part);
    }

    /** How different two colors look: 0.01 is hardly seen. */
    float distance(Shade other) {
        float l = light - other.light, r = red - other.red, y = yellow - other.yellow;
        return (float) Math.sqrt(l * l + r * r + y * y);
    }

    static Shade average(List<Shade> shades) {
        float l = 0, r = 0, y = 0, a = 0, n = shades.size();
        for (Shade shade : shades) {
            l += shade.light;
            r += shade.red;
            y += shade.yellow;
            a += shade.alpha;
        }
        return new Shade(l / n, r / n, y / n, a / n);
    }

    /** The nearest color a screen can show. */
    Shade shown() {
        float[] rgb = rgb();
        return of(rgb[0], rgb[1], rgb[2], Mth.clamp(alpha, 0, 1));
    }

    private float[] rgb() {
        float y = (light * 100 + 16) / 116, x = red * 255 / 500 + y, z = y - yellow * 255 / 200;
        x = (float) (cube(x) * WHITE_X);
        y = (float) cube(y);
        z = (float) (cube(z) * WHITE_Z);
        return new float[]{screen(3.2406f * x - 1.5372f * y - 0.4986f * z),
                screen(-0.9689f * x + 1.8758f * y + 0.0415f * z),
                screen(0.0557f * x - 0.2040f * y + 1.0570f * z)};
    }

    // screens show dark colors with more steps than light ones (the curve of sRGB) ...

    private static double linear(float c) {
        return c > 0.04045f ? Math.pow((c + 0.055f) / 1.055f, 2.4f) : c / 12.92f;
    }

    private static float screen(float c) {
        return Mth.clamp(c > 0.0031308f ? (float) (1.055f * Math.pow(c, 1 / 2.4f) - 0.055f) : 12.92f * c, 0, 1);
    }

    // ... and the eye does so too (the curve of CIELAB)

    private static float root(float v) {
        return v > 0.008856f ? (float) Math.cbrt(v) : 7.787f * v + 16f / 116f;
    }

    private static double cube(float v) {
        float cube = v * v * v;
        return cube > 0.008856f ? cube : (v - 16f / 116f) / 7.787;
    }
}
