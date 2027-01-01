package me.donutprofit;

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

    static final int PANEL = 0x80101412, CARD = 0x60303634, TEXT = 0xFFFFFFFF,
            DIM = 0xFFAAAAAA, GREEN = 0xFF55FF88, RED = 0xFFFF5555,
            PURPLE = 0xE08B5CF6, PURPLE_HOVER = 0x908B5CF6;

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

    static String signed(double v) {
        return (v > 0 ? "+" : "") + Money.format(v);
    }

    static void card(GuiGraphics g, Font font, int x, int y, int w, String label, String value, int accent) {
        round(g, x, y, w, 28, CARD);
        g.fill(x, y + 3, x + 2, y + 25, accent);
        g.drawString(font, label, x + 7, y + 4, DIM);
        g.drawString(font, value, x + 7, y + 16, accent);
    }

    /** Spiky line: every balance change gets the same width, joined by straight lines. */
    static void graph(GuiGraphics g, List<History.Point> p, int x, int y, int w, int h) {
        if (p.isEmpty()) return;
        double min = p.get(0).money(), max = min;
        for (History.Point q : p) {
            min = Math.min(min, q.money());
            max = Math.max(max, q.money());
        }
        if (max == min) { max += 1; min -= 1; }
        int last = p.size() - 1, previous = -1;
        for (int i = 0; i < w; i++) {
            double pos = (double) i * last / Math.max(1, w - 1);
            int a = (int) pos, b = Math.min(last, a + 1);
            double value = p.get(a).money() + (p.get(b).money() - p.get(a).money()) * (pos - a);
            double low = value, high = value;
            // keep peaks that fall between two pixel columns
            int end = (int) ((double) (i + 1) * last / Math.max(1, w - 1));
            for (int j = a + 1; j <= Math.min(end, last); j++) {
                low = Math.min(low, p.get(j).money());
                high = Math.max(high, p.get(j).money());
            }
            int py = toY(value, min, max, y, h);
            int top = toY(high, min, max, y, h), bottom = toY(low, min, max, y, h);
            if (previous >= 0) { top = Math.min(top, previous); bottom = Math.max(bottom, previous); }
            g.fill(x + i, py, x + i + 1, y + h, 0x20FFFFFF);
            g.fill(x + i, top, x + i + 1, bottom + 1, TEXT);
            previous = py;
        }
    }

    private static int toY(double v, double min, double max, int y, int h) {
        return y + h - 1 - (int) Math.round((v - min) / (max - min) * (h - 2));
    }
}
