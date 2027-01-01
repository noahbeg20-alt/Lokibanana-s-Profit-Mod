package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** The pages under the Style tab. */
final class StylePages {
    static final String[] TABS = {"Looks", "Theme", "Sky", "Chat", "Friends", "Screen", "Edit HUD"};
    static final String[] THEMES = {"Purple", "Blue", "Red", "Green", "Gold", "Pink", "Cyan", "Orange"};
    private static final int[] THEME_COLORS = {0x8B5CF6, 0x3B82F6, 0xEF4444, 0x10B981,
            0xD9A406, 0xEC4899, 0x06B6D4, 0xF97316};
    static final String[] SPEEDS = {"x0.5", "x1", "x2", "x4"};
    static final String[] TINTS = {"Red", "Orange", "Yellow", "Green", "Cyan", "Blue", "Purple", "Pink"};
    static final int[] TINT_COLORS = {0xFF3333, 0xFF8A1E, 0xFFE030, 0x33DD55, 0x22DDEE, 0x3366FF,
            0x9944FF, 0xFF55BB};
    // sky, weather (-1 for none), theme
    private static final String[] LOOKS = {"Galaxy Night", "Cherry Blossom", "Blood Night", "Winter",
            "Neon City", "Deep Dive", "Golden Day", "Matrix"};
    private static final int[][] LOOK_PARTS = {{0, -1, 0}, {16, 4, 5}, {2, -1, 2}, {13, 2, 6},
            {22, -1, 5}, {27, 6, 1}, {10, -1, 4}, {15, -1, 3}};

    private static boolean weatherSide;
    private static boolean endSide; // the Sky page shows skies or weather

    static void theme() {
        int rgb = THEME_COLORS[Settings.theme];
        Ui.PURPLE = 0xE0000000 | rgb;
        Ui.PURPLE_HOVER = 0x90000000 | rgb;
    }

    static void draw(MenuScreen m, GuiGraphics g, int page, int x, int y, int w) {
        switch (page) {
            case 0 -> looks(m, g, x, y, w);
            case 1 -> themes(m, g, x, y, w);
            case 2 -> {
                if (weatherSide) weather(m, g, x, y, w);
                else if (endSide) endSkies(m, g, x, y, w);
                else sky(m, g, x, y, w);
            }
            case 4 -> friends(m, g, x, y, w);
            case 5 -> screen(m, g, x, y, w);
            default -> editHud(m, g, x, y, w);
        }
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    private static String onOff(boolean b) {
        return b ? "On" : "Off";
    }

    private static void looks(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        g.drawString(font(), "One click sets the sky, weather and menu colour", x, y + 2, Ui.DIM);
        int col = (w - 4) / 2;
        for (int i = 0; i < LOOKS.length; i++) {
            int[] part = LOOK_PARTS[i];
            int bx = x + (i % 2) * (col + 4), by = y + 16 + (i / 2) * 24;
            card(m, g, bx, by, col, 20, LOOKS[i], Nature.top(part[0]), Nature.horizon(part[0]),
                    Settings.sky == part[0] && Settings.weather == part[1], () -> {
                        Settings.sky = part[0];
                        Settings.weather = part[1];
                        Settings.theme = part[2];
                        theme();
                    });
        }
        m.button(g, x, y + 116, w, "Back To Normal", false, StylePages::allOff);
    }

    private static void themes(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        g.drawString(font(), "Menu colour", x, y + 2, Ui.TEXT);
        int col = (w - 12) / 4;
        for (int i = 0; i < THEMES.length; i++) {
            int choice = i;
            int rgb = 0xFF000000 | THEME_COLORS[i];
            card(m, g, x + (i % 4) * (col + 4), y + 16 + (i / 4) * 24, col, 20, THEMES[i], rgb, rgb,
                    Settings.theme == i, () -> {
                        Settings.theme = choice;
                        theme();
                    });
        }
    }

    private static void sky(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        int side = 92, grid = w - side - 4, third = (grid - 8) / 3;
        m.button(g, x, y, third, "Own Sky: " + onOff(Settings.sky >= 0), Settings.sky >= 0, () -> {
            Settings.sky = Settings.sky >= 0 ? -1 : 0;
            Settings.save();
        });
        m.button(g, x + third + 4, y, third, "Weather >", Settings.weather >= 0, () -> weatherSide = true);
        m.button(g, x + (third + 4) * 2, y, third, "End Skies >", Settings.endSky >= 0, () -> endSide = true);
        int half = (grid - 4) / 2;
        m.button(g, x, y + 131, half, "Speed " + SPEEDS[Settings.skySpeed], false, () -> {
            Settings.skySpeed = (Settings.skySpeed + 1) % SPEEDS.length;
            Settings.save();
        });
        m.button(g, x + half + 4, y + 131, half, "Random Sky", false, () -> {
            Settings.sky = new Random().nextInt(Nature.SKIES.length);
            Settings.save();
        });
        int col = (grid - 9) / 4;
        for (int i = 0; i < Nature.SKIES.length; i++) {
            int choice = i;
            card(m, g, x + (i % 4) * (col + 3), y + 18 + (i / 4) * 16, col, 14, Nature.SKIES[i],
                    Nature.top(i), Nature.horizon(i), Settings.sky == i,
                    () -> Settings.sky = Settings.sky == choice ? -1 : choice);
        }
        active(m, g, x + grid + 4, y, side, 140);
    }

    private static void endSkies(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        int side = 92, grid = w - side - 4, col = (grid - 4) / 2;
        m.button(g, x, y, grid, "Back To Skies", false, () -> endSide = false);
        for (int i = 0; i < EndSky.NAMES.length; i++) {
            int choice = i;
            m.button(g, x + (i % 2) * (col + 4), y + 20 + (i / 2) * 18, col, EndSky.NAMES[i],
                    Settings.endSky == i, () -> {
                        Settings.endSky = Settings.endSky == choice ? -1 : choice;
                        Settings.save();
                    });
        }
        g.drawString(font(), "Go to the End to see these", x, y + 96, Ui.DIM);
        active(m, g, x + grid + 4, y, side, 140);
    }

    private static void weather(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        int side = 92, grid = w - side - 4, col = (grid - 4) / 2;
        m.button(g, x, y, grid, "Back To Skies", false, () -> weatherSide = false);
        for (int i = 0; i < Nature.WEATHERS.length; i++) {
            int choice = i;
            m.button(g, x + (i % 2) * (col + 4), y + 20 + (i / 2) * 18, col, Nature.WEATHERS[i],
                    Settings.weather == i, () -> {
                        Settings.weather = Settings.weather == choice ? -1 : choice;
                        Settings.save();
                    });
        }
        active(m, g, x + grid + 4, y, side, 140);
    }

    private static void friends(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        List<String> friends = Settings.friendList();
        m.button(g, x, y, w / 2 - 2, "Add Friend", false, () -> m.ask("Add a friend", "Their IGN", "", t -> {
            if (!t.matches("\\.?[A-Za-z0-9_]{1,16}")) return false;
            List<String> list = Settings.friendList();
            if (list.size() < 16 && list.stream().noneMatch(t::equalsIgnoreCase)) {
                list.add(t);
                Settings.friends = String.join(",", list);
            }
            return true;
        }));
        m.button(g, x + w / 2 + 2, y, w / 2 - 2, "Chat Colour: #" + String.format("%06X", Settings.friendColor),
                false, () -> m.ask("Friend colour", "A hex colour, e.g. #FFD23F",
                        String.format("#%06X", Settings.friendColor), t -> {
                            String digits = t.replace("#", "");
                            if (!digits.matches("[0-9a-fA-F]{6}")) return false;
                            Settings.friendColor = Integer.parseInt(digits, 16);
                            return true;
                        }));
        if (friends.isEmpty()) {
            g.drawString(font(), "No friends added yet.", x, y + 22, Ui.DIM);
            return;
        }
        var connection = Minecraft.getInstance().getConnection();
        int col = (w - 4) / 2;
        for (int i = 0; i < friends.size(); i++) {
            String name = friends.get(i);
            int bx = x + (i % 2) * (col + 4), by = y + 18 + (i / 2) * 18;
            boolean online = connection != null && connection.getPlayerInfo(name) != null;
            Ui.round(g, bx, by, col, 16, Ui.CARD);
            Ui.round(g, bx + 5, by + 5, 6, 6, online ? Ui.GREEN : 0xFF666666);
            g.drawString(font(), name, bx + 16, by + 4, 0xFF000000 | Settings.friendColor);
            m.button(g, bx + col - 18, by + 1, 16, "x", false, () -> {
                List<String> list = Settings.friendList();
                list.remove(name);
                Settings.friends = String.join(",", list);
                Settings.save();
            });
        }
    }

    private static void screen(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        int side = 92, grid = w - side - 4, col = (grid - 9) / 4;
        tints(m, g, x, y, col, "Screen tint", Settings.tint, v -> Settings.tint = v);
        tints(m, g, x, y + 50, col, "Edge glow", Settings.glow, v -> Settings.glow = v);
        m.button(g, x, y + 104, grid, "Cinema Bars: " + onOff(Settings.bars), Settings.bars, () -> {
            Settings.bars = !Settings.bars;
            Settings.save();
        });
        m.button(g, x, y + 122, grid, "Falling Stars: " + onOff(Settings.stars), Settings.stars, () -> {
            Settings.stars = !Settings.stars;
            Settings.save();
        });
        active(m, g, x + grid + 4, y, side, 140);
    }

    private static void tints(MenuScreen m, GuiGraphics g, int x, int y, int col, String title, int now,
                              java.util.function.IntConsumer set) {
        g.drawString(font(), title, x, y + 2, Ui.TEXT);
        for (int i = 0; i < TINTS.length; i++) {
            int choice = i, rgb = 0xFF000000 | TINT_COLORS[i];
            card(m, g, x + (i % 4) * (col + 3), y + 13 + (i / 4) * 17, col, 15, TINTS[i], rgb, rgb, now == i,
                    () -> set.accept(now == choice ? -1 : choice));
        }
    }

    private static void editHud(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        int col = (w - 4) / 2;
        m.button(g, x, y, w, "Drag Your HUDs Around The Screen", true,
                () -> Minecraft.getInstance().setScreen(new HudScreen(m)));
        String[] names = {"Money Hud", "FPS", "Coordinates", "Ping", "Clock"};
        boolean[] on = {Settings.hud, Settings.fpsHud, Settings.coordsHud, Settings.pingHud, Settings.clockHud};
        for (int i = 0; i < names.length; i++) {
            int which = i;
            m.button(g, x + (i % 2) * (col + 4), y + 22 + (i / 2) * 18, col, names[i] + ": " + onOff(on[i]), on[i], () -> {
                if (which == 0) Settings.hud = !Settings.hud;
                if (which == 1) Settings.fpsHud = !Settings.fpsHud;
                if (which == 2) Settings.coordsHud = !Settings.coordsHud;
                if (which == 3) Settings.pingHud = !Settings.pingHud;
                if (which == 4) Settings.clockHud = !Settings.clockHud;
                Settings.save();
            });
        }
        m.button(g, x, y + 80, w, "Money Hud Size: " + Settings.scale + "%  (click to type)", false,
                () -> m.askNumber("Hud size %", Settings.scale, 25, 300, v -> Settings.scale = v));
        m.button(g, x, y + 98, w, "Put Them Back Where They Started", false, () -> {
            Settings.resetHudPlaces();
            Settings.save();
        });
    }

    /** The side list of what is switched on, with one button to turn it all off. */
    private static void active(MenuScreen m, GuiGraphics g, int x, int y, int w, int h) {
        List<String> on = new ArrayList<>();
        if (Settings.sky >= 0) on.add(Nature.SKIES[Settings.sky] + " sky");
        if (Settings.endSky >= 0) on.add(EndSky.NAMES[Settings.endSky] + " end");
        if (Settings.weather >= 0) on.add(Nature.WEATHERS[Settings.weather]);
        if (Settings.tint >= 0) on.add(TINTS[Settings.tint] + " tint");
        if (Settings.glow >= 0) on.add(TINTS[Settings.glow] + " glow");
        if (Settings.bars) on.add("Cinema bars");
        if (Settings.stars) on.add("Falling stars");
        Ui.round(g, x, y, w, h, Ui.CARD);
        g.drawString(font(), "ON NOW (" + on.size() + ")", x + 5, y + 5, Ui.DIM);
        for (int i = 0; i < on.size(); i++) {
            g.drawString(font(), font().plainSubstrByWidth(on.get(i), w - 8), x + 5, y + 18 + i * 11, Ui.TEXT);
        }
        m.button(g, x + 4, y + h - 18, w - 8, "All Off", false, StylePages::allOff);
    }

    private static void allOff() {
        Settings.sky = Settings.endSky = Settings.weather = Settings.tint = Settings.glow = -1;
        Settings.bars = Settings.stars = false;
        Settings.save();
    }

    /** A coloured button that fades from one colour to another. */
    private static void card(MenuScreen m, GuiGraphics g, int x, int y, int w, int h, String name, int top,
                             int bottom, boolean on, Runnable action) {
        g.fillGradient(x, y, x + w, y + h, 0xFF000000 | top, 0xFF000000 | bottom);
        int r = bottom >> 16 & 255, gr = bottom >> 8 & 255, b = bottom & 255;
        boolean light = (r * 3 + gr * 6 + b) / 10 > 165;
        g.drawString(font(), font().plainSubstrByWidth(name, w - 4), x + 3, y + h - 10,
                light ? 0xFF101010 : Ui.TEXT, false);
        if (on) {
            g.fill(x, y, x + w, y + 1, Ui.TEXT);
            g.fill(x, y + h - 1, x + w, y + h, Ui.TEXT);
            g.fill(x, y, x + 1, y + h, Ui.TEXT);
            g.fill(x + w - 1, y, x + w, y + h, Ui.TEXT);
        }
        m.hit(x, y, w, h, () -> {
            action.run();
            Settings.save();
        });
    }
}
