package me.donutprofit;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * You in 3D, in any emote's stance, drawn straight into a menu with your own skin. Each side of each box is a
 * slanted rectangle on screen, so it is just a stretched piece of the skin picture. Units are skin pixels.
 */
final class EmoteFigure {
    /** A turn and a move: where a part of the body is. */
    private record At(double[] m) {
        static At start() {
            return new At(new double[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0});
        }

        private At then(double[] o) {
            double[] r = new double[12];
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 4; col++) {
                    r[row * 4 + col] = m[row * 4] * o[col] + m[row * 4 + 1] * o[4 + col]
                            + m[row * 4 + 2] * o[8 + col] + (col == 3 ? m[row * 4 + 3] : 0);
                }
            }
            return new At(r);
        }

        At move(double x, double y, double z) {
            return then(new double[]{1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z});
        }

        At x(double a) {
            double c = Math.cos(a), s = Math.sin(a);
            return then(new double[]{1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0});
        }

        At y(double a) {
            double c = Math.cos(a), s = Math.sin(a);
            return then(new double[]{c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0});
        }

        At z(double a) {
            double c = Math.cos(a), s = Math.sin(a);
            return then(new double[]{c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0});
        }

        double[] of(double x, double y, double z) {
            return new double[]{m[0] * x + m[1] * y + m[2] * z + m[3], m[4] * x + m[5] * y + m[6] * z + m[7],
                    m[8] * x + m[9] * y + m[10] * z + m[11]};
        }
    }

    private record Side(double[] a, double[] b, double[] c, int u, int v, int w, int h, int shade, double depth) {}

    private final List<Side> sides = new ArrayList<>();
    private double cx, cy, scale, alpha;

    private double[] screen(double[] p) {
        return new double[]{cx + p[0] * scale, cy - p[1] * scale, p[2]};
    }

    private void side(At at, double[] a, double[] b, double[] c, int u, int v, int w, int h) {
        double[] o = screen(at.of(a[0], a[1], a[2])), r = screen(at.of(b[0], b[1], b[2])),
                d = screen(at.of(c[0], c[1], c[2]));
        double ux = r[0] - o[0], uy = r[1] - o[1], vx = d[0] - o[0], vy = d[1] - o[1];
        if (ux * vy - uy * vx <= 0.02) return; // facing away
        // light from the front and above
        double ex = (r[0] - o[0]) / scale, ey = -(r[1] - o[1]) / scale, ez = r[2] - o[2];
        double fx = (d[0] - o[0]) / scale, fy = -(d[1] - o[1]) / scale, fz = d[2] - o[2];
        double nx = fy * ez - fz * ey, ny = fz * ex - fx * ez, nz = fx * ey - fy * ex;
        double light = 0.74 + 0.26 * (-0.35 * nx + 0.6 * ny + 0.7 * nz) / Math.max(1e-6, Math.sqrt(nx * nx + ny * ny + nz * nz));
        int grey = (int) (255 * Math.max(0.5, Math.min(1, light)));
        sides.add(new Side(o, r, d, u, v, w, h, (int) (255 * alpha) << 24 | grey << 16 | grey << 8 | grey,
                (r[2] + d[2]) / 2));
    }

    /**
     * A box hanging below (or standing above) where at is. The picture is laid out the way skins are; from
     * and to pick a band of rows, so a limb can be cut at the elbow or knee. grow puffs out the top layer.
     */
    private void box(At at, double x0, double y0, double w, double h, double d, int u, int v, int from, int to,
                     double grow) {
        double x1 = x0 + w + grow, y1 = y0 + h + grow, z0 = -d / 2 - grow, z1 = d / 2 + grow;
        x0 -= grow;
        y0 -= grow;
        int wi = (int) w, di = (int) d, rows = to - from, down = v + di + from;
        side(at, new double[]{x0, y1, z1}, new double[]{x1, y1, z1}, new double[]{x0, y0, z1}, u + di, down, wi, rows);
        side(at, new double[]{x1, y1, z0}, new double[]{x0, y1, z0}, new double[]{x1, y0, z0},
                u + 2 * di + wi, down, wi, rows);
        side(at, new double[]{x0, y1, z0}, new double[]{x0, y1, z1}, new double[]{x0, y0, z0}, u, down, di, rows);
        side(at, new double[]{x1, y1, z1}, new double[]{x1, y1, z0}, new double[]{x1, y0, z1},
                u + di + wi, down, di, rows);
        side(at, new double[]{x0, y1, z0}, new double[]{x1, y1, z0}, new double[]{x0, y1, z1}, u + di, v, wi, di);
        side(at, new double[]{x0, y0, z1}, new double[]{x1, y0, z1}, new double[]{x0, y0, z0}, u + di + wi, v, wi, di);
    }

    /** A limb in two halves, each with its skin and its top layer. */
    private void limb(At joint, double left, double wide, At lower, int u, int v, int ou, int ov) {
        box(joint, left, -6, wide, 6, 4, u, v, 0, 6, 0);
        box(joint, left, -6, wide, 6, 4, ou, ov, 0, 6, 0.25);
        box(lower, left, -6, wide, 6, 4, u, v, 6, 12, 0);
        box(lower, left, -6, wide, 6, 4, ou, ov, 6, 12, 0.25);
    }

    /** Draws you with your feet at (x, feet), scale screen units to one skin pixel, turned by yaw. */
    static void draw(GuiGraphics g, Identifier skin, boolean slim, double[] p, double x, double feet, double scale,
                     double yaw, double alpha) {
        EmoteFigure f = new EmoteFigure();
        f.cx = x;
        f.cy = feet;
        f.scale = scale;
        f.alpha = alpha;
        At body = At.start().x(0.16).y(yaw) // looked at from a touch above
                .move(0, p[Emotes.HOP], 0).y(p[Emotes.SPIN]);
        if (p[Emotes.FLIP] != 0) body = body.move(0, 14, 0).x(p[Emotes.FLIP]).move(0, -14, 0);
        At hips = body.move(p[Emotes.SWAY], 12, 0);
        At chest = hips.z(p[Emotes.TILT]).x(p[Emotes.LEAN]);
        f.box(chest, -4, 0, 8, 12, 4, 16, 16, 0, 12, 0);
        f.box(chest, -4, 0, 8, 12, 4, 16, 32, 0, 12, 0.25);
        At head = chest.move(0, 12, 0);
        f.box(head, -4, 0, 8, 8, 8, 0, 0, 0, 8, 0);
        f.box(head, -4, 0, 8, 8, 8, 32, 0, 0, 8, 0.5);
        double arm = slim ? 3 : 4;
        for (int side = -1; side <= 1; side += 2) { // -1 is your right, on the left of the picture
            int a = side < 0 ? Emotes.RF : Emotes.LF;
            At shoulder = chest.move(side * (4 + arm / 2), 11, 0).z(side * p[a + 1]).x(-p[a]);
            At elbow = shoulder.move(0, -5, 0).z(side * p[a + 3]).x(-p[a + 2]).move(0, -1, 0);
            // the elbow half hangs from its own top
            f.limb(shoulder.move(0, 1, 0), -arm / 2, arm, elbow.move(0, 1, 0), side < 0 ? 40 : 32,
                    side < 0 ? 16 : 48, side < 0 ? 40 : 48, side < 0 ? 32 : 48);
            int l = side < 0 ? Emotes.RLF : Emotes.LLF;
            At hip = hips.move(side * 2, 0, 0).z(side * p[l + 1]).x(-p[l]);
            At knee = hip.move(0, -6, 0).x(p[l + 2]);
            f.limb(hip, -2, 4, knee, side < 0 ? 0 : 16, side < 0 ? 16 : 48, 0, side < 0 ? 32 : 48);
        }
        f.sides.sort(Comparator.comparingDouble(Side::depth)); // furthest first
        for (Side s : f.sides) {
            g.pose().pushMatrix();
            g.pose().mul(new Matrix3x2f((float) ((s.b[0] - s.a[0]) / s.w), (float) ((s.b[1] - s.a[1]) / s.w),
                    (float) ((s.c[0] - s.a[0]) / s.h), (float) ((s.c[1] - s.a[1]) / s.h),
                    (float) s.a[0], (float) s.a[1]));
            g.blit(RenderPipelines.GUI_TEXTURED, skin, 0, 0, (float) s.u, (float) s.v, s.w, s.h, s.w, s.h, 64, 64,
                    s.shade);
            g.pose().popMatrix();
        }
    }
}
