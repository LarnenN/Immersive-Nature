// Ported from Moonlight Lib by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
package com.immersive_nature.dynamicpack.color;

import net.minecraft.util.Mth;

public class RGBColor extends BaseColor<RGBColor> {

    //color from packed int
    public RGBColor(int value) {
        this(getR(value) / 255f, getG(value) / 255f,
                getB(value) / 255f, getA(value) / 255f);
    }

    public RGBColor(float r, float g, float b, float a) {
        super(Mth.clamp(r, 0, 1), Mth.clamp(g, 0, 1),
                Mth.clamp(b, 0, 1), Mth.clamp(a, 0, 1));
    }

    public static int getA(int abgr) {
        return abgr >> 24 & 0xFF;
    }

    public static int getR(int abgr) {
        return abgr & 0xFF;
    }

    public static int getG(int agbgr) {
        return agbgr >> 8 & 0xFF;
    }

    public static int getB(int agbgr) {
        return agbgr >> 16 & 0xFF;
    }

    public static int combine(int alpha, int blue, int green, int red) {
        return (alpha & 255) << 24 | (blue & 255) << 16 | (green & 255) << 8 | (red & 255);
    }

    public float red() {
        return v0;
    }

    public float green() {
        return v1;
    }

    public float blue() {
        return v2;
    }

    public float alpha() {
        return v3;
    }

    @Override
    public RGBColor asRGB() {
        return this;
    }

    public int toInt() {
        return combine((int) (this.alpha() * 255), (int) (this.blue() * 255),
                (int) (this.green() * 255), (int) (this.red() * 255));
    }
}
