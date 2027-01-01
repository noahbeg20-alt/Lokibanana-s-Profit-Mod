package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Screen effects and the small extra HUDs. */
final class Overlay {
    static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        if (Settings.tint >= 0) g.fill(0, 0, w, h, 0x28000000 | StylePages.TINT_COLORS[Settings.tint]);
        if (Settings.glow >= 0) {
            int rgb = StylePages.TINT_COLORS[Settings.glow];
            g.fillGradient(0, 0, w, h / 4, 0x90000000 | rgb, rgb);
            g.fillGradient(0, h - h / 4, w, h, rgb, 0x90000000 | rgb);
        }
        if (Settings.stars) {
            long time = System.currentTimeMillis();
            for (int i = 0; i < 40; i++) {
                int sx = (i * 131 + 17) % w;
                int sy = (int) ((time / (6 + i % 5) + i * 53L) % (h + 12)) - 12;
                g.fill(sx, sy, sx + 1, sy + 7, 0x70FFFFFF);
            }
        }
        if (Settings.bars) {
            g.fill(0, 0, w, h / 14, 0xFF000000);
            g.fill(0, h - h / 14, w, h, 0xFF000000);
        }
        if (mc.screen instanceof HudScreen) return; // the editor draws its own
        for (int i = 0; i < 4; i++) hud(g, i);
    }

    /** What a small HUD says, or null when it is off. 0 FPS, 1 coordinates, 2 ping, 3 clock. */
    private static String text(int which) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        if (which == 0 && Settings.fpsHud) return mc.getFps() + " FPS";
        if (which == 1 && Settings.coordsHud) {
            var at = mc.player.blockPosition();
            return "XYZ: " + at.getX() + " " + at.getY() + " " + at.getZ();
        }
        if (which == 2 && Settings.pingHud && mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            return info == null ? null : info.getLatency() + " MS";
        }
        if (which == 3 && Settings.clockHud) {
            return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        }
        return null;
    }

    /** FPS and ping are drawn small and tight; the other two stay full size. */
    private static float size(int which) {
        return which == 0 || which == 2 ? 0.75F : 1F;
    }

    /** Left, top, width and height of a small HUD, or null when it is off. */
    static int[] box(int which, int screenWidth, int screenHeight) {
        String text = text(which);
        if (text == null) return null;
        float s = size(which);
        int w = Math.round((Minecraft.getInstance().font.width(text) + (s < 1 ? 6 : 10)) * s);
        int h = Math.round((s < 1 ? 12 : 13) * s);
        return new int[]{Math.round(Settings.smallX[which] * (screenWidth - w)),
                Math.round(Settings.smallY[which] * (screenHeight - h)), w, h};
    }

    static void hud(GuiGraphics g, int which) {
        int[] b = box(which, g.guiWidth(), g.guiHeight());
        if (b == null) return;
        var font = Minecraft.getInstance().font;
        String text = text(which);
        if (size(which) == 1F) {
            Ui.round(g, b[0], b[1], b[2], b[3], Ui.PANEL);
            g.drawString(font, text, b[0] + 5, b[1] + 3, Ui.TEXT);
            return;
        }
        // bright number, grey unit; the ping number goes green, yellow or red
        int split = text.indexOf(' ');
        String number = text.substring(0, split);
        int color = Ui.TEXT;
        if (which == 2) {
            int ms = Integer.parseInt(number);
            color = ms < 80 ? 0xFF55FF55 : ms < 150 ? 0xFFFFE055 : 0xFFFF5555;
        }
        g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0x60000000);
        g.pose().pushMatrix();
        g.pose().translate(b[0], b[1]);
        g.pose().scale(size(which), size(which));
        g.drawString(font, number, 3, 2, color);
        g.drawString(font, text.substring(split), 3 + font.width(number), 2, 0xFFAAAAAA);
        g.pose().popMatrix();
    }
}
