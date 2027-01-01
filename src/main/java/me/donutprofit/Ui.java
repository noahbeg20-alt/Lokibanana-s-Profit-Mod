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

    /** Rounded rectangle. Rows never overlap, so see-through colours stay even. */
    static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        int r = Math.min(5, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - d * d));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    /** A thin border that follows the rounded corners of round(). */
    static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        int r = 5, previous = r;
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - d * d));
            int run = i == 0 ? w - 2 * inset : Math.max(1, previous - inset);
            for (int row : new int[]{y + i, y + h - i - 1}) {
                if (i == 0) g.fill(x + inset, row, x + w - inset, row + 1, color);
                else {
                    g.fill(x + inset, row, x + inset + run, row + 1, color);
                    g.fill(x + w - inset - run, row, x + w - inset, row + 1, color);
                }
            }
            previous = inset;
        }
        g.fill(x, y + r, x + 1, y + h - r, color);
        g.fill(x + w - 1, y + r, x + w, y + h - r, color);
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
            int a = Math.min(n - 1, (int) at), b = Math.min(n - 1, a + 1);
            double f = at - a, ease = f * f * (3 - 2 * f); // eases in and out, never overshoots
            double value = p.get(a).money() + (p.get(b).money() - p.get(a).money()) * ease;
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
