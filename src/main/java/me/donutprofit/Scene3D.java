package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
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

    private record Item(double depth, Runnable draw) {}
    private record Label(String text, double[] at, int color, boolean warn) {}

    private final GuiGraphics g;
    private final double screenX, screenY;
    private double cosY, sinY, cosP, sinP, zoom, lookX, lookY, lookZ;
    private int figures; // players in this picture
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
        return new double[]{screenX + x1 * zoom, screenY - up * zoom, near};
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
        int w = texture == null ? 16 : tw, h = texture == null ? 16 : th;
        g.pose().pushMatrix();
        g.pose().mul(new Matrix3x2f((float) (ux / w), (float) (uy / w), (float) (vx / h), (float) (vy / h),
                (float) o[0], (float) o[1]));
        if (texture == null) {
            // a soft fade down each side, and a bright top edge, so blocks don't look flat
            g.fillGradient(0, 0, w, h, shade(color, Math.min(1, light * 1.06)), shade(color, light * 0.84));
            if (color >>> 24 == 255 && Math.abs(uy) + Math.abs(ux) > 8 && Math.abs(vx) + Math.abs(vy) > 8) {
                g.fill(0, 0, w, 1, 0x38FFFFFF);
            }
        } else {
            int lit = (int) (light * 255); // darken the picture itself, so see-through pixels stay clear
            g.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, u, v, w, h, tw, th, 64, 64,
                    0xFF000000 | lit << 16 | lit << 8 | lit);
        }
        g.pose().popMatrix();
    }

    private static int shade(int color, double light) {
        int r = (int) ((color >> 16 & 255) * light), gr = (int) ((color >> 8 & 255) * light);
        int b = (int) ((color & 255) * light);
        return color & 0xFF000000 | r << 16 | gr << 8 | b;
    }

    /** Draws a block straight away, from (x0,y0,z0) to (x1,y1,z1) inside the pose. */
    void blockNow(Pose p, double x0, double y0, double z0, double x1, double y1, double z1, int color) {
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
        items.add(new Item(depth(p, (x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2),
                () -> blockNow(p, x0, y0, z0, x1, y1, z1, color)));
    }

    /** A block centred on a point. */
    void box(double x, double y, double z, double w, double h, double d, int color) {
        block(new Pose().move(x, y, z), -w / 2, -h / 2, -d / 2, w / 2, h / 2, d / 2, color);
    }

    void label(String text, double x, double y, double z, int color) {
        labels.add(new Label(text, project(x, y, z), color, false));
    }

    /** A name with a yellow warning sign beside it, for someone who is injured. */
    void warning(String text, double x, double y, double z, int color) {
        labels.add(new Label(text, project(x, y, z), color, true));
    }

    /** Draws everything that is waiting, far things first, then the names on top. */
    void flush() {
        shadows.sort(Comparator.comparingDouble(Item::depth));
        for (Item i : shadows) i.draw.run();
        shadows.clear();
        items.sort(Comparator.comparingDouble(Item::depth));
        for (Item i : items) i.draw.run();
        items.clear();
        Font font = Minecraft.getInstance().font;
        for (Label l : labels) {
            g.pose().pushMatrix();
            g.pose().translate((float) l.at[0], (float) l.at[1] - 5);
            g.pose().scale(0.5F, 0.5F);
            g.drawCenteredString(font, l.text, 0, 0, l.color);
            if (l.warn) {
                int mid = -font.width(l.text) / 2 - 11;
                for (int row = 0; row < 14; row++) { // dark rim, then the yellow triangle
                    int half = row * 2 / 3 + 1;
                    g.fill(mid - half - 1, row - 3, mid + half + 1, row - 2, 0xFF1A1400);
                    if (row > 1 && row < 13) g.fill(mid - half + 1, row - 3, mid + half - 1, row - 2, 0xFFFFD400);
                }
                g.fill(mid - 1, 1, mid + 1, 6, 0xFF1A1400);
                g.fill(mid - 1, 7, mid + 1, 9, 0xFF1A1400);
            }
            g.pose().popMatrix();
        }
        labels.clear();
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
        PlayerSkin skin = Popups.skinOf(Minecraft.getInstance(), name);
        Identifier t = skin.body().texturePath();
        int arm = skin.model() == PlayerModelType.SLIM ? 3 : 4;
        double[] feet = p.at(0, 0, 0), crown = p.at(0, 32, 0);
        double tall = Math.sqrt(Math.pow(crown[0] - feet[0], 2) + Math.pow(crown[1] - feet[1], 2)
                + Math.pow(crown[2] - feet[2], 2)) * zoom; // height on screen
        figures++;
        double clock = System.currentTimeMillis() % 3_600_000 / 900.0 + Math.floorMod(name.hashCode(), 100);
        items.add(new Item(depth(p, 0, 16, 0), () -> {
            // the extra layers and bending joints cost more, so a big crowd only gets them up close
            boolean fine = tall >= (figures > 20 ? 34 : 18);
            List<Item> parts = new ArrayList<>();
            limb(parts, p, t, -2, 12, walk, -4, 0, 2, 0, 16, 0, 32, 4, fine, Math.max(0, walk) * 1.1);   // right leg
            limb(parts, p, t, 2, 12, -walk, 0, 4, 2, 16, 48, 0, 48, 4, fine, Math.max(0, -walk) * 1.1);  // left leg
            if (lost == -1) { // a short, bleeding stump
                parts.add(new Item(depth(p, -6, 21, 0), () -> {
                    skinBox(p, -4 - arm, 20, -2, -4, 24, 2, t, 40, 16, arm, 4, 4, 0);
                    blockNow(p, -4 - arm - 0.3, 18.6, -2.3, -4 + 0.3, 20.2, 2.3, 0xFF9A0000);
                }));
            } else {
                limb(parts, p, t, -4, 22, -walk - raise, -4 - arm, -4, 2, 40, 16, 40, 32, arm, fine,
                        raise == 0 ? -Math.abs(walk) * 0.7 - 0.08 : -0.25);
            }
            if (lost == 1) { // a short, bleeding stump
                parts.add(new Item(depth(p, 6, 21, 0), () -> {
                    skinBox(p, 4, 20, -2, 4 + arm, 24, 2, t, 32, 48, arm, 4, 4, 0);
                    blockNow(p, 4 - 0.3, 18.6, -2.3, 4 + arm + 0.3, 20.2, 2.3, 0xFF9A0000);
                }));
            } else {
                limb(parts, p, t, 4, 22, walk - raise, 4, 4 + arm, 2, 32, 48, 48, 48, arm, fine,
                        raise == 0 ? -Math.abs(walk) * 0.7 - 0.08 : -0.25);
            }
            parts.add(new Item(depth(p, 0, 18, 0), () -> {
                skinBox(p, -4, 12, -2, 4, 24, 2, t, 16, 16, 8, 4, 12, 0);
                if (fine) skinBox(p, -4.25, 11.75, -2.25, 4.25, 24.25, 2.25, t, 16, 32, 8, 4, 12, 0); // jacket
            }));
            Pose head = p.move(0, 24, 0).turnY(Math.sin(clock) * 0.35).turnX(Math.sin(clock * 1.7) * 0.08)
                    .move(0, -24, 0); // looking about
            parts.add(new Item(depth(p, 0, 28, 0), () -> {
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
    private void skinBox(Pose p, double x0, double y0, double z0, double x1, double y1, double z1, Identifier t,
                         int u, int v, int w, int d, int h, int down) {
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
    private void limb(List<Item> parts, Pose p, Identifier t, double x, double y, double angle, double from,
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

    /** Just their head, for very big crowds. */
    void head(String name, Pose p) {
        Identifier t = Popups.skinOf(Minecraft.getInstance(), name).body().texturePath();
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
    }

    /** A soft shadow under something standing on the floor at height y. */
    void shadow(double x, double y, double z, double radius) {
        shadows.add(new Item(project(x, y, z)[2], () -> {
            discNow(x, y + 0.6, z, radius, 0x38000000);
            discNow(x, y + 0.7, z, radius * 0.65, 0x40000000);
        }));
    }

    /** A shaded ball, sorted with the blocks. */
    void ball(double x, double y, double z, double radius, int color) {
        double[] at = project(x, y, z);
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

    /** A sky behind the scene: two colours, then drifting stars. Call before anything else is drawn. */
    void sky(int x, int y, int w, int h, int top, int bottom, int stars) {
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, top, bottom);
        long now = System.currentTimeMillis();
        for (int i = 0; i < stars; i++) {
            int sx = x + 2 + (int) ((i * 97 + now / (260 + i % 7 * 40)) % (w - 4));
            int sy = y + 2 + i * 53 % (h * 2 / 3);
            int a = 60 + (int) (90 * (1 + Math.sin(now / 300.0 + i)));
            g.fill(sx, sy, sx + 1, sy + 1, Math.min(255, a) << 24 | 0xFFFFFF);
        }
    }

    /** A row of far-off hills or buildings along the horizon. */
    void skyline(int x, int y, int w, int base, int color, int tall, boolean city) {
        for (int i = 0; i * 14 < w; i++) {
            int top = base - tall / 3 - (int) ((Math.sin(i * 12.9898) * 43758.5453 % 1 + 1) % 1 * tall);
            if (city) {
                g.fill(x + i * 14 + 1, y + top, Math.min(x + w, x + i * 14 + 13), y + base, color);
                for (int wy = top + 3; wy < base - 3; wy += 5) {
                    if ((i * 7 + wy) % 3 == 0) g.fill(x + i * 14 + 4, y + wy, x + i * 14 + 6, y + wy + 2, 0x70FFE9A0);
                }
            } else {
                for (int row = top; row < base; row += 2) {
                    int half = 4 + (row - top) / 2;
                    g.fill(Math.max(x, x + i * 14 + 7 - half), y + row, Math.min(x + w, x + i * 14 + 7 + half), y + row + 2, color);
                }
            }
        }
    }
}
