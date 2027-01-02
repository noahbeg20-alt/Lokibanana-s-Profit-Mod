package me.donutprofit;

import java.util.ArrayList;
import java.util.List;

/**
 * Capes, wings and accessories, in skin pixels: y up from the feet, z forward, so the back is at negative z.
 * Each piece is four corners (x y z), a colour, and whether it glows in the dark.
 */
final class WearShapes {
    static final String[] CAPES = {"Royal", "Flame", "Frost", "Galaxy", "Banana", "Emerald", "Sakura", "Void",
            "Rainbow", "Lightning", "Money", "Synthwave",
            "Pink Paws", "Strawberry", "Skull", "Dragon Eye"};
    static final String[] WINGS = {"Dark Angel", "Demon", "Dragon", "Cyber Blades", "Phoenix", "Ice Shards",
            "Plasma Blades", "Void", "Lightning", "Mech", "Seraph", "Reaper"};
    static final String[] HEADS = {"Black Cat Ears", "Pink Cat Ears", "White Cat Ears", "Fox Ears", "Bunny Ears",
            "Cat Headset", "Halo", "Devil Horns", "Crown", "Flower Crown", "Heart Halo", "Strawberry Hat"};

    record Piece(float[] v, int color, boolean glow) {}

    private static int mix(int a, int b, double f) {
        f = Math.max(0, Math.min(1, f));
        int out = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) out |= (int) (((a >> s) & 255) * (1 - f) + ((b >> s) & 255) * f) << s;
        return out;
    }

    private static int hue(double h) {
        h -= Math.floor(h);
        int out = 0;
        for (int i = 0; i < 3; i++) {
            double v = Math.abs(((h + (3 - i) / 3.0) % 1) * 6 - 3) - 1;
            out = out << 8 | (int) (255 * Math.max(0, Math.min(1, v)));
        }
        return 0xFF000000 | out;
    }

    private static double hash(int x, int y) {
        int n = x * 374761393 + y * 668265263;
        n = (n ^ (n >>> 13)) * 1274126177;
        return ((n ^ (n >>> 16)) & 0xFFFF) / 65535.0;
    }

    private static double line(double x, double y, double ax, double ay, double bx, double by) {
        double t = ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) * (bx - ax) + (by - ay) * (by - ay));
        t = Math.max(0, Math.min(1, t));
        return Math.hypot(x - ax - (bx - ax) * t, y - ay - (by - ay) * t);
    }

    private static void quad(List<Piece> out, int color, boolean glow, double[] a, double[] b, double[] c, double[] d) {
        out.add(new Piece(new float[]{(float) a[0], (float) a[1], (float) a[2], (float) b[0], (float) b[1], (float) b[2],
                (float) c[0], (float) c[1], (float) c[2], (float) d[0], (float) d[1], (float) d[2]}, color, glow));
    }

    private static double[] p(double x, double y, double z) {
        return new double[]{x, y, z};
    }

    /** A little crystal of light. */
    private static void spark(List<Piece> out, int color, double x, double y, double z, double r) {
        quad(out, color, true, p(x - r, y, z), p(x, y + r * 1.6, z), p(x + r, y, z), p(x, y - r * 1.6, z));
        quad(out, color, true, p(x, y, z - r), p(x, y + r * 1.6, z), p(x, y, z + r), p(x, y - r * 1.6, z));
    }

    // ---------------------------------------------------------------- capes

    private static final int COLS = 32, ROWS = 52;

    /** How far down the cape reaches at u, as a share of its full length. */
    private static double hem(int which, double u) {
        return switch (which) {
            case 1, 7 -> 0.86 + 0.14 * Math.abs((u * 5) % 1 - 0.5) * 2; // ragged
            case 2 -> 0.84 + 0.16 * Math.pow(Math.abs((u * 6) % 1 - 0.5) * 2, 3); // icicles
            case 0, 10 -> 0.93 + 0.07 * Math.sin(u * Math.PI);
            case 5, 9 -> 0.82 + 0.36 * Math.abs(u - 0.5); // swallow tail
            case 12, 13 -> 0.9 + 0.1 * Math.abs(Math.sin(u * Math.PI * 4)); // scalloped
            default -> 1;
        };
    }

    /** The colour of a cape at (u, v); x and y are in cape pixels (24 by 40). Sets glow[0] for lit parts. */
    private static int cloth(int which, double u, double v, double age, boolean[] glow) {
        double x = u * 24, y = v * 40, t = age / 20.0; // designs are drawn on a 24 by 40 board
        double dx = x - 12, dy = y - 18, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
        int i = (int) x, j = (int) y;
        glow[0] = false;
        boolean edge = x < 1 || x > 23 || y < 1 || v > hem(which, u) - 0.035;
        double sweep = ((u + v * 0.6) - (t * 0.45) % 2.4); // a shine that runs across now and then
        double shine = Math.max(0, 1 - Math.abs(sweep) * 9);
        int c;
        switch (which) {
            case 0 -> { // royal: a gold crown on deep purple
                boolean crown = y > 17 && y < 24 && Math.abs(dx) < 7
                        || y <= 17 && y > 11 && (Math.abs(dx) < (y - 11) * 0.45 || Math.abs(Math.abs(dx) - 6) < (y - 11) * 0.3);
                boolean jewel = line(x, y, 12, 20.5, 12, 20.5) < 1.5 || line(x, y, 7.5, 21, 7.5, 21) < 1 || line(x, y, 16.5, 21, 16.5, 21) < 1;
                if (jewel) { glow[0] = true; return mix(0xFF2050, 0xFFA0B8, Math.sin(t * 4 + x) * 0.5 + 0.3); }
                if (crown || edge || Math.abs(x - 2.5) < 0.5 || Math.abs(x - 21.5) < 0.5) {
                    glow[0] = true;
                    return mix(mix(0xFFB010, 0xFFE070, (24 - y) / 14), 0xFFFFFF, shine);
                }
                c = mix(0x7A22D0, 0x22044A, v + 0.08 * Math.sin(x * 0.9));
                if (hem(which, u) - v < 0.12) c = (i + j * 2) % 5 == 0 ? 0xFF22222A : 0xFFF4F0E8; // ermine
            }
            case 1 -> { // flame: fire that never stops moving
                double f = v * 1.35 - 0.35 + 0.16 * Math.sin(x * 0.75 + t * 5) + 0.1 * Math.sin(x * 1.9 - t * 7 + y * 0.35)
                        + 0.07 * Math.sin(y * 0.9 + t * 9 + x);
                glow[0] = f > 0.42;
                c = f > 0.86 ? mix(0xFFF6B0, 0xFFC020, (1 - f) * 5) : f > 0.62 ? mix(0xFFA010, 0xF04000, (0.86 - f) * 4)
                        : f > 0.42 ? mix(0xE03000, 0x700800, (0.62 - f) * 5) : mix(0x300404, 0x0C0000, 0.42 - f);
                if (hash(i, (int) (y + t * 14)) > 0.975) { glow[0] = true; c = 0xFFFFD860; }
            }
            case 2 -> { // frost: a snowflake and falling snow
                double arm = Math.abs(((a / (Math.PI / 3)) % 1 + 1.5) % 1 - 0.5) * (Math.PI / 3) * r;
                boolean flake = r < 8.5 && (arm < 0.7 || Math.abs(r - 5) < 0.6 && arm < 2.4) || r < 2.2;
                c = mix(0xA8ECFF, 0x0C2E70, v * 1.1);
                if (flake) { glow[0] = true; c = mix(0xFFFFFF, 0xA0E8FF, r / 9); }
                if (hash(i, (int) Math.floor(y - t * 6)) > 0.965) { glow[0] = true; c = 0xFFFFFFFF; }
                if (hem(which, u) - v < 0.1) c = mix(0xFFFFFF, 0x80D8FF, (hem(which, u) - v) * 10);
            }
            case 3 -> { // galaxy: a turning spiral
                double arm = Math.sin(a * 2 + r * 0.6 - t * 1.6);
                c = mix(0x06021A, mix(0x8A30D0, 0x2060E0, v), Math.max(0, arm) * Math.max(0, 1 - r / 20));
                if (r < 4) { glow[0] = true; c = mix(0xFFFFFF, c, r / 4); }
                double star = hash(i, j);
                if (star > 0.94) { glow[0] = true; c = mix(c, 0xFFFFFF, 0.5 + 0.5 * Math.sin(t * 5 + star * 300)); }
                double fall = (t * 14) % 70;
                if (line(x, y, 26 - fall, -6 + fall, 23 - fall, -3 + fall) < 0.6) { glow[0] = true; c = 0xFFFFF4C0; }
            }
            case 4 -> { // banana, for Loki, wearing a crown
                double outer = Math.hypot(x - 8, y - 12), inner = Math.hypot(x - 5, y - 8.5);
                boolean banana = outer < 11 && inner > 11.5 && x > 5 && y > 10;
                c = mix(0x2A2A30, 0x0A0A0E, v);
                if (Math.abs((x + y - t * 8) % 8) < 1.2) c = mix(c, 0xFFE135, 0.12);
                if (banana) { glow[0] = true; c = mix(mix(0xFFF27A, 0xF0B400, (11 - outer) < 1.2 ? 1 : 0), 0xFFFFFF, shine); }
                if (line(x, y, 17, 11, 18.5, 8.5) < 1) c = 0xFF6A4A10;
                if (y > 6 && y < 9 && x > 5 && x < 13 || y <= 6 && y > 2.5 && Math.abs(((x - 5) % 4) - 2) > (6 - y) * 0.55 && x > 5 && x < 13) {
                    glow[0] = true;
                    c = mix(0xFFFFF0, 0xFFB000, y / 10);
                }
                if (edge) { glow[0] = true; c = mix(0xFFD000, 0xFFF8A0, Math.sin(t * 3 + y * 0.3) * 0.5 + 0.5); }
            }
            case 5 -> { // emerald: a cut gem
                double d = Math.abs(dx) * 1.25 + Math.abs(dy);
                c = mix(0x0E6A3C, 0x02180C, v);
                if (d < 12) {
                    glow[0] = true;
                    int facet = dx < 0 ? dy < 0 ? 0xC8FFE0 : 0x18B866 : dy < 0 ? 0x50E89A : 0x0A7A44;
                    c = d < 5 ? mix(0xE8FFF4, 0x30E080, d / 5) : mix(facet, 0xFFFFFF, shine);
                    if (d > 10.8) c = 0xFFFFE070;
                }
                if (edge) { glow[0] = true; c = mix(0x60FFB0, 0xFFFFFF, shine); }
            }
            case 6 -> { // sakura: a blossom branch and drifting petals
                c = mix(0x1C1440, 0xF080B0, v * 1.1 - 0.1);
                if (Math.hypot(x - 17, y - 8) < 4) { glow[0] = true; c = mix(0xFFFBE8, 0xFFD8E0, Math.hypot(x - 16, y - 7) / 6); }
                if (line(x, y, 0, 30, 10, 22) < 1.1 || line(x, y, 10, 22, 19, 19) < 0.8 || line(x, y, 8, 24, 10, 14) < 0.7) c = 0xFF2A1420;
                for (double[] f : new double[][]{{10, 13, 3}, {18.5, 19, 2.8}, {11, 22, 2.4}, {3, 27, 2.6}, {6, 19, 1.8}}) {
                    double ex = x - f[0], ey = y - f[1], er = Math.hypot(ex, ey);
                    if (er < f[2] * (0.75 + 0.3 * Math.cos(Math.atan2(ey, ex) * 5))) {
                        glow[0] = true;
                        c = er < 0.8 ? 0xFFFFE060 : mix(0xFFFFFF, 0xFF6FAE, er / f[2]);
                    }
                }
                if (hash((int) (x + y * 0.4 - t * 2), (int) (y - t * 5)) > 0.955) { glow[0] = true; c = 0xFFFFC8DC; }
            }
            case 7 -> { // void: a portal pulling inward
                double swirl = Math.sin(a * 3 + r * 1.1 + t * 4);
                c = mix(0x14061E, 0x04010A, v);
                if (r < 10) {
                    glow[0] = swirl > 0.2;
                    c = mix(0x080210, mix(0xC060FF, 0x5010A0, r / 10), swirl);
                }
                if (r < 3.4) c = 0xFF000000;
                if (Math.abs(r - 10.5) < 0.7) { glow[0] = true; c = mix(0xE0A0FF, 0x8020E0, Math.sin(a * 5 - t * 6)); }
                if (hash(i, (int) (y + t * 7)) > 0.97) { glow[0] = true; c = 0xFFB060FF; }
            }
            case 8 -> { // rainbow: flowing waves with sparkles
                glow[0] = true;
                c = hue(v * 0.9 + 0.12 * Math.sin(u * 7 + t * 2) - t * 0.25);
                c = mix(c, 0xFFFFFF, shine);
                if (hash(i + (int) (t * 3) * 31, j) > 0.975) c = 0xFFFFFFFF;
            }
            case 9 -> { // lightning: storm clouds and a bolt that flashes
                boolean flash = (t * 1.3) % 1 < 0.14;
                c = mix(0x343C70, 0x05071A, v + 0.1 * Math.sin(x * 0.6 + y * 0.3 + t));
                if (y < 9 + 2 * Math.sin(x * 0.8 + t)) c = mix(0x6A72A0, 0x282E50, y / 10);
                double d = Math.min(line(x, y, 15, 8, 9, 20), Math.min(line(x, y, 9, 20, 15, 19), line(x, y, 15, 19, 8, 34)));
                if (d < 2.6) c = mix(c, 0x60C8FF, flash ? 0.8 : 0.45);
                if (d < 1.3) { glow[0] = true; c = flash ? 0xFFFFFFFF : 0xFFFFE83A; }
                if (edge) { glow[0] = true; c = mix(0x2080FF, 0xC0F0FF, flash ? 1 : 0.2); }
            }
            case 10 -> { // money: a gold dollar and raining coins
                c = mix(0x22A850, 0x04301A, v);
                double ring = Math.abs(r - 9);
                if (ring < 0.8) { glow[0] = true; c = mix(0xFFD040, 0xFFFFFF, shine); }
                boolean sign = line(x, y, 15, 13.5, 9.5, 13.5) < 1.1 || line(x, y, 9.5, 13.5, 9.5, 18) < 1.1 || line(x, y, 9.5, 18, 14.5, 18) < 1.1
                        || line(x, y, 14.5, 18, 14.5, 22.5) < 1.1 || line(x, y, 14.5, 22.5, 9, 22.5) < 1.1 || line(x, y, 12, 11, 12, 25) < 0.8;
                if (sign) { glow[0] = true; c = mix(mix(0xFFF090, 0xFFB000, (y - 11) / 14), 0xFFFFFF, shine); }
                for (int k = 0; k < 6; k++) {
                    double cy = (t * (7 + k % 3) + k * 11.7) % 44 - 2, cx = 2.5 + (k * 7.9) % 19;
                    if (r > 11.5 && Math.hypot((x - cx) / Math.max(0.35, Math.abs(Math.cos(t * 4 + k))), y - cy) < 1.5) {
                        glow[0] = true;
                        c = 0xFFFFD850;
                    }
                }
                if (edge) { glow[0] = true; c = 0xFFFFD24A; }
            }
            case 12 -> { // pink with paw prints that light up one after another
                c = mix(0xFFC4E0, 0xFF6FB0, v);
                if ((i + j) % 6 == 0) c = mix(c, 0xFFFFFF, 0.18);
                double[][] paws = {{7, 9}, {16, 18}, {8, 27}, {16, 34}};
                for (int k = 0; k < paws.length; k++) {
                    double px = x - paws[k][0], py = y - paws[k][1];
                    boolean paw = Math.hypot(px / 1.25, py - 1) < 2.4 || Math.hypot(px + 3, py + 1.6) < 1.15
                            || Math.hypot(px + 1.1, py + 3.1) < 1.15 || Math.hypot(px - 1.1, py + 3.1) < 1.15
                            || Math.hypot(px - 3, py + 1.6) < 1.15;
                    if (paw) {
                        glow[0] = true;
                        c = mix(0xFFFFFF, 0xFFF080, Math.max(0, Math.sin(t * 3 - k * 1.5)));
                    }
                }
                if (edge) { glow[0] = true; c = 0xFFFFFFFF; }
            }
            case 13 -> { // strawberries and little hearts
                c = mix(0xFFF4E0, 0xFFC8D0, v);
                if (i % 6 < 2 || j % 6 < 2) c = mix(c, 0xFF90A8, 0.3); // picnic check
                for (double[] f : new double[][]{{7, 9}, {17, 20}, {7, 30}}) {
                    double ex = x - f[0], ey = y - f[1];
                    if (ey > -3 && ey < 5 && Math.abs(ex) < 4.2 - Math.max(0, ey) * 0.75) {
                        c = mix(0xFF4060, 0xB80828, (ex + ey + 4) / 11);
                        if (hash(i, j) > 0.78) { glow[0] = true; c = 0xFFFFE890; }
                    }
                    if (Math.abs(ey + 3.4) < 1 && Math.abs(ex) < 3.4 || Math.abs(ex) < 0.6 && ey < -3 && ey > -6) c = 0xFF2E9A34;
                }
                for (double[] f : new double[][]{{17.5, 7}, {6, 19.5}, {17, 33}}) {
                    double ex = (x - f[0]) / 3, ey = -(y - f[1]) / 3;
                    double q = ex * ex + ey * ey - 1;
                    if (q * q * q - ex * ex * ey * ey * ey < 0) {
                        glow[0] = true;
                        c = mix(0xFF2870, 0xFF90C0, Math.sin(t * 4 + f[1]) * 0.5 + 0.5);
                    }
                }
                if (edge) { glow[0] = true; c = 0xFFFF5878; }
            }
            case 14 -> { // skull with burning eyes
                c = mix(0x26060C, 0x050002, v);
                double smoke = Math.sin(x * 0.7 + t * 2) * Math.sin(y * 0.35 - t * 3 + x * 0.3);
                if (v > 0.6) c = mix(c, 0xC00820, Math.max(0, smoke) * (v - 0.6) * 3);
                for (int k = -1; k <= 1; k += 2) { // crossed bones
                    if (line(x, y, 12 - k * 9, 10, 12 + k * 9, 30) < 1.2 || Math.hypot(x - 12 + k * 9, y - 10) < 2
                            || Math.hypot(x - 12 - k * 9, y - 30) < 2) c = 0xFFB8B0A0;
                }
                boolean head = Math.hypot(dx, (y - 17) * 1.08) < 7.4 || Math.abs(dx) < 4.6 && y > 20 && y < 27;
                if (head) {
                    c = mix(0xFFFDF4, 0xA89C88, (dx + y - 12) / 22);
                    boolean eye = Math.hypot(Math.abs(dx) - 3.2, y - 18) < 2.3;
                    if (eye || dy > 2 && dy < 5 && Math.abs(dx) < (dy - 2) * 0.5 || y > 23.5 && Math.abs((x % 2.4) - 1.2) < 0.35) {
                        c = 0xFF100004;
                    }
                    if (eye && Math.hypot(Math.abs(dx) - 3.2, y - 18) < 1.15 + 0.3 * Math.sin(t * 9)) {
                        glow[0] = true;
                        c = 0xFFFF2030;
                    }
                }
                if (edge) { glow[0] = true; c = mix(0xFF1028, 0x700010, Math.sin(t * 3 + y * 0.4) * 0.5 + 0.5); }
            }
            case 15 -> { // a dragon's eye in the scales, that blinks
                double sx = x / 3.2 + ((int) (y / 2.6) % 2) * 0.5, scale = Math.hypot(sx - Math.floor(sx) - 0.5, (y / 2.6) % 1 - 0.2);
                c = mix(mix(0x126030, 0x041408, v), 0x000000, scale > 0.52 ? 0.6 : 0);
                if (scale > 0.4 && scale <= 0.52) c = mix(c, 0x60E090, 0.35);
                double open = (t * 0.6) % 4 < 0.12 ? 0.8 : 6.5;
                double lid = open * (1 - dx * dx / 110);
                if (Math.abs(dx) < 10.5 && Math.abs(dy) < lid + 1.2) c = 0xFF020A04;
                if (Math.abs(dx) < 9.5 && Math.abs(dy) < lid) {
                    glow[0] = true;
                    c = mix(mix(0xFFF060, 0xFF8000, r / 7), 0x801800, (r - 6) / 4);
                    if (Math.abs(dx - Math.sin(t) * 1.5) < 1.5 * (1 - dy * dy / 44)) c = 0xFF0A0200;
                    if (Math.hypot(dx + 2.5, dy + 2) < 1) c = 0xFFFFFFFF;
                }
                if (edge) { glow[0] = true; c = mix(0x30FF80, 0x0A6030, Math.sin(t * 2 + y * 0.35) * 0.5 + 0.5); }
            }
            default -> { // synthwave: a striped sun over a moving grid
                c = mix(0x0A0428, 0xB01870, y / 24);
                double sun = Math.hypot(x - 12, y - 17);
                if (sun < 8.5 && y < 24 && !(y > 16 && (y - t * 2) % 2.6 < 0.9)) {
                    glow[0] = true;
                    c = mix(0xFFF060, 0xFF2080, (y - 9) / 15);
                }
                if (hash(i, j) > 0.96 && y < 12) { glow[0] = true; c = 0xFFFFFFFF; }
                if (y >= 24) {
                    c = mix(0x14043A, 0x05010F, (y - 24) / 16);
                    double depth = y - 23.5, wide = Math.abs(((x - 12) / depth * 4 + 100.5) % 1 - 0.5);
                    if (wide > 0.5 - 0.5 / Math.max(1, depth * 0.45) || Math.abs((Math.sqrt(depth) * 3 - t * 2.5) % 1) < 0.22 || y < 25) {
                        glow[0] = true;
                        c = 0xFF20F0FF;
                    }
                }
            }
        }
        if (edge && !glow[0]) c = mix(c, 0xFFFFFF, 0.25);
        return mix(c, 0xFFFFFF, shine * 0.14);
    }

    /**
     * Real cloth: a net of points pinned at the shoulders, pulled down by gravity and pushed about by the air as
     * you run, jump, fall and turn.
     */
    static final class Cloth {
        private static final int ACROSS = 7, DOWN = 13;
        private static final double LENGTH = 19, STEP = 1.0 / 90;
        private final double[][] at = new double[ACROSS * DOWN][3], was = new double[ACROSS * DOWN][3];
        private double spare, time;

        Cloth() {
            for (int j = 0; j < DOWN; j++) {
                for (int i = 0; i < ACROSS; i++) {
                    double v = j / (DOWN - 1.0), u = i / (ACROSS - 1.0);
                    double[] p = at[j * ACROSS + i];
                    p[0] = (u - 0.5) * width(v);
                    p[1] = 24 - v * LENGTH;
                    p[2] = -2.4 - v * 1.5;
                    was[j * ACROSS + i] = p.clone();
                }
            }
        }

        private static double width(double v) {
            return 9.2 * (1 + v * 0.45);
        }

        /**
         * seconds since the last frame; your speed in skin pixels a second (side, up, forward); how far you
         * turned in radians; and whether you are sneaking.
         */
        void step(double seconds, double side, double up, double forward, double turned, boolean crouch) {
            double c = Math.cos(turned), n = Math.sin(turned);
            for (int k = ACROSS; k < at.length; k++) { // the cloth stays where it was in the world as you turn
                for (double[] p : new double[][]{at[k], was[k]}) {
                    double x = p[0], z = p[2];
                    p[0] = x * c + z * n;
                    p[2] = -x * n + z * c;
                }
            }
            spare = Math.min(0.1, spare + Math.max(0, seconds));
            while (spare >= STEP) {
                spare -= STEP;
                time += STEP;
                move(side, up, forward, crouch);
            }
        }

        private void move(double side, double up, double forward, boolean crouch) {
            double top = crouch ? 20.9 : 24, back = crouch ? -2.6 : -2.4;
            for (int i = 0; i < ACROSS; i++) {
                double[] p = at[i];
                p[0] = (i / (ACROSS - 1.0) - 0.5) * width(0);
                p[1] = top;
                p[2] = back;
            }
            up = Math.max(-110, Math.min(110, up)); // billow on a long fall without flying over your head
            double speed = Math.hypot(Math.hypot(side, up), forward);
            for (int k = ACROSS; k < at.length; k++) {
                double[] p = at[k], q = was[k];
                double vx = (p[0] - q[0]) / STEP, vy = (p[1] - q[1]) / STEP, vz = (p[2] - q[2]) / STEP;
                double gust = Math.sin(time * 7 + k / ACROSS * 0.8 + k % ACROSS * 0.5) * (2 + speed * 0.22);
                double ax = (-side - vx) * 2.2, ay = -130 + (-up - vy) * 2.2, az = (-forward - vz) * 2.2 + gust * 4;
                q[0] = p[0];
                q[1] = p[1];
                q[2] = p[2];
                p[0] += (vx + ax * STEP) * 0.995 * STEP;
                p[1] += (vy + ay * STEP) * 0.995 * STEP;
                p[2] += (vz + az * STEP) * 0.995 * STEP;
            }
            double down = LENGTH / (DOWN - 1);
            for (int round = 0; round < 12; round++) {
                for (int j = 0; j < DOWN; j++) {
                    double across = width(j / (DOWN - 1.0)) / (ACROSS - 1);
                    for (int i = 0; i < ACROSS; i++) {
                        int k = j * ACROSS + i;
                        if (j + 1 < DOWN) hold(k, k + ACROSS, down, 1);
                        if (i + 1 < ACROSS) hold(k, k + 1, across, 0.9);
                        if (j + 2 < DOWN) hold(k, k + ACROSS * 2, down * 2, 0.12); // stiffness, so it doesn't crumple
                    }
                }
                for (int k = ACROSS; k < at.length; k++) { // never through your back or legs
                    double[] p = at[k];
                    double wall = crouch ? -2.6 - Math.max(0, top - Math.max(p[1], 11)) * 0.55 : -2.35;
                    if (p[2] > wall && p[1] < top + 1) p[2] = wall;
                    if (p[1] < 0.3) p[1] = 0.3;
                }
            }
        }

        private void hold(int a, int b, double length, double stiff) {
            double[] p = at[a], q = at[b];
            double dx = q[0] - p[0], dy = q[1] - p[1], dz = q[2] - p[2], d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < 1e-6) return;
            double pull = (d - length) / d * stiff;
            boolean pinA = a < ACROSS, pinB = b < ACROSS;
            double sa = pinA ? 0 : pinB ? 1 : 0.5, sb = pinB ? 0 : pinA ? 1 : 0.5;
            p[0] += dx * pull * sa;
            p[1] += dy * pull * sa;
            p[2] += dz * pull * sa;
            q[0] -= dx * pull * sb;
            q[1] -= dy * pull * sb;
            q[2] -= dz * pull * sb;
        }

        /** Where the point (u across, v down) of the cape is now. */
        double[] point(double u, double v) {
            double x = u * (ACROSS - 1), y = v * (DOWN - 1);
            int i = Math.min(ACROSS - 2, (int) x), j = Math.min(DOWN - 2, (int) y);
            double fx = x - i, fy = y - j;
            double[] out = new double[3];
            for (int k = 0; k < 3; k++) {
                double a = at[j * ACROSS + i][k] * (1 - fx) + at[j * ACROSS + i + 1][k] * fx;
                double b = at[(j + 1) * ACROSS + i][k] * (1 - fx) + at[(j + 1) * ACROSS + i + 1][k] * fx;
                out[k] = a * (1 - fy) + b * fy;
            }
            return out;
        }
    }

    private static double[] deep(double[] q) {
        return new double[]{q[0], q[1], q[2] + 0.75};
    }

    /** The cape as the cloth lies now; with no cloth, hanging still for the menu. */
    static List<Piece> cape(int which, Cloth cloth, double age) {
        List<Piece> out = new ArrayList<>();
        double[][] grid = new double[(ROWS + 1) * (COLS + 1)][];
        for (int j = 0; j <= ROWS; j++) {
            for (int i = 0; i <= COLS; i++) {
                double u = i / (double) COLS, v = j / (double) ROWS, fold = Math.sin(u * 19) * 0.75 * v;
                double[] q = cloth == null ? p((u - 0.5) * Cloth.width(v), 24 - v * 19, -2.4 - v * 2) : cloth.point(u, v);
                q[2] -= Math.max(-0.1, fold) + 0.75; // the front face stands out from the lining
                grid[j * (COLS + 1) + i] = q;
            }
        }
        boolean[] glow = new boolean[1];
        for (int j = 0; j < ROWS; j++) {
            for (int i = 0; i < COLS; i++) {
                double u = (i + 0.5) / COLS, v = (j + 0.5) / ROWS;
                if (v > hem(which, u)) continue;
                int color = cloth(which, u, v, age, glow);
                int k = j * (COLS + 1) + i;
                double[] a = grid[k], b = grid[k + 1], c = grid[k + COLS + 2], d = grid[k + COLS + 1];
                if (!glow[0]) { // shade by which way this bit of cloth is facing
                    double lean = (b[2] - a[2]) / Math.max(0.05, Math.abs(b[0] - a[0]));
                    double tip = (d[2] - a[2]) / Math.max(0.05, Math.abs(a[1] - d[1]) + Math.abs(a[2] - d[2]));
                    color = lean > 0 ? mix(color, 0x000000, Math.min(0.45, lean * 0.45))
                            : mix(color, 0xFFFFFF, Math.min(0.18, -lean * 0.18));
                    color = mix(color, 0xFFFFFF, Math.max(0, -tip) * 0.12);
                }
                quad(out, color, glow[0], a, b, c, d);
                int back = mix(color, 0x000000, 0.45);
                quad(out, back, false, deep(a), deep(b), deep(c), deep(d));
                int rim = mix(color, 0x000000, 0.25);
                if (i == 0) quad(out, rim, glow[0], a, d, deep(d), deep(a));
                if (i == COLS - 1) quad(out, rim, glow[0], b, c, deep(c), deep(b));
                if (j == 0) quad(out, mix(color, 0xFFFFFF, 0.2), glow[0], a, b, deep(b), deep(a));
                if (j == ROWS - 1 || (j + 1.5) / ROWS > hem(which, u)) quad(out, rim, glow[0], d, c, deep(c), deep(d));
            }
        }
        int trim = which == 14 ? 0xFFFF2030 : which == 15 ? 0xFF40E080 : which >= 12 ? 0xFFFF80B8 : which == 7 ? 0xFFB060FF : which == 2 ? 0xFFC8F4FF : which == 9 ? 0xFF60C8FF : 0xFFFFD040;
        box(out, mix(trim, 0x000000, 0.35), false, 0, 24.1, -2.7, 4.7, 0.45, 0.65); // collar
        for (int side = -1; side <= 1; side += 2) { // a jewelled clasp on each shoulder
            box(out, trim, false, side * 3.9, 23.4, -3.2, 1.25, 1.25, 0.7);
            box(out, 0xFFFFFFFF, true, side * 3.9, 23.4, -4, 0.5, 0.5, 0.2);
        }
        return out;
    }

    // ---------------------------------------------------------------- wings

    /** A point of a wing: across from the spine and up from the shoulders, swung back by the flap. */
    private static double[] wing(int side, double across, double up, double flap, double layer) {
        double lift = across * 0.12 * Math.sin(flap * 2);
        return p(side * (0.7 + across * Math.cos(flap)), 20 + up + lift, -2.5 - across * Math.sin(flap) - layer);
    }

    /** A piece of wing with thickness: a ridge down the middle on both sides, lit from above. */
    private static void strip(List<Piece> out, int color, boolean glow, int side, double flap, double layer,
                              double ax, double ay, double bx, double by, double wa, double wb) {
        double nx = -(by - ay), ny = bx - ax, len = Math.max(0.01, Math.hypot(nx, ny));
        nx /= len;
        ny /= len;
        if (ny < 0) { // +n is always the upper edge
            nx = -nx;
            ny = -ny;
        }
        double[] a0 = wing(side, ax + nx * wa, ay + ny * wa, flap, layer), b0 = wing(side, bx + nx * wb, by + ny * wb, flap, layer);
        double[] a1 = wing(side, ax - nx * wa, ay - ny * wa, flap, layer), b1 = wing(side, bx - nx * wb, by - ny * wb, flap, layer);
        int upper = mix(color, 0xFFFFFF, glow ? 0.08 : 0.16), lower = mix(color, 0x000000, glow ? 0.12 : 0.34);
        if (Math.max(wa, wb) < 0.3) { // fine lines sit proud of both faces
            for (double out2 : new double[]{0.45, -0.45}) {
                quad(out, color, glow, wing(side, ax + nx * wa, ay + ny * wa, flap, layer + out2),
                        wing(side, bx + nx * wb, by + ny * wb, flap, layer + out2),
                        wing(side, bx - nx * wb, by - ny * wb, flap, layer + out2),
                        wing(side, ax - nx * wa, ay - ny * wa, flap, layer + out2));
            }
            return;
        }
        for (int face = -1; face <= 1; face += 2) {
            double[] a = wing(side, ax, ay, flap, layer + face * Math.min(0.45, wa * 0.4));
            double[] b = wing(side, bx, by, flap, layer + face * Math.min(0.45, wb * 0.4));
            quad(out, face > 0 ? upper : mix(upper, 0x000000, 0.12), glow, a0, b0, b, a);
            quad(out, face > 0 ? lower : mix(lower, 0x000000, 0.12), glow, a, b, b1, a1);
        }
    }

    /** One feather: rounded, darker underside, a bright quill and a lit tip. */
    private static void feather(List<Piece> out, int side, double flap, double layer, double ax, double ay, double angle,
                                double length, double width, int root, int tip, boolean glow) {
        double dx = Math.cos(angle), dy = Math.sin(angle);
        double[] at = {0, 0.25, 0.7, 0.9, 1}, wide = {0.35, 1, 0.85, 0.55, 0.05};
        for (int k = 0; k < 4; k++) {
            strip(out, mix(root, tip, (at[k] + at[k + 1]) / 2), glow && k > 1, side, flap, layer,
                    ax + dx * length * at[k], ay + dy * length * at[k], ax + dx * length * at[k + 1], ay + dy * length * at[k + 1],
                    width * wide[k], width * wide[k + 1]);
        }
        strip(out, mix(tip, 0xFFFFFF, 0.55), glow, side, flap, layer + 0.05, ax, ay, ax + dx * length * 0.8,
                ay + dy * length * 0.8, 0.14, 0.03);
    }

    /** Layered feathers. c is covert, middle and tip colours; size scales it and drop lowers it. */
    private static void feathers(List<Piece> out, int[] c, double flap, double size, double drop, boolean glow) {
        int from = out.size();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 10; i >= 0; i--) { // the long flight feathers, sharp as blades
                double u = i / 10.0;
                feather(out, side, flap, 0, 10 + u * 9, 8 + Math.sin(u * 2.6) * 3 - u, -1.65 + u * u * 1.95,
                        14 + Math.sin(u * 2.4) * 7, 1.15, c[1], c[2], glow);
            }
            for (int i = 8; i >= 0; i--) {
                double u = i / 8.0;
                feather(out, side, flap, 0.2, 1 + u * 11, 1 + u * 8, -1.75 + u * 0.4, 8 + u * 5, 1.2,
                        mix(c[0], c[1], 0.5), mix(c[1], c[2], 0.35), false);
            }
            for (int i = 11; i >= 0; i--) {
                double u = i / 11.0;
                feather(out, side, flap, 0.4, 0.5 + u * 17, 1.8 + Math.sin(u * 2.2) * 9.2, -1.6 + u * 0.7, 4.6, 1,
                        c[0], c[1], false);
            }
            strip(out, mix(c[0], 0xFFFFFF, 0.1), false, side, flap, 0.55, 0, 1, 10, 10.5, 1.2, 1);
            strip(out, mix(c[0], 0xFFFFFF, 0.1), false, side, flap, 0.55, 10, 10.5, 20, 10, 1, 0.15);
        }
        if (size != 1 || drop != 0) resize(out, from, size, drop);
    }

    private static void resize(List<Piece> out, int from, double size, double drop) {
        for (int i = from; i < out.size(); i++) {
            float[] v = out.get(i).v();
            for (int k = 0; k < 12; k += 3) {
                v[k] *= (float) size;
                v[k + 1] = (float) (20 + (v[k + 1] - 20) * size - drop);
                v[k + 2] = (float) (-2.5 + (v[k + 2] + 2.5) * size);
            }
        }
    }

    /** One floating blade: dark steel, a glowing edge and a white-hot core. */
    private static void blade(List<Piece> out, int side, double flap, double ax, double ay, double angle, double length,
                              double width, int dark, int light) {
        double dx = Math.cos(angle), dy = Math.sin(angle), mx = ax + dx * length * 0.28, my = ay + dy * length * 0.28,
                tx = ax + dx * length, ty = ay + dy * length;
        strip(out, light, true, side, flap, 0, ax, ay, mx, my, 0.2, width + 0.35);
        strip(out, light, true, side, flap, 0, mx, my, tx, ty, width + 0.35, 0.05);
        strip(out, dark, false, side, flap, 0.15, ax + dx, ay + dy, mx, my, 0.1, width * 0.7);
        strip(out, dark, false, side, flap, 0.15, mx, my, tx - dx * 2, ty - dy * 2, width * 0.7, 0.05);
        strip(out, mix(light, 0xFFFFFF, 0.6), true, side, flap, 0.25, ax + dx * 2, ay + dy * 2, tx - dx * 4, ty - dy * 4, 0.16, 0.08);
    }

    private static void blades(List<Piece> out, int dark, int light, double flap, double age, boolean ice) {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 6; i++) {
                double hover = Math.sin(age * 0.12 - i * 0.7) * 0.5;
                double angle = 0.95 - i * 0.43, away = 3.5 + hover;
                double length = ice ? 13 + hash(i, 7) * 9 : 21 - Math.abs(i - 1) * 2.4;
                blade(out, side, flap, Math.cos(angle) * away + 1, Math.sin(angle) * away + 2, angle + (ice ? (hash(i, 9) - 0.5) * 0.25 : 0),
                        length, ice ? 1.9 : 1.35, dark, mix(light, 0xFFFFFF, Math.max(0, Math.sin(age * 0.2 - i)) * 0.35));
                if (ice) blade(out, side, flap, Math.cos(angle - 0.2) * 7, Math.sin(angle - 0.2) * 7 + 2, angle - 0.22, 6, 0.8, dark, light);
            }
            spark(out, 0xFFFFFFFF, side * 2.2, 21.5, -3.2, 1.1);
        }
    }

    private static void bolt(List<Piece> out, int side, double flap, double ax, double ay, double bx, double by,
                             int seed, double thick, int depth) {
        double px = ax, py = ay, len = Math.hypot(bx - ax, by - ay), nx = -(by - ay) / len, ny = (bx - ax) / len;
        for (int k = 1; k <= 5; k++) {
            double q = k / 5.0, off = k == 5 ? 0 : (hash(seed, k) - 0.5) * len * 0.3;
            double x = ax + (bx - ax) * q + nx * off, y = ay + (by - ay) * q + ny * off;
            strip(out, 0xFF1878FF, true, side, flap, 0, px, py, x, y, thick * (1.15 - q), thick * (0.95 - q * 0.8));
            strip(out, 0xFFE8FBFF, true, side, flap, 0.2, px, py, x, y, thick * 0.35 * (1.1 - q), thick * 0.3 * (1 - q * 0.8));
            if (depth > 0 && (k == 2 || k == 3)) {
                bolt(out, side, flap, x, y, x + (bx - ax) * 0.22 + nx * len * 0.22 * (k == 2 ? -1 : 1),
                        y + (by - ay) * 0.22 + ny * len * 0.22 * (k == 2 ? -1 : 1), seed * 7 + k, thick * 0.55, depth - 1);
            }
            px = x;
            py = y;
        }
    }

    private static void lightning(List<Piece> out, double flap, double age) {
        int beat = (int) (age / 2.5); // the bolts jump to a new shape a few times a second
        double[][] ends = {{17, 17}, {24, 8}, {22, -2}, {15, -9}, {7, -11}};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < ends.length; i++) {
                bolt(out, side, flap, 0.5, 2, ends[i][0], ends[i][1], beat * 31 + i * 5 + side * 131, 1.15, 1);
            }
        }
    }

    private static void mech(List<Piece> out, double flap, double age) {
        for (int side = -1; side <= 1; side += 2) {
            strip(out, 0xFF2A2E38, false, side, flap, 0.4, 0, 2, 9, 11, 1.6, 1.3);
            strip(out, 0xFF2A2E38, false, side, flap, 0.4, 9, 11, 20, 14, 1.3, 0.7);
            for (int i = 0; i < 6; i++) {
                double u = i / 5.0, ax = 3 + u * 16, ay = 5 + Math.sin(u * 2) * 8, angle = -1.5 + u * 1.25;
                double length = 11 + u * 7, dx = Math.cos(angle), dy = Math.sin(angle);
                double ex = ax + dx * length, ey = ay + dy * length;
                strip(out, 0xFF14161C, false, side, flap, 0, ax, ay, ex, ey, 1.75, 1.1);
                strip(out, mix(0x8A94A8, 0x454C5C, u), false, side, flap, 0.12, ax, ay, ex - dx, ey - dy, 1.35, 0.75);
                strip(out, 0xFFC8D2E4, false, side, flap, 0.2, ax - dy * 0.9, ay + dx * 0.9, ex - dx * 2 - dy * 0.5, ey - dy * 2 + dx * 0.5, 0.16, 0.1);
                strip(out, mix(0xFF3020, 0xFFB040, Math.sin(age * 0.25 - i) * 0.5 + 0.5), true, side, flap, 0.25,
                        ax + dx * 2, ay + dy * 2, ex - dx * 3, ey - dy * 3, 0.28, 0.2);
            }
            double burn = 4 + Math.sin(age * 1.7 + side) * 1.2; // thrusters
            strip(out, 0xFF3A404C, false, side, flap, 0.6, 3.5, 3, 5.5, -1, 1.5, 1.7);
            strip(out, 0xFF30C8FF, true, side, flap, 0.5, 5.5, -1, 5.5 + burn * 0.5, -1 - burn, 1.3, 0.05);
            strip(out, 0xFFFFFFFF, true, side, flap, 0.7, 5.5, -1, 5.5 + burn * 0.25, -1 - burn * 0.55, 0.6, 0.05);
        }
    }

    private static void reaper(List<Piece> out, double flap, double age) {
        double[] elbow = {9, 10}, wrist = {14, 15};
        double[][] tips = {{27, 9}, {23, -4}, {16, -12}, {8, -11}};
        for (int side = -1; side <= 1; side += 2) {
            strip(out, 0xFFD8D0B8, false, side, flap, 0.2, 0, 2, elbow[0], elbow[1], 1, 0.75);
            strip(out, 0xFFD8D0B8, false, side, flap, 0.2, elbow[0], elbow[1], wrist[0], wrist[1], 0.75, 0.6);
            spark(out, 0xFF60FF90, side * (0.7 + elbow[0] * Math.cos(flap)), 20 + elbow[1], -3.4 - elbow[0] * Math.sin(flap), 0.9);
            for (int f = 0; f < tips.length; f++) {
                double mx = (wrist[0] + tips[f][0]) / 2 + 2.5 - f, my = (wrist[1] + tips[f][1]) / 2 + 2.5;
                strip(out, 0xFFE8E2CC, false, side, flap, 0.2, wrist[0], wrist[1], mx, my, 0.6, 0.45);
                strip(out, 0xFFB8AC8C, false, side, flap, 0.2, mx, my, tips[f][0], tips[f][1], 0.45, 0.06);
                for (int k = 0; k < 7; k++) { // soul fire dripping off every bone
                    double q = (k + 0.6) / 7, x = mx + (tips[f][0] - mx) * q, y = my + (tips[f][1] - my) * q;
                    double tall = 3 + Math.sin(age * 0.4 + k * 2 + f * 3 + side) * 1.6;
                    strip(out, mix(0x60FFA0, 0x087848, k / 7.0), true, side, flap, 0, x, y, x + Math.sin(age * 0.2 + k) * 0.8, y - tall, 0.75, 0.04);
                }
            }
        }
    }

    private static void bat(List<Piece> out, int which, double flap, double age) {
        int skinTop = which == 2 ? 0x2C8A38 : which == 7 ? 0x3A1470 : 0xC01428;
        int skinLow = which == 2 ? 0x8A28B0 : which == 7 ? 0x08020F : 0x2A0006;
        int bone = which == 2 ? 0xFF10300F : which == 7 ? 0xFF9040F0 : 0xFF180204;
        int vein = which == 2 ? 0xFF90FF60 : which == 7 ? 0xFFD090FF : 0xFFFF5020;
        double[] elbow = {8, 9}, wrist = {12, 14};
        double[][] tips = {{25, 12}, {22, -2}, {15, -10}, {7, -10}, {1, -5}};
        double pulse = Math.sin(age * 0.15) * 0.5 + 0.5;
        for (int side = -1; side <= 1; side += 2) {
            List<Piece> skin = new ArrayList<>();
            for (int f = 0; f + 1 < tips.length; f++) { // skin stretched between the fingers, scooped at the edge
                double[] a = tips[f], b = tips[f + 1];
                int cuts = 8, rings = 7;
                for (int i = 0; i < cuts; i++) {
                    for (int j = 0; j < rings; j++) {
                        double[][] corner = new double[4][];
                        int[][] at = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
                        for (int k = 0; k < 4; k++) {
                            double s = at[k][0] / (double) cuts, r = at[k][1] / (double) rings;
                            double scoop = 1 - 0.22 * Math.sin(s * Math.PI);
                            double ex = wrist[0] + (a[0] + (b[0] - a[0]) * s - wrist[0]) * scoop;
                            double ey = wrist[1] + (a[1] + (b[1] - a[1]) * s - wrist[1]) * scoop;
                            corner[k] = wing(side, wrist[0] + (ex - wrist[0]) * r, wrist[1] + (ey - wrist[1]) * r, flap, 0);
                        }
                        double r = (j + 0.5) / rings;
                        if (j >= rings - 3 && j < rings - 1 && hash(i * 3 + f * 17, j * 5) > 0.84) continue; // torn
                        int color = mix(skinTop, skinLow, r * 0.95 + Math.abs((i + 0.5) / cuts - 0.5) * 0.3 - 0.1);
                        if (j == rings - 1) color = mix(color, vein, 0.35 + pulse * 0.4);
                        if (which == 7 && hash(i + f * 9, j) > 0.86) color = mix(color, 0xFFFFFF, pulse);
                        quad(skin, color, j == rings - 1, corner[0], corner[1], corner[2], corner[3]);
                    }
                }
            }
            // the inner skin, from the spine out to the arm
            quad(skin, mix(skinTop, skinLow, 0.55), false, wing(side, 0, 1, flap, 0), wing(side, elbow[0], elbow[1], flap, 0),
                    wing(side, wrist[0], wrist[1], flap, 0), wing(side, tips[4][0], tips[4][1], flap, 0));
            thicken(out, skin);
            strip(out, bone, false, side, flap, 0.35, 0, 2, elbow[0], elbow[1], 1.25, 1);
            strip(out, bone, false, side, flap, 0.35, elbow[0], elbow[1], wrist[0], wrist[1], 1, 0.8);
            for (int f = 0; f < 4; f++) {
                strip(out, bone, false, side, flap, 0.35, wrist[0], wrist[1], tips[f][0], tips[f][1], 0.7, 0.12);
                strip(out, vein, true, side, flap, 0.45, wrist[0], wrist[1], tips[f][0], tips[f][1], 0.12, 0.05);
            }
            strip(out, 0xFFE8E0D0, true, side, flap, 0.4, wrist[0], wrist[1], wrist[0] + 1, wrist[1] + 6, 1, 0.05); // claw
            for (int f = 0; f < 4; f++) { // hooked points
                strip(out, 0xFFE8E0D0, false, side, flap, 0.5, tips[f][0], tips[f][1], tips[f][0] + 0.6, tips[f][1] - 2.6, 0.45, 0.04);
            }
        }
    }

    /** Gives the stretched skin a second side a little way behind, so it has body. */
    private static void thicken(List<Piece> out, List<Piece> skin) {
        for (Piece q : skin) {
            float[] v = q.v().clone();
            for (int k = 2; k < 12; k += 3) v[k] += 0.55F;
            out.add(q);
            out.add(new Piece(v, mix(q.color(), 0x000000, 0.35), q.glow()));
        }
    }

    /** A pair of big wings that beat slowly, faster while you move, with sparks drifting off them. */
    static List<Piece> wings(int which, double walk, double age) {
        List<Piece> out = new ArrayList<>();
        double flap = 0.42 + Math.sin(age * 0.11) * 0.25 + Math.sin(age * 0.55) * walk * 0.3;
        switch (which) {
            case 0 -> feathers(out, new int[]{0x2A2830, 0x0C0A10, 0xD0102A}, flap, 1.05, 0, true);
            case 1, 2, 7 -> {
                bat(out, which, flap, age);
                resize(out, 0, 1.12, 0);
            }
            case 3 -> blades(out, 0xFF101820, 0xFF00E8FF, flap, age, false);
            case 4 -> feathers(out, new int[]{0xFFD040, 0xF04000, 0x900008}, flap, 1.08, 0, true);
            case 5 -> blades(out, 0xFF2070C8, 0xFFB8F0FF, flap, age, true);
            case 6 -> blades(out, 0xFF1C0628, 0xFFFF20B0, flap, age, false);
            case 8 -> lightning(out, flap, age);
            case 9 -> mech(out, flap * 0.7, age);
            case 10 -> { // three pairs
                int[] gold = {0xFFF4C0, 0xE8A810, 0x704000};
                feathers(out, gold, flap + 0.25, 0.62, -8, true);
                feathers(out, gold, flap, 0.95, 0, true);
                feathers(out, gold, flap - 0.15, 0.55, 10, true);
            }
            default -> reaper(out, flap, age);
        }
        int[] dust = {0xFFFF2040, 0xFFFF5020, 0xFF90FF60, 0xFF60F0FF, 0xFFFFC030, 0xFFE8FFFF, 0xFFFF60D0, 0xFFC080FF,
                0xFF80D0FF, 0, 0xFFFFE880, 0xFF60FF90};
        if (dust[which] != 0) {
            for (int k = 0; k < 16; k++) {
                double life = (age * (0.012 + hash(k, 1) * 0.01) + hash(k, 2)) % 1;
                double x = (hash(k, 3) - 0.5) * 42, y = 12 + hash(k, 4) * 22 + (which == 5 ? -life : life) * 7;
                spark(out, dust[which], x + Math.sin(age * 0.05 + k) * 1.5, y, -4 - hash(k, 5) * 6,
                        0.55 * Math.sin(life * Math.PI));
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- accessories

    private static void box(List<Piece> out, int color, boolean glow, double cx, double cy, double cz, double hx, double hy, double hz) {
        double x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
        int side = glow ? color : mix(color, 0x000000, 0.18), under = glow ? color : mix(color, 0x000000, 0.35);
        int top = mix(color, 0xFFFFFF, 0.18);
        quad(out, under, glow, p(x0, y0, z0), p(x1, y0, z0), p(x1, y0, z1), p(x0, y0, z1));
        quad(out, side, glow, p(x0, y0, z0), p(x0, y1, z0), p(x0, y1, z1), p(x0, y0, z1));
        quad(out, side, glow, p(x1, y0, z0), p(x1, y1, z0), p(x1, y1, z1), p(x1, y0, z1));
        quad(out, side, glow, p(x0, y0, z0), p(x1, y0, z0), p(x1, y1, z0), p(x0, y1, z0));
        quad(out, top, glow, p(x0, y1, z0), p(x1, y1, z0), p(x1, y1, z1), p(x0, y1, z1));
        quad(out, color, glow, p(x0, y0, z1), p(x1, y0, z1), p(x1, y1, z1), p(x0, y1, z1));
    }

    /** A pointed ear: a pyramid with a soft inside on the front. */
    private static void ear(List<Piece> out, int side, int fur, int inner, int point) {
        double x0 = side * 1.2, x1 = side * 4.6, tipX = side * 3.9, y = 32, high = 35.8;
        double[] a = p(x0, y, 1.6), b = p(x1, y, 1.6), c = p(x1, y, -1.6), d = p(x0, y, -1.6), tip = p(tipX, high, 0);
        quad(out, mix(fur, 0x000000, 0.2), false, d, c, tip, tip);
        quad(out, mix(fur, 0x000000, 0.1), false, a, d, tip, tip);
        quad(out, mix(fur, 0x000000, 0.1), false, b, c, tip, tip);
        quad(out, fur, false, a, b, tip, tip);
        quad(out, inner, false, p(x0 + side * 0.65, y + 0.25, 1.75), p(x1 - side * 0.55, y + 0.25, 1.75),
                p(tipX - side * 0.1, high - 1.2, 0.65), p(tipX - side * 0.1, high - 1.2, 0.65));
        if (point != 0) {
            quad(out, point, false, p(tipX - side * 0.75, high - 1.3, 0.55), p(tipX + side * 0.25, high - 1.3, 0.55), p(tipX, high + 0.1, 0.2), p(tipX, high + 0.1, 0.2));
        }
    }

    private static void ring(List<Piece> out, int color, boolean glow, double y, double rx, double rz, double thick, double high) {
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI / 14, b = (i + 1) * Math.PI / 14;
            double[] o0 = p(Math.cos(a) * rx, y, Math.sin(a) * rz), o1 = p(Math.cos(b) * rx, y, Math.sin(b) * rz);
            double[] i0 = p(Math.cos(a) * (rx - thick), y, Math.sin(a) * (rz - thick)), i1 = p(Math.cos(b) * (rx - thick), y, Math.sin(b) * (rz - thick));
            double[] o2 = p(o0[0], y - high, o0[2]), o3 = p(o1[0], y - high, o1[2]);
            double[] i2 = p(i0[0], y - high, i0[2]), i3 = p(i1[0], y - high, i1[2]);
            double light = 0.5 + 0.5 * Math.sin(a + 0.6); // round it off with light and shade
            quad(out, mix(color, 0xFFFFFF, light * 0.25), glow, i0, i1, o1, o0);
            quad(out, mix(color, 0x000000, (glow ? 0.15 : 0.35) * (1 - light)), glow, o0, o1, o3, o2);
            quad(out, mix(color, 0x000000, glow ? 0.25 : 0.4), glow, i0, i1, i3, i2);
            quad(out, mix(color, 0x000000, glow ? 0.3 : 0.5), glow, i2, i3, o3, o2);
        }
    }

    /** Something for your head (32 pixels up at the top of the head). */
    static List<Piece> head(int which, double age) {
        List<Piece> out = new ArrayList<>();
        double bob = Math.sin(age * 0.1) * 0.35;
        switch (which) {
            case 0, 1, 2, 3 -> {
                int fur = new int[]{0x24222A, 0xFF9CC8, 0xF6F4F8, 0xE87018}[which];
                int inner = new int[]{0xFF7AA8, 0xFFE0EE, 0xFFA8C4, 0xFFF0E0}[which];
                for (int s = -1; s <= 1; s += 2) ear(out, s, 0xFF000000 | fur, 0xFF000000 | inner, which == 3 ? 0xFF2A1A14 : 0);
            }
            case 4 -> {
                for (int s = -1; s <= 1; s += 2) {
                    double flop = s > 0 ? 1.6 + bob : 0;
                    box(out, 0xFFF6F4F8, false, s * 2.1, 34.5, 0, 0.95, 2.5, 0.85);
                    box(out, 0xFFF6F4F8, false, s * (2.1 + flop * 0.5), 38.5 - flop * 0.6, 0, 0.8, 1.7, 0.75);
                    box(out, 0xFFFF9CC0, false, s * 2.1, 35, 0.9, 0.4, 2.2, 0.08);
                }
            }
            case 5 -> { // headset with ears that light up
                box(out, 0xFF26242E, false, 0, 32.7, 0, 4.9, 0.45, 0.8);
                for (int s = -1; s <= 1; s += 2) {
                    box(out, 0xFF26242E, false, s * 4.7, 30.6, 0, 0.35, 1.8, 0.7);
                    box(out, 0xFF32303C, false, s * 5.1, 28, 0, 0.8, 1.8, 1.9);
                    box(out, hue(age * 0.008), true, s * 5.95, 28, 0, 0.08, 1.1, 1.2);
                    ear(out, s, 0xFF32303C, hue(age * 0.008), 0);
                }
            }
            case 6 -> ring(out, 0xFFFFE85A, true, 35.8 + bob, 4.4, 4.4, 1.3, 1.2);
            case 7 -> {
                for (int s = -1; s <= 1; s += 2) {
                    box(out, 0xFF9A0818, false, s * 2.9, 32.7, 1.5, 0.9, 0.8, 0.9);
                    box(out, 0xFFD01428, false, s * 3.5, 34, 1.5, 0.65, 0.8, 0.65);
                    box(out, 0xFFFF4040, true, s * 3.6, 35.2, 1.5, 0.35, 0.65, 0.35);
                }
            }
            case 8 -> {
                ring(out, 0xFFFFC820, false, 34, 4.4, 4.4, 0.7, 2.1);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4 + Math.PI / 2, x = Math.cos(a) * 4.1, z = Math.sin(a) * 4.1;
                    quad(out, 0xFFFFD848, false, p(x - 1, 34, z), p(x + 1, 34, z), p(x, 36.2, z), p(x, 36.2, z));
                    spark(out, i % 2 == 0 ? 0xFFFF2858 : 0xFF40C8FF, x * 1.08, 33.1, z * 1.08, 0.5);
                }
            }
            case 9 -> {
                ring(out, 0xFF2E8A34, false, 32.9, 4.6, 4.6, 0.8, 0.8);
                int[] petals = {0xFFFF7AB0, 0xFFFFFFFF, 0xFFFFD83A, 0xFFB080FF, 0xFFFF6050};
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5, x = Math.cos(a) * 4.4, z = Math.sin(a) * 4.4;
                    for (int k = 0; k < 5; k++) {
                        double b = k * Math.PI * 2 / 5 + i;
                        box(out, petals[i % 5], false, x + Math.cos(b) * 0.65, 33.3 + Math.sin(b) * 0.65, z, 0.42, 0.42, 0.42);
                    }
                    box(out, 0xFFFFC000, false, x * 1.08, 33.3, z * 1.08, 0.35, 0.35, 0.35);
                }
            }
            case 10 -> {
                for (int i = 0; i < 20; i++) {
                    double a = i * Math.PI / 10, s = Math.sin(a), hx = 16 * s * s * s;
                    double hz = 13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a);
                    box(out, mix(0xFF4088, 0xFFA0D0, Math.sin(age * 0.15 + i) * 0.5 + 0.5), true, hx * 0.29, 35.6 + bob, hz * 0.29, 0.5, 0.4, 0.5);
                }
            }
            default -> { // strawberry hat
                double[] wide = {4.9, 5, 4.4, 3.4, 2}, high = {32.2, 33.4, 34.6, 35.6, 36.4};
                for (int k = 0; k < 5; k++) {
                    box(out, 0xFFE8203C, false, 0, high[k], 0, wide[k], 0.65, wide[k]);
                    for (int i = -1; i <= 1; i += 2) {
                        box(out, 0xFFFFE890, true, i * wide[k] * 0.5, high[k], wide[k] + 0.05, 0.22, 0.28, 0.05);
                        box(out, 0xFFFFE890, true, i * (wide[k] + 0.05), high[k], i * wide[k] * 0.3, 0.05, 0.28, 0.22);
                    }
                }
                box(out, 0xFF2E9A34, false, 0, 37.2, 0, 2.4, 0.3, 0.7);
                box(out, 0xFF2E9A34, false, 0, 37.2, 0, 0.7, 0.3, 2.4);
                box(out, 0xFF3AB040, false, 0, 38.1, 0, 0.4, 0.8, 0.4);
            }
        }
        return out;
    }

    /** A cat tail that swishes; it takes the colour of the ears you picked. */
    static List<Piece> tail(int head, double age) {
        List<Piece> out = new ArrayList<>();
        int fur = head == 1 ? 0xFFFF9CC8 : head == 2 ? 0xFFF6F4F8 : head == 3 ? 0xFFE87018 : 0xFF24222A;
        for (int i = 0; i < 18; i++) {
            double u = i / 17.0;
            double x = Math.sin(age * 0.09 - u * 2.5) * 3.2 * u, y = 12 - Math.sin(u * 2.4) * 3.2 + u * u * 9, z = -2.4 - Math.sin(u * 1.9) * 7;
            double r = head == 3 ? 0.6 + Math.sin(u * 3) * 0.9 : 0.75 - u * 0.15;
            box(out, i > 14 && head == 3 ? 0xFFF6F4F8 : fur, false, x, y, z, r, r, r);
        }
        return out;
    }

    /** A piece turned about the middle, for the menu. */
    static Piece turn(Piece q, double angle) {
        float[] v = q.v().clone();
        double c = Math.cos(angle), n = Math.sin(angle);
        for (int k = 0; k < 12; k += 3) {
            double x = v[k], z = v[k + 2];
            v[k] = (float) (x * c + z * n);
            v[k + 2] = (float) (-x * n + z * c);
        }
        return new Piece(v, q.color(), q.glow());
    }

    /** A plain head to try hats on in the menu. */
    static List<Piece> mannequin() {
        List<Piece> out = new ArrayList<>();
        box(out, 0xFFC89878, false, 0, 28, 0, 4, 4, 4);
        box(out, 0xFF6A4630, false, 0, 31.2, -0.1, 4.05, 0.85, 4.15);
        for (int s = -1; s <= 1; s += 2) box(out, 0xFF2A2A40, false, s * 1.9, 27.8, 4.05, 0.55, 0.55, 0.05);
        return out;
    }
}
