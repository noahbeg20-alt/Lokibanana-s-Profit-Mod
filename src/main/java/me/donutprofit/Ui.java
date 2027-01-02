package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.resources.Identifier;

import java.util.List;

/** Drawing shared by the HUD and the menu. */
final class Ui {
    /** Zoom of the screen being drawn: screen = offset + drawn * zoom. */
    static float zoom = 1F, offsetX, offsetY;

    static void skin(GuiGraphics g, PlayerModel model, Identifier texture, float scale, float spin,
                     int x0, int y0, int x1, int y1) {
        g.submitSkinRenderState(model, texture, scale * zoom, -5F, spin, -1.0625F,
                Math.round(offsetX + x0 * zoom), Math.round(offsetY + y0 * zoom),
                Math.round(offsetX + x1 * zoom), Math.round(offsetY + y1 * zoom));
    }

    static int PURPLE = 0xE08B5CF6, PURPLE_HOVER = 0x908B5CF6; // set by the theme
    static final int PANEL = 0x80101412, CARD = 0x703C4A70, TEXT = 0xFFFFFFFF,
            DIM = 0xFFAAAAAA, GREEN = 0xFF55FF88, RED = 0xFFFF5555;

    private static final int RADIUS = 6;

    /** Rounded rectangle with smooth corners. Rows never overlap, so see-through colours stay even. */
    static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        shape(g, x, y, w, h, Math.min(RADIUS, Math.min(w, h) / 2.0), 0, color);
    }

    static void round(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        shape(g, x, y, w, h, Math.min(radius, Math.min(w, h) / 2.0), 0, color);
    }

    /** A thin border that follows the corners of round(). */
    static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        outline(g, x, y, w, h, RADIUS, color);
    }

    /** A 2-wide ring with cut corners, made of just eight rectangles. */
    static void ring(GuiGraphics g, int x, int y, int w, int h, int cut, int color) {
        g.fill(x + cut, y, x + w - cut, y + 2, color);
        g.fill(x + cut, y + h - 2, x + w - cut, y + h, color);
        g.fill(x, y + cut, x + 2, y + h - cut, color);
        g.fill(x + w - 2, y + cut, x + w, y + h - cut, color);
        int half = cut / 2; // one step across each corner
        for (int right = 0; right < 2; right++) {
            for (int low = 0; low < 2; low++) {
                int cx = right == 0 ? x + half - 1 : x + w - half - 1, cy = low == 0 ? y + half - 1 : y + h - half - 1;
                g.fill(cx, cy, cx + 2, cy + 2, color);
            }
        }
    }

    static void outline(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        shape(g, x, y, w, h, Math.min(radius, Math.min(w, h) / 2.0), 1, color);
    }

    /**
     * Drawn in real screen pixels, with the edge pixels faded by how much of them the curve covers.
     * border 0 fills the shape; otherwise only a ring that many GUI pixels wide is drawn.
     */
    private static void shape(GuiGraphics g, int x, int y, int w, int h, double radius, int border, int color) {
        // finer than 2 can't really be seen and costs a lot of drawing
        float guiScale = Math.min(2F, Math.max(1F, (float) Minecraft.getInstance().getWindow().getGuiScale()));
        // how many screen pixels one unit covers here, including any menu or HUD zoom
        float kx = guiScale * Math.max(0.02F, Math.abs(g.pose().m00()));
        float ky = guiScale * Math.max(0.02F, Math.abs(g.pose().m11()));
        int pw = Math.round(w * kx), ph = Math.round(h * ky);
        if (pw <= 0 || ph <= 0) return;
        double r = Math.min(radius * ky, Math.min(pw, ph) / 2.0);
        double t = border == 0 ? 0 : Math.max(1, Math.round(border * ky));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1F / kx, 1F / ky);
        int corner = (int) Math.ceil(Math.max(r, t));
        corner = Math.min(corner, ph / 2);
        for (int i = 0; i < corner; i++) {
            double outer = inset(r, i + 0.5);
            double inner = Double.NaN; // where the hole starts on this row, if there is one
            if (border > 0 && i >= t) inner = t + inset(Math.max(0, r - t), i - t + 0.5);
            for (int row : new int[]{i, ph - 1 - i}) {
                if (Double.isNaN(inner)) {
                    span(g, outer, pw - outer, row, row + 1, color);
                } else {
                    span(g, outer, inner, row, row + 1, color);
                    span(g, pw - inner, pw - outer, row, row + 1, color);
                }
            }
        }
        if (ph - corner > corner) { // the straight middle
            if (border == 0) {
                g.fill(0, corner, pw, ph - corner, color);
            } else {
                g.fill(0, corner, (int) t, ph - corner, color);
                g.fill(pw - (int) t, corner, pw, ph - corner, color);
            }
        }
        g.pose().popMatrix();
    }

    /** How far the curve is pulled in from the side, this far down from the top. */
    private static double inset(double r, double down) {
        if (down >= r) return 0;
        double d = r - down;
        return r - Math.sqrt(r * r - d * d);
    }

    /** A run of one row, its two end pixels faded to match how much of them it covers. */
    private static void span(GuiGraphics g, double from, double to, int top, int bottom, int color) {
        if (to <= from) return;
        int first = (int) Math.ceil(from), last = (int) Math.floor(to);
        int alpha = color >>> 24, rgb = color & 0xFFFFFF;
        if (last < first) { // less than one pixel wide
            g.fill(last, top, last + 1, bottom, (int) (alpha * (to - from)) << 24 | rgb);
            return;
        }
        if (last > first) g.fill(first, top, last, bottom, color);
        if (first > from) g.fill(first - 1, top, first, bottom, (int) (alpha * (first - from)) << 24 | rgb);
        if (to > last) g.fill(last, top, last + 1, bottom, (int) (alpha * (to - last)) << 24 | rgb);
    }

    /** A balance the way the graph writes it: +26.6B. */
    static String plus(double v) {
        return (v < 0 ? "" : "+") + Money.format(v).replace("$", "");
    }

    static String signed(double v) {
        return (v > 0 ? "+" : "") + Money.format(v);
    }

    static void card(GuiGraphics g, Font font, int x, int y, int w, String label, String value, int accent) {
        round(g, x, y, w, 28, CARD);
        g.fill(x, y + 3, x + 2, y + 25, accent);
        g.drawString(font, label, x + 7, y + 4, DIM);
        g.drawString(font, value, x + 7, y + 16, accent);
    }

    /** Where entry i sits across the graph. */
    static int graphX(int count, int i, int x, int w) {
        return count < 2 ? x + w - 1 : x + (int) Math.round(i * (w - 1.0) / (count - 1));
    }

    /**
     * How high each point is drawn. A step is the square root of the share of your money that moved: $1 of
     * 26B can't be seen, 25M and 50M are little dips, and 1B takes about a tenth. The labels still
     * show the real money.
     */
    private static List<History.Point> shaped;
    private static double[] shapedAs = new double[0];

    static double[] shape(List<History.Point> p) {
        // the menu asks every frame; a line only changes when it gains a point
        if (p == shaped && shapedAs.length == p.size()) return shapedAs;
        double[] s = new double[p.size()];
        for (int i = 1; i < s.length; i++) {
            double before = p.get(i - 1).money(), moved = p.get(i).money() - before;
            double share = Math.min(1, Math.abs(moved) / Math.max(1, Math.max(before, p.get(i).money())));
            s[i] = s[i - 1] + Math.signum(moved) * Math.sqrt(share);
        }
        shaped = p;
        shapedAs = s;
        return s;
    }

    /** Bottom and top of the graph, never so close that a small share of your money looks big. */
    static double[] range(double[] s) {
        double min = s[0], max = min;
        for (double v : s) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (max - min < 1.55) { // at this height, 1B out of 26.6B dips a tenth of the graph
            double mid = (max + min) / 2;
            min = mid - 0.775;
            max = mid + 0.775;
        }
        return new double[]{min, max};
    }

    /** Height of a drawn value, leaving a little room above and below the line. */
    static int graphY(double[] s, double value, int y, int h) {
        double[] range = range(s);
        double min = range[0], max = range[1];
        double pad = (max - min) * 0.12;
        return y + h - 1 - (int) Math.round((value - min + pad) / (max - min + pad * 2) * (h - 1));
    }

    /** The drawn value at a place along the line (0 to points - 1), straight from each payment to the next. */
    static double along(double[] s, double at) {
        int i = Math.max(0, Math.min(s.length - 1, (int) at));
        if (i == s.length - 1) return s[i];
        return s[i] + (s[i + 1] - s[i]) * Math.max(0, Math.min(1, at - i));
    }

    /** Straight lines from payment to payment, drawn in real screen pixels so they aren't blocky. */
    static void graph(GuiGraphics g, List<History.Point> p, int x, int y, int w, int h) {
        if (p.isEmpty()) return;
        float k = Math.max(1F, (float) Minecraft.getInstance().getWindow().getGuiScale());
        int pw = Math.round(w * k), ph = Math.round(h * k), n = p.size();
        int thick = Math.max(1, Math.round(k * 0.8F)); // thin and crisp
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1F / k, 1F / k);
        double[] s = shape(p), range = range(s);
        double min = range[0], max = range[1];
        double pad = (max - min) * 0.12, low = min - pad, span = max - min + pad * 2;
        int[] line = new int[pw];
        for (int i = 0; i < pw; i++) {
            double at = i * (double) (n - 1) / Math.max(1, pw - 1);
            line[i] = (int) Math.round((1 - (along(s, at) - low) / span) * (ph - thick));
        }
        int done = 0, reach = thick / 2;
        int runFrom = 0, runY = 0, runTop = 0, runBottom = 0; // columns that look the same are drawn as one
        for (int i = 0; i < pw; i++) {
            int py = line[i], top = py, bottom = py;
            // looking a little to each side keeps the line as thick where it is steep
            for (int j = Math.max(0, i - reach - 1); j <= Math.min(pw - 1, i + reach + 1); j++) {
                int mid = (line[j] + py) / 2;
                top = Math.min(top, mid);
                bottom = Math.max(bottom, mid);
            }
            int a = (int) (i * (double) (n - 1) / Math.max(1, pw - 1));
            for (; done <= a; done++) { // keep peaks when many payments share a column
                if (n <= pw) continue;
                int other = (int) Math.round((1 - (s[done] - low) / span) * (ph - thick));
                top = Math.min(top, other);
                bottom = Math.max(bottom, other);
            }
            if (i == 0) {
                runY = py;
                runTop = top;
                runBottom = bottom;
            } else if (py != runY || top != runTop || bottom != runBottom) {
                run(g, runFrom, i, runTop, runBottom + thick);
                runFrom = i;
                runY = py;
                runTop = top;
                runBottom = bottom;
            }
        }
        run(g, runFrom, pw, runTop, runBottom + thick);
        g.pose().popMatrix();
    }

    private static void run(GuiGraphics g, int from, int to, int top, int bottom) {
        g.fill(from, top, to, bottom, TEXT);
    }
}
