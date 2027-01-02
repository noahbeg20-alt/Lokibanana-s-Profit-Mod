package me.donutprofit;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;

/** The Extras tab: chat games, your own crosshair, the small HUDs and a one-click speed boost. */
final class Extras {
    private static final String[] PAGES = {"Chat Games", "Crosshair", "HUDs", "FPS Boost"};
    static final String[] SHAPES = {"Minecraft", "Cross", "Dot", "Circle", "Square", "T Shape", "X Shape", "Arrow"};
    static final int[] COLORS = {0xFFFFFF, 0x52F0F0, 0x6CF27A, 0xFFE040, 0xFF8A20, 0xFF4050, 0xFF6FC0, 0xA778FF};
    private static final String[] COLOR_NAMES = {"White", "Aqua", "Green", "Yellow", "Orange", "Red", "Pink", "Purple"};
    private static int page;

    static void draw(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        int quarter = (w - 12) / 4;
        for (int i = 0; i < PAGES.length; i++) {
            int pick = i;
            m.button(g, x + i * (quarter + 4), y, quarter, PAGES[i], page == i, () -> page = pick);
        }
        var font = Minecraft.getInstance().font;
        int top = y + 20;
        if (page == 0) {
            int half = (w - 4) / 2;
            for (int i = 0; i < ChatGames.NAMES.length; i++) {
                int game = i;
                m.button(g, x + i % 2 * (half + 4), top + i / 2 * 18, half, ChatGames.NAMES[i], false, () -> {
                    ChatGames.start(game);
                    Minecraft.getInstance().setScreen(new ChatGameScreen(m));
                });
            }
            m.button(g, x + half + 4, top + 54, half, "Reset Scores", false, ChatGames.scores::clear);
            g.drawString(font, "Your stream chat answers by typing", x, top + 78, Ui.DIM);
        } else if (page == 1) {
            int quart = (w - 12) / 4;
            for (int i = 0; i < SHAPES.length; i++) {
                int shape = i;
                m.button(g, x + i % 4 * (quart + 4), top + i / 4 * 18, quart, SHAPES[i], Settings.crosshair == i, () -> {
                    Settings.crosshair = shape;
                    Settings.save();
                });
            }
            for (int i = 0; i < COLORS.length; i++) {
                int color = i;
                m.button(g, x + i % 4 * (quart + 4), top + 42 + i / 4 * 18, quart, COLOR_NAMES[i],
                        Settings.crosshairColor == i, () -> {
                            Settings.crosshairColor = color;
                            Settings.save();
                        });
            }
            m.button(g, x, top + 84, quart, "Size: " + Settings.crosshairSize, false, () -> {
                Settings.crosshairSize = Settings.crosshairSize % 5 + 1;
                Settings.save();
            });
            Ui.round(g, x + quart + 4, top + 84, w - quart - 4, 46, 0xB0202830);
            shape(g, x + quart + 4 + (w - quart - 4) / 2, top + 107);
        } else if (page == 2) {
            int third = (w - 8) / 3;
            for (int i = 0; i < Overlay.NAMES.length; i++) {
                int which = i;
                m.button(g, x + i % 3 * (third + 4), top + i / 3 * 18, third, Overlay.NAMES[i], Overlay.on(i), () -> {
                    Overlay.toggle(which);
                    Settings.save();
                });
            }
            m.button(g, x, top + 94, w, "Drag Them Around The Screen", true,
                    () -> Minecraft.getInstance().setScreen(new HudScreen(m)));
        } else {
            boolean boosted = !Settings.boostBefore.isEmpty();
            m.button(g, x, top, w, boosted ? "Boost is ON (click to undo)" : "Boost My FPS", boosted, Extras::boost);
            String[] what = {"Render distance 8, simulation distance 5", "Clouds and entity shadows off",
                    "VSync off, frame rate uncapped", "Less biome blending and far-away entities",
                    "Undo puts your own settings back"};
            for (int i = 0; i < what.length; i++) g.drawString(font, what[i], x, top + 24 + i * 12, Ui.DIM);
        }
    }

    /** Lowers the settings that cost the most, remembering what they were. */
    private static void boost() {
        Options o = Minecraft.getInstance().options;
        if (Settings.boostBefore.isEmpty()) {
            Settings.boostBefore = o.renderDistance().get() + "," + o.simulationDistance().get() + ","
                    + o.entityShadows().get() + "," + o.enableVsync().get() + "," + o.framerateLimit().get() + ","
                    + o.entityDistanceScaling().get() + "," + o.biomeBlendRadius().get() + ","
                    + o.cloudStatus().get().name();
            o.renderDistance().set(Math.min(8, o.renderDistance().get()));
            o.simulationDistance().set(5);
            o.entityShadows().set(false);
            o.enableVsync().set(false);
            o.framerateLimit().set(260);
            o.entityDistanceScaling().set(0.75);
            o.biomeBlendRadius().set(0);
            o.cloudStatus().set(CloudStatus.OFF);
        } else {
            try {
                String[] was = Settings.boostBefore.split(",");
                o.renderDistance().set(Integer.parseInt(was[0]));
                o.simulationDistance().set(Integer.parseInt(was[1]));
                o.entityShadows().set(Boolean.parseBoolean(was[2]));
                o.enableVsync().set(Boolean.parseBoolean(was[3]));
                o.framerateLimit().set(Integer.parseInt(was[4]));
                o.entityDistanceScaling().set(Double.parseDouble(was[5]));
                o.biomeBlendRadius().set(Integer.parseInt(was[6]));
                o.cloudStatus().set(CloudStatus.valueOf(was[7]));
            } catch (RuntimeException ignored) {
                // a damaged note: leave the settings as they are
            }
            Settings.boostBefore = "";
        }
        o.save();
        Settings.save();
    }

    /** Your crosshair, centred on a point. */
    static void shape(GuiGraphics g, int x, int y) {
        int c = 0xFF000000 | COLORS[Settings.crosshairColor], n = 2 + Settings.crosshairSize;
        switch (Settings.crosshair) {
            case 0 -> { // a stand-in for the game's own, in the preview
                g.fill(x - 4, y, x + 5, y + 1, 0xFFFFFFFF);
                g.fill(x, y - 4, x + 1, y + 5, 0xFFFFFFFF);
            }
            case 1 -> {
                g.fill(x - n - 1, y, x - 1, y + 1, c);
                g.fill(x + 2, y, x + n + 2, y + 1, c);
                g.fill(x, y - n - 1, x + 1, y - 1, c);
                g.fill(x, y + 2, x + 1, y + n + 2, c);
            }
            case 2 -> g.fill(x - Settings.crosshairSize / 2, y - Settings.crosshairSize / 2,
                    x + (Settings.crosshairSize + 1) / 2 + 1, y + (Settings.crosshairSize + 1) / 2 + 1, c);
            case 3 -> {
                for (int i = 0; i < 48; i++) {
                    int px = x + (int) Math.round(Math.cos(i * Math.PI / 24) * n);
                    int py = y + (int) Math.round(Math.sin(i * Math.PI / 24) * n);
                    g.fill(px, py, px + 1, py + 1, c);
                }
                g.fill(x, y, x + 1, y + 1, c);
            }
            case 4 -> {
                g.fill(x - n, y - n, x + n + 1, y - n + 1, c);
                g.fill(x - n, y + n, x + n + 1, y + n + 1, c);
                g.fill(x - n, y - n + 1, x - n + 1, y + n, c);
                g.fill(x + n, y - n + 1, x + n + 1, y + n, c);
            }
            case 5 -> {
                g.fill(x - n, y, x + n + 1, y + 1, c);
                g.fill(x, y + 1, x + 1, y + n + 1, c);
            }
            case 6 -> {
                for (int i = 2; i <= n + 1; i++) {
                    for (int sx = -1; sx <= 1; sx += 2) {
                        for (int sy = -1; sy <= 1; sy += 2) g.fill(x + sx * i, y + sy * i, x + sx * i + 1, y + sy * i + 1, c);
                    }
                }
                g.fill(x, y, x + 1, y + 1, c);
            }
            default -> {
                for (int i = 0; i <= n; i++) {
                    g.fill(x - i, y + i, x - i + 1, y + i + 2, c);
                    g.fill(x + i, y + i, x + i + 1, y + i + 2, c);
                }
            }
        }
    }
}
