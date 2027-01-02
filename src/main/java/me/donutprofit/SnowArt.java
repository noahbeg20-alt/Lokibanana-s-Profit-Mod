package me.donutprofit;

/** Smooth snowflakes and everything else that falls, drawn pixel by pixel at exactly the size they're shown, so they stay crisp. */
final class SnowArt {
    /** kind 0: soft flake. 1: out of focus. 2: crystal. 3: a glow. 4: petal. 5: leaf. 6: hailstone. */
    static int[] pixels(int size, int kind) {
        int[] out = new int[size * size];
        double half = size / 2.0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double sum = 0;
                for (int s = 0; s < 16; s++) { // sixteen samples a pixel, for smooth edges
                    double px = (x + (s % 4 + 0.5) / 4 - half) / half, py = (y + (s / 4 + 0.5) / 4 - half) / half;
                    sum += cover(px, py, kind);
                }
                out[y * size + x] = (int) Math.round(255 * sum / 16) << 24 | 0xFFFFFF;
            }
        }
        return out;
    }

    private static double cover(double x, double y, int kind) {
        double r = Math.hypot(x, y);
        if (r >= 1) return 0;
        if (kind == 3) return Math.pow(1 - r, 2.2);
        if (kind == 4) { // rounded, with a nick out of the tip
            boolean in = x * x / 0.36 + y * y / 0.92 < 1 && !(y < -0.6 && Math.abs(x) < (-0.6 - y) * 0.8);
            return in ? 0.95 : 0;
        }
        if (kind == 5) { // pointed at both ends, with a stalk
            if (Math.abs(x) < 0.07 && y > 0.5) return 1;
            return Math.abs(x) < 0.62 * (1 - Math.pow(Math.abs(y + 0.1) / 0.82, 1.7)) ? (Math.abs(x) < 0.05 ? 0.65 : 1) : 0;
        }
        if (kind == 6) return Math.hypot(x + 0.3, y + 0.3) < 0.28 ? 1 : 0.6 + 0.3 * r;
        if (kind == 0) return r < 0.45 ? 1 : Math.pow((1 - r) / 0.55, 1.4);
        if (kind == 1) return r < 0.6 ? 0.5 : 0.5 * (1 - r) / 0.4;
        for (int arm = 0; arm < 3; arm++) { // three lines through the middle, each with little barbs
            double a = arm * Math.PI / 3, along = Math.abs(x * Math.cos(a) + y * Math.sin(a));
            double off = Math.abs(y * Math.cos(a) - x * Math.sin(a));
            if (off < 0.075) return 1;
            if (along > 0.4 && along < 0.75 && Math.abs(off - (along - 0.4) * 0.9) < 0.065) return 0.9;
        }
        return r < 0.2 ? 1 : 0;
    }

    /** A falling drop's trail: nothing at the top, brightest near the bottom, soft at the sides. */
    static int[] streak(int wide, int tall) {
        int[] out = new int[wide * tall];
        for (int y = 0; y < tall; y++) {
            double along = (y + 0.5) / tall;
            double strength = along < 0.85 ? Math.pow(along / 0.85, 1.6) : (1 - along) / 0.15;
            for (int x = 0; x < wide; x++) {
                double across = 1 - Math.abs((x + 0.5) / wide * 2 - 1) * 0.6;
                out[y * wide + x] = (int) Math.round(255 * Math.max(0, strength) * across) << 24 | 0xFFFFFF;
            }
        }
        return out;
    }
}
