package me.donutprofit;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The round wheel of emotes: eight to a page, the one under the mouse dancing in its slice. */
final class EmoteScreen extends Screen {
    private static final Identifier WHEEL = art("wheel"), LINES = art("wheel_lines"), SLICE = art("wheel_slice"),
            DOT = art("dot");
    private static final int PAGES = (Emotes.NAMES.length + Emotes.PER_PAGE - 1) / Emotes.PER_PAGE;
    private static final int MUTED = 0xFF9A9AA8, WHITE = 0xFFFFFFFF;
    private static int page;
    private final KeyMapping key;
    private final long opened = System.currentTimeMillis();
    private long last = opened;
    private double pointed, shown; // where the highlight is heading and where it is, in eighths of a turn
    private float glow;

    EmoteScreen(KeyMapping key) {
        super(Component.literal("Emotes"));
        this.key = key;
    }

    private static Identifier art(String name) {
        return Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/" + name + ".png");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // the world stays clear behind the wheel
    }

    private int radius() {
        return Math.max(82, Math.min(124, (int) (Math.min(width, height) * 0.43)));
    }

    private int arrowAt(int side) {
        return width / 2 + side * (radius() + 20);
    }

    /** The slot under the mouse: 0 to 7, or -1. */
    private int hovered(double mx, double my) {
        double dx = mx - width / 2.0, dy = my - height / 2.0, far = Math.hypot(dx, dy);
        if (far < radius() * 0.4 || far > radius() + 6) return -1;
        int slot = Math.floorMod((int) Math.round(Math.atan2(dx, -dy) / (Math.PI / 4)), Emotes.PER_PAGE);
        return page * Emotes.PER_PAGE + slot < Emotes.NAMES.length ? slot : -1;
    }

    /** -1 or 1 when the mouse is on an arrow, otherwise 0. */
    private int arrow(double mx, double my) {
        for (int side = -1; side <= 1; side += 2) {
            if (Math.hypot(mx - arrowAt(side), my - height / 2.0) <= 11) return side;
        }
        return 0;
    }

    private boolean onStop(double mx, double my) {
        return Emotes.playing >= 0 && Math.abs(mx - width / 2.0) < 18 && Math.abs(my - height / 2.0 - 18) < 7;
    }

    /** A square picture centred on a point, stretched to the size asked for and tinted. */
    private static void picture(GuiGraphics g, Identifier art, float cx, float cy, float size, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(size / 512F, size / 512F);
        g.blit(RenderPipelines.GUI_TEXTURED, art, -256, -256, 0F, 0F, 512, 512, 512, 512, color);
        g.pose().popMatrix();
    }

    private void words(GuiGraphics g, String text, float x, float y, float size, float widest, int color) {
        float fit = Math.min(size, widest / Math.max(1, font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(fit, fit);
        g.drawCenteredString(font, text, 0, -4, color);
        g.pose().popMatrix();
    }

    private static int fade(int color, float by) {
        return Math.round((color >>> 24) * Math.max(0F, Math.min(1F, by))) << 24 | color & 0xFFFFFF;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        double step = Math.min(1, (now - last) / 60.0);
        last = now;
        float in = Math.min(1F, (now - opened) / 140F);
        in = 1 - (1 - in) * (1 - in) * (1 - in);
        int cx = width / 2, cy = height / 2, r = radius();
        int over = hovered(mouseX, mouseY);
        int accent = 0xFF000000 | Ui.PURPLE;
        if (over >= 0) {
            if (glow < 0.05F) shown = over; // arriving from nowhere: no sweep round the wheel
            pointed = over;
        }
        double turn = ((pointed - shown) % 8 + 12) % 8 - 4; // the short way round
        shown += turn * step;
        glow += (float) (((over >= 0 ? 1 : 0) - glow) * step);

        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(0.9F + 0.1F * in, 0.9F + 0.1F * in);
        g.pose().translate(-cx, -cy);
        float across = r * 512F / 240F; // the pictures have a little room round the wheel for the shadow
        picture(g, WHEEL, cx, cy, across, fade(0xD0101016, in));
        picture(g, LINES, cx, cy, across, fade(accent, in));
        if (glow > 0.02F) {
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate((float) (shown * Math.PI / 4));
            picture(g, SLICE, 0, 0, across, fade(accent, glow * in));
            g.pose().popMatrix();
        }
        double time = now % 1_000_000 / 1000.0;
        for (int i = 0; i < Emotes.PER_PAGE; i++) {
            int id = page * Emotes.PER_PAGE + i;
            if (id >= Emotes.NAMES.length) break;
            double a = i * Math.PI / 4;
            float x = cx + (float) (Math.sin(a) * r * 0.70), y = cy - (float) (Math.cos(a) * r * 0.70);
            boolean lit = i == over, on = id == Emotes.playing;
            figure(g, x, y - r * 0.05F, r / 140F * (lit ? 1.18F : 1F), Emotes.stance(id, lit || on ? time : 0.35),
                    lit || on ? WHITE : 0xFFC4C4D0, lit || on ? accent : 0xFF9A9AB0, in);
            words(g, Emotes.NAMES[id], x, y + r * 0.14F, 0.58F, r * 0.46F, fade(lit ? WHITE : MUTED, in));
            if (on) picture(g, DOT, x, y + r * 0.205F, 3.5F, fade(accent, in));
        }

        // the middle: the name of what you are pointing at, and which page
        String title = over >= 0 ? Emotes.NAMES[page * Emotes.PER_PAGE + over]
                : Emotes.playing >= 0 ? Emotes.NAMES[Emotes.playing] : "Emotes";
        words(g, title, cx, cy - 6, 1F, r * 0.68F, fade(WHITE, in));
        for (int i = 0; i < PAGES; i++) {
            picture(g, DOT, cx + (i - (PAGES - 1) / 2F) * 7, cy + 6, i == page ? 4.5F : 3F,
                    fade(i == page ? accent : 0x66FFFFFF, in));
        }
        if (Emotes.playing >= 0) words(g, "STOP", cx, cy + 18, 0.7F, 40, fade(onStop(mouseX, mouseY) ? 0xFFFF6B6B : MUTED, in));

        // the two arrows
        int pointing = arrow(mouseX, mouseY);
        for (int side = -1; side <= 1; side += 2) {
            float x = arrowAt(side);
            picture(g, DOT, x, cy, 20, fade(pointing == side ? accent : 0xC0101016, in));
            stroke(g, x - side * 2, cy - 4, x + side * 2, cy, 1.5F, fade(WHITE, in));
            stroke(g, x + side * 2, cy, x - side * 2, cy + 4, 1.5F, fade(WHITE, in));
        }
        g.pose().popMatrix();
    }

    /** A line with rounded ends. */
    private static void stroke(GuiGraphics g, double x0, double y0, double x1, double y1, float thick, int color) {
        g.pose().pushMatrix();
        g.pose().translate((float) x0, (float) y0);
        g.pose().rotate((float) Math.atan2(y1 - y0, x1 - x0));
        g.pose().scale((float) Math.hypot(x1 - x0, y1 - y0) / 10F, thick / 10F);
        g.fill(0, -5, 10, 5, color);
        g.pose().popMatrix();
        picture(g, DOT, (float) x0, (float) y0, thick * 1.02F, color);
        picture(g, DOT, (float) x1, (float) y1, thick * 1.02F, color);
    }

    /** A little rounded person in a stance, seen from the front. */
    private static void figure(GuiGraphics g, float x, float y, float size, double[] p, int body, int arms, float in) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size, size);
        g.pose().translate(0F, (float) -p[Emotes.HOP] * 0.5F);
        if (p[Emotes.FLIP] != 0) g.pose().rotate((float) p[Emotes.FLIP]);
        g.pose().scale((float) (1 - 0.5 * Math.abs(Math.sin(p[Emotes.SPIN]))), 1F);
        double sway = p[Emotes.SWAY], top = -7 + p[Emotes.LEAN] * 3, lean = p[Emotes.TILT] * 14;
        int white = fade(body, in), tint = fade(arms, in);
        stroke(g, sway, 3, sway + lean, top, 3.4F, white);
        picture(g, DOT, (float) (sway + lean), (float) top - 5, 6.6F, white);
        for (int side = -1; side <= 1; side += 2) {
            int at = side < 0 ? Emotes.RF : Emotes.LF;
            double f = p[at], o = p[at + 1], f2 = f + p[at + 2], o2 = o + p[at + 3];
            double sx = sway + lean + side * 1.5, sy = top + 1;
            double ex = sx + side * 6 * Math.sin(o) + 2 * Math.sin(f), ey = sy + 6 * Math.cos(o) * Math.cos(f);
            double hx = ex + side * 6 * Math.sin(o2) + 2 * Math.sin(f2), hy = ey + 6 * Math.cos(o2) * Math.cos(f2);
            int leg = side < 0 ? Emotes.RLF : Emotes.LLF;
            double lf = p[leg], lo = p[leg + 1], knee = p[leg + 2];
            double kx = sway + side * 1.7 + side * 6 * Math.sin(lo) + 2 * Math.sin(lf),
                    ky = 3 + 6 * Math.cos(lo) * Math.cos(lf);
            double fx = kx + side * 6 * Math.sin(lo) + 2 * Math.sin(lf - knee),
                    fy = ky + 6 * Math.cos(lo) * Math.cos(lf - knee);
            stroke(g, sway + side * 1.2, 3, kx, ky, 2.4F, white);
            stroke(g, kx, ky, fx, fy, 2.4F, white);
            stroke(g, sx, sy, ex, ey, 2.1F, tint);
            stroke(g, ex, ey, hx, hy, 2.1F, tint);
        }
        g.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() != 0) {
            onClose();
            return true;
        }
        int side = arrow(event.x(), event.y()), slot = hovered(event.x(), event.y());
        if (side != 0) {
            turn(side);
        } else if (slot >= 0) {
            pick(slot);
        } else if (onStop(event.x(), event.y())) {
            Emotes.stop();
            onClose();
        }
        return true;
    }

    private void pick(int slot) {
        int id = page * Emotes.PER_PAGE + slot;
        if (id < Emotes.NAMES.length) {
            Emotes.play(id);
            onClose();
        }
    }

    private void turn(int by) {
        page = Math.floorMod(page + by, PAGES);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        turn(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (key.matches(event)) {
            onClose();
            return true;
        }
        int code = event.key();
        if (code >= 49 && code <= 56) { // 1 to 8
            pick(code - 49);
            return true;
        }
        if (code == 263 || code == 262) { // left and right arrow keys
            turn(code == 262 ? 1 : -1);
            return true;
        }
        return super.keyPressed(event);
    }
}
