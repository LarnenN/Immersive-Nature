// Ported from Moonlight Lib by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
// Only the parts the leaf pile and bark textures use; the arithmetic is kept as it was so the colors stay the same.
package com.immersive_nature.dynamicpack;

import com.immersive_nature.dynamicpack.color.HCLColor;
import com.immersive_nature.dynamicpack.color.LABColor;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

import java.util.*;

/** The colors of a texture, darkest first. */
public class Palette {

    public static final float BASE_TOLERANCE = 1 / 170f;
    private float tolerance = 0;
    private final ArrayList<PaletteColor> internal = new ArrayList<>();

    protected Palette(Collection<PaletteColor> colors) {
        this.internal.addAll(colors);
        this.sort();
    }

    protected Palette(Collection<PaletteColor> colors, float tolerance) {
        this.internal.addAll(colors);
        this.sort();
        this.updateTolerance(tolerance);
    }

    public boolean isEmpty() {
        return internal.isEmpty();
    }

    /** merges colors closer than the tolerance into their average */
    public void updateTolerance(float tolerance) {
        if (this.tolerance == tolerance) return;
        this.tolerance = tolerance;
        if (tolerance == 0) return;
        boolean recalculate;
        do {
            recalculate = false;
            for (int i = 1; i < this.size(); i++) {
                PaletteColor c0 = this.get(i - 1);
                PaletteColor c1 = this.get(i);
                if (c0.distanceTo(c1) <= tolerance) {
                    Palette tempPal = new Palette(List.of(c0, c1));
                    int after = i + 1;
                    while (after < this.size() && tempPal.calculateAverage().distanceTo(this.get(after)) <= tolerance) {
                        tempPal.addUnchecked(this.get(after));
                        after++;
                    }
                    tempPal.getValues().forEach(this.internal::remove);
                    this.addUnchecked(tempPal.calculateAverage());
                    recalculate = true;
                }
            }
        } while (recalculate);
    }

    public int size() {
        return internal.size();
    }

    public List<PaletteColor> getValues() {
        return internal;
    }

    private void sort() {
        Collections.sort(internal);
    }

    private void addUnchecked(PaletteColor color) {
        if (color.rgb().alpha() == 0) return;
        internal.add(color);
        this.sort();
    }

    public PaletteColor get(int index) {
        return internal.get(index);
    }

    public PaletteColor getDarkest() {
        return get(0);
    }

    public PaletteColor getLightest() {
        return get(internal.size() - 1);
    }

    public PaletteColor calculateAverage() {
        return new PaletteColor(LABColor.averageColors(this.getValues().stream().map(PaletteColor::lab).toArray(LABColor[]::new)));
    }

    public float getAverageLuminanceStep() {
        return this.getLuminanceSpan() / (this.size() - 1);
    }

    public float getLuminanceSpan() {
        return this.getLightest().luminance() - this.getDarkest().luminance();
    }

    /** adds a color darker than the darkest, continuing the steps of the palette */
    public PaletteColor increaseDown() {
        float averageDeltaLum = this.getAverageLuminanceStep();
        HCLColor darkest = this.getDarkest().hcl();
        HCLColor secondDarkest = this.get(1).hcl();
        var cc = getNextColor(-averageDeltaLum, darkest, secondDarkest);
        PaletteColor pl = new PaletteColor(cc);
        this.addUnchecked(pl);
        return pl;
    }

    private HCLColor getNextColor(float lumIncrease, HCLColor source, HCLColor previous) {
        float newLum = source.luminance() + lumIncrease;
        float h1 = source.hue();
        float c1 = source.chroma();
        float a1 = source.alpha();
        float h2 = previous.hue();
        float c2 = previous.chroma();
        float a2 = previous.alpha();
        float hueIncrease = (float) (-signedAngleDiff(h1 * Math.PI * 2, h2 * Math.PI * 2) / (Math.PI * 2.0));
        float newH = h1 + hueIncrease * 0.5f;
        while (newH < 0) ++newH;
        float newC = c1 + (c1 - c2);
        float newA = a1 + (a1 - a2);
        return new HCLColor(newH, newC, newLum, newA);
    }

    // kept exactly as Moonlight has it (x1 * y1 included), so the generated colors stay the same
    private static float signedAngleDiff(double to, double from) {
        float x1 = Mth.cos((float) to);
        float y1 = Mth.sin((float) to);
        float x2 = Mth.cos((float) from);
        float y2 = Mth.sin((float) from);
        return (float) Mth.atan2(x1 * y1 - y1 * x2, x1 * x2 + y1 * y2);
    }

    private static Palette merge(Palette... palettes) {
        if (palettes.length == 1) return new Palette(palettes[0].getValues());
        Map<Integer, PaletteColor> map = new HashMap<>();
        for (Palette p : palettes) {
            for (PaletteColor c : p.getValues()) {
                int color = c.value();
                if (map.containsKey(color)) {
                    map.get(color).setOccurrence(map.get(color).getOccurrence() + c.getOccurrence());
                } else map.put(color, c);
            }
        }
        if (map.values().isEmpty()) return new Palette(new ArrayList<>());
        return new Palette(map.values());
    }

    /** the colors of all frames of the texture, close colors merged */
    public static Palette fromImage(Texture image) {
        List<Palette> palettes = fromAnimatedImage(image);
        Palette palette = merge(palettes.toArray(new Palette[0]));
        palette.updateTolerance(BASE_TOLERANCE);
        if (palette.isEmpty()) {
            throw new RuntimeException("Palette from image " + image + " ended ub being empty");
        }
        return palette;
    }

    private static List<Palette> fromAnimatedImage(Texture texture) {
        List<Palette> palettes = new ArrayList<>();
        List<Map<Integer, PaletteColor>> paletteBuilders = new ArrayList<>();
        texture.forEachFramePixel((index, x, y) -> {
            if (paletteBuilders.size() <= index) {
                paletteBuilders.add(new HashMap<>());
            }
            var builder = paletteBuilders.get(index);
            int color = texture.getPixel(x, y);
            if (FastColor.ABGR32.alpha(color) != 0) {
                var paletteColor = builder.computeIfAbsent(color, p -> new PaletteColor(color));
                paletteColor.setOccurrence(paletteColor.getOccurrence() + 1);
            }
        });
        for (var p : paletteBuilders) {
            palettes.add(p.isEmpty() ? new Palette(new ArrayList<>()) : new Palette(p.values(), 0));
        }
        return palettes;
    }
}
