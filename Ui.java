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
    static final int PANEL = 0x80101412, CARD = 0x60303634, TEXT = 0xFFFFFFFF,
            DIM = 0xFFAAAAAA, GREEN = 0xFF55FF88, RED = 0xFFFF5555;

    private static final int RADIUS = 6;

    /** Rounded rectangle with smooth corners. Rows never overlap, so see-through colours stay even. */
    static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        shape(g, x, y, w, h, Math.min(RADIUS, Math.min(w, h) / 2.0), 0, color);
    }

    /** A thin border that follows the corners of round(). */
    static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        outline(g, x, y, w, h, RADIUS, color);
    }

    static void outline(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        shape(g, x, y, w, h, Math.min(radius, Math.min(w, h) / 2.0), 1, color);
    }

    /**
     * Drawn in real screen pixels, with the edge pixels faded by how much of them the curve covers.
     * border 0 fills the shape; otherwise only a ring that many GUI pixels wide is drawn.
     */
    private static void shape(GuiGraphics g, int x, int y, int w, int h, double radius, int border, int color) {
        float guiScale = Math.max(1F, (float) Minecraft.getInstance().getWindow().getGuiScale());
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

    /** Height of a value, leaving a little room above and below the line. */
    static int graphY(List<History.Point> p, double value, int y, int h) {
        double min = p.get(0).money(), max = min;
        for (History.Point q : p) {
            min = Math.min(min, q.money());
            max = Math.max(max, q.money());
        }
        if (max == min) { max += 1; min -= 1; }
        double pad = (max - min) * 0.12;
        return y + h - 1 - (int) Math.round((value - min + pad) / (max - min + pad * 2) * (h - 1));
    }

    /** The balance at a point along the graph (0 to n-1): flat, then a quick rounded step to the next. */
    static double valueAt(List<History.Point> p, double at) {
        int n = p.size(), a = Math.max(0, Math.min(n - 1, (int) at)), b = Math.min(n - 1, a + 1);
        double f = Math.max(0, Math.min(1, (at - a - 0.65) / 0.35)), ease = f * f * (3 - 2 * f);
        return p.get(a).money() + (p.get(b).money() - p.get(a).money()) * ease;
    }

    /** A smooth curve through the balances, drawn in real screen pixels so it isn't blocky. */
    static void graph(GuiGraphics g, List<History.Point> p, int x, int y, int w, int h) {
        if (p.isEmpty()) return;
        float k = Math.max(1F, (float) Minecraft.getInstance().getWindow().getGuiScale());
        int pw = Math.round(w * k), ph = Math.round(h * k), n = p.size();
        int thick = Math.max(2, Math.round(k * 1.25F));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1F / k, 1F / k);
        double min = p.get(0).money(), max = min;
        for (History.Point q : p) {
            min = Math.min(min, q.money());
            max = Math.max(max, q.money());
        }
        if (max == min) { max += 1; min -= 1; }
        double pad = (max - min) * 0.12, low = min - pad, span = max - min + pad * 2;
        int previous = -1, done = 0;
        for (int i = 0; i < pw; i++) {
            double at = i * (n - 1.0) / Math.max(1, pw - 1);
            int a = Math.min(n - 1, (int) at);
            double value = valueAt(p, at);
            int py = (int) Math.round((1 - (value - low) / span) * (ph - thick));
            int top = py, bottom = py;
            for (; done <= a; done++) { // keep peaks when many entries share a column
                if (n <= pw) continue;
                int other = (int) Math.round((1 - (p.get(done).money() - low) / span) * (ph - thick));
                top = Math.min(top, other);
                bottom = Math.max(bottom, other);
            }
            if (previous >= 0) { // join up with the column before
                top = Math.min(top, previous);
                bottom = Math.max(bottom, previous);
            }
            g.fillGradient(i, py, i + 1, ph, 0x7055FF88, 0x0055FF88);
            g.fill(i, top, i + 1, bottom + thick, GREEN);
            previous = py;
        }
        g.pose().popMatrix();
    }
}
