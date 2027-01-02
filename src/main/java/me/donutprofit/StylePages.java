package me.donutprofit;

import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** The pages under the Style tab. */
final class StylePages {
    static final String[] TABS = {"Looks", "Theme", "Sky", "Chat", "Effects", "Edit HUD"};
    static final String[] THEMES = {"Coral Red", "Blue", "Red", "Green", "Gold", "Pink",
            "Cyan", "Orange", "Lime", "Teal", "Sky", "Indigo", "Magenta", "Rose", "Crimson", "Navy", "Mint", "Violet",
            "Coral", "Amber", "Brown", "Slate", "Black", "Rainbow"};
    private static final int[] THEME_COLORS = {0xF2584B, 0x3B82F6, 0xEF4444, 0x10B981,
            0xD9A406, 0xEC4899, 0x06B6D4, 0xF97316,
            0x65A30D, 0x0D9488, 0x0EA5E9, 0x4F46E5, 0xC026D3, 0xF43F5E, 0x9F1239, 0x1E3A8A, 0x2BB98A, 0xA78BFA,
            0xFB7185, 0xF59E0B, 0x8B5A2B, 0x64748B, 0x17171F, 0x8B5CF6};
    static final String[] SPEEDS = {"x0.5", "x1", "x2", "x4"};
    static final String[] TINTS = {"Red", "Orange", "Yellow", "Green", "Cyan", "Blue", "Purple", "Pink"};
    static final int[] TINT_COLORS = {0xFF3333, 0xFF8A1E, 0xFFE030, 0x33DD55, 0x22DDEE, 0x3366FF,
            0x9944FF, 0xFF55BB};
    // sky, weather (-1 for none), theme
    private static final String[] LOOKS = {"Galaxy Night", "Cherry Blossom", "Blood Night", "Winter",
            "Neon City", "Deep Dive", "Golden Day", "Matrix"};
    private static final int[][] LOOK_PARTS = {{0, -1, 0}, {16, -1, 5}, {2, -1, 2}, {13, 2, 6},
            {22, -1, 5}, {27, -1, 1}, {10, -1, 4}, {15, -1, 3}};

    private static boolean weatherSide;
    private static boolean endSide; // the Sky page shows skies or weather
    private static int picked = -1; // the weather in the big picture

    static void show(boolean weather) {
        weatherSide = weather;
        endSide = false;
    }

    static boolean onWeather() {
        return weatherSide;
    }

    static void theme() {
        int rgb = THEME_COLORS[Settings.theme];
        if (Settings.theme == THEMES.length - 1) { // Rainbow drifts through every colour
            rgb = java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 6000 / 6000F, 0.7F, 0.85F) & 0xFFFFFF;
        }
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
            case 4 -> screen(m, g, x, y, w);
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
        int col = (w - 20) / 6;
        for (int i = 0; i < THEMES.length; i++) {
            int choice = i;
            int rgb = 0xFF000000 | THEME_COLORS[i];
            int low = i == THEMES.length - 1 ? 0xFF22DDEE : rgb;
            card(m, g, x + (i % 6) * (col + 4), y + 16 + (i / 6) * 24, col, 20, THEMES[i],
                    i == THEMES.length - 1 ? 0xFFEC4899 : rgb, low,
                    Settings.theme == i, () -> {
                        Settings.theme = choice;
                        theme();
                    });
        }
    }

    private static final String[] REAL = {"Cloudy Day", "Rainbow Day", "Golden Storm", "Aurora"};
    private static final int[] REAL_SKY = {EndSky.CLOUDY, EndSky.RAINBOW, EndSky.GOLDEN, EndSky.AURORA};

    /** The painted skies, each shown as a piece of itself. Click again to switch it off. */
    private static void realSkies(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        int wide = (w - 12) / 4;
        for (int i = 0; i < 4; i++) {
            int which = REAL_SKY[i], left = x + i * (wide + 4);
            boolean on = EndSky.outdoors() == which;
            // the second side of the picture is a view out to the horizon
            g.blit(RenderPipelines.GUI_TEXTURED,
                    Identifier.fromNamespaceAndPath("donutprofit", "textures/sky/end_" + which + ".png"),
                    left, y, 768F + 64F, 60F, wide, 42, 640, 336, 2304, 1536);
            g.fill(left, y + 31, left + wide, y + 42, 0x90101628);
            Shell.small(g, font(), REAL[i], left + (int) (wide - font().width(REAL[i]) * 0.8F) / 2, y + 33, 0.8F, Ui.TEXT);
            if (on) Ui.outline(g, left, y, wide, 42, 0xFF000000 | Ui.PURPLE);
            else if (m.over(left, y, wide, 42)) Ui.outline(g, left, y, wide, 42, 0xFFFFFFFF);
            m.hit(left, y, wide, 42, () -> {
                Settings.aurora = !on && which == EndSky.AURORA;
                Settings.clouds = !on && which != EndSky.AURORA ? which : -1;
                Settings.save();
            });
        }
    }

    private static void sky(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        realSkies(m, g, x, y, w);
        y += 47;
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
        g.drawString(font(), "Go to the End to see these", x, y + 132, Ui.DIM);
        active(m, g, x + grid + 4, y, side, 140);
    }

    private static final String[] ABOUT = {"Steady rain under grey skies", "Heavy rain with lightning",
            "Soft flakes drifting down", "Wind-driven heavy snow", "Pink petals on the breeze",
            "Tumbling orange leaves", "Little lights after dark", "", "Light, fine rain", "",
            "Ice pellets bouncing down", "Blowing desert sand", "Grey ash from the sky", "Sparks rising from below",
            "Banks of mist rolling by", "", "A gentle flurry", "Golden rain while the sun shines"};

    private static void weather(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        int picture = 122;
        if (Nature.shown(Settings.weather)) picked = Settings.weather;
        else if (!Nature.shown(picked)) picked = Nature.SHOWN[0];
        int shown = picked;
        boolean on = Settings.weather == shown;
        Nature.preview(g, shown, x, y, w, picture);
        Ui.outline(g, x, y, w, picture, 0xFF000000 | Ui.PURPLE);
        // its name, top left
        int card = Math.max((int) (font().width(Nature.WEATHERS[shown]) * 1.2F),
                (int) (font().width(ABOUT[shown]) * 0.8F)) + 14;
        Ui.round(g, x + 6, y + 6, card, 27, 0xB0101628);
        Shell.small(g, font(), Nature.WEATHERS[shown], x + 13, y + 10, 1.2F, Ui.TEXT);
        Shell.small(g, font(), ABOUT[shown], x + 13, y + 22, 0.8F, 0xFFD0D8EC);
        // on and off, top right
        Ui.round(g, x + w - 58, y + 7, 52, 17, 0xB0101628);
        g.drawString(font(), on ? "On" : "Off", x + w - 51, y + 12, Ui.TEXT, false);
        Shell.toggle(g, x + w - 32, y + 10, on);
        m.hit(x + w - 58, y + 7, 52, 17, () -> {
            Settings.weather = on ? -1 : shown;
            Settings.save();
        });
        // each weather's own sky, bottom left
        Ui.round(g, x + 6, y + picture - 23, 104, 17, 0xB0101628);
        g.drawString(font(), "Weather Sky", x + 13, y + picture - 18, Ui.TEXT, false);
        Shell.toggle(g, x + 84, y + picture - 20, Settings.weatherSky);
        m.hit(x + 6, y + picture - 23, 104, 17, () -> {
            Settings.weatherSky = !Settings.weatherSky;
            Settings.save();
        });
        // the aurora, bottom right
        Ui.round(g, x + w - 92, y + picture - 23, 86, 17, 0xB0101628);
        g.drawString(font(), "Aurora", x + w - 85, y + picture - 18, Ui.TEXT, false);
        Shell.toggle(g, x + w - 32, y + picture - 20, Settings.aurora);
        m.hit(x + w - 92, y + picture - 23, 86, 17, () -> {
            Settings.aurora = !Settings.aurora;
            if (Settings.aurora) Settings.clouds = -1;
            Settings.save();
        });

        int wide = (w - 16) / 5, top = y + picture + 5;
        for (int i = 0; i < Nature.SHOWN.length; i++) {
            thumbnail(m, g, Nature.SHOWN[i], x + i % 5 * (wide + 4), top + i / 5 * 30, wide, 27);
        }
    }

    /** A little moving picture card for one weather. */
    private static void thumbnail(MenuScreen m, GuiGraphics g, int which, int x, int y, int w, int h) {
        // colours, then what falls: how many, how wide and tall, how fast, which colour
        int[] c = switch (which) {
            case Nature.LIGHT_SNOW -> new int[]{0x8AA8D0, 0xE4EEFA, 9, 1, 1, 8, 0xFFFFFF};
            case Nature.SNOW -> new int[]{0x7E9CC8, 0xDCE8F6, 20, 1, 1, 12, 0xFFFFFF};
            case Nature.BLIZZARD -> new int[]{0x8CA0C0, 0xE8F0FA, 44, 2, 1, 40, 0xFFFFFF};
            case Nature.DRIZZLE -> new int[]{0x607898, 0xA0B4D0, 10, 1, 2, 40, 0xD0E0FF};
            case 0 -> new int[]{0x4E6288, 0x93A8C8, 20, 1, 4, 60, 0xD0E0FF};
            case Nature.THUNDER -> new int[]{0x2C3858, 0x56668A, 26, 1, 4, 80, 0xC8D8FF};
            case Nature.PETALS -> new int[]{0xA898E0, 0xF8C8E0, 16, 2, 2, 9, 0xFF9CC4};
            case Nature.LEAVES -> new int[]{0xB87830, 0xF0C070, 16, 2, 2, 11, 0xC84818};
            case Nature.EMBERS -> new int[]{0x280804, 0x983810, 18, 1, 1, -12, 0xFFB040};
            case Nature.FIREFLIES -> new int[]{0x081428, 0x1C4838, 12, 1, 1, -2, 0xE0FF70};
            case Nature.HAIL -> new int[]{0x506078, 0x98A8BC, 16, 2, 2, 70, 0xF0F8FF};
            case Nature.SAND -> new int[]{0x986828, 0xE0B870, 30, 3, 1, 14, 0xFFE0A0};
            case Nature.FOG -> new int[]{0x98A0AC, 0xDCE0E8, 0, 0, 0, 0, 0};
            case Nature.SUNSHOWER -> new int[]{0x8CB8E8, 0xF8C860, 16, 1, 4, 55, 0xFFF4C0};
            default -> new int[]{0x302C34, 0x807070, 20, 1, 1, 7, 0xC8C4C8};
        };
        g.fillGradient(x, y, x + w, y + h, 0xC0000000 | c[0], 0xC0000000 | c[1]);
        long time = System.currentTimeMillis() % 3_600_000;
        for (int i = 0; i < c[2]; i++) {
            int px = x + 1 + (int) Math.floorMod(i * 7919L % 101 + (which == Nature.BLIZZARD ? time / 25 : 0), w - 4L);
            int py = y + 1 + (int) Math.floorMod(i * 6547L % 97 + time * c[5] / 1000, h - 4L - c[4]);
            g.fill(px, py, px + c[3], py + c[4], 0xF0000000 | c[6]);
        }
        if (which == Nature.FOG) {
            for (int i = 0; i < 4; i++) g.fill(x + 3 + i * 5, y + 3 + i * 4, x + w - 20 + i * 5, y + 6 + i * 4, 0x60FFFFFF);
        }
        if (which == Nature.THUNDER && time % 2300 < 260) {
            int[][] bolt = {{0, 0}, {-3, 4}, {1, 8}};
            for (int[] b : bolt) g.fill(x + w / 2 + b[0], y + 2 + b[1], x + w / 2 + b[0] + 2, y + 7 + b[1], 0xFFFFFFFF);
        }
        g.fill(x, y + h - 10, x + w, y + h, 0x90101628);
        String name = Nature.WEATHERS[which];
        float scale = Math.min(0.75F, (w - 4F) / font().width(name));
        Shell.small(g, font(), name, x + (int) (w - font().width(name) * scale) / 2, y + h - 8, scale, Ui.TEXT);
        if (Settings.weather == which) Ui.outline(g, x, y, w, h, 0xFF000000 | Ui.PURPLE);
        else if (m.over(x, y, w, h)) Ui.outline(g, x, y, w, h, 0xFFFFFFFF);
        else if (picked == which) Ui.outline(g, x, y, w, h, 0x80FFFFFF);
        m.hit(x, y, w, h, () -> {
            picked = which;
            Settings.weather = which;
            Settings.save();
        });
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
            Settings.aurora = false;
            Settings.clouds = -1;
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
