package me.donutprofit;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

/** Paints the end crystal and PvP item textures. Plain Java, so nothing extra has to be shipped as pictures. */
final class LookArt {
    static final String[] CRYSTALS = {"Ruby", "Sapphire", "Emerald", "Amethyst", "Gold", "Ice", "Lava", "Void",
            "Sakura", "Toxic", "Ocean", "Sunset", "Galaxy", "Blood Moon", "Mint", "Bubblegum", "Obsidian", "Angel",
            "Demon", "Electric", "Forest", "Candy", "Shadow", "Rainbow"};
    /** glass frame, core, base, pattern on the core */
    private static final int[][] CRYSTAL = {
            {0xFF3355, 0xC4002F, 0x3A0A14, 0}, {0x55A8FF, 0x1546D6, 0x0A1638, 0}, {0x4CF09A, 0x069A4E, 0x08301C, 0},
            {0xC98BFF, 0x7522C9, 0x200A38, 0}, {0xFFD84A, 0xE39A00, 0x3A2A06, 1}, {0xD8F6FF, 0x6FD0F5, 0x27506A, 3},
            {0xFF9A24, 0xE02800, 0x1E0E0A, 2}, {0x8A5CFF, 0x0A0414, 0x07040C, 4}, {0xFFC2DC, 0xFF6FAE, 0x5A2A3C, 3},
            {0xB6FF2E, 0x3E8F00, 0x16240A, 2}, {0x49E0E0, 0x036C94, 0x062830, 2}, {0xFFB35A, 0xD93E7A, 0x2E1038, 1},
            {0x9FB4FF, 0x2A1466, 0x0B0720, 4}, {0xFF5A4A, 0x5C0008, 0x140305, 0}, {0xB8FFE4, 0x34C9A0, 0x0E3A30, 1},
            {0xFF9BF0, 0x54D8FF, 0x3A2450, 1}, {0x7A5CA8, 0x2A1840, 0x0C0812, 2}, {0xFFFFFF, 0xFFE9A0, 0x8A7A48, 3},
            {0xFF2A2A, 0x1A0000, 0x240404, 3}, {0xFFF55A, 0x16B8FF, 0x101C30, 1}, {0x9CE060, 0x2E6A20, 0x2A1A0A, 2},
            {0xFFFFFF, 0xFF4466, 0x2A7A8A, 1}, {0x6A6A7A, 0x101016, 0x050507, 4}, {0xFFFFFF, 0xFF0000, 0x181820, 5}};

    static final String[] PVP = {"Crimson", "Frost", "Emerald", "Amethyst", "Gold Rush", "Inferno", "Void",
            "Sakura", "Toxic", "Ocean", "Galaxy", "Candy", "Midnight", "Angel", "Neon", "Rainbow"};
    /** bright edge, main, deep */
    private static final int[][] LOOK = {
            {0xFFB0B8, 0xE01436, 0x4A0210}, {0xFFFFFF, 0x66CCFF, 0x0E3A70}, {0xC8FFDD, 0x14C766, 0x04401E},
            {0xF0D4FF, 0x9B42E8, 0x2E0A52}, {0xFFF6B8, 0xFFBE14, 0x6A3C00}, {0xFFE46A, 0xFF4E00, 0x3C0600},
            {0xB48CFF, 0x2A1250, 0x05010C}, {0xFFF0F6, 0xFF84B8, 0x7A1E48}, {0xEEFF8A, 0x6CD800, 0x163A00},
            {0xAEFFF4, 0x0CA6B8, 0x03304A}, {0xFFC8F4, 0x4A34C0, 0x0A0430}, {0xFFFFFF, 0xFF5CA8, 0x2AA6C8},
            {0x9FC4FF, 0x1C2E66, 0x04071A}, {0xFFFFFF, 0xF4E4A8, 0x9A7A34}, {0x00FFF0, 0xFF00C8, 0x140028},
            {0xFFFFFF, 0xFF0000, 0x200020}};
    static final String[] ITEMS = {"netherite_sword", "diamond_sword", "mace", "netherite_pickaxe",
            "totem_of_undying", "golden_apple", "ender_pearl", "experience_bottle", "end_crystal"};

    static int main(int look) { return 0xFF000000 | LOOK[look][1]; }
    static int crystalColor(int c) { return 0xFF000000 | CRYSTAL[c][c == 7 || c == 18 || c == 22 ? 0 : 1]; }

    private static int mix(int a, int b, double f) {
        f = Math.max(0, Math.min(1, f));
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= (int) (((a >> s) & 255) * (1 - f) + ((b >> s) & 255) * f) << s;
        return out;
    }

    private static int hue(double h) {
        int out = 0;
        for (int i = 0; i < 3; i++) {
            double v = Math.abs(((h + (3 - i) / 3.0) % 1) * 6 - 3) - 1;
            out = out << 8 | (int) (255 * Math.max(0, Math.min(1, v)));
        }
        return out;
    }

    private static double hash(int x, int y) {
        int n = x * 374761393 + y * 668265263;
        n = (n ^ (n >>> 13)) * 1274126177;
        return ((n ^ (n >>> 16)) & 0xFFFF) / 65535.0;
    }

    private static double noise(double x, double y) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double fx = x - ix, fy = y - iy;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = hash(ix, iy) + (hash(ix + 1, iy) - hash(ix, iy)) * fx;
        double b = hash(ix, iy + 1) + (hash(ix + 1, iy + 1) - hash(ix, iy + 1)) * fx;
        return a + (b - a) * fy;
    }

    // ---- end crystal entity texture: 64x32 layout, sixteen times the detail ----
    static final int CW = 1024, CH = 512;

    static int[] crystal(int which) {
        int[] c = CRYSTAL[which];
        int[] out = new int[CW * CH];
        for (int y = 0; y < CH; y++) {
            for (int x = 0; x < CW; x++) {
                double u = x / 16.0, v = y / 16.0;
                int[] f;
                if ((f = face(u, v, 0, 0, 8, 8, 8)) != null) out[y * CW + x] = glass(which, c, u - f[0], v - f[1], f[2], f[3]);
                else if ((f = face(u, v, 32, 0, 8, 8, 8)) != null) out[y * CW + x] = core(which, c, u - f[0], v - f[1]);
                else if ((f = face(u, v, 0, 16, 12, 4, 12)) != null) out[y * CW + x] = base(c, u - f[0], v - f[1], f[2], f[3]);
            }
        }
        return out;
    }

    /** Which side of a box a point of the sheet belongs to: {left, top, width, height}, or null. */
    private static int[] face(double u, double v, int tu, int tv, int w, int h, int d) {
        double a = u - tu, b = v - tv;
        if (a < 0 || b < 0) return null;
        if (b < d) {
            if (a >= d && a < d + w) return new int[]{tu + d, tv, w, d};
            if (a >= d + w && a < d + 2 * w) return new int[]{tu + d + w, tv, w, d};
        } else if (b < d + h) {
            int[] from = {0, d, d + w, 2 * d + w, 2 * d + 2 * w};
            for (int i = 0; i < 4; i++) {
                if (a >= from[i] && a < from[i + 1]) return new int[]{tu + from[i], tv + d, from[i + 1] - from[i], h};
            }
        }
        return null;
    }

    private static int glass(int which, int[] c, double x, double y, int w, int h) {
        double edge = Math.min(Math.min(x, w - x), Math.min(y, h - y));
        int tint = which == 23 ? hue((x + y) / 16) : c[0];
        if (edge < 0.9) {
            int col = edge < 0.22 ? mix(tint, 0x000000, 0.55) : edge < 0.5 ? mix(tint, 0xFFFFFF, 0.45) : tint;
            return 0xFF000000 | col;
        }
        double corner = Math.min(x, w - x) + Math.min(y, h - y);
        if (corner < 2.9) return 0xFF000000 | mix(tint, 0x000000, corner < 2.6 ? 0.05 : 0.5); // corner braces
        double glint = x + y;
        return glint > 3.6 && glint < 4.1 || glint > 4.5 && glint < 4.75 ? 0xFF000000 | mix(tint, 0xFFFFFF, 0.8) : 0;
    }

    private static int core(int which, int[] c, double x, double y) {
        double dx = x - 4, dy = y - 4, r = Math.hypot(dx, dy) / 5.66;
        int main = which == 23 ? hue((Math.atan2(dy, dx) / (2 * Math.PI) + 1.5 + r) % 1) : c[1];
        int col = mix(mix(c[0], 0xFFFFFF, 0.5), main, r * 2.1);
        col = mix(col, mix(main, 0x000000, 0.6), (r - 0.55) * 2.2);
        switch (c[3]) {
            case 0 -> { if ((Math.abs(dx) + Math.abs(dy)) % 1.4 < 0.22) col = mix(col, 0xFFFFFF, 0.35); } // cut gem
            case 1 -> { if (((x + y) % 2.4) < 0.8) col = mix(col, c[0], 0.6); } // stripes
            case 2 -> col = mix(col, c[0], (noise(x * 1.6, y * 1.6) - 0.5) * 2.4); // molten blotches
            case 3 -> { // a star
                if (Math.abs(dx * dy) < 0.35 && r < 0.6) col = mix(col, 0xFFFFFF, 0.9 - r);
            }
            case 4 -> { if (hash((int) (x * 5), (int) (y * 5)) > 0.94) col = mix(col, 0xFFFFFF, 0.85); } // stars
            default -> { }
        }
        if (Math.min(Math.min(x, 8 - x), Math.min(y, 8 - y)) < 0.35) col = mix(col, 0x000000, 0.4);
        return 0xFF000000 | col;
    }

    private static int base(int[] c, double x, double y, int w, int h) {
        double edge = Math.min(Math.min(x, w - x), Math.min(y, h - y));
        int col = mix(c[2], 0xFFFFFF, (noise(x * 2.2, y * 2.2) - 0.5) * 0.35);
        if (edge < 0.4) col = mix(c[2], 0x000000, 0.5);
        else if (edge < 0.75) col = mix(c[2], c[0], 0.55);
        if (h == 4 && Math.abs(y - 2) < 0.28 && (x % 3) > 0.8) col = mix(c[0], 0xFFFFFF, 0.25); // glowing runes
        if (h == 12 && Math.abs(Math.hypot(x - 6, y - 6) - 3.4) < 0.3) col = mix(c[0], c[1], 0.3);
        return 0xFF000000 | col;
    }

    // ---- item icons, drawn on a 16x16 board at 256x256 ----

    private static double segment(double x, double y, double ax, double ay, double bx, double by) {
        double t = ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) * (bx - ax) + (by - ay) * (by - ay));
        t = Math.max(0, Math.min(1, t));
        return Math.hypot(x - ax - (bx - ax) * t, y - ay - (by - ay) * t);
    }

    private static double box(double x, double y, double cx, double cy, double hx, double hy) {
        return Math.max(Math.abs(x - cx) - hx, Math.abs(y - cy) - hy);
    }

    /** One point of an item: 0 for empty, else a colour. */
    private static int pixel(String item, int look, double x, double y, boolean[] solid) {
        int hi = LOOK[look][0], mid = LOOK[look][1], low = LOOK[look][2];
        if (look == 15) mid = hue((x + y) / 22);
        double shine = (x - y) / 16; // light falls from the top left
        int body = mix(mid, shine > 0 ? low : hi, Math.abs(shine) * 0.9);
        int grip = mix(low, 0x000000, 0.3);
        double d;
        solid[0] = true;
        switch (item) {
            case "netherite_sword", "diamond_sword" -> {
                boolean wide = item.startsWith("netherite");
                double along = (x - y + 16) / 32, half = (wide ? 1.55 : 1.15) * Math.min(1, (1 - along) * 5);
                double blade = segment(x, y, 6, 10, 14.3, 1.7) - half;
                if (segment(x, y, 3.4, 8.2, 7.8, 12.6) < 0.8) return mix(mid, hi, (x + y) % 2 < 1 ? 0.6 : 0.1); // guard
                if (segment(x, y, 2.2, 13.8, 5.2, 10.8) < 0.75) {
                    return (x - y + 32) % 1.4 < 0.5 ? mix(grip, mid, 0.5) : grip;
                }
                if (Math.hypot(x - 2, y - 14) < 1.25) return mix(mid, hi, 0.4);
                if (blade < 0) {
                    double off = (x + y - 16) / 2;
                    if (Math.abs(off) < 0.22) return mix(low, mid, 0.4); // fuller down the middle
                    if (blade > -0.45) return mix(hi, mid, off > 0 ? 0.7 : 0);
                    return mix(body, hi, Math.max(0, noise(x * 1.3, y * 1.3) - 0.65));
                }
            }
            case "mace" -> {
                if (segment(x, y, 2.2, 13.8, 9, 7) < 0.8) return (x - y + 32) % 1.6 < 0.6 ? mix(grip, mid, 0.4) : grip;
                double hx = (x - 10.6 + y - 5.4) / 1.414, hy = (x - 10.6 - (y - 5.4)) / 1.414;
                if (Math.max(Math.abs(hx), Math.abs(hy)) < 3.3) {
                    if (Math.max(Math.abs(hx), Math.abs(hy)) > 2.6) return mix(low, mid, 0.5);
                    if (Math.abs(hx) + Math.abs(hy) < 1.4) return hi;
                    return body;
                }
                for (double[] s : new double[][]{{14.6, 5.4}, {10.6, 1.4}, {14, 2}}) {
                    if (segment(x, y, 10.6, 5.4, s[0], s[1]) < 0.65) return hi;
                }
            }
            case "netherite_pickaxe" -> {
                if (segment(x, y, 2.2, 13.8, 11, 5) < 0.75) return (x - y + 32) % 2 < 0.7 ? mix(grip, mid, 0.4) : grip;
                double r = Math.hypot(x - 5.4, y - 10.6), a = Math.atan2(y - 10.6, x - 5.4);
                double t = (a + Math.PI / 2 + 0.25) / (Math.PI / 2 + 0.5);
                if (t > -0.12 && t < 1.12) {
                    double half = 1.15 * Math.sin(Math.PI * Math.max(0.04, Math.min(0.96, (t + 0.12) / 1.24)));
                    if (Math.abs(r - 8.3) < half) return r > 8.5 ? mix(hi, mid, 0.25) : mix(mid, low, (8.5 - r) * 0.5);
                }
            }
            case "totem_of_undying" -> {
                if (box(x, y, 5.6, 5, 0.75, 0.55) < 0 || box(x, y, 10.4, 5, 0.75, 0.55) < 0) return 0xFFFFFF;
                if (box(x, y, 8, 7.2, 1, 0.5) < 0) return low;
                d = Math.min(box(x, y, 8, 5, 3.6, 3.6), box(x, y, 8, 12, 2.4, 3.4));
                d = Math.min(d, segment(x, y, 5.6, 10, 1.9, 8.4) - 1.25);
                d = Math.min(d, segment(x, y, 10.4, 10, 14.1, 8.4) - 1.25);
                if (d < 0) {
                    if (Math.abs(x - 8) + Math.abs(y - 11) < 1.5) return mix(hi, 0xFFFFFF, 0.5); // chest jewel
                    if (box(x, y, 8, 2.1, 3.6, 0.7) < 0) return mix(hi, mid, 0.2);
                    if (d > -0.4) return mix(mid, low, 0.55);
                    return mix(body, hi, (y % 2.2) < 0.4 ? 0.3 : 0);
                }
            }
            case "golden_apple" -> {
                if (segment(x, y, 8, 5, 9.6, 1.6) < 0.5) return 0x5A3416;
                if (Math.hypot((x - 11.4) / 1.9, (y - 2.8) / 1.0) < 1) return mix(0x7CE04A, 0x2C7A1E, (x - 10) / 3);
                d = Math.min(Math.hypot(x - 6, y - 9.2) - 4.4, Math.hypot(x - 10, y - 9.2) - 4.4);
                if (d < 0) {
                    if (Math.hypot(x - 5, y - 7.4) < 1.2) return mix(hi, 0xFFFFFF, 0.7);
                    return mix(mix(hi, mid, Math.hypot(x - 5.4, y - 7.6) / 5), low, (d + 1.6) / 2.4);
                }
            }
            case "ender_pearl" -> {
                d = Math.hypot(x - 8, y - 8) - 6;
                if (d < 0) {
                    double swirl = Math.sin(Math.atan2(y - 8, x - 8) * 3 + Math.hypot(x - 8, y - 8) * 1.3);
                    if (Math.hypot(x - 5.6, y - 5.6) < 1.2) return mix(hi, 0xFFFFFF, 0.6);
                    int col = mix(mid, swirl > 0 ? hi : low, Math.abs(swirl) * 0.55);
                    return mix(col, low, (d + 2) / 2);
                }
            }
            case "experience_bottle" -> {
                if (box(x, y, 8, 2.4, 1.5, 1.1) < 0) return 0xA8743C;
                d = Math.min(Math.hypot(x - 8, y - 10) - 4.8, box(x, y, 8, 5, 1.7, 2));
                if (d < 0) {
                    if (d > -0.55) return mix(0xE8F8FF, hi, 0.4);
                    if (Math.hypot(x - 6, y - 8.4) < 0.9) return 0xFFFFFF;
                    if (y > 7.6) return mix(hi, mid, (y - 7.6) / 4 + (noise(x, y) - 0.5));
                    solid[0] = false;
                    return 0xD8F0FF;
                }
            }
            default -> { // the end crystal in your hand
                double gem = Math.abs(x - 8) + Math.abs(y - 7.4);
                if (gem < 3.4) return mix(mix(hi, 0xFFFFFF, 0.4), mid, gem / 2.6);
                if (gem > 5.6 && gem < 6.6) return mix(hi, mid, Math.abs(x - 8) / 5);
                if (box(x, y, 8, 14.6, 4, 1.1) < 0) return mix(low, mid, y < 14.2 ? 0.7 : 0.15);
            }
        }
        return -1;
    }

    static final int SIZE = 256;

    /** A 256x256 icon with a dark outline and smooth edges, as ARGB. */
    static int[] item(String name, int look) {
        int[] out = new int[SIZE * SIZE];
        boolean[] solid = new boolean[1];
        for (int py = 0; py < SIZE; py++) {
            for (int px = 0; px < SIZE; px++) {
                int r = 0, g = 0, b = 0, n = 0, a = 0;
                for (int s = 0; s < 4; s++) {
                    int col = pixel(name, look, (px + 0.25 + s % 2 * 0.5) / 16.0, (py + 0.25 + s / 2 * 0.5) / 16.0, solid);
                    if (col < 0) continue;
                    r += col >> 16 & 255;
                    g += col >> 8 & 255;
                    b += col & 255;
                    a += solid[0] ? 255 : 110;
                    n++;
                }
                if (n > 0) out[py * SIZE + px] = a / 4 << 24 | r / n << 16 | g / n << 8 | b / n;
            }
        }
        int[] edged = out.clone();
        int outline = 0xFF000000 | mix(LOOK[look][2], 0x000000, 0.55);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (out[y * SIZE + x] >>> 24 > 200) continue;
                near:
                for (int k = 0; k < 16; k++) {
                    int nx = x + (int) Math.round(Math.cos(k * Math.PI / 8) * 6);
                    int ny = y + (int) Math.round(Math.sin(k * Math.PI / 8) * 6);
                    if (nx >= 0 && ny >= 0 && nx < SIZE && ny < SIZE && out[ny * SIZE + nx] >>> 24 > 200) {
                        edged[y * SIZE + x] = outline;
                        break near;
                    }
                }
            }
        }
        return edged;
    }

    /** ARGB pixels as a PNG file. */
    static byte[] png(int[] argb, int w, int h) throws IOException {
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        try (DeflaterOutputStream z = new DeflaterOutputStream(packed)) {
            byte[] row = new byte[1 + w * 4];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int p = argb[y * w + x];
                    row[1 + x * 4] = (byte) (p >> 16);
                    row[2 + x * 4] = (byte) (p >> 8);
                    row[3 + x * 4] = (byte) p;
                    row[4 + x * 4] = (byte) (p >>> 24);
                }
                z.write(row);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10});
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(head);
        d.writeInt(w);
        d.writeInt(h);
        d.write(new byte[]{8, 6, 0, 0, 0});
        chunk(out, "IHDR", head.toByteArray());
        chunk(out, "IDAT", packed.toByteArray());
        chunk(out, "IEND", new byte[0]);
        return out.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream out, String type, byte[] data) throws IOException {
        DataOutputStream d = new DataOutputStream(out);
        d.writeInt(data.length);
        byte[] name = type.getBytes("US-ASCII");
        d.write(name);
        d.write(data);
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        d.writeInt((int) crc.getValue());
    }
}
