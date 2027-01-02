package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.*;

/** The timer, who has entered, the winner and the on-screen box. */
final class Giveaway {
    static final String[] STYLES = {"Classic", "Banner", "Neon", "Gold", "Card",
            "Showcase", "Ticket", "Jackpot", "Glass", "Arcade"};
    static final String[] CORNERS = {"Top Left", "Top Middle", "Top Right", "Bottom Left", "Bottom Right"};

    static final String[] CARD_COLORS = {"Aqua", "Sunset", "Emerald", "Galaxy", "Ruby",
            "Gold", "Ice", "Toxic", "Rose", "Mono", "Royal", "Lava"};
    // the two ends of each colour's fade
    private static final int[][] CARD = {{0xFF00E1D0, 0xFF2878FF}, {0xFFFF3D8B, 0xFFFF9A2E}, {0xFF2BFF88, 0xFF00A7A0},
            {0xFFB04CFF, 0xFF4A5CFF}, {0xFFFF2E4C, 0xFFFFC23A},
            {0xFFFFC21A, 0xFFFFE87A}, {0xFF9AD8FF, 0xFFE8F8FF}, {0xFF8CFF2A, 0xFFD8FF3A}, {0xFFFF6AA8, 0xFFFFB8D0},
            {0xFFE8E8F0, 0xFF8890A0}, {0xFF6A3CFF, 0xFFFFC23A}, {0xFFFF3A10, 0xFFFFA020}};

    static int[] colours(int which) {
        return CARD[which];
    }

    static boolean running;
    static String winner;
    private static long endAt, winnerUntil;
    private static final Map<String, String> users = new HashMap<>(); // chat account -> the IGN it entered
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
        String account = platform + ":" + user;
        String said = text.trim();
        String[] words = said.split("\\s+");
        if (words[0].equalsIgnoreCase(Settings.command.trim())) {
            if (!running || words.length < 2) return;
            String ign = words[1];
            if (!ign.matches("\\.?[A-Za-z0-9_]{1,16}")) return;
            String key = ign.toLowerCase(Locale.ROOT);
            if (users.containsKey(account) || entries.containsKey(key)) return;
            users.put(account, ign);
            entries.put(key, ign);
            Popups.skinOf(Minecraft.getInstance(), ign);
            return;
        }
        // chat games: "!answer", and only from people who are in the giveaway
        String ign = users.get(account);
        if (ign != null && said.startsWith("!")) ChatGames.chat(ign, said.substring(1));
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
        feed(g, b[0], b[1]);
    }

    /** Left, top, width and height of the giveaway box: where it was dragged, or its corner. */
    static int[] box(int screenWidth, int screenHeight) {
        int[] size = size();
        int w = size[0], h = size[1], c = Settings.giveawayCorner;
        if (Settings.boxX >= 0) {
            return new int[]{Math.round(Settings.boxX * (screenWidth - w)),
                    Math.round(Settings.boxY * (screenHeight - h)), w, h};
        }
        int x = c == 0 || c == 3 ? 4 : c == 1 ? (screenWidth - w) / 2 : screenWidth - w - 4;
        int y = c <= 2 ? 4 : screenHeight - h - 44;
        return new int[]{x, y, w, h};
    }

    /** Width and height of the chosen style. */
    static int[] size() {
        return switch (Settings.giveawayStyle) {
            case 4 -> new int[]{156, 72};
            case 5 -> new int[]{176, 54};
            case 6 -> new int[]{170, 64};
            case 7 -> new int[]{150, 82};
            case 8 -> new int[]{160, 68};
            case 9 -> new int[]{164, 68};
            default -> new int[]{150, 62};
        };
    }

    private static String say() {
        return "Say " + Settings.command + " (your ign)";
    }

    private static String toWin() {
        return Settings.prize.isBlank() ? "to win!" : "to win " + Settings.prize.trim();
    }

    private static boolean done() {
        return !running && winner != null;
    }

    private static long left() {
        return running ? Math.max(0, endAt - System.currentTimeMillis()) : done() ? 0 : Settings.giveawaySeconds * 1000L;
    }

    private static String clock() {
        long secs = (left() + 999) / 1000;
        return secs / 60 + ":" + String.format("%02d", secs % 60);
    }

    /** Text centred on cx, as big as asked but never wider than the room. */
    private static void fit(GuiGraphics g, net.minecraft.client.gui.Font font, String text, float cx, float y,
                            float scale, int room, int color) {
        int wide = Math.max(1, font.width(text));
        float s = Math.min(scale, room / (float) wide);
        // whole screen pixels to each font pixel, or the letters come out ragged
        float screen = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float crisp = Math.round(s * screen) / screen;
        if (crisp * wide > room) crisp = (float) Math.floor(s * screen) / screen;
        if (crisp > 0) s = crisp;
        g.pose().pushMatrix();
        g.pose().translate(Math.round((cx - wide * s / 2F) * screen) / screen, y);
        g.pose().scale(s, s);
        g.drawString(font, text, 0, 0, color, !dark(color)); // a shadow under dark letters only smears them
        g.pose().popMatrix();
    }

    private static int seen;
    private static long joinedAt;

    /**
     * The latest people in, in small boxes under the card. Nobody in means nothing there. A new name takes the
     * first box and everyone else slides along one, until they drop off after the last.
     */
    static void feed(GuiGraphics g, int x, int y) {
        int count = entries.size();
        long now = System.currentTimeMillis();
        if (count != seen) {
            if (count > seen) joinedAt = now;
            seen = count;
        }
        if (count == 0) return;
        int[] size = size();
        int wide = (size[0] - 2) / 2, top = y + size[1] + 4;
        double t = Math.min(1, (now - joinedAt) / 300.0);
        t = t * t * (3 - 2 * t);
        List<String> all = new ArrayList<>(entries.values());
        int accent = CARD[Settings.giveawayColor][0];
        // one more than fits, so the one leaving can be seen fading away
        for (int i = t < 1 ? 4 : 3; i >= 0; i--) {
            int at = count - 1 - i;
            if (at < 0) continue;
            int from = Math.max(0, i - 1);
            double bx = x + (from % 2) * (wide + 2), by = top + (from / 2) * 20;
            double tx = x + (i % 2) * (wide + 2), ty = top + (i / 2) * 20;
            if (i == 0) by = top - 8; // the newest drops in from under the card
            double alpha = i == 0 ? t : i == 4 ? 1 - t : 1;
            joinBox(g, (float) (bx + (tx - bx) * t), (float) (by + (ty - by) * t), wide, all.get(at), at + 1,
                    accent, alpha);
        }
    }

    private static void joinBox(GuiGraphics g, float x, float y, int w, String name, int number, int accent,
                                double alpha) {
        int a = (int) (255 * alpha);
        if (a < 8) return;
        var font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        Ui.round(g, 0, 0, w, 18, (int) (a * 0.9) << 24 | 0x121016);
        g.fill(0, 4, 1, 14, a << 24 | accent & 0xFFFFFF);
        var skin = Popups.skinOf(Minecraft.getInstance(), name).body().texturePath();
        if (a > 128) {
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, skin, 4, 4, 8, 8, 10, 10, 8, 8, 64, 64);
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, skin, 4, 4, 40, 8, 10, 10, 8, 8, 64, 64);
        }
        String no = "#" + number;
        float small = 0.75F;
        small(g, font, no, w - 4 - font.width(no) * small, 3.5F, small, a << 24 | 0xFFE23A);
        float room = w - 24 - font.width(no) * small;
        small(g, font, name, 17, 3.5F, Math.min(small, room / Math.max(1, font.width(name))), a << 24 | 0xFFFFFF);
        small(g, font, "has joined", 17, 10.5F, 0.55F, a << 24 | 0x9CA0B0);
        g.pose().popMatrix();
    }

    private static void small(GuiGraphics g, net.minecraft.client.gui.Font font, String text, float x, float y,
                              float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popMatrix();
    }

    static void draw(GuiGraphics g, int x, int y) {
        var font = Minecraft.getInstance().font;
        switch (Settings.giveawayStyle) {
            case 4 -> card(g, font, x, y);
            case 5 -> showcase(g, font, x, y);
            case 6 -> ticket(g, font, x, y);
            case 7 -> jackpot(g, font, x, y);
            case 8 -> glass(g, font, x, y);
            case 9 -> arcade(g, font, x, y);
            default -> simple(g, font, x, y);
        }
    }

    private static void simple(GuiGraphics g, net.minecraft.client.gui.Font font, int x, int y) {
        int w = 150, h = 62, style = Settings.giveawayStyle;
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
        fit(g, font, done() ? "WINNER!" : "GIVEAWAY  " + clock(), x + w / 2F, y + 6, 1F, w - 8, title);
        fit(g, font, done() ? winner : say(), x + w / 2F, y + 21, 1F, w - 8, accent);
        fit(g, font, toWin(), x + w / 2F, y + 34, 1F, w - 8, 0xFFFFD23F);
        fit(g, font, "Entries: " + entries.size(), x + w / 2F, y + 48, 1F, w - 8, Ui.DIM);
    }

    /** Big title, a pill with what to type, and the count and time down the side. */
    private static void showcase(GuiGraphics g, net.minecraft.client.gui.Font font, int x, int y) {
        int[] c = CARD[Settings.giveawayColor];
        int w = 176, top = 54;
        Ui.round(g, x - 1, y - 1, w + 2, top + 2, c[0]);
        Ui.round(g, x, y, w, top, 0xF6121016);
        String head = Settings.prize.isBlank() ? "GIVEAWAY" : Settings.prize.trim() + " GIVEAWAY";
        fit(g, font, head, x + 65, y + 6, 1.4F, 120, c[1]);
        fit(g, font, done() ? "We have a winner!" : running ? "Random winner" : "Entries closed", x + 65, y + 21, 0.9F,
                120, 0xFFB8BCC8);
        Ui.round(g, x + 5, y + 34, 120, 15, c[0]);
        fit(g, font, done() ? winner : say(), x + 65, y + 38, 1F, 112, dark(c[0]) ? 0xFFFFFFFF : 0xFF101014);
        g.fill(x + 130, y + 5, x + 131, y + top - 5, 0x50FFFFFF);
        fit(g, font, String.valueOf(entries.size()), x + 153, y + 7, 1.8F, 40, 0xFF55FF77);
        fit(g, font, "joined", x + 153, y + 25, 0.9F, 40, 0xFFE0E0E0);
        fit(g, font, clock(), x + 153, y + 38, 1.2F, 40, 0xFFFFD23F);
    }

    /** A raffle ticket: notched edges and a tear-off stub with the count. */
    private static void ticket(GuiGraphics g, net.minecraft.client.gui.Font font, int x, int y) {
        int[] c = CARD[Settings.giveawayColor];
        int w = 170, h = 64;
        for (int i = 0; i < w; i++) {
            int notch = i < 3 || i >= w - 3 ? 3 - Math.min(i, w - 1 - i) : 0;
            g.fill(x + i, y + notch, x + i + 1, y + h - notch, mix(c[0], c[1], i / (double) w));
        }
        g.fill(x + 4, y + 4, x + 124, y + h - 4, 0xE8101014);
        g.fill(x + 128, y + 4, x + w - 4, y + h - 4, 0xE8101014);
        for (int i = y + 2; i < y + h - 2; i += 5) g.fill(x + 125, i, x + 127, i + 2, 0xFFFFFFFF);
        fit(g, font, done() ? "WINNER!" : "\u2605 GIVEAWAY \u2605", x + 64, y + 9, 1.1F, 112, c[0]);
        fit(g, font, done() ? winner : say(), x + 64, y + 26, 1F, 112, 0xFFFFFFFF);
        fit(g, font, toWin(), x + 64, y + 42, 1.2F, 112, 0xFFFFD23F);
        fit(g, font, String.valueOf(entries.size()), x + 147, y + 13, 1.6F, 34, 0xFFFFFFFF);
        fit(g, font, "IN", x + 147, y + 29, 0.9F, 34, 0xFF9CA0B0);
        fit(g, font, clock(), x + 147, y + 44, 1F, 34, c[1]);
    }

    /** Marquee lights chasing round the edge, the prize huge in the middle. */
    private static void jackpot(GuiGraphics g, net.minecraft.client.gui.Font font, int x, int y) {
        int[] c = CARD[Settings.giveawayColor];
        int w = 150, h = 82;
        long now = System.currentTimeMillis();
        Ui.round(g, x, y, w, h, 0xF4160810);
        Ui.outline(g, x + 7, y + 7, w - 14, h - 14, c[0]);
        int n = 0;
        for (int i = 3; i < w - 3; i += 10, n++) bulb(g, x + i, y + 2, (n + now / 180) % 3 == 0, c);
        for (int i = 3; i < h - 3; i += 10, n++) bulb(g, x + w - 5, y + i, (n + now / 180) % 3 == 0, c);
        for (int i = w - 6; i > 3; i -= 10, n++) bulb(g, x + i, y + h - 5, (n + now / 180) % 3 == 0, c);
        for (int i = h - 6; i > 3; i -= 10, n++) bulb(g, x + 2, y + i, (n + now / 180) % 3 == 0, c);
        fit(g, font, done() ? "WINNER!" : "GIVEAWAY " + clock(), x + w / 2F, y + 11, 1F, w - 22, 0xFFFFFFFF);
        String big = done() ? winner : Settings.prize.isBlank() ? "JACKPOT" : Settings.prize.trim();
        fit(g, font, big, x + w / 2F, y + 24, 2.4F, w - 22, c[1]);
        fit(g, font, say(), x + w / 2F, y + 47, 1F, w - 20, 0xFFFFD23F);
        fit(g, font, entries.size() + " joined", x + w / 2F, y + 61, 0.9F, w - 20, 0xFFB8BCC8);
    }

    private static void bulb(GuiGraphics g, int x, int y, boolean lit, int[] c) {
        if (lit) g.fill(x - 1, y - 1, x + 4, y + 4, 0x60000000 | c[1] & 0xFFFFFF);
        g.fill(x, y, x + 3, y + 3, lit ? 0xFFFFFFFF : c[0]);
    }

    /** Clear frosted glass with a thin coloured bar that runs down with the time. */
    private static void glass(GuiGraphics g, net.minecraft.client.gui.Font font, int x, int y) {
        int[] c = CARD[Settings.giveawayColor];
        int w = 160, h = 68;
        Ui.round(g, x, y, w, h, 0x70203048);
        g.fillGradient(x + 3, y + 2, x + w - 3, y + h / 2, 0x38FFFFFF, 0x06FFFFFF);
        Ui.outline(g, x, y, w, h, 0x80FFFFFF);
        g.fill(x + 5, y + 7, x + 8, y + h - 12, c[0]);
        fit(g, font, done() ? "WINNER" : "GIVEAWAY", x + w / 2F, y + 6, 1.2F, w - 24, 0xFFFFFFFF);
        fit(g, font, done() ? winner : say(), x + w / 2F, y + 21, 1F, w - 22, c[0]);
        fit(g, font, toWin(), x + w / 2F, y + 34, 1F, w - 22, 0xFFFFE890);
        g.drawString(font, entries.size() + " joined", x + 13, y + 48, 0xFFD0D4E0);
        g.drawString(font, clock(), x + w - 8 - font.width(clock()), y + 48, c[1]);
        double part = Math.max(0, Math.min(1, left() / (Settings.giveawaySeconds * 1000.0)));
        g.fill(x + 6, y + h - 7, x + w - 6, y + h - 4, 0x40FFFFFF);
        int fill = (int) ((w - 12) * part);
        for (int i = 0; i < fill; i++) g.fill(x + 6 + i, y + h - 7, x + 7 + i, y + h - 4, mix(c[0], c[1], i / (double) w));
    }

    /** An old arcade cabinet: scanlines, a blinking prompt and blocks counting down. */
    private static void arcade(GuiGraphics g, net.minecraft.client.gui.Font font, int x, int y) {
        int[] c = CARD[Settings.giveawayColor];
        int w = 164, h = 68;
        long now = System.currentTimeMillis();
        g.fill(x, y, x + w, y + h, c[0]);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, c[1]);
        g.fill(x + 4, y + 4, x + w - 4, y + h - 4, 0xFF06060C);
        fit(g, font, done() ? "* YOU WIN *" : "* GIVEAWAY *", x + w / 2F, y + 8, 1.2F, w - 16, c[1]);
        int blink = done() || (now / 500) % 2 == 0 ? 0xFFFFFFFF : c[0];
        fit(g, font, done() ? winner : say(), x + w / 2F, y + 23, 1F, w - 14, blink);
        fit(g, font, toWin(), x + w / 2F, y + 36, 1F, w - 14, 0xFF6CFF5A);
        double part = Math.max(0, Math.min(1, left() / (Settings.giveawaySeconds * 1000.0)));
        for (int i = 0; i < 12; i++) {
            g.fill(x + 9 + i * 6, y + 51, x + 13 + i * 6, y + 59, i < Math.ceil(part * 12) ? c[0] : 0xFF202434);
        }
        g.drawString(font, clock(), x + 85, y + 51, 0xFFFFFFFF);
        String in = "x" + entries.size();
        g.drawString(font, in, x + w - 9 - font.width(in), y + 51, 0xFFFFD23F);
        for (int i = y + 4; i < y + h - 4; i += 3) g.fill(x + 4, i, x + w - 4, i + 1, 0x30000000);
    }

    private static boolean dark(int c) {
        return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10 < 140;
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
        String middle = done ? winner : "Say " + Settings.command + " (your ign)";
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
