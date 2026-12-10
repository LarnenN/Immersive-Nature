// Ported from Moonlight Lib by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
package com.immersive_nature.dynamicpack.color;

public final class ColorSpaces {






    /**
     * getValues from https://en.wikipedia.org/wiki/SRGB#The_sRGB_transfer_function_.28.22gamma.22.29
     */
    public static XYZColor RGBtoXYZ(RGBColor color) {
        float red = color.red();
        float green = color.green();
        float blue = color.blue();

        double r = ((red > 0.04045f) ? Math.pow((red + 0.055f) / 1.055f, 2.4f) : (red / 12.92f));
        double g = ((green > 0.04045f) ? Math.pow((green + 0.055f) / 1.055f, 2.4f) : (green / 12.92f));
        double b = ((blue > 0.04045f) ? Math.pow((blue + 0.055f) / 1.055f, 2.4f) : (blue / 12.92f));


        float x = (float) (0.4124f * r + 0.3576f * g + 0.1805f * b);
        float y = (float) (0.2126f * r + 0.7152f * g + 0.0722f * b);
        float z = (float) (0.0193f * r + 0.1192f * g + 0.9505f * b);
        return new XYZColor(x, y, z, color.alpha());
    }

    public static RGBColor XYZtoRGB(XYZColor color) {
        float x = color.x();
        float y = color.y();
        float z = color.z();

        float r = 3.2406f * x - 1.5372f * y - 0.4986f * z;
        float g = -0.9689f * x + 1.8758f * y + 0.0415f * z;
        float b = 0.0557f * x - 0.2040f * y + 1.0570f * z;

        r = (r > 0.0031308f) ? (float) (1.055f * Math.pow(r, 1.f / 2.4f) - 0.055f) : (12.92f * r);
        g = (g > 0.0031308f) ? (float) (1.055f * Math.pow(g, 1.f / 2.4f) - 0.055f) : (12.92f * g);
        b = (b > 0.0031308f) ? (float) (1.055f * Math.pow(b, 1.f / 2.4f) - 0.055f) : (12.92f * b);
        return new RGBColor(r, g, b, color.alpha());
    }

    private static final float SCALE_X = 95.047f / 100f;
    private static final float SCALE_Y = 1.0f;
    private static final float SCALE_Z = 108.883f / 100f;
    private static final float SCALE_L = 100;
    private static final float SCALE_A = 255;
    private static final float SCALE_B = 255;

    public static LABColor XYZtoLAB(XYZColor color) {
        float x = color.x() / SCALE_X;
        float y = color.y() / SCALE_Y;
        float z = color.z() / SCALE_Z;

        x = (x > 0.008856f) ? (float) Math.cbrt(x) : ((7.787f * x) + 16.f / 116.f);
        y = (y > 0.008856f) ? (float) Math.cbrt(y) : ((7.787f * y) + 16.f / 116.f);
        z = (z > 0.008856f) ? (float) Math.cbrt(z) : ((7.787f * z) + 16.f / 116.f);

        float l = (116 * y) - 16;
        float a = 500 * (x - y);
        float b = 200 * (y - z);
        return new LABColor(l / SCALE_L, a / SCALE_A, b / SCALE_B, color.alpha());
    }

    public static XYZColor LABtoXYZ(LABColor color) {
        float y0 = (color.luminance() * SCALE_L + 16f) / 116f;
        float x0 = color.a() * SCALE_A / 500f + y0;
        float z0 = y0 - color.b() * SCALE_B / 200f;

        float x3 = x0 * x0 * x0;
        float x = (float) (((x3 > 0.008856f) ? x3 : ((x0 - 16.f / 116.f) / 7.787)) * SCALE_X);
        float y3 = y0 * y0 * y0;
        float y = (float) (((y3 > 0.008856f) ? y3 : ((y0 - 16.f / 116.f) / 7.787)) * SCALE_Y);
        float z3 = z0 * z0 * z0;
        float z = (float) (((z3 > 0.008856f) ? z3 : ((z0 - 16.f / 116.f) / 7.787)) * SCALE_Z);

        return new XYZColor(x, y, z, color.alpha());
    }

    /**
     * https://en.wikipedia.org/wiki/CIELAB_color_space#Cylindrical_model
     */
    public static HCLColor LABtoHCL(LABColor color) {
        float l = color.luminance();
        float a = color.a();
        float b = color.b();

        float c = (float) Math.sqrt((a * a) + (b * b));
        float h = (float) Math.atan2(b, a);

        h = (float) (h / (Math.PI * 2));
        while (h < 0) ++h;

        if (c < 0 || h < 0 || c > 1 || h > 1) {

            int aa = 1;
        }

        return new HCLColor(h, c, l, color.alpha());
    }

    public static LABColor HCLtoLAB(HCLColor color) {

        float h = color.hue();
        float c = color.chroma();
        float l = color.luminance();

        float a = (float) (c * Math.cos(h * Math.PI * 2));
        float b = (float) (c * Math.sin(h * Math.PI * 2));


        return new LABColor(l, a, b, color.alpha());
    }




}
