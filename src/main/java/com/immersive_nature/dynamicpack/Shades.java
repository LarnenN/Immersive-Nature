package com.immersive_nature.dynamicpack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The colors of a picture from dark to light. Colors that look the same are taken for one, their average. */
final class Shades {

    private static final float SAME = 1 / 170f;

    /**
     * @param color  the shade as a number
     * @param pixels how many pixels have it, 0 for an average of several colors
     */
    private record Spot(Shade shade, int color, int pixels) {
        static Spot of(Shade shade) {
            return new Spot(shade.shown(), shade.toInt(), 0);
        }
    }

    private final List<Spot> spots = new ArrayList<>();
    private final boolean plain;

    /** @param pixels the colors of all pixels, those of see-through ones do not count */
    Shades(int[] pixels) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (int color : pixels) {
            if (color >>> 24 != 0) counts.merge(color, 1, Integer::sum);
        }
        if (counts.isEmpty()) throw new IllegalArgumentException("a picture without a single visible pixel");
        plain = counts.size() == 1;
        counts.forEach((color, count) -> spots.add(new Spot(Shade.of(color), color, count)));
        sort();
        while (join()) sort();
    }

    private void sort() {
        spots.sort(Comparator.comparingDouble(spot -> spot.shade.light()));
    }

    /** One walk from dark to light that joins neighbours that look the same; true if there were any. */
    private boolean join() {
        boolean joined = false;
        for (int from = 0; from + 1 < spots.size(); from++) {
            if (spots.get(from).shade.distance(spots.get(from + 1).shade) > SAME) continue;
            int to = from + 2;
            Spot average = average(from, to);
            while (to < spots.size() && average.shade.distance(spots.get(to).shade) <= SAME) average = average(from, ++to);
            spots.subList(from, to).clear();
            spots.add(average);
            sort();
            joined = true;
        }
        return joined;
    }

    private Spot average(int from, int to) {
        return Spot.of(Shade.average(spots.subList(from, to).stream().map(Spot::shade).toList()));
    }

    /** All visible pixels have the same color. */
    boolean arePlain() {
        return plain;
    }

    int darkest() {
        return spots.get(0).color;
    }

    /** How many pixels have the darkest color. */
    int darkestPixels() {
        return spots.get(0).pixels;
    }

    /** A color darker than the darkest: it goes on from the second darkest over the darkest one step further. */
    int darker() {
        if (spots.size() < 2) return darkest();
        Shade first = spots.get(0).shade, second = spots.get(1).shade, last = spots.get(spots.size() - 1).shade;
        float light = first.light() - (last.light() - first.light()) / (spots.size() - 1);
        float strength = 2 * strength(first) - strength(second);
        // the hue turns on too, but only half as far, and red and green hardly at all
        double hue = hue(first), before = hue(second);
        hue -= Math.atan2(Math.sin(hue) * (Math.cos(hue) - Math.cos(before)), Math.cos(hue - before)) / 2;
        Spot darker = Spot.of(new Shade(light, (float) (strength * Math.cos(hue)), (float) (strength * Math.sin(hue)),
                2 * first.alpha() - second.alpha()));
        return darker.shade.light() < first.light() && darker.color >>> 24 != 0 ? darker.color : darkest();
    }

    private static double hue(Shade shade) {
        return Math.atan2(shade.yellow(), shade.red());
    }

    private static float strength(Shade shade) {
        return (float) Math.sqrt(shade.red() * shade.red() + shade.yellow() * shade.yellow());
    }
}
