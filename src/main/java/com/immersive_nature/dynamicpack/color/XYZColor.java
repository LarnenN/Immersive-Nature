// Ported from Moonlight Lib by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
package com.immersive_nature.dynamicpack.color;

public class XYZColor extends BaseColor<XYZColor> {

    public XYZColor(float x, float y, float z, float a) {
        super(x, y, z, a);
    }

    public float x() {
        return v0;
    }

    public float y() {
        return v1;
    }

    public float z() {
        return v2;
    }

    public float alpha() {
        return v3;
    }

    @Override
    public RGBColor asRGB() {
        return ColorSpaces.XYZtoRGB(this);
    }

    @Override
    public XYZColor asXYZ() {
        return this;
    }
}
