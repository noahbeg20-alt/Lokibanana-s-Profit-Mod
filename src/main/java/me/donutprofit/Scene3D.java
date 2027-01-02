package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A small 3D view drawn into the menu. World: x to the right, y up, z towards the viewer. Every side of
 * a block is a slanted rectangle on screen, so it can be drawn with an ordinary stretched fill or picture.
 */
final class Scene3D {
    /** Moves, turns and squashes a part of the world. */
    static final class Pose {
        private final double[] m; // three rows of: x, y, z, move

        Pose() {
            m = new double[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
        }

        private Pose(double[] m) {
            this.m = m;
        }

        private Pose then(double[] o) {
            double[] r = new double[12];
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 4; col++) {
                    r[row * 4 + col] = m[row * 4] * o[col] + m[row * 4 + 1] * o[4 + col]
                            + m[row * 4 + 2] * o[8 + col] + (col == 3 ? m[row * 4 + 3] : 0);
                }
            }
            return new Pose(r);
        }

        /** The same pose slid across the floor, in the world's own directions. */
        Pose shifted(double x, double z) {
            double[] r = m.clone();
            r[3] += x;
            r[11] += z;
            return new Pose(r);
        }

        /** Spread out across the floor from the middle of the world, heights untouched. */
        Pose stretched(double x, double z) {
            double[] r = m.clone();
            for (int k = 0; k < 4; k++) {
                r[k] *= x;
                r[8 + k] *= z;
            }
            return new Pose(r);
        }

        Pose move(double x, double y, double z) {
            return then(new double[]{1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z});
        }

        Pose scale(double x, double y, double z) {
            return then(new double[]{x, 0, 0, 0, 0, y, 0, 0, 0, 0, z, 0});
        }

        Pose turnX(double a) {
            double c = Math.cos(a), s = Math.sin(a);
            return then(new double[]{1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0});
        }

        Pose turnY(double a) {
            double c = Math.cos(a), s = Math.sin(a);
            return then(new double[]{c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0});
        }

        Pose turnZ(double a) {
            double c = Math.cos(a), s = Math.sin(a);
            return then(new double[]{c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0});
        }

        double[] at(double x, double y, double z) {
            return new double[]{m[0] * x + m[1] * y + m[2] * z + m[3], m[4] * x + m[5] * y + m[6] * z + m[7],
                    m[8] * x + m[9] * y + m[10] * z + m[11]};
        }
    }

    // painted surfaces: eight kinds of ground and material, four across
    private static final Identifier MATS = Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/mats.png");
    private static final Identifier CLOUDS = Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/clouds.png");
    private static final Identifier HILLS = Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/hills.png");
    private static final double[] MEAN = {0.80, 0.86, 0.79, 0.80, 0.93, 0.76, 0.86, 0.80};

    private record Item(double depth, Runnable draw) {}
    private record Label(String text, double[] at, int color, boolean warn, int rank) {}

    private final GuiGraphics g;
    private int left, right, foot; // the picture the sky was last drawn over
    private final double screenX, screenY;
    private double cosY, sinY, cosP, sinP, zoom, lookX, lookY, lookZ;
    private int figures; // players in this picture
    boolean stillHeads; // for a fitting, so that hats stay where they were put
    private int haze; // the colour far things fade into, taken from the sky; 0 for none
    private double lens; // how far back the eye is for true perspective; 0 keeps far things full size
    private final List<Item> items = new ArrayList<>();
    private final List<Item> shadows = new ArrayList<>(); // always under everything that is sorted
    private final List<Label> labels = new ArrayList<>();

    Scene3D(GuiGraphics g, double screenX, double screenY) {
        this.g = g;
        this.screenX = screenX;
        this.screenY = screenY;
        camera(0, 0.45, 1, 0, 0, 0);
    }

    /** yaw swings round the scene, pitch looks down on it, and (x, y, z) sits in the middle of the view. */
    void camera(double yaw, double pitch, double zoom, double x, double y, double z) {
        cosY = Math.cos(yaw);
        sinY = Math.sin(yaw);
        cosP = Math.cos(pitch);
        sinP = Math.sin(pitch);
        this.zoom = zoom;
        lookX = x;
        lookY = y;
        lookZ = z;
    }

    void lens(double distance) {
        lens = distance;
    }

    double zoom() {
        return zoom;
    }

    /** Screen x, screen y and how near it is. */
    double[] project(double x, double y, double z) {
        x -= lookX;
        y -= lookY;
        z -= lookZ;
        double x1 = x * cosY - z * sinY, z1 = x * sinY + z * cosY;
        double up = y * cosP - z1 * sinP, near = y * sinP + z1 * cosP;
        double far = lens > 0 ? lens / Math.max(lens * 0.2, lens - near) : 1;
        return new double[]{screenX + x1 * zoom * far, screenY - up * zoom * far, near};
    }

    /**
     * One side of a block, given three of its corners as seen from outside: top left, top right and
     * bottom left. Sides facing away are skipped. texture may be null for a plain colour.
     */
    private void face(double[] a, double[] b, double[] c, int color, Identifier texture,
                      int u, int v, int tw, int th) {
        double[] o = project(a[0], a[1], a[2]), r = project(b[0], b[1], b[2]), d = project(c[0], c[1], c[2]);
        double ux = r[0] - o[0], uy = r[1] - o[1], vx = d[0] - o[0], vy = d[1] - o[1];
        double area = ux * vy - uy * vx;
        if (area <= 0.05) return;
        // light comes from above and a little to the left
        double[] e = {b[0] - a[0], b[1] - a[1], b[2] - a[2]}, f = {c[0] - a[0], c[1] - a[1], c[2] - a[2]};
        double nx = f[1] * e[2] - f[2] * e[1], ny = f[2] * e[0] - f[0] * e[2], nz = f[0] * e[1] - f[1] * e[0];
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        double light = len == 0 ? 1 : 0.72 + 0.28 * (-0.35 * nx + 0.85 * ny + 0.4 * nz) / len;
        light = Math.max(0.45, Math.min(1, light));
        boolean blood = texture == null && isBlood(color); // blood is drawn exactly as it always was
        int w = texture == null ? blood ? 16 : 64 : tw, h = texture == null ? blood ? 16 : 64 : th;
        double sun = (light - 0.45) / 0.55; // warm where the sun lands, cool in the shade
        g.pose().pushMatrix();
        g.pose().mul(new Matrix3x2f((float) (ux / w), (float) (uy / w), (float) (vx / h), (float) (vy / h),
                (float) o[0], (float) o[1]));
        if (blood) {
            g.fillGradient(0, 0, w, h, shade(color, Math.min(1, light * 1.06)), shade(color, light * 0.84));
            if (color >>> 24 == 255 && Math.abs(uy) + Math.abs(ux) > 8 && Math.abs(vx) + Math.abs(vy) > 8) {
                g.fill(0, 0, w, 1, 0x38FFFFFF);
            }
        } else if (texture == null) {
            int base = natural(color, sun);
            if (haze != 0) { // the air between you and far things
                double away = Math.max(0, Math.min(0.5, (-(o[2] + r[2] + d[2]) / 3 - 110) / 420));
                if (away > 0) base = color & 0xFF000000 | mixed(base, haze, away) & 0xFFFFFF;
            }
            boolean upright = len > 0 && Math.abs(ny) / len < 0.5; // walls darken towards the ground
            double long1 = Math.sqrt(e[0] * e[0] + e[1] * e[1] + e[2] * e[2]);
            double long2 = Math.sqrt(f[0] * f[0] + f[1] * f[1] + f[2] * f[2]);
            if (color >>> 24 == 255 && area > 40 && long1 > 5 && long2 > 5) {
                surface(a, base, upright, long1, long2, w, h);
            } else {
                g.fillGradient(0, 0, w, h, shade(base, 1), shade(base, upright ? 0.72 : 0.9));
            }
        } else { // darken the picture itself, so see-through pixels stay clear
            int red = (int) (255 * Math.min(1, 0.62 + 0.42 * sun)), green = (int) (255 * Math.min(1, 0.62 + 0.38 * sun));
            int blue = (int) (255 * Math.min(1, 0.70 + 0.28 * sun));
            boolean sheet = texture.equals(Looks.SHEET);
            g.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, u, v, w, h, tw, th, sheet ? 512 : 64,
                    sheet ? 384 : 64,
                    0xFF000000 | red << 16 | green << 8 | blue);
        }
        g.pose().popMatrix();
    }

    /** Which painted surface a colour is most like. */
    private static int material(int color, boolean upright) {
        int r = color >> 16 & 255, gr = color >> 8 & 255, b = color & 255;
        int high = Math.max(r, Math.max(gr, b)), low = Math.min(r, Math.min(gr, b));
        if (b > 90 && b > r * 1.6 && b > gr * 1.05) return upright ? 6 : 5;
        if (gr > r * 1.12 && gr > b * 1.15) return 0;
        if (r > 200 && gr > 210 && b > 225) return 4;
        if (r > 165 && gr > 125 && b < gr - 28) return 1;
        if (r > gr + 22 && gr > b + 6 && r <= 200) return 2;
        if (high - low < 46) return upright && high < 200 && high > 60 ? 7 : 3;
        return 6;
    }

    /** A face painted with its material, tinted to its colour, darker towards the foot of a wall. */
    private void surface(double[] at, int color, boolean upright, double wide, double tall, int w, int h) {
        int kind = material(color, upright);
        int rw = (int) Math.max(24, Math.min(256, wide * 1.5)), rh = (int) Math.max(24, Math.min(256, tall * 1.5));
        int seed = (int) (at[0] * 31) * 73856093 ^ (int) (at[1] * 31) * 19349663 ^ (int) (at[2] * 31) * 83492791;
        int drift = kind == 5 ? (int) (System.currentTimeMillis() / 70 % 256) : 0;
        int u = kind % 4 * 256 + Math.floorMod((seed >>> 8) + drift, 257 - rw);
        int v = kind / 4 * 256 + Math.floorMod(seed >>> 17, 257 - rh);
        double lift = 1 / MEAN[kind];
        int red = (int) Math.min(255, (color >> 16 & 255) * lift), green = (int) Math.min(255, (color >> 8 & 255) * lift);
        int blue = (int) Math.min(255, (color & 255) * lift);
        g.blit(RenderPipelines.GUI_TEXTURED, MATS, 0, 0, u, v, w, h, rw, rh, 1024, 512,
                0xFF000000 | red << 16 | green << 8 | blue);
        if (upright) g.fillGradient(0, 0, w, h, 0x00000000, 0x55000000);
    }

    private static boolean isBlood(int color) {
        return (color >> 16 & 255) >= 0x50 && (color >> 8 & 255) <= 0x10 && (color & 255) <= 0x10;
    }

    /** A colour as it looks outdoors: a little less candy-bright, warm in the sun and blue in the shade. */
    private static int natural(int color, double sun) {
        double r = color >> 16 & 255, gr = color >> 8 & 255, b = color & 255;
        double grey = r * 0.3 + gr * 0.55 + b * 0.15;
        r = (r * 0.78 + grey * 0.22) * (0.80 + 0.28 * sun);
        gr = (gr * 0.78 + grey * 0.22) * (0.79 + 0.24 * sun);
        b = (b * 0.78 + grey * 0.22) * (0.84 + 0.15 * sun);
        return color & 0xFF000000 | (int) Math.min(255, r) << 16 | (int) Math.min(255, gr) << 8 | (int) Math.min(255, b);
    }

    private static int shade(int color, double light) {
        int r = (int) ((color >> 16 & 255) * light), gr = (int) ((color >> 8 & 255) * light);
        int b = (int) ((color & 255) * light);
        return color & 0xFF000000 | r << 16 | gr << 8 | b;
    }

    // While a bigger arena is being built: floors, walls and stands grow with it, and small things keep their
    // size and move out to the new edges. Both are 1 the rest of the time.
    double spreadX = 1, spreadZ = 1;

    private Pose spread(Pose p, double x0, double y0, double z0, double x1, double y1, double z1) {
        if (spreadX == 1 && spreadZ == 1) return p;
        double[] a = p.at(x0, y0, z0), b = p.at(x1, y1, z1);
        if (Math.max(Math.abs(b[0] - a[0]), Math.abs(b[2] - a[2])) >= 70) return p.stretched(spreadX, spreadZ);
        double[] c = p.at((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
        return p.shifted(c[0] * (spreadX - 1), c[2] * (spreadZ - 1));
    }

    /** Draws a block straight away, from (x0,y0,z0) to (x1,y1,z1) inside the pose. */
    void blockNow(Pose p, double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        solidNow(spread(p, x0, y0, z0, x1, y1, z1), x0, y0, z0, x1, y1, z1, color);
    }

    private void solidNow(Pose p, double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        // front, right side, left side, back, top, bottom
        face(p.at(x0, y1, z1), p.at(x1, y1, z1), p.at(x0, y0, z1), color, null, 0, 0, 0, 0);
        face(p.at(x0, y1, z0), p.at(x0, y1, z1), p.at(x0, y0, z0), color, null, 0, 0, 0, 0);
        face(p.at(x1, y1, z1), p.at(x1, y1, z0), p.at(x1, y0, z1), color, null, 0, 0, 0, 0);
        face(p.at(x1, y1, z0), p.at(x0, y1, z0), p.at(x1, y0, z0), color, null, 0, 0, 0, 0);
        face(p.at(x0, y1, z0), p.at(x1, y1, z0), p.at(x0, y1, z1), color, null, 0, 0, 0, 0);
        face(p.at(x0, y0, z1), p.at(x1, y0, z1), p.at(x0, y0, z0), color, null, 0, 0, 0, 0);
    }

    private double depth(Pose p, double x, double y, double z) {
        double[] c = p.at(x, y, z);
        return project(c[0], c[1], c[2])[2];
    }

    /** A block that is sorted with everything else, nearest drawn last. */
    void block(Pose p, double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        Pose at = spread(p, x0, y0, z0, x1, y1, z1);
        items.add(new Item(depth(at, (x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2),
                () -> solidNow(at, x0, y0, z0, x1, y1, z1, color)));
    }

    /** A block centred on a point. */
    void box(double x, double y, double z, double w, double h, double d, int color) {
        block(new Pose().move(x, y, z), -w / 2, -h / 2, -d / 2, w / 2, h / 2, d / 2, color);
    }

    void label(String text, double x, double y, double z, int color) {
        labels.add(new Label(text, project(x, y, z), color, false, 0));
    }

    /** A race tag: 1 is gold with a crown, 2 and 3 carry their number, 0 is just the name. */
    void ranked(String text, double x, double y, double z, int rank) {
        labels.add(new Label(text, project(x, y, z), 0xFFFFFFFF, false, rank));
    }

    /** A name with a yellow warning sign beside it, for someone who is injured. */
    void warning(String text, double x, double y, double z, int color) {
        labels.add(new Label(text, project(x, y, z), color, true, 0));
    }

    /** Draws everything that is waiting, far things first, then the names on top. */
    void flush() {
        shadows.sort(Comparator.comparingDouble(Item::depth));
        for (Item i : shadows) i.draw.run();
        shadows.clear();
        items.sort(Comparator.comparingDouble(Item::depth));
        for (Item i : items) i.draw.run();
        items.clear();
        if (right > left) { // the ground falls into a little shadow nearest you
            g.fillGradient(left, foot - 46, right, foot, 0x00000000, 0x40000000);
            right = left;
        }
        if (!game) names(); // a game draws its names once, at the very end of the frame
    }

    boolean game; // set for the minigames: real or stand-in skins, and a name over every head
    boolean named = true; // off while drawing bodies and the boss
    // how much the game's picture is being stretched to fill the screen, and where that picture is
    static float stretch = 1;
    static int stageLeft = -10_000, stageTop = -10_000, stageRight = 10_000, stageBottom = 10_000;
    private final java.util.Map<String, double[]> heads = new java.util.LinkedHashMap<>();
    // where each tag sat last frame, as a step across and up from its owner's head
    private static final java.util.Map<String, double[]> PLACED = new java.util.HashMap<>();
    static int crowdedTags; // tags that found no clear space in the last picture; only read by tests

    /**
     * Every name, small and the same size, just above its owner's head. It is sized in real screen pixels, so
     * stretching the picture doesn't stretch it. Names that would land on each other step up or sideways, with
     * a thin line back to their owner, and none is ever left out.
     */
    void names() {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        java.util.Map<String, Label> asked = new java.util.LinkedHashMap<>();
        for (Label l : labels) asked.put(l.text, l);
        List<Label> all = new ArrayList<>();
        List<double[]> bodies = new ArrayList<>(); // heads, which tags try not to cover
        for (java.util.Map.Entry<String, double[]> head : heads.entrySet()) {
            Label l = asked.remove(head.getKey());
            double[] at = head.getValue();
            bodies.add(new double[]{at[0] - 4 * at[2], at[1], at[0] + 4 * at[2], at[1] + 9 * at[2]});
            if (l == null) all.add(new Label(head.getKey(), at, 0xFFFFFFFF, false, 0));
            else { // a winner's name sits above their crown
                double lift = l.color == 0xFFFFD700 ? 9 * at[2] : 0;
                all.add(new Label(l.text, new double[]{at[0], at[1] - lift}, l.color, l.warn, l.rank));
            }
        }
        all.addAll(asked.values()); // signs that aren't over anybody, such as heights
        labels.clear();
        heads.clear();
        if (all.isEmpty()) return;

        double gui = mc.getWindow().getGuiScale();
        int dots = Math.max(1, (int) Math.round(g.guiHeight() * gui / 600)); // screen pixels per font pixel
        float scale = (float) (dots / (gui * stretch));
        // those that matter most choose first, then the nearest the front, in an order that doesn't flicker
        all.sort(Comparator.<Label>comparingInt(l -> l.color == 0xFFFFD700 || l.rank > 0 ? 0 : l.warn ? 1 : 2)
                .thenComparing(l -> l.text));
        List<double[]> taken = new ArrayList<>();
        java.util.Set<String> shown = new java.util.HashSet<>();
        crowdedTags = 0;
        double tall = 10 * scale, step = tall + scale * 0.5;
        for (Label l : all) {
            int half = font.width(l.text) / 2;
            int from = -half - 1 - (l.rank > 0 ? 11 : l.warn ? 17 : 0), to = half + 2;
            double ax = l.at[0], ay = l.at[1];
            if (ax < stageLeft - 20 || ax > stageRight + 20 || ay > stageBottom + 20) continue; // off the picture
            double wide = (to - from) * scale;
            double[] before = PLACED.get(l.text);
            double[] best = null;
            double bestCost = Double.MAX_VALUE;
            for (int row = -1; row < 18; row++) { // -1 is "where it was last time"
                if (row >= 0 && row * step >= bestCost) break; // nothing higher up can be better
                for (int side = 0; side < (row < 0 ? 1 : 7); side++) {
                    double dx, up;
                    if (row < 0) {
                        if (before == null) continue;
                        dx = before[0];
                        up = before[1];
                    } else {
                        dx = (side == 0 ? 0 : (side % 2 == 1 ? 1 : -1) * ((side + 1) / 2) * wide * 0.36);
                        up = row * step;
                    }
                    double x0 = ax + dx + from * scale, x1 = x0 + wide;
                    double push = Math.max(0, stageLeft + 1 - x0) - Math.max(0, x1 - stageRight + 1);
                    x0 += push;
                    x1 += push;
                    double top = Math.max(stageTop + 1, ay - tall - up), bottom = top + tall;
                    double covered = 0;
                    for (double[] t : taken) {
                        double ox = Math.min(x1, t[2]) - Math.max(x0, t[0]), oy = Math.min(bottom, t[3]) - Math.max(top, t[1]);
                        if (ox > 0.01 && oy > 0.01) covered += ox * oy;
                    }
                    double cost = up + Math.abs(dx) * 0.8 + covered * 1000 + (row < 0 ? -step * 0.6 : 0);
                    if (cost >= bestCost) continue;
                    for (double[] b : bodies) {
                        double ox = Math.min(x1, b[2]) - Math.max(x0, b[0]), oy = Math.min(bottom, b[3]) - Math.max(top, b[1]);
                        if (ox > 0.01 && oy > 0.01) cost += step * 0.4;
                    }
                    if (cost < bestCost) {
                        bestCost = cost;
                        best = new double[]{dx + push, ay - tall - top, x0, top, x1, bottom, covered};
                    }
                }
            }
            if (best[6] > scale * scale) crowdedTags++;
            taken.add(new double[]{best[2], best[3], best[4], best[5]});
            shown.add(l.text);
            PLACED.put(l.text, new double[]{best[0], best[1]});
            double dx = best[0], up = best[1];
            float px = (float) (Math.round((ax + dx) * gui * stretch) / (gui * stretch));
            float py = (float) (Math.round((ay - tall - up) * gui * stretch) / (gui * stretch));
            if (up > step * 0.8 || Math.abs(dx) > wide * 0.3) line(ax + dx * 0.4, py + tall, ax, ay, scale);
            g.pose().pushMatrix();
            g.pose().translate(px, py + scale);
            g.pose().scale(scale, scale);
            int back = l.rank == 1 ? 0xF0FFCE28 : 0x66000000; // a faint box behind the name
            g.fill(-half - 1 - (l.rank > 0 ? 11 : 0), -1, half + 2, 9, back);
            if (l.rank > 0) {
                int badge = l.rank == 1 ? 0xFF3A2A00 : l.rank == 2 ? 0xFFD8DCE8 : 0xFFE09050;
                g.fill(-half - 11, 0, -half - 2, 9, badge);
                g.drawString(font, String.valueOf(l.rank), -half - 9, 1, l.rank == 1 ? 0xFFFFE27A : 0xFF17181C, false);
            }
            g.drawString(font, l.text, -half, 0, l.rank == 1 ? 0xFF1A1400 : l.color, false);
            if (l.warn) {
                int mid = -half - 9;
                for (int r = 0; r < 9; r++) { // dark rim, then the yellow triangle
                    int w = r * 2 / 3 + 1;
                    g.fill(mid - w - 1, r - 1, mid + w + 1, r, 0xFF1A1400);
                    if (r > 1 && r < 8) g.fill(mid - w + 1, r - 1, mid + w - 1, r, 0xFFFFD400);
                }
                g.fill(mid - 1, 2, mid + 1, 4, 0xFF1A1400);
                g.fill(mid - 1, 5, mid + 1, 6, 0xFF1A1400);
            }
            g.pose().popMatrix();
        }
        PLACED.keySet().retainAll(shown);
    }

    /** A faint thread from a tag that has had to move, back to whose it is. */
    private void line(double x0, double y0, double x1, double y1, float thick) {
        double length = Math.hypot(x1 - x0, y1 - y0);
        if (length < thick) return;
        g.pose().pushMatrix();
        g.pose().translate((float) x0, (float) y0);
        g.pose().rotate((float) Math.atan2(y1 - y0, x1 - x0));
        g.pose().scale((float) length, thick * 0.6F);
        g.fill(0, 0, 1, 1, 0x70FFFFFF);
        g.pose().popMatrix();
    }

    /** One flat piece of something worn, sorted in with the player wearing it. */
    void piece(Pose p, WearShapes.Piece q) {
        float[] v = q.v();
        double[] x = new double[4], y = new double[4];
        double near = 0;
        for (int i = 0; i < 4; i++) {
            double[] at = p.at(v[i * 3], v[i * 3 + 1], v[i * 3 + 2]);
            double[] on = project(at[0], at[1], at[2]);
            x[i] = on[0] * 2;
            y[i] = on[1] * 2;
            near += on[2] / 4;
        }
        items.add(new Item(near, () -> {
            g.pose().pushMatrix();
            g.pose().scale(0.5F, 0.5F); // drawn in half pixels, for smoother edges
            Cosmetics.fill(g, x, y, q.color());
            g.pose().popMatrix();
        }));
    }

    /**
     * A player in their own skin. The pose is where their feet are, measured in skin pixels (32 tall),
     * facing +z. walk swings the arms and legs; raise lifts both arms.
     */
    void player(String name, Pose p, double walk, double raise) {
        player(name, p, walk, raise, 0);
    }

    /** lost: which arm has been cut off, -1 or 1, or 0 for neither. */
    void player(String name, Pose p, double walk, double raise, int lost) {
        player(name, p, walk, raise, lost, true);
    }

    /** Arms and legs exactly as asked, for someone holding something that has to stay in their hand. */
    void playerSteady(String name, Pose p, double walk, double raise) {
        player(name, p, walk, raise, 0, false);
    }

    /**
     * Lively people run with a bounce and lean into it, twist at the waist, breathe while they wait, pump
     * their fists when they cheer and flail all over when they've been sent flying.
     */
    private void player(String name, Pose p, double walk, double raise, int lost, boolean lively) {
        Looks.Look look = Looks.of(name, game);
        Looks.Look t = look;
        int arm = look.slim() ? 3 : 4;
        double[] feet = p.at(0, 0, 0), crown = p.at(0, 32, 0);
        double tall = Math.sqrt(Math.pow(crown[0] - feet[0], 2) + Math.pow(crown[1] - feet[1], 2)
                + Math.pow(crown[2] - feet[2], 2)) * zoom; // height on screen
        figures++;
        double clock = System.currentTimeMillis() % 3_600_000 / 900.0 + Math.floorMod(name.hashCode(), 100);
        double beat = System.currentTimeMillis() % 3_600_000 / 1000.0 + Math.floorMod(name.hashCode(), 64) / 10.0;
        double[] hips = p.at(0, 0, 0), top = p.at(0, 32, 0);
        double length = Math.sqrt(Math.pow(top[0] - hips[0], 2) + Math.pow(top[1] - hips[1], 2)
                + Math.pow(top[2] - hips[2], 2));
        boolean tumbling = lively && length > 0 && (top[1] - hips[1]) / length < 0.8; // knocked off their feet
        boolean running = lively && !tumbling && walk != 0;
        boolean cheering = lively && !tumbling && raise > 2;
        double stride = tumbling ? Math.sin(beat * 15) * 1.15 : running ? walk * 1.35 : walk;
        double armRight = tumbling ? 1.9 + Math.sin(beat * 18) * 1.3
                : cheering ? raise + Math.sin(beat * 11) * 0.4 : raise;
        double armLeft = tumbling ? 1.9 + Math.cos(beat * 16) * 1.3
                : cheering ? raise - Math.sin(beat * 11) * 0.4 : raise;
        double bob = running ? (0.75 - Math.min(0.75, Math.abs(walk))) * 2.6
                : lively && !tumbling && raise == 0 ? Math.sin(beat * 2.6) * 0.22 : 0;
        Pose base = p.move(0, bob, 0);
        Pose upper = !running ? base
                : base.move(0, 12, 0).turnX(0.2).turnY(walk * 0.22).move(0, -12, 0); // leaning into the run
        if (game && named) { // the name hangs from wherever the head really is this frame
            double[] mid = upper.at(0, 28, 0), on = project(mid[0], mid[1], mid[2]);
            heads.put(name, new double[]{on[0], on[1] - 5.5 * tall / 32, tall / 32});
        }
        items.add(new Item(depth(p, 0, 16, 0), () -> {
            // the extra layers and bending joints cost more, so a big crowd only gets them up close
            boolean fine = tall >= (figures > 30 ? 30 : 18);
            List<Item> parts = new ArrayList<>();
            limb(parts, base, t, -2, 12, stride, -4, 0, 2, 0, 16, 0, 32, 4, fine,
                    tumbling ? 0.9 + Math.sin(beat * 13) * 0.6 : Math.max(0, walk) * 1.7);   // right leg
            limb(parts, base, t, 2, 12, -stride, 0, 4, 2, 16, 48, 0, 48, 4, fine,
                    tumbling ? 0.9 + Math.cos(beat * 14) * 0.6 : Math.max(0, -walk) * 1.7);  // left leg
            double elbow = running ? -1.0 - Math.abs(walk) * 0.3 : raise == 0 ? -Math.abs(walk) * 0.7 - 0.08 : -0.25;
            if (lost == -1) { // a short, bleeding stump
                parts.add(new Item(depth(upper, -6, 21, 0), () -> {
                    skinBox(upper, -4 - arm, 20, -2, -4, 24, 2, t, 40, 16, arm, 4, 4, 0);
                    blockNow(upper, -4 - arm - 0.3, 18.6, -2.3, -4 + 0.3, 20.2, 2.3, 0xFF9A0000);
                }));
            } else {
                limb(parts, upper, t, -4, 22, -(running ? walk * 1.5 : walk) - armRight, -4 - arm, -4, 2,
                        40, 16, 40, 32, arm, fine, elbow);
            }
            if (lost == 1) { // a short, bleeding stump
                parts.add(new Item(depth(upper, 6, 21, 0), () -> {
                    skinBox(upper, 4, 20, -2, 4 + arm, 24, 2, t, 32, 48, arm, 4, 4, 0);
                    blockNow(upper, 4 - 0.3, 18.6, -2.3, 4 + arm + 0.3, 20.2, 2.3, 0xFF9A0000);
                }));
            } else {
                limb(parts, upper, t, 4, 22, (running ? walk * 1.5 : walk) - armLeft, 4, 4 + arm, 2,
                        32, 48, 48, 48, arm, fine, elbow);
            }
            parts.add(new Item(depth(upper, 0, 18, 0), () -> {
                skinBox(upper, -4, 12, -2, 4, 24, 2, t, 16, 16, 8, 4, 12, 0);
                if (fine) skinBox(upper, -4.25, 11.75, -2.25, 4.25, 24.25, 2.25, t, 16, 32, 8, 4, 12, 0); // jacket
            }));
            Pose head = stillHeads ? upper : upper.move(0, 24, 0)
                    .turnY(tumbling ? Math.sin(beat * 9) * 0.7 : Math.sin(clock) * (running ? 0.15 : 0.5))
                    .turnX(running ? -0.16 : cheering ? -0.25 : Math.sin(clock * 1.7) * 0.1)
                    .move(0, -24, 0); // looking about
            parts.add(new Item(depth(upper, 0, 28, 0), () -> {
                skinBox(head, -4, 24, -4, 4, 32, 4, t, 0, 0, 8, 8, 8, 0);
                skinBox(head, -4.4, 23.6, -4.4, 4.4, 32.4, 4.4, t, 32, 0, 8, 8, 8, 0); // hat layer
            }));
            parts.sort(Comparator.comparingDouble(Item::depth));
            for (Item part : parts) part.draw.run();
        }));
    }

    /**
     * A box wearing part of the skin. (u, v) is where that part starts in the picture and w, d, h its size
     * there; down skips rows of the sides, for the lower half of an arm or leg.
     */
    private void skinBox(Pose p, double x0, double y0, double z0, double x1, double y1, double z1, Looks.Look look,
                         int u, int v, int w, int d, int h, int down) {
        Identifier t = look.texture();
        u += look.u();
        v += look.v();
        int side = v + d + down;
        face(p.at(x0, y1, z1), p.at(x1, y1, z1), p.at(x0, y0, z1), 0, t, u + d, side, w, h);
        face(p.at(x0, y1, z0), p.at(x0, y1, z1), p.at(x0, y0, z0), 0, t, u, side, d, h);
        face(p.at(x1, y1, z1), p.at(x1, y1, z0), p.at(x1, y0, z1), 0, t, u + d + w, side, d, h);
        face(p.at(x1, y1, z0), p.at(x0, y1, z0), p.at(x1, y0, z0), 0, t, u + d + d + w, side, w, h);
        face(p.at(x0, y1, z0), p.at(x1, y1, z0), p.at(x0, y1, z1), 0, t, u + d, v, w, d);
        face(p.at(x0, y0, z1), p.at(x1, y0, z1), p.at(x0, y0, z0), 0, t, u + d + w, v, w, d);
    }

    /**
     * An arm or leg hanging from (x, y) that can swing forwards and back. Up close it bends at the elbow or
     * knee and wears its outer layer, whose place in the picture is (ou, ov).
     */
    private void limb(List<Item> parts, Pose p, Looks.Look t, double x, double y, double angle, double from,
                      double to, double half, int u, int v, int ou, int ov, int width, boolean fine, double bend) {
        Pose q = p.move(x, y, 0).turnX(angle).move(-x, -y, 0);
        double top = y == 12 ? 12 : 24, bottom = top - 12, joint = top - 6;
        if (!fine) {
            parts.add(new Item(depth(q, (from + to) / 2, bottom + 6, 0), () ->
                    skinBox(q, from, bottom, -half, to, top, half, t, u, v, width, 4, 12, 0)));
            return;
        }
        Pose low = q.move(0, joint, 0).turnX(bend).move(0, -joint, 0);
        parts.add(new Item(depth(q, (from + to) / 2, joint + 3, 0), () -> {
            skinBox(q, from, joint, -half, to, top, half, t, u, v, width, 4, 6, 0);
            skinBox(q, from - 0.25, joint, -half - 0.25, to + 0.25, top + 0.25, half + 0.25, t, ou, ov, width, 4, 6, 0);
        }));
        parts.add(new Item(depth(low, (from + to) / 2, bottom + 3, 0), () -> {
            skinBox(low, from, bottom, -half, to, joint, half, t, u, v, width, 4, 6, 6);
            skinBox(low, from - 0.25, bottom - 0.25, -half - 0.25, to + 0.25, joint, half + 0.25, t, ou, ov, width, 4, 6, 6);
        }));
    }

    /**
     * A player sitting down, their hips at the pose. knee is how far the shins hang (1.57 on a seat, 0 flat on
     * the ground) and reach lifts the right hand: about 1 rests on a lap, 2.3 is at the mouth.
     */
    void sitting(String name, Pose p, double knee, double reach) {
        Looks.Look look = Looks.of(name, game);
        Looks.Look t = look;
        int arm = look.slim() ? 3 : 4;
        for (int side = -1; side <= 1; side += 2) {
            int u = side < 0 ? 0 : 16, v = side < 0 ? 16 : 48;
            double from = side < 0 ? -4 : 0, to = from + 4;
            Pose thigh = p.turnX(-Math.PI / 2); // what hung down now points at you
            items.add(new Item(depth(thigh, from + 2, -3, 0), () ->
                    skinBox(thigh, from, -6, -2, to, 0, 2, t, u, v, 4, 4, 6, 0)));
            Pose shin = p.move(0, 0, 6).turnX(knee - Math.PI / 2);
            items.add(new Item(depth(shin, from + 2, -3, 0), () ->
                    skinBox(shin, from, -6, -2, to, 0, 2, t, u, v, 4, 4, 6, 6)));
            int hu = side < 0 ? 40 : 32, hv = side < 0 ? 16 : 48;
            Pose hold = p.move(0, 10, 0).turnX(side < 0 ? -reach : -0.7).move(0, -10, 0);
            double left = side < 0 ? -4 - arm : 4;
            items.add(new Item(depth(hold, left + arm / 2.0, 5, 0), () ->
                    skinBox(hold, left, 0, -2, left + arm, 12, 2, t, hu, hv, arm, 4, 12, 0)));
        }
        items.add(new Item(depth(p, 0, 6, 0), () -> skinBox(p, -4, 0, -2, 4, 12, 2, t, 16, 16, 8, 4, 12, 0)));
        items.add(new Item(depth(p, 0, 16, 0), () -> {
            skinBox(p, -4, 12, -4, 4, 20, 4, t, 0, 0, 8, 8, 8, 0);
            skinBox(p, -4.4, 11.6, -4.4, 4.4, 20.4, 4.4, t, 32, 0, 8, 8, 8, 0);
        }));
    }

    /** The Orange Justice dance: arms swinging across in front and behind, knees going in and out. */
    void orangeJustice(String name, Pose p, double t) {
        Looks.Look look = Looks.of(name, game);
        Looks.Look tex = look;
        int arm = look.slim() ? 3 : 4;
        double swing = Math.sin(t * 8), pass = Math.cos(t * 8), knees = Math.sin(t * 16) * 0.16 + 0.1;
        Pose hips = p.move(swing * 1.8, -Math.abs(pass) * 0.6, 0);
        for (int side = -1; side <= 1; side += 2) {
            int u = side < 0 ? 0 : 16, v = side < 0 ? 16 : 48;
            double from = side < 0 ? -4 : 0;
            Pose leg = p.move(side * 2, 12, 0).turnZ(side * knees).turnX(-swing * side * 0.18).move(-side * 2, -12, 0);
            items.add(new Item(depth(leg, from + 2, 6, 0), () ->
                    skinBox(leg, from, 0, -2, from + 4, 12, 2, tex, u, v, 4, 4, 12, 0)));
        }
        Pose chest = hips.move(0, 12, 0).turnZ(-swing * 0.12).turnY(swing * 0.3).move(0, -12, 0);
        Pose right = chest.move(-5, 22, 0).turnX(-pass * 0.75).turnZ(swing * 1.05 - 0.15).move(5, -22, 0);
        items.add(new Item(depth(right, -6, 14, 0), () ->
                skinBox(right, -4 - arm, 12, -2, -4, 24, 2, tex, 40, 16, arm, 4, 12, 0)));
        Pose left = chest.move(5, 22, 0).turnX(pass * 0.75).turnZ(swing * 1.05 + 0.15).move(-5, -22, 0);
        items.add(new Item(depth(left, 6, 14, 0), () ->
                skinBox(left, 4, 12, -2, 4 + arm, 24, 2, tex, 32, 48, arm, 4, 12, 0)));
        items.add(new Item(depth(chest, 0, 18, 0), () -> skinBox(chest, -4, 12, -2, 4, 24, 2, tex, 16, 16, 8, 4, 12, 0)));
        Pose head = chest.move(0, 24, 0).turnZ(swing * 0.18).move(0, -24, 0);
        items.add(new Item(depth(chest, 0, 28, 0), () -> {
            skinBox(head, -4, 24, -4, 4, 32, 4, tex, 0, 0, 8, 8, 8, 0);
            skinBox(head, -4.4, 23.6, -4.4, 4.4, 32.4, 4.4, tex, 32, 0, 8, 8, 8, 0);
        }));
    }

    /** A player on their feet: stepping from foot to foot, looking about and waving their right arm. */
    void waving(String name, Pose p, double step, double wave) {
        Looks.Look look = Looks.of(name, game);
        Looks.Look t = look;
        int arm = look.slim() ? 3 : 4;
        for (int side = -1; side <= 1; side += 2) {
            int u = side < 0 ? 0 : 16, v = side < 0 ? 16 : 48;
            double from = side < 0 ? -4 : 0;
            Pose leg = p.move(0, 12, 0).turnX(step * side).move(0, -12, 0);
            items.add(new Item(depth(leg, from + 2, 6, 0), () ->
                    skinBox(leg, from, 0, -2, from + 4, 12, 2, t, u, v, 4, 4, 12, 0)));
        }
        Pose right = p.move(-5, 22, 0).turnZ(-2.25 + wave).move(5, -22, 0);
        items.add(new Item(depth(right, -6, 17, 0), () ->
                skinBox(right, -4 - arm, 12, -2, -4, 24, 2, t, 40, 16, arm, 4, 12, 0)));
        Pose left = p.move(0, 22, 0).turnX(-step).move(0, -22, 0);
        items.add(new Item(depth(left, 6, 17, 0), () ->
                skinBox(left, 4, 12, -2, 4 + arm, 24, 2, t, 32, 48, arm, 4, 12, 0)));
        items.add(new Item(depth(p, 0, 18, 0), () -> skinBox(p, -4, 12, -2, 4, 24, 2, t, 16, 16, 8, 4, 12, 0)));
        Pose head = p.move(0, 24, 0).turnY(Math.sin(System.currentTimeMillis() / 1300.0) * 0.4).move(0, -24, 0);
        items.add(new Item(depth(p, 0, 28, 0), () -> {
            skinBox(head, -4, 24, -4, 4, 32, 4, t, 0, 0, 8, 8, 8, 0);
            skinBox(head, -4.4, 23.6, -4.4, 4.4, 32.4, 4.4, t, 32, 0, 8, 8, 8, 0);
        }));
    }

    /** Just their head, for very big crowds. */
    void head(String name, Pose p) {
        Looks.Look t = Looks.of(name, game);
        items.add(new Item(depth(p, 0, 4, 0), () ->
                skinBox(p, -4, 0, -4, 4, 8, 4, t, 0, 0, 8, 8, 8, 0)));
    }

    // ---------------------------------------------------------------- round things and backdrops

    /** A circle or rounded shape made of thin rows, in whatever space is current. */
    private void oval(double cx, double cy, double rx, double ry, int color) {
        int rows = (int) Math.max(1, Math.ceil(ry));
        for (int i = -rows; i < rows; i++) {
            double f = (i + 0.5) / rows;
            int half = (int) Math.round(rx * Math.sqrt(Math.max(0, 1 - f * f)));
            if (half > 0) {
                g.fill((int) Math.round(cx) - half, (int) Math.round(cy) + i, (int) Math.round(cx) + half,
                        (int) Math.round(cy) + i + 1, color);
            }
        }
    }

    /** A flat circle lying on the ground at height y, drawn straight away. */
    void discNow(double x, double y, double z, double radius, int color) {
        x *= spreadX;
        z *= spreadZ;
        if (radius >= 40) radius *= spreadX;
        double[] c = project(x, y, z), r = project(x + radius, y, z), d = project(x, y, z + radius);
        double ux = (r[0] - c[0]) / 48, uy = (r[1] - c[1]) / 48, vx = (d[0] - c[0]) / 48, vy = (d[1] - c[1]) / 48;
        if (ux * vy - uy * vx <= 0.0001) return;
        g.pose().pushMatrix();
        g.pose().mul(new Matrix3x2f((float) ux, (float) uy, (float) vx, (float) vy, (float) c[0], (float) c[1]));
        oval(0, 0, 48, 48, color);
        g.pose().popMatrix();
    }

    /** A round platform with a rim and a smooth side, drawn straight away. */
    void drumNow(double x, double y, double z, double radius, double height, int top, int side) {
        for (double at = y - height; at < y; at += 2.5) discNow(x, at, z, radius, shade(side, 0.7 + 0.3 * (at - y + height) / height));
        discNow(x, y, z, radius, shade(top, 1));
        discNow(x, y + 0.1, z, radius * 0.9, shade(top, 0.9));
        for (int i = 0; i < 36; i++) { // scuffs and grit
            double round = i * 2.39996, out = radius * 0.88 * Math.sqrt((i + 0.5) / 36);
            discNow(x + Math.cos(round) * out, y + 0.2, z + Math.sin(round) * out, 1.2 + i * 7 % 4,
                    (i & 1) == 0 ? 0x24000000 : 0x18FFFFFF);
        }
    }

    /** A soft shadow under something standing on the floor at height y. */
    void shadow(double x, double y, double z, double radius) {
        shadows.add(new Item(project(x, y, z)[2], () -> {
            discNow(x + radius * 0.55, y + 0.5, z - radius * 0.3, radius * 1.15, 0x2C000814); // cast by the sun
            discNow(x, y + 0.6, z, radius, 0x38000000);
            discNow(x, y + 0.7, z, radius * 0.65, 0x40000000);
        }));
    }

    /** A shaded ball, sorted with the blocks. */
    void ball(double x, double y, double z, double radius, int color) {
        double[] at = project(x * spreadX, y, z * spreadZ);
        double r = radius * zoom;
        items.add(new Item(at[2], () -> {
            g.pose().pushMatrix();
            g.pose().translate((float) at[0], (float) at[1]);
            g.pose().scale(0.25F, 0.25F); // quarter pixels keep the edge smooth
            double q = r * 4;
            oval(0, 0, q, q, shade(color, 0.6));
            oval(-q * 0.08, -q * 0.1, q * 0.86, q * 0.86, shade(color, 0.85));
            oval(-q * 0.18, -q * 0.22, q * 0.62, q * 0.62, shade(color, 1));
            oval(-q * 0.34, -q * 0.38, q * 0.2, q * 0.2, 0x90FFFFFF);
            g.pose().popMatrix();
        }));
    }

    /** A rounded clump of leaves: dark underneath, lit from above, with a ragged edge. */
    void foliage(double x, double y, double z, double radius, int color) {
        double[] at = project(x * spreadX, y, z * spreadZ);
        double r = radius * zoom;
        double away = haze == 0 ? 0 : Math.max(0, Math.min(0.5, (-at[2] - 110) / 420));
        int base = away > 0 ? mixed(color, haze, away) : color;
        int seed = (int) (x * 7 + z * 13 + y * 3);
        items.add(new Item(at[2], () -> {
            g.pose().pushMatrix();
            g.pose().translate((float) at[0], (float) at[1]);
            double q = r / 3; // drawn at three times the size, which is a third of the work
            g.pose().scale(3, 3);
            oval(0, 0, q, q * 0.86, shade(base, 0.52));
            oval(-q * 0.1, -q * 0.14, q * 0.82, q * 0.68, shade(base, 0.76));
            oval(-q * 0.22, -q * 0.3, q * 0.52, q * 0.4, shade(base, 0.98));
            for (int i = 0; i < 7; i++) { // stray leaves round the edge
                double a = i * 2.39996 + seed, out = q * (0.82 + (i % 3) * 0.12);
                int lx = (int) Math.round(Math.cos(a) * out), ly = (int) Math.round(Math.sin(a) * out * 0.86);
                g.fill(lx, ly, lx + 2, ly + 1, shade(base, ly < 0 ? 0.95 : 0.6));
            }
            g.pose().popMatrix();
        }));
    }

    /** A soft light; color's alpha is ignored and strength runs 0 to 1. */
    void glow(double x, double y, double z, double radius, int color, double strength) {
        double[] at = project(x, y, z);
        double r = radius * zoom;
        items.add(new Item(at[2], () -> {
            g.pose().pushMatrix();
            g.pose().translate((float) at[0], (float) at[1]);
            g.pose().scale(0.5F, 0.5F);
            int alpha = (int) (Math.max(0, Math.min(1, strength)) * 40);
            for (int i = 4; i >= 1; i--) oval(0, 0, r * 2 * i / 4, r * 2 * i / 4, alpha << 24 | color & 0xFFFFFF);
            g.pose().popMatrix();
        }));
    }

    /** A tiled floor with a dark rim and thickness, drawn straight away. */
    void tiles(double halfW, double halfD, double tile, int a, int b, int side) {
        Pose p = new Pose();
        blockNow(p, -halfW - 4, -14, -halfD - 4, halfW + 4, -0.5, halfD + 4, side);
        for (int i = 0; -halfW + i * tile < halfW; i++) {
            for (int j = 0; -halfD + j * tile < halfD; j++) {
                double x0 = -halfW + i * tile, z0 = -halfD + j * tile;
                double x1 = Math.min(halfW, x0 + tile), z1 = Math.min(halfD, z0 + tile);
                face(p.at(x0, 0, z0), p.at(x1, 0, z0), p.at(x0, 0, z1), (i + j) % 2 == 0 ? a : b,
                        null, 0, 0, 0, 0);
            }
        }
    }

    /** Set for every game that isn't out in space. */
    static boolean daylight;

    /**
     * The sky behind a game. What is in it follows from its colours: a sun and clouds by day, a low sun
     * at dusk, a moon and stars at night.
     */
    void sky(int x, int y, int w, int h, int top, int bottom, int stars) {
        if (daylight) { // the same clear blue day as the horse race
            top = 0xFF4A7FC4;
            bottom = 0xFFC3D6E8;
            stars = 0;
        }
        long now = System.currentTimeMillis();
        int horizon = y + h * 2 / 5;
        haze = mixed(bottom, top, 0.35);
        g.fillGradient(x + 1, y + 1, x + w - 1, horizon, top, bottom);
        g.fillGradient(x + 1, horizon, x + w - 1, y + h - 1, bottom, mixed(bottom, top, 0.7));
        boolean day = light(top) > 85 && light(bottom) > 150;
        boolean dusk = !day && (bottom >> 16 & 255) > 150 && (bottom >> 16 & 255) > (bottom & 255) + 50;
        for (int i = 0; i < stars; i++) {
            int sx = x + 2 + (int) ((i * 97 + now / (260 + i % 7 * 40)) % (w - 4));
            int sy = y + 2 + i * 53 % (h * 2 / 3);
            int a = 60 + (int) (90 * (1 + Math.sin(now / 300.0 + i)));
            g.fill(sx, sy, sx + 1, sy + 1, Math.min(255, a) << 24 | 0xFFFFFF);
        }
        if (stars > 20 && !dusk) { // the moon, with its craters
            orb(x + 44, y + 20, 8, 0xFFE8ECF8, 0x16A0B8FF);
            disc(x + 41, y + 18, 2, 0xFFC4CADC);
            disc(x + 47, y + 23, 1, 0xFFC4CADC);
        }
        if (day) orb(x + w - 48, y + 20, 9, 0xFFFFF8D0, 0x24FFF0A0);
        if (dusk) orb(x + w * 3 / 4, horizon - 10, 13, 0xFFFFE090, 0x28FF8030);
        if (day || dusk) {
            int drift = (int) (now / 240 % 1024);
            g.blit(RenderPipelines.GUI_TEXTURED, CLOUDS, x + 1, y + 1, drift, 0, w - 2, horizon - y - 1, 560, 256,
                    2048, 256, day ? 0xFFFFFFFF : 0xFFFFB89A);
        }
        left = x + 1;
        right = x + w - 1;
        foot = y + h - 1;
        g.fillGradient(x + 1, horizon, x + w - 1, horizon + 22, 0x2CFFF0DC, 0x00FFF0DC); // haze on the horizon
        g.fillGradient(x + 1, horizon - 16, x + w - 1, horizon, bottom & 0x00FFFFFF, 0x50FFFFFF & (bottom | 0x202020) | 0x50000000);
    }

    /** Far-off mountains or a city along the horizon, in two layers so there is some distance to it. */
    void skyline(int x, int y, int w, int base, int color, int tall, boolean city) {
        if (daylight) color = mixed(color, 0xFF9CC0EE, 0.68); // far off and sunlit
        int far = mixed(color, 0xFF8FA4C0, 0.35);
        if (city) {
            buildings(x + 9, y, w - 9, base - 6, far, tall, 11, false);
            buildings(x, y, w, base, color, tall * 4 / 5, 17, true);
        } else {
            ridge(x, y, w, base - 3, far, tall + 12, 1.7);
            ridge(x, y, w, base, color, tall, 4.3);
        }
    }

    private void buildings(int x, int y, int w, int base, int color, int tall, int apart, boolean windows) {
        for (int i = 0; i * apart < w; i++) {
            double roll = (Math.sin(i * 12.9898 + apart) * 43758.5453 % 1 + 1) % 1;
            int top = base - tall / 3 - (int) (roll * tall), left = x + i * apart, right = Math.min(x + w, left + apart - 2);
            g.fill(left, y + top, right, y + base, color);
            g.fill(left, y + top, left + 1, y + base, mixed(color, 0xFFFFFFFF, 0.14)); // the lit edge
            if (roll > 0.6) g.fill(left + apart / 2 - 1, y + top - 5, left + apart / 2, y + top, color); // a mast
            if (!windows || daylight) continue;
            for (int wy = top + 3; wy < base - 3; wy += 4) {
                for (int wx = left + 3; wx < right - 2; wx += 4) {
                    if ((i * 7 + wy * 3 + wx) % 5 < 2) g.fill(wx, y + wy, wx + 2, y + wy + 2, 0x90FFE9A0);
                }
            }
        }
    }

    private void ridge(int x, int y, int w, int base, int color, int tall, double salt) {
        int u = (int) (salt * 137) % 512;
        int high = tall * 5 / 4;
        int lift = mixed(color, 0xFFFFFFFF, 0.12);
        g.blit(RenderPipelines.GUI_TEXTURED, HILLS, x, y + base - high, u, 0, w, high, 512, 128, 1024, 128, lift);
    }

    private static double light(int c) {
        return (c >> 16 & 255) * 0.3 + (c >> 8 & 255) * 0.55 + (c & 255) * 0.15;
    }

    private static int mixed(int a, int b, double t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int gr = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | gr << 8 | bl;
    }

    private void disc(int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.round(Math.sqrt(r * r - dy * dy));
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    private void orb(int cx, int cy, int r, int color, int glow) {
        disc(cx, cy, r * 2, glow);
        disc(cx, cy, r * 3 / 2, glow);
        disc(cx, cy, r, color);
    }
}
