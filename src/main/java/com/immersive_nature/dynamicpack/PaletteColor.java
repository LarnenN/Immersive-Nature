// Ported from Moonlight Lib by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
package com.immersive_nature.dynamicpack;

import com.immersive_nature.dynamicpack.color.BaseColor;
import com.immersive_nature.dynamicpack.color.HCLColor;
import com.immersive_nature.dynamicpack.color.LABColor;
import com.immersive_nature.dynamicpack.color.RGBColor;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/** A color of a texture palette, with how often it appears. Colors are ints in the ABGR order of NativeImage. */
public class PaletteColor implements Comparable<PaletteColor> {

    private final int value;
    private final RGBColor color;
    private final LABColor lab;
    private final HCLColor hcl;
    private int occurrence = 0;

    public PaletteColor(int color) {
        this(new RGBColor(color));
    }

    public PaletteColor(BaseColor<?> color) {
        var c = color.asRGB();
        if (c.alpha() == 0) this.color = new RGBColor(0);
        else this.color = c;
        this.lab = this.color.asLAB();
        this.value = this.color.toInt();
        this.hcl = lab.asHCL();
    }

    /** integer color value */
    public int value() {
        return value;
    }

    public RGBColor rgb() {
        return color;
    }

    public LABColor lab() {
        return lab;
    }

    public HCLColor hcl() {
        return hcl;
    }

    public float luminance() {
        return lab.luminance();
    }

    public float distanceTo(PaletteColor color) {
        return this.lab.distTo(color.lab);
    }

    @Override
    public int compareTo(@NotNull PaletteColor o) {
        return Float.compare(this.lab.luminance(), o.lab.luminance());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return value == ((PaletteColor) o).value;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    public int getOccurrence() {
        return occurrence;
    }

    public void setOccurrence(int occurrence) {
        this.occurrence = occurrence;
    }
}
