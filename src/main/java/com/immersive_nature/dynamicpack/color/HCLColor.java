// Ported from Moonlight Lib by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
package com.immersive_nature.dynamicpack.color;

//Polar LAB
public class HCLColor extends BaseColor<HCLColor> {

    public HCLColor(float h, float c, float l, float a) {
        super(h, c, l, a);
    }

    public float hue() {
        return v0;
    }

    public float chroma() {
        return v1;
    }

    public float luminance() {
        return v2;
    }

    public float alpha() {
        return v3;
    }

    @Override
    public RGBColor asRGB() {
        return ColorSpaces.HCLtoLAB(this).asRGB();
    }

    @Override
    public HCLColor asHCL() {
        return this;
    }
}
