package me.donutprofit;

import java.util.function.Function;

/**
 * A little Minecraft view for the weather menu: a real block world, looked at in true perspective and painted
 * with the game's own block textures (so a resource pack shows up in it too).
 */
final class McScene {
    private static final int X = 96, Y = 32, Z = 72;

    private static final int AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, COBBLE = 4, PLANKS = 5, LOG = 6, LEAVES = 7,
            ROOF = 8, GLASS = 9, GLOW = 10, WATER = 11, SAND = 12, CACTUS = 13, PATH = 14, DOOR = 15, PANE = 16;

    // top, side, bottom
    private static final String[][] FACES = {null,
            {"grass_block_top", "grass_block_side", "dirt"}, {"dirt", "dirt", "dirt"}, {"stone", "stone", "stone"},
            {"cobblestone", "cobblestone", "cobblestone"}, {"oak_planks", "oak_planks", "oak_planks"},
            {"oak_log_top", "oak_log", "oak_log_top"}, {"oak_leaves", "oak_leaves", "oak_leaves"},
            {"dark_oak_planks", "dark_oak_planks", "dark_oak_planks"}, {"glass", "glass", "glass"},
            {"glowstone", "glowstone", "glowstone"}, {"water_still", "water_still", "water_still"},
            {"sand", "sand", "sand"}, {"cactus_top", "cactus_side", "cactus_bottom"},
            {"dirt_path_top", "dirt_path_side", "dirt"}, {"oak_door_bottom", "oak_door_bottom", "oak_planks"},
            {"glass", "glass", "glass"}};
    private static final int[] PLAIN = {0, 0xFF6AA84A, 0xFF866043, 0xFF7D7D7D, 0xFF6E6E6E, 0xFFA2824E, 0xFF6B5130,
            0xFF3F7A2A, 0xFF442C16, 0x00000000, 0xFFF9D49C, 0xFF3F66C8, 0xFFDBD3A0, 0xFF587A32, 0xFF947A42,
            0xFF8A6A3A, 0xFFFFD27A};

    /** The aurora sky's picture, six sides of a cube three across and two down, or null. */
    private int[] aurora;
    private static final int SIDE = 768;

    /** What the aurora sky shows in this direction: the same picture the game hangs overhead. */
    private static int overhead(int[] picture, double x, double y, double z) {
        double[][] sides = {{x, y, z}, {x, z, -y}, {x, -z, y}, {x, -y, -z}, {y, -x, z}, {-y, x, z}};
        for (int i = 0; i < 6; i++) {
            double[] p = sides[i];
            if (p[1] >= 0 || -p[1] < Math.abs(p[0]) || -p[1] < Math.abs(p[2])) continue;
            double u = Math.max(0, Math.min(SIDE - 1.001, (p[0] / -p[1] + 1) / 2 * SIDE - 0.5));
            double v = Math.max(0, Math.min(SIDE - 1.001, (p[2] / -p[1] + 1) / 2 * SIDE - 0.5));
            int at = (i / 3 * SIDE + (int) v) * SIDE * 3 + i % 3 * SIDE + (int) u, row = SIDE * 3;
            double fu = u - (int) u, fv = v - (int) v;
            return mix(mix(picture[at], picture[at + 1], fu), mix(picture[at + row], picture[at + row + 1], fu), fv);
        }
        return 0xFF000000;
    }

    private final byte[] world = new byte[X * Y * Z];
    private final int[] height = new int[X * Z];

    private void set(int x, int y, int z, int block) {
        if (x >= 0 && y >= 0 && z >= 0 && x < X && y < Y && z < Z) world[(y * Z + z) * X + x] = (byte) block;
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, int block) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) set(x, y, z, block);
    }

    private McScene(boolean desert) {
        for (int x = 0; x < X; x++) {
            for (int z = 0; z < Z; z++) {
                double far = Math.max(0, z - 30) / 12.0 + Math.max(0, Math.abs(x - 48) - 20) / 14.0;
                int top = 6 + (int) Math.max(0, far * (1.4 + Math.sin(x / 7.0) + Math.sin(z / 5.0 + x / 13.0)));
                top = Math.min(top, 16);
                height[z * X + x] = top;
                fill(x, 0, z, x, top - 4, z, STONE);
                fill(x, top - 3, z, x, top - 1, z, desert ? SAND : DIRT);
                set(x, top, z, desert ? SAND : GRASS);
            }
        }
        // a pond, a path up to the door
        for (int x = 31; x < 47; x++) {
            for (int z = 21; z < 31; z++) {
                if (Math.hypot((x - 38) / 7.5, (z - 25.5) / 4.2) < 1) {
                    set(x, 6, z, WATER);
                    if (Math.hypot((x - 38) / 7.5, (z - 25.5) / 4.2) > 0.75 && !desert) set(x, 5, z, DIRT);
                }
            }
        }
        if (desert) {
            for (int[] c : new int[][]{{40, 28, 3}, {72, 22, 4}, {23, 34, 3}, {66, 38, 2}}) {
                int base = height[c[1] * X + c[0]];
                fill(c[0], base + 1, c[1], c[0], base + c[2], c[1], CACTUS);
            }
        }
    }

    /** What the weather does to the world: colours, textures, light. */
    record Look(int skyTop, int skyLow, boolean snowy, boolean desert, boolean night, boolean cherry,
                int leafTint, int grassTint, double fog, boolean aurora, double light, int hue, double shade) {}

    private static int mix(int a, int b, double f) {
        f = Math.max(0, Math.min(1, f));
        int out = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) {
            int from = a >> s & 255, to = b >> s & 255;
            out |= (int) (from + (to - from) * f) << s;
        }
        return out;
    }

    private static int times(int color, int tint, double light) {
        int out = color & 0xFF000000;
        for (int s = 0; s <= 16; s += 8) {
            out |= (int) Math.min(255, (color >> s & 255) * (tint >> s & 255) / 255.0 * light) << s;
        }
        return out;
    }

    private static double noise(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535.0;
    }

    /**
     * Paints the view as ARGB pixels. textures hands back a 16 by 16 picture for a block texture's name, or
     * null, in which case that block is drawn in its plain colour.
     */
    static int[] render(Look look, int w, int h, Function<String, int[]> textures, int[] aurora) {
        McScene s = new McScene(look.desert());
        s.aurora = aurora;
        int[] out = new int[w * h];
        double focal = w * 0.62, horizon = h * 0.47;
        double ex = 48.5, ey = 11.6, ez = 1.5;
        // every line on whichever processor is free, four rays a pixel so edges come out smooth
        java.util.stream.IntStream.range(0, h).parallel().forEach(py -> {
            for (int px = 0; px < w; px++) {
                int red = 0, green = 0, blue = 0;
                for (int k = 0; k < 4; k++) {
                    double fx = px + 0.25 + (k & 1) * 0.5, fy = py + 0.25 + (k >> 1) * 0.5;
                    double dx = (fx - w / 2.0) / focal, dy = (horizon - fy) / focal, dz = 1;
                    double len = Math.sqrt(dx * dx + dy * dy + 1);
                    int c = s.ray(look, textures, ex, ey, ez, dx / len, dy / len, dz / len, w, h);
                    red += c >> 16 & 255;
                    green += c >> 8 & 255;
                    blue += c & 255;
                }
                out[py * w + px] = 0xFF000000 | red / 4 << 16 | green / 4 << 8 | blue / 4;
            }
        });
        return out;
    }

    /** Every block picture a view might need. */
    static java.util.Set<String> textureNames() {
        java.util.Set<String> names = new java.util.HashSet<>(java.util.List.of("snow", "ice", "grass_block_snow",
                "cherry_leaves", "cherry_log", "cherry_log_top", "oak_door_top"));
        for (String[] faces : FACES) {
            if (faces != null) names.addAll(java.util.List.of(faces));
        }
        return names;
    }

    /** Smoothly varying value between 0 and 1 across the ground. */
    private static double drift(double x, double z) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double near = noise(ix, iz) + (noise(ix + 1, iz) - noise(ix, iz)) * fx;
        double far = noise(ix, iz + 1) + (noise(ix + 1, iz + 1) - noise(ix, iz + 1)) * fx;
        return near + (far - near) * fz;
    }

    /** Brightens without washing out: dark parts come up the most. */
    private static int lift(int c) {
        int out = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) {
            double v = (c >> s & 255) / 255.0;
            out |= (int) Math.round(255 * (1 - Math.pow(1 - v, 1.55))) << s;
        }
        return out;
    }

    private int sky(Look look, double dx, double dy, double dz, int px, int py, int w, int h) {
        if (aurora != null) { // looking a bit higher than level, so more of it is in the picture
            int c = overhead(aurora, dx, Math.max(-0.05, dy * 2.3), dz);
            if (look.aurora()) c = lift(c);
            return look.fog() > 0.3 ? mix(c, look.skyLow(), look.fog() * 0.4) : c;
        }
        int c = mix(look.skyLow(), look.skyTop(), dy * 3.4);
        if (look.night() && noise(px, py) > 0.9965 && dy > 0.02) c = mix(c, 0xFFFFFF, 0.5 + noise(py, px) * 0.5);
        double sx = dx / dz, sy = dy / dz;
        if (look.night()) { // the square moon
            if (Math.abs(sx + 0.52) < 0.03 && Math.abs(sy - 0.24) < 0.03) c = 0xFFE8ECF4;
        } else if (look.fog() < 0.3 && Math.abs(sx + 0.5) < 0.035 && Math.abs(sy - 0.22) < 0.035) {
            c = 0xFFFFF6B8;
        }
        if (dy > 0.015) { // flat blocky clouds, like the game's
            double far = 30 / dy;
            int cx = (int) Math.floor(dx * far / 14), cz = (int) Math.floor(dz * far / 14);
            if (noise(cx / 2 + 91, cz / 2 + 17) * 0.6 + noise(cx, cz) * 0.4 > 0.58 - look.fog() * 0.3) {
                c = mix(c, mix(0xFFFFFF, look.skyLow(), 0.25 + (look.night() ? 0.65 : 0)), 0.75 - Math.min(0.6, far / 900));
            }
        }
        return c;
    }

    private int ray(Look look, Function<String, int[]> textures, double ex, double ey, double ez, double dx, double dy,
                    double dz, int w, int h) {
        int x = (int) ex, y = (int) ey, z = (int) ez;
        int stepX = dx > 0 ? 1 : -1, stepY = dy > 0 ? 1 : -1, stepZ = dz > 0 ? 1 : -1;
        double ax = Math.abs(1 / dx), ay = Math.abs(1 / dy), az = Math.abs(1 / dz);
        double tx = (dx > 0 ? x + 1 - ex : ex - x) * ax, ty = (dy > 0 ? y + 1 - ey : ey - y) * ay,
                tz = (dz > 0 ? z + 1 - ez : ez - z) * az;
        for (int i = 0; i < 220; i++) {
            int side; // 0 = an x face, 1 = top or bottom, 2 = a z face
            double t;
            if (tx < ty && tx < tz) {
                x += stepX;
                t = tx;
                tx += ax;
                side = 0;
            } else if (ty < tz) {
                y += stepY;
                t = ty;
                ty += ay;
                side = 1;
            } else {
                z += stepZ;
                t = tz;
                tz += az;
                side = 2;
            }
            if (x < 0 || x >= X || z >= Z || y < 0 || y >= Y && stepY > 0) break;
            if (y >= Y) continue;
            int block = world[(y * Z + z) * X + x];
            if (block == AIR) continue;
            double hx = ex + dx * t - x, hy = ey + dy * t - y, hz = ez + dz * t - z;
            double u = side == 0 ? hz : hx, v = side == 1 ? hz : 1 - hy;
            boolean top = side == 1 && stepY < 0, bottom = side == 1 && stepY > 0;
            String name = FACES[block][top ? 0 : bottom ? 2 : 1];
            if (block == DOOR && y == 8) name = "oak_door_top";
            int tint = 0xFFFFFF;
            if (block == LEAVES) {
                if (look.cherry()) name = "cherry_leaves";
                else tint = look.leafTint();
            }
            if (block == LOG && look.cherry()) name = top || bottom ? "cherry_log_top" : "cherry_log";
            if (block == GRASS) {
                if (look.snowy()) name = top ? "snow" : bottom ? "dirt" : "grass_block_snow";
                else if (top) tint = look.grassTint();
            }
            if (block == ROOF && look.snowy() && top) name = "snow";
            if (block == LEAVES && look.snowy() && top && (y + 1 >= Y || world[((y + 1) * Z + z) * X + x] == AIR)) {
                name = "snow";
                tint = 0xFFFFFF;
            }
            if (block == PATH && look.snowy()) name = top ? "snow" : name;
            if (block == WATER) tint = 0x3F76E4;
            if (block == WATER && look.snowy()) {
                name = "ice";
                tint = 0xFFFFFF;
            }
            int[] tex = textures.apply(name);
            int color = tex == null || tex.length < 256 ? PLAIN[block]
                    : tex[(Math.min(15, Math.max(0, (int) (v * 16)))) * 16 + Math.min(15, Math.max(0, (int) (u * 16)))];
            if (block == PANE) color = (color >>> 24) < 128 ? (v < 0.5 ? 0xFFFFE0A0 : 0xFFF2B860) : 0xFF8A7A5A;
            if ((color >>> 24) < 40) continue; // see through the gaps
            // settled snow and ice are smooth, with soft drifts, rather than a speckled tile
            if (name.equals("snow") || name.equals("ice")) {
                double wx = ex + dx * t, wz = ez + dz * t;
                double soft = drift(wx / 2.3, wz / 2.3) * 0.7 + drift(wx * 1.7, wz * 1.7) * 0.3;
                color = name.equals("snow") ? mix(0xE4EEFA, 0xFFFFFF, soft) : mix(0x9CC8F4, 0xD4ECFF, soft);
                tint = 0xFFFFFF;
            }
            boolean lit = block == GLOW || block == PANE;
            double light = lit ? 1.05 : (side == 1 ? (top ? 1 : 0.6) : side == 0 ? 0.74 : 0.88) * look.light();
            color = times(color | 0xFF000000, tint, light);
            if (!lit) { // the colour of the light, and the shadows of the clouds lying across the land
                double cloud = Math.max(0, Math.min(1, (drift((ex + dx * t) / 11 + 3, (ez + dz * t) / 8) - 0.4) * 3.5));
                color = times(color, look.hue(), 1 - look.shade() * cloud);
            }
            double haze = look.fog() * Math.min(1, t / 34) + Math.max(0, (t - 34) / 55);
            return mix(color, look.skyLow(), lit ? haze * 0.4 : haze);
        }
        int px = (int) ((dx / dz + 2) * 400), py = (int) ((dy / dz + 2) * 400); // for the stars
        return sky(look, dx, dy, dz, px, py, w, h);
    }
}
