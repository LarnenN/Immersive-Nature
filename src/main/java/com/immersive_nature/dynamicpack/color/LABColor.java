// Ported from Moonlight Lib by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
package com.immersive_nature.dynamicpack.color;

public class LABColor extends BaseColor<LABColor> {

    public LABColor(float l, float a, float b, float alpha) {
        super(l, a, b, alpha);
        //LAB can have a,b negative getValues
    }

    //same as HCL chroma
    public float luminance() {
        return v0;
    }

    public float a() {
        return v1;
    }

    public float b() {
        return v2;
    }

    public float alpha() {
        return v3;
    }

    public static LABColor averageColors(LABColor... colors) {
        float size = colors.length;
        float r = 0, g = 0, b = 0, a = 0;
        for (LABColor c : colors) {
            r += c.luminance();
            g += c.a();
            b += c.b();
            a += c.alpha();
        }
        return new LABColor(r / size, g / size, b / size, a / size);
    }

    @Override
    public LABColor asLAB() {
        return this;
    }

    @Override
    public RGBColor asRGB() {
        return ColorSpaces.XYZtoRGB(ColorSpaces.LABtoXYZ(this));
    }

    /** a mix of two colors, bias = how much of the second one */
    public LABColor mixWith(LABColor color, float bias) {
        float i = 1 - bias;
        float r = this.luminance() * i + color.luminance() * bias;
        float g = this.a() * i + color.a() * bias;
        float b = this.b() * i + color.b() * bias;
        float a = this.alpha() * i + color.alpha() * bias;

        return new LABColor(r, g, b, a);
    }
}
