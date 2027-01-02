package me.donutprofit;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** The menu's frame: the side bar with its icons, and the title across the top. */
final class Shell {
    static final int W = 446, H = 252, SIDE = 100, HEAD = 26;
    static final int WINDOW = 0x8C162042, RAIL = 0x5A1C2A52, FIELD = 0x70101628, LINE = 0x30FFFFFF,
            MUTED = 0xFF9AA6C4;

    /** One line of the side bar. A group number change draws a divider. */
    record Entry(String name, String[] icon, int tab, int group, String about, String words) {}

    // nine by nine, # is lit
    private static final String[] HOME = {"....#....", "...###...", "..#.#.#..", ".#..#..#.", "#########",
            ".#.....#.", ".#.###.#.", ".#.#.#.#.", ".###.###."};
    private static final String[] MOON = {"...###...", "..##.....", ".##......", ".##......", ".##......",
            ".###...#.", "..######.", "...####..", "........."};
    private static final String[] CLOUD = {"....###..", "..##...#.", ".#.....##", "#.......#", "#########",
            ".........", ".#..#..#.", "#..#..#..", "........."};
    private static final String[] NOTE = {"...######", "...######", "...#....#", "...#....#", "...#....#",
            ".###..###", "####.####", ".##...##.", "........."};
    private static final String[] COIN = {"..#####..", ".#..#..#.", "#..####.#", "#.#.#...#", "#..###..#",
            "#...#.#.#", "#.####..#", ".#..#..#.", "..#####.."};
    private static final String[] GIFT = {".##...##.", "...#.#...", "#########", "#...#...#", "#########",
            ".#..#..#.", ".#..#..#.", ".#..#..#.", ".#######."};
    private static final String[] HAMMER = {"....##...", "...####..", "....####.", "...#.###.", "..###.#..",
            ".###.....", "###......", "##.......", "....#####"};
    private static final String[] BRUSH = {".......##", "......###", ".....###.", "....###..", "...##....",
            ".###.....", "####.....", "###......", "#........"};
    private static final String[] PERSON = {"...###...", "..#...#..", "..#...#..", "...###...", ".........",
            "..#####..", ".#.....#.", "#.......#", "#########"};
    private static final String[] SHIRT = {"..##.##..", ".##.#.##.", "##.....##", "#.......#", "##.....##",
            ".#.....#.", ".#.....#.", ".#.....#.", ".#######."};
    private static final String[] STAR = {"....#....", "....#....", "...###...", "#########", ".#######.",
            "..#####..", "..##.##..", ".##...##.", ".#.....#."};
    private static final String[] COG = {"...###...", ".#.###.#.", ".#######.", "###...###", "###...###",
            "###...###", ".#######.", ".#.###.#.", "...###..."};
    private static final String[] GLASS = {"..###....", ".#...#...", "#.....#..", "#.....#..", "#.....#..",
            ".#...#...", "..#####..", "......##.", ".......##"};

    /** tab 3 is the Style tab, which Sky, Weather and Style all open, so those have their own numbers. */
    static final int SKY = 10, WEATHER = 11;
    static final Entry[] ENTRIES = {
            new Entry("Home", HOME, 0, 0, "Your money at a glance", "graph balance profit"),
            new Entry("Sky", MOON, SKY, 1, "Skies, End skies and the aurora", "end aurora night"),
            new Entry("Weather", CLOUD, WEATHER, 1, "Snow, rain and storms", "rain snow thunder drizzle"),
            new Entry("Music", NOTE, 6, 1, "Songs and lyrics on screen", "music spotify lyrics"),
            new Entry("Money", COIN, 1, 2, "Payments, stats and pop-ups", "pay stats popups sound"),
            new Entry("Giveaway", GIFT, 4, 2, "Giveaways and chat games", "games twitch youtube"),
            new Entry("Auctions", HAMMER, 5, 2, "Auction your items live", "sell bid"),
            new Entry("Style", BRUSH, 3, 3, "Looks, colours and HUD", "theme chat effects hud looks"),
            new Entry("Skins", PERSON, 7, 3, "Change how your skin looks", "character"),
            new Entry("Cosmetics", SHIRT, 9, 3, "Capes and accessories", "cape hat"),
            new Entry("Extras", STAR, 8, 3, "Extra bits and emotes", "emote dance"),
            new Entry("Settings", COG, 2, 4, "Make it yours", "payguard size reset")};

    static void icon(GuiGraphics g, String[] rows, int x, int y, int color) {
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < 9; col++) {
                if (rows[row].charAt(col) == '#') g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

    static void glass(GuiGraphics g, int x, int y) {
        icon(g, GLASS, x, y, MUTED);
    }

    static void house(GuiGraphics g, int x, int y, int color) {
        icon(g, HOME, x, y, color);
    }

    static void small(GuiGraphics g, Font font, String text, int x, int y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popMatrix();
    }

    /** The badge and name in the top left. */
    static void brand(GuiGraphics g, Font font, int x, int y) {
        Ui.round(g, x, y, 22, 22, 0xFF000000 | Ui.PURPLE);
        g.fill(x + 7, y + 5, x + 10, y + 17, 0xFFFFFFFF); // an L
        g.fill(x + 10, y + 14, x + 16, y + 17, 0xFFFFFFFF);
        g.fill(x + 14, y + 5, x + 16, y + 7, 0xFFFFFFFF); // and a spark
        g.drawString(font, "Loki", x + 27, y + 3, 0xFF000000 | Ui.PURPLE);
        g.drawString(font, "Vis", x + 27 + font.width("Loki"), y + 3, Ui.TEXT);
        small(g, font, "Client", x + 27, y + 13, 0.8F, MUTED);
    }

    /** A sliding on/off switch, 22 by 11. */
    static void toggle(GuiGraphics g, int x, int y, boolean on) {
        Ui.round(g, x, y, 22, 11, on ? 0xFF000000 | Ui.PURPLE : 0xFF4A5470);
        Ui.round(g, on ? x + 12 : x + 1, y + 1, 9, 9, 0xFFFFFFFF);
    }
}
