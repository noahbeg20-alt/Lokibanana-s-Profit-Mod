package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.*;

/** The timer, who has entered, the winner and the on-screen box. */
final class Giveaway {
    static final String[] STYLES = {"Classic", "Banner", "Neon", "Gold"};
    static final String[] CORNERS = {"Top Left", "Top Middle", "Top Right", "Bottom Left", "Bottom Right"};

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
        int w = 150, h = 50, c = Settings.giveawayCorner;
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
}
