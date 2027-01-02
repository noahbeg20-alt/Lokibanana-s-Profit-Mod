package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.*;

/** The timer, who has entered, the winner and the on-screen box. */
final class Giveaway {
    static final String[] STYLES = {"Classic", "Banner", "Neon", "Gold", "Card"};
    static final String[] CORNERS = {"Top Left", "Top Middle", "Top Right", "Bottom Left", "Bottom Right"};

    static final String[] CARD_COLORS = {"Aqua", "Sunset", "Emerald", "Galaxy", "Ruby"};
    // the two ends of each colour's fade
    private static final int[][] CARD = {{0xFF00E1D0, 0xFF2878FF}, {0xFFFF3D8B, 0xFFFF9A2E}, {0xFF2BFF88, 0xFF00A7A0},
            {0xFFB04CFF, 0xFF4A5CFF}, {0xFFFF2E4C, 0xFFFFC23A}};

    static boolean running;
    static String winner;
    private static long endAt, winnerUntil;
    private static final Set<String> users = new HashSet<>();
    static final Map<String, String> entries = new LinkedHashMap<>(); // lower case IGN -> IGN

    static void start() {
        users.clear();
        entries.clear();
        winner = null;
        Games.clear();
        running = true;
        endAt = System.currentTimeMillis() + Settings.giveawaySeconds * 1000L;
    }

    static void stop() {
        running = false;
        winner = null;
        Games.clear();
    }

    /** One entry per chat account and per IGN. */
    static void chat(int platform, String user, String text) {
        if (!running) return;
        String[] words = text.trim().split("\\s+");
        if (words.length < 2 || !words[0].equalsIgnoreCase(Settings.command.trim())) return;
        String ign = words[1];
        if (!ign.matches("\\.?[A-Za-z0-9_]{1,16}")) return;
        String account = platform + ":" + user;
        String key = ign.toLowerCase(Locale.ROOT);
        if (users.contains(account) || entries.containsKey(key)) return;
        users.add(account);
        entries.put(key, ign);
        Popups.skinOf(Minecraft.getInstance(), ign);
    }

    static void pick() {
        if (running || entries.isEmpty() || Games.playing()) return;
        Games.clear();
        List<String> all = new ArrayList<>(entries.values());
        if (all.size() > 1) all.remove(winner); // a reroll gives someone else
        reveal(all.get(new java.security.SecureRandom().nextInt(all.size())));
    }

    static void reveal(String name) {
        winner = name;
        winnerUntil = System.currentTimeMillis() + 20_000;
    }

    /** Stop taking entries so a winner can be drawn. */
    static void close() {
        running = false;
    }

    static void tick() {
        if (running && System.currentTimeMillis() >= endAt) {
            close(); // the streamer chooses how to draw the winner
        }
        Games.tick();
    }

    static void drawOnScreen(GuiGraphics g) {
        boolean showWinner = winner != null && System.currentTimeMillis() < winnerUntil;
        if (!running && !showWinner) return;
        if (Minecraft.getInstance().screen instanceof HudScreen) return; // the editor draws its own
        int[] b = box(g.guiWidth(), g.guiHeight());
        draw(g, b[0], b[1]);
    }

    /** Left, top, width and height of the giveaway box: where it was dragged, or its corner. */
    static int[] box(int screenWidth, int screenHeight) {
        boolean card = Settings.giveawayStyle == 4;
        int w = card ? 156 : 150, h = card ? 72 : 50, c = Settings.giveawayCorner;
        if (Settings.boxX >= 0) {
            return new int[]{Math.round(Settings.boxX * (screenWidth - w)),
                    Math.round(Settings.boxY * (screenHeight - h)), w, h};
        }
        int x = c == 0 || c == 3 ? 4 : c == 1 ? (screenWidth - w) / 2 : screenWidth - w - 4;
        int y = c <= 2 ? 4 : screenHeight - h - 44;
        return new int[]{x, y, w, h};
    }

    static void draw(GuiGraphics g, int x, int y) {
        var font = Minecraft.getInstance().font;
        if (Settings.giveawayStyle == 4) {
            card(g, font, x, y);
            return;
        }
        int w = 150, h = 50, style = Settings.giveawayStyle;
        int title = Ui.TEXT, accent = Ui.GREEN;
        if (style == 0) {
            Ui.round(g, x, y, w, h, 0xC0101412);
        } else if (style == 1) {
            Ui.round(g, x, y, w, h, 0xC0101412);
            g.fill(x, y + 3, x + w, y + 16, Ui.PURPLE);
        } else if (style == 2) {
            int glow = (System.currentTimeMillis() / 500) % 2 == 0 ? 0xFF00E5FF : 0xFFFF2D95;
            Ui.round(g, x, y, w, h, glow);
            Ui.round(g, x + 2, y + 2, w - 4, h - 4, 0xF0000000);
            accent = glow;
        } else {
            Ui.round(g, x, y, w, h, 0xFFFFD700);
            Ui.round(g, x + 2, y + 2, w - 4, h - 4, 0xF0332600);
            title = 0xFFFFD700;
            accent = 0xFFFFE680;
        }
        boolean done = !running && winner != null;
        long left = running ? Math.max(0, (endAt - System.currentTimeMillis()) / 1000)
                : (long) Settings.giveawaySeconds;
        g.drawCenteredString(font, done ? "WINNER!" : "GIVEAWAY  " + left / 60 + ":" + String.format("%02d", left % 60),
                x + w / 2, y + 6, title);
        g.drawCenteredString(font, done ? winner : "Type " + Settings.command + " YourIGN", x + w / 2, y + 22, accent);
        g.drawCenteredString(font, "Entries: " + entries.size(), x + w / 2, y + 36, Ui.DIM);
    }

    /** A tall card: the prize across a fading header, whether entries are open, the time running out, and who's in. */
    private static void card(GuiGraphics g, net.minecraft.client.gui.Font font, int x, int y) {
        int w = 156, h = 72;
        int[] c = CARD[Settings.giveawayColor];
        long now = System.currentTimeMillis();
        boolean done = !running && winner != null;
        long left = running ? Math.max(0, endAt - now) : done ? 0 : Settings.giveawaySeconds * 1000L;
        Ui.round(g, x - 1, y - 1, w + 2, h + 2, 0x60000000 | c[0] & 0xFFFFFF); // a soft rim
        Ui.round(g, x, y, w, h, 0xF20C0E18);
        for (int i = 2; i < w - 2; i++) { // the header fades from one colour to the other
            g.fill(x + i, y + 2, x + i + 1, y + 17, mix(c[0], c[1], i / (double) w));
        }
        g.fill(x + 2, y + 2, x + w - 2, y + 3, 0x55FFFFFF);
        // a little present
        g.fill(x + 7, y + 8, x + 17, y + 15, 0xFFFFFFFF);
        g.fill(x + 6, y + 6, x + 18, y + 9, 0xFFFFFFFF);
        g.fill(x + 11, y + 6, x + 13, y + 15, 0xFFFFC23A);
        g.fill(x + 8, y + 4, x + 11, y + 6, 0xFFFFC23A);
        g.fill(x + 13, y + 4, x + 16, y + 6, 0xFFFFC23A);
        String prize = Settings.prize.isBlank() ? "" : Settings.prize.trim() + " ";
        g.drawCenteredString(font, font.plainSubstrByWidth(prize + "GIVEAWAY", w - 44), x + w / 2 + 6, y + 6, 0xFFFFFFFF);

        boolean blink = (now / 500) % 2 == 0;
        int dot = done ? 0xFFFFC23A : running ? blink ? 0xFF4DFF6E : 0xFF1E9E38 : 0xFFFF5555;
        g.fill(x + 7, y + 23, x + 11, y + 27, dot);
        g.drawString(font, done ? "WE HAVE A WINNER" : running ? "ENTRIES OPEN" : "ENTRIES CLOSED", x + 15, y + 21, 0xFFFFFFFF);
        long secs = (left + 999) / 1000;
        String time = secs / 60 + ":" + String.format("%02d", secs % 60);
        g.drawString(font, time, x + w - 7 - font.width(time), y + 21,
                running && secs <= 10 && blink ? 0xFFFF5555 : c[0]);

        double part = Math.max(0, Math.min(1, left / (Settings.giveawaySeconds * 1000.0)));
        g.fill(x + 7, y + 33, x + w - 7, y + 39, 0xFF232838);
        int fill = (int) Math.round((w - 14) * part);
        for (int i = 0; i < fill; i++) g.fill(x + 7 + i, y + 33, x + 8 + i, y + 39, mix(c[0], c[1], i / (double) w));
        if (fill > 0) g.fill(x + 7, y + 33, x + 7 + fill, y + 34, 0x66FFFFFF);

        g.fill(x + 7, y + 43, x + w - 7, y + 56, 0x30FFFFFF);
        String middle = done ? winner : "Type " + Settings.command + " (ign)";
        g.drawCenteredString(font, middle, x + w / 2, y + 46, done ? 0xFFFFD23F : 0xFFFFFFFF);

        g.drawString(font, done ? "Congrats!" : "Good luck!", x + 7, y + 60, Ui.DIM);
        String joined = entries.size() + " joined";
        g.drawString(font, joined, x + w - 7 - font.width(joined), y + 60, c[0]);
    }

    private static int mix(int a, int b, double f) {
        int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * f);
        int gr = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * f);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * f);
        return 0xFF000000 | r << 16 | gr << 8 | bl;
    }
}
