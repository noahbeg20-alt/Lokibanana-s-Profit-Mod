package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.security.SecureRandom;
import java.util.*;

/**
 * Animated winner draws. The winner is chosen first, with equal odds for every entry,
 * and the animation only reveals it.
 */
final class Games {
    static final String[] NAMES = {"Wheel", "Case", "Slots", "Race", "Knockout",
            "Spotlight", "Rockets", "Lava", "Claw", "Lottery",
            "Bomb", "Meteors", "Balloons", "Lightning", "Sumo", "Plinko", "Shark", "UFO",
            "Anvils", "Tornado", "Freeze", "Laser", "Climb", "Cards"};
    private static final int[] COLORS = {0xFF8B5CF6, 0xFFEF4444, 0xFFF59E0B, 0xFF10B981,
            0xFF3B82F6, 0xFFEC4899, 0xFF14B8A6, 0xFFF97316};
    private static long length = 10_000; // fixed when a game starts
    private static final SecureRandom RANDOM = new SecureRandom();

    static int game = -1;
    static boolean test; // try games with made-up names; nobody wins anything
    private static boolean testing;
    private static final long INTRO = 3_000;
    private static long revealedAt;
    private static final String[] SAMPLES = {"Steve", "Alex", "Lokibanana", "Notch", "Herobrine", "Creeper",
            "Enderman", "Villager", "Piglin", "Warden", "Allay", "Axolotl"};
    private static List<String> names = List.of();
    private static int winner;
    private static long startAt, seed;
    private static boolean revealed;
    private static int lastTick;
    private static long lastSound;

    // one ticking sound per game, in the same order as NAMES
    private static final String[] TICKS = {"block.note_block.hat", "block.note_block.snare", "block.note_block.bit",
            "block.note_block.basedrum", "block.note_block.xylophone", "block.note_block.pling",
            "entity.firework_rocket.launch", "block.lava.pop", "block.piston.extend", "block.note_block.harp",
            "block.note_block.basedrum", "entity.generic.explode", "entity.item.pickup",
            "entity.lightning_bolt.impact", "block.note_block.snare", "block.note_block.chime",
            "entity.generic.splash", "block.beacon.activate",
            "block.anvil.land", "entity.phantom.flap", "block.glass.break", "block.beacon.deactivate",
            "block.note_block.flute", "item.book.page_turn"};
    private record Splat(int x, int y, long at, int key) {}
    private static final List<Splat> SPLATS = new ArrayList<>();
    private static final Set<Integer> HIT = new HashSet<>();

    private static void sound(String id, float pitch) {
        if (!Settings.sound) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id)), pitch));
    }

    /** Blood and a squelch, once for each key. x and y are measured from the corner of the stage. */
    private static void splat(int key, int x, int y) {
        if (!HIT.add(key)) return;
        long now = System.currentTimeMillis();
        if (now - lastSound >= 60) {
            lastSound = now;
            sound("entity.slime.squish", 0.8F);
        }
        if (Settings.blood && SPLATS.size() < 80) SPLATS.add(new Splat(x, y, now, key));
    }

    private static void blood(GuiGraphics g, int x, int y) {
        if (!Settings.blood) return;
        for (Splat s : SPLATS) {
            double t = Math.min(0.7, (System.currentTimeMillis() - s.at) / 1000.0);
            int px = x + s.x, py = y + s.y;
            g.fill(px - 3, py - 1, px + 4, py + 2, 0xC08A0000); // the stain
            g.fill(px - 1, py - 3, px + 2, py + 4, 0xC08A0000);
            g.fill(px + 1, py + 3, px + 2, py + 4 + (int) (t * 14), 0xC08A0000); // a drip
            Random r = new Random(s.key * 31L + 7);
            for (int i = 0; i < 12; i++) {
                double angle = r.nextDouble() * Math.PI * 2, speed = 15 + r.nextDouble() * 35;
                int dx = px + (int) (Math.cos(angle) * speed * t);
                int dy = py + (int) (Math.sin(angle) * speed * t + 40 * t * t);
                int size = 1 + r.nextInt(2);
                g.fill(dx, dy, dx + size, dy + size, 0xFFC80000);
            }
        }
    }

    static boolean playing() {
        return game >= 0 && !revealed;
    }

    static void clear() {
        game = -1;
        SPLATS.clear();
        HIT.clear();
    }

    static boolean play(int which) {
        if (playing()) return false;
        if (!test && (Giveaway.running || Giveaway.entries.isEmpty())) return false;
        List<String> all = test ? new ArrayList<>(List.of(SAMPLES)) : new ArrayList<>(Giveaway.entries.values());
        List<String> eligible = new ArrayList<>(all);
        if (!test && all.size() > 1) eligible.remove(Giveaway.winner); // a redraw gives someone else
        names = all;
        winner = all.indexOf(eligible.get(RANDOM.nextInt(eligible.size())));
        seed = RANDOM.nextLong();
        SPLATS.clear();
        HIT.clear();
        testing = test;
        game = which;
        length = Settings.gameSeconds * 1000L;
        sound("block.note_block.bell", 1F);
        revealed = false;
        startAt = System.currentTimeMillis() + INTRO;
        if (!testing) Giveaway.winner = null; // keep it off the screen box until the reveal
        return true;
    }

    static void skip() {
        if (playing()) startAt = System.currentTimeMillis() - length;
    }

    static void tick() {
        if (playing() && System.currentTimeMillis() - startAt >= length) {
            revealed = true;
            revealedAt = System.currentTimeMillis();
            if (!testing) Giveaway.reveal(names.get(winner));
            Sounds.play();
            sound("entity.player.levelup", 1F);
        }
    }

    static void draw(GuiGraphics g, int x, int y, int w, int h) {
        Ui.round(g, x, y, w, h, 0xE0101218);
        Font font = Minecraft.getInstance().font;
        if (game < 0) {
            String text = Giveaway.running ? "Entries are still open"
                    : Giveaway.entries.isEmpty() ? "No entries yet" : "Click a game to draw a winner";
            g.drawCenteredString(font, text, x + w / 2, y + h / 2 - 4, Ui.DIM);
            return;
        }
        double p = Math.max(0, Math.min(1, (System.currentTimeMillis() - startAt) / (double) length));
        double ease = 1 - Math.pow(1 - p, 3);
        g.enableScissor(x, y, x + w, y + h);
        switch (game) {
            case 0 -> wheel(g, font, x, y, w, h, ease);
            case 1 -> caseOpening(g, font, x, y, w, h, ease);
            case 2 -> slots(g, font, x, y, w, h, p);
            case 3 -> race(g, font, x, y, w, h, p);
            case 4 -> grid(g, font, x, y, w, h, p, false);
            case 5 -> grid(g, font, x, y, w, h, ease, true);
            case 6 -> rockets(g, font, x, y, w, h, p);
            case 7 -> lava(g, font, x, y, w, h, p);
            case 8 -> claw(g, font, x, y, w, h, p);
            case 9 -> lottery(g, font, x, y, w, h, p);
            case 15 -> plinko(g, font, x, y, w, h, p);
            case 22 -> climb(g, font, x, y, w, h, p);
            case 23 -> cards(g, font, x, y, w, h, p);
            default -> survival(g, font, x, y, w, h, p);
        }
        if (revealed) {
            for (int i = 0; i < 6; i++) { // splashes around the winner banner
                splat(-1 - i, w / 2 + (i % 3 - 1) * 82, h / 2 + (i < 3 ? -22 : 22));
            }
        }
        blood(g, x, y);
        if (revealed) {
            int pulse = (System.currentTimeMillis() / 300) % 2 == 0 ? 0xFFFFD700 : 0xFFFFF0A0;
            Ui.round(g, x + w / 2 - 80, y + h / 2 - 20, 160, 40, pulse);
            Ui.round(g, x + w / 2 - 78, y + h / 2 - 18, 156, 36, 0xF8181400);
            g.drawCenteredString(font, "WINNER!", x + w / 2, y + h / 2 - 13, pulse);
            g.drawCenteredString(font, names.get(winner), x + w / 2, y + h / 2 + 3, Ui.TEXT);
            Avatar.stand(g, font, names.get(winner), x + w / 2, y + h / 2 - 22, 60, 38, true);
        }
        g.disableScissor();
    }

    private static int color(int i) {
        return COLORS[Math.floorMod(i, COLORS.length)];
    }

    /** The same "random" number every frame for one entry. */
    private static double luck(int i, int salt) {
        return new Random(seed + i * 7919L + salt * 104729L).nextDouble();
    }

    private static void label(GuiGraphics g, Font font, String name, int cx, int y, int max, int color) {
        g.drawCenteredString(font, font.plainSubstrByWidth(name, max), cx, y, color);
    }

    private static void click(int step) {
        long now = System.currentTimeMillis();
        if (step == lastTick || now - lastSound < 60 || revealed) return;
        lastTick = step;
        lastSound = now;
        sound(TICKS[game], 1.2F);
    }

    private static void wheel(GuiGraphics g, Font font, int x, int y, int w, int h, double ease) {
        int n = names.size(), r = h / 2 - 10, cx = x + r + 14, cy = y + h / 2 + 4;
        double full = Math.PI * 2, step = full / n;
        double end = full * 7 - (winner + 0.5 + (luck(0, 1) - 0.5) * 0.8) * step;
        double turn = end * ease;
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.sqrt(r * r - dy * dy);
            int from = -half, last = 0;
            for (int dx = -half; dx <= half + 1; dx++) {
                int c = 0;
                if (dx <= half) {
                    double a = Math.atan2(dx, -dy) - turn;
                    int i = Math.min(n - 1, (int) ((((a % full) + full) % full) / step));
                    c = color(i == n - 1 && n % COLORS.length == 1 ? 3 : i);
                }
                if (dx == -half) last = c;
                if (c != last || dx == half + 1) {
                    g.fill(cx + from, cy + dy, cx + dx, cy + dy + 1, last);
                    from = dx;
                    last = c;
                }
            }
        }
        if (n <= 40) {
            int size = n <= 8 ? 28 : n <= 16 ? 20 : 8;
            for (int i = 0; i < n; i++) {
                double a = turn + (i + 0.5) * step;
                int px = cx + (int) (Math.sin(a) * r * 0.66), py = cy - (int) (Math.cos(a) * r * 0.66);
                Avatar.stand(g, font, names.get(i), px, py + size / 2, n <= 16 ? 30 : 10, size, false);
            }
        }
        Ui.round(g, cx - 5, cy - 5, 11, 11, Ui.TEXT);
        g.fill(cx - 4, cy - r - 7, cx + 5, cy - r - 3, Ui.TEXT);
        g.fill(cx - 2, cy - r - 3, cx + 3, cy - r + 1, Ui.TEXT);
        g.fill(cx, cy - r + 1, cx + 1, cy - r + 5, Ui.TEXT);
        int under = (int) ((((-turn % full) + full) % full) / step) % n;
        click(under);
        int tx = cx + r + (x + w - cx - r) / 2;
        g.drawCenteredString(font, "Now on", tx, cy - 16, Ui.DIM);
        label(g, font, names.get(under), tx, cy, x + w - cx - r - 12, color(under));
        Avatar.stand(g, font, names.get(under), tx, cy + 54, 60, 40, true);
    }

    private static void caseOpening(GuiGraphics g, Font font, int x, int y, int w, int h, double ease) {
        int n = names.size(), card = 82;
        int target = n * (60 / n + 1) + winner;
        double at = (target + (luck(0, 2) - 0.5) * 0.7) * ease;
        int mid = x + w / 2, top = y + h / 2 - 30;
        for (int k = (int) at - 4; k <= (int) at + 4; k++) {
            int i = Math.floorMod(k, n);
            int left = mid + (int) Math.round((k - at) * card) - card / 2;
            Ui.round(g, left + 2, top, card - 4, 60, 0xFF23262E);
            g.fill(left + 5, top + 50, left + card - 5, top + 55, color(i));
            Avatar.stand(g, font, names.get(i), left + card / 2, top + 47, card - 8, 42, k == Math.round(at));
        }
        g.fill(mid, top - 8, mid + 1, top + 68, 0xFFFFD700);
        click((int) Math.floor(at + 0.5));
    }

    private static void slots(GuiGraphics g, Font font, int x, int y, int w, int h, double p) {
        int n = names.size(), reel = (w - 40) / 3, mid = y + h / 2;
        for (int r = 0; r < 3; r++) {
            double q = Math.min(1, p / (0.6 + r * 0.2));
            double at = (n * (30 / n + 1 + r * (10 / n + 1)) + winner) * (1 - Math.pow(1 - q, 3));
            int left = x + 12 + r * (reel + 8);
            Ui.round(g, left, mid - 42, reel, 84, 0xFF3A3F4B);
            g.enableScissor(left, mid - 40, left + reel, mid + 40);
            for (int k = (int) at - 2; k <= (int) at + 2; k++) {
                int ty = mid - 4 - (int) Math.round((k - at) * 28);
                int i = Math.floorMod(k, n);
                g.fill(left + 3, ty - 3, left + 6, ty + 11, color(i));
                Avatar.stand(g, font, names.get(i), left + reel / 2 + 2, ty + 18, reel - 14, 26, false);
            }
            g.disableScissor();
            if (r == 2) click((int) at);
        }
        g.fill(x + 6, mid, x + 12, mid + 2, 0xFFFFD700);
        g.fill(x + w - 12, mid, x + w - 6, mid + 2, 0xFFFFD700);
    }

    private static void race(GuiGraphics g, Font font, int x, int y, int w, int h, double p) {
        int n = names.size(), track = w - 110;
        float lane = (h - 10F) / n;
        g.fill(x + 100 + track, y + 3, x + 102 + track, y + h - 3, Ui.TEXT);
        int leader = 0;
        double best = -1;
        for (int i = 0; i < n; i++) {
            double d = i == winner ? Math.pow(p, 1.15) : (0.5 + luck(i, 3) * 0.46) * Math.pow(p, 0.85);
            d = Math.max(0, d + Math.sin(p * 18 + luck(i, 4) * 6) * 0.035 * Math.sin(p * Math.PI));
            int top = y + 5 + (int) (i * lane);
            int thick = Math.max(1, Math.min(8, (int) lane - 2));
            int front = x + 100 + (int) (Math.min(1, d) * track);
            g.fill(x + 100, top, front, top + thick, color(i));
            if (n <= 400) {
                Avatar.stand(g, font, names.get(i), front, top + thick, 40, Math.max(3, Math.min(38, (int) lane)), p < 1);
            }
            if (p >= 1 && i != winner) splat(i, front - x, top + thick / 2 - y);
            if (lane >= 9) g.drawString(font, font.plainSubstrByWidth(names.get(i), 90), x + 6, top, Ui.TEXT);
            if (d > best) {
                best = d;
                leader = i;
            }
        }
        if (lane < 9) {
            g.drawString(font, "Leader:", x + 6, y + 6, Ui.DIM);
            g.drawString(font, font.plainSubstrByWidth(names.get(leader), 90), x + 6, y + 18, color(leader));
        }
        click(leader);
    }

    /** Knockout: names drop out one by one. Spotlight: a light hops between them. */
    private static void grid(GuiGraphics g, Font font, int x, int y, int w, int h, double p, boolean light) {
        int n = names.size();
        int cols = Math.max(1, (int) Math.ceil(Math.sqrt(n * (double) w / (h * 2))));
        int rows = (n + cols - 1) / cols;
        float cw = (w - 8F) / cols, ch = Math.min(40F, (h - 8F) / rows);
        int[] out = new int[n]; // the order in which entries are knocked out
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) if (i != winner) order.add(i);
        Collections.shuffle(order, new Random(seed));
        for (int k = 0; k < order.size(); k++) out[order.get(k)] = k;
        int gone = (int) (order.size() * Math.min(1, p / 0.97));
        int steps = n * (60 / n + 2);
        int hop = (int) (steps * p);
        int lit = Math.floorMod(winner - (steps - hop), n);
        for (int i = 0; i < n; i++) {
            int left = x + 4 + (int) (i % cols * cw), top = y + 4 + (int) (i / cols * ch);
            int bw = Math.max(1, (int) cw - 2), bh = Math.max(1, (int) ch - 2);
            boolean dead = !light && i != winner && out[i] < gone;
            boolean on = light ? i == lit : !dead;
            if (dead || (light && revealed && i != winner)) splat(i, left + bw / 2 - x, top + bh / 2 - y);
            g.fill(left, top, left + bw, top + bh, dead ? 0xFF2A1518 : on ? color(i) : 0xFF2B2F38);
            if (n <= 400 && !dead) Avatar.stand(g, font, names.get(i), left + bw / 2, top + bh, bw, bh, on);
        }
        click(light ? hop : gone);
    }

    private static void rockets(GuiGraphics g, Font font, int x, int y, int w, int h, double p) {
        int n = names.size();
        float col = (w - 10F) / n;
        for (int i = 0; i < 40; i++) {
            int sx = x + (int) (luck(i, 5) * w), sy = y + (int) ((luck(i, 6) * h + p * 400) % h);
            g.fill(sx, sy, sx + 1, sy + 1, 0x90FFFFFF);
        }
        for (int i = 0; i < n; i++) {
            double d = i == winner ? Math.pow(p, 1.2) : (0.35 + luck(i, 7) * 0.55) * Math.sqrt(p);
            int cx = x + 5 + (int) ((i + 0.5F) * col);
            int size = Math.max(1, Math.min(10, (int) col - 2));
            int top = y + h - 30 - (int) (d * (h - 40));
            g.fill(cx - size / 2, top, cx - size / 2 + size, top + 12, color(i));
            if (n <= 400) Avatar.stand(g, font, names.get(i), cx, top + 2, (int) Math.max(2, col), 26, false);
            if (p > 0.75 && i != winner && luck(i, 14) * 0.25 + 0.75 < p) splat(i, cx - x, top + 6 - y);
            if (p < 1) g.fill(cx - size / 4, top + 12, cx + size / 4 + 1, top + 16 + (int) (luck(i, 8) * 4), 0xFFFFA020);
        }
        click((int) (p * 40));
    }

    private static void lava(GuiGraphics g, Font font, int x, int y, int w, int h, double p) {
        int n = names.size();
        float col = (w - 10F) / n;
        int level = y + h - (int) (Math.min(1, p / 0.95) * (h - 34));
        int alive = 0;
        for (int i = 0; i < n; i++) {
            double tall = i == winner ? 1 : 0.1 + luck(i, 9) * 0.82;
            int top = y + h - (int) (tall * (h - 28));
            int left = x + 5 + (int) (i * col);
            int bw = Math.max(1, (int) col - 2);
            boolean safe = top < level;
            if (safe) alive++;
            else splat(i, left + bw / 2 - x, level - y);
            g.fill(left, top, left + bw, y + h, 0xFF4A4E57);
            g.fill(left, top - 8, left + bw, top, safe ? color(i) : 0xFF3A2020);
            if (n <= 400 && safe) {
                Avatar.stand(g, font, names.get(i), left + bw / 2, top - 8, (int) Math.max(2, col), 26, false);
            }
        }
        g.fill(x, level, x + w, y + h, 0xD0FF5A0A);
        g.fill(x, level, x + w, level + 2, 0xFFFFD040);
        g.drawString(font, "Still standing: " + alive, x + 6, y + 5, Ui.TEXT);
        click(alive);
    }

    private static void claw(GuiGraphics g, Font font, int x, int y, int w, int h, double p) {
        int n = names.size();
        float col = (w - 10F) / n;
        double goal = x + 5 + (winner + 0.5) * col;
        double move = Math.min(1, p / 0.7);
        double swing = Math.sin(move * Math.PI * 5) * (1 - move) * w / 2;
        int cx = (int) Math.max(x + 8, Math.min(x + w - 8, goal + swing));
        int floor = y + h - 22;
        double drop = p < 0.7 ? 0 : p < 0.85 ? (p - 0.7) / 0.15 : 1 - (p - 0.85) / 0.15;
        int reach = y + 14 + (int) (drop * (floor - y - 20));
        for (int i = 0; i < n; i++) {
            int px = x + 5 + (int) ((i + 0.5F) * col);
            int size = Math.max(2, Math.min(14, (int) col - 2));
            int py = i == winner && p >= 0.85 ? reach + 6 : floor;
            if (n <= 400) Avatar.stand(g, font, names.get(i), px, py + 12, (int) Math.max(2, col), 30, false);
            else Ui.round(g, px - size / 2, py, size, 12, color(i));
        }
        if (p >= 0.85) splat(winner, (int) goal - x, floor - y);
        g.fill(cx, y, cx + 1, reach, 0xFFBBBBBB);
        g.fill(cx - 8, reach, cx + 9, reach + 3, 0xFFDDDDDD);
        g.fill(cx - 8, reach, cx - 6, reach + 10, 0xFFDDDDDD);
        g.fill(cx + 7, reach, cx + 9, reach + 10, 0xFFDDDDDD);
        int under = Math.max(0, Math.min(n - 1, (int) ((cx - x - 5) / col)));
        label(g, font, names.get(under), x + w / 2, y + h - 9, w - 10, Ui.TEXT);
        click(under);
    }

    private static void lottery(GuiGraphics g, Font font, int x, int y, int w, int h, double p) {
        int n = names.size(), size = n > 200 ? 4 : n > 60 ? 8 : n > 20 ? 14 : 18;
        double travel = (1 - Math.pow(1 - p, 2)) * 9;
        for (int i = 0; i < n; i++) {
            if (i == winner && p > 0.7) continue;
            double bx = bounce(luck(i, 10) + travel * (0.4 + luck(i, 11)));
            double by = bounce(luck(i, 12) + travel * (0.4 + luck(i, 13)));
            int ballX = 2 + (int) (bx * (w - size - 4)), ballY = 2 + (int) (by * (h - size - 4));
            if (p > 0.95 && i != winner) splat(i, ballX + size / 2, ballY + size / 2);
            Ui.round(g, x + ballX, y + ballY, size, size, color(i));
            if (n <= 400) {
                Avatar.stand(g, font, names.get(i), x + ballX + size / 2, y + ballY + size - 1,
                        n <= 20 ? 24 : size - 2, n <= 20 ? size + 5 : size - 2, false);
            }
        }
        if (p > 0.7) {
            double q = Math.min(1, (p - 0.7) / 0.25);
            int big = 14 + (int) (q * 50);
            int cy = y + h - big / 2 - 4 - (int) (q * (h / 2 - big / 2 - 4));
            Ui.round(g, x + w / 2 - big / 2, cy - big / 2, big, big, color(winner));
            Avatar.stand(g, font, names.get(winner), x + w / 2, cy + big / 2 - 2, big, big - 4, true);
        }
        click((int) (travel * 4));
    }

    /**
     * Last one standing: Bomb, Meteors, Balloons, Lightning, Sumo, Shark and UFO. Everyone is on the
     * stage and the losers go one at a time in a random order.
     */
    private static void survival(GuiGraphics g, Font font, int x, int y, int w, int h, double p) {
        int n = names.size(), type = game;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) if (i != winner) order.add(i);
        Collections.shuffle(order, new Random(seed));
        int[] out = new int[n];
        Arrays.fill(out, Integer.MAX_VALUE); // the winner never goes
        for (int k = 0; k < order.size(); k++) out[order.get(k)] = k;
        double at = Math.min(1, p / 0.96) * order.size();
        int gone = (int) at;
        double part = at - gone;

        int cols = Math.max(1, (int) Math.ceil(Math.sqrt(n * (double) w / ((h - 30) * 2))));
        int rows = (n + cols - 1) / cols;
        float cw = (w - 10F) / cols, ch = (h - 34F) / rows;
        int size = Math.max(2, Math.min(12, (int) Math.min(cw, ch) - 2));

        if (type == 16) { // water
            g.fill(x, y + 22, x + w, y + h, 0xFF0B3A5C);
            for (int i = 0; i < 30; i++) {
                int wx = x + (int) ((luck(i, 20) * w + p * 200) % w), wy = y + 26 + (int) (luck(i, 21) * (h - 30));
                g.fill(wx, wy, wx + 7, wy + 1, 0x60FFFFFF);
            }
        }
        if (type == 14) { // the ring closes in
            int shrink = (int) (p * 20);
            Ui.outline(g, x + 2 + shrink, y + 22 + shrink / 2, w - 4 - shrink * 2, h - 24 - shrink, 0xFFFFD700);
        }

        int targetX = x + w / 2, targetY = y + h / 2;
        for (int i = 0; i < n; i++) {
            int px = x + 5 + (int) ((i % cols + 0.5F) * cw);
            int py = y + 30 + (int) ((i / cols + 0.5F) * ch);
            if (type == 12) py += (int) (Math.sin(p * 30 + i) * 3); // balloons bob
            boolean dead = out[i] < gone;
            if (gone < order.size() && out[i] == gone) {
                targetX = px;
                targetY = py;
            }
            if (dead) {
                splat(i, px - x, py - y);
                continue;
            }
            int tall = Math.max(3, Math.min(34, (int) ch - (type == 12 ? 8 : 0)));
            int feet = py + tall / 2;
            if (type == 12) { // a balloon holding them up
                Ui.round(g, px - 4, feet - tall - 13, 9, 11, color(i));
                g.fill(px, feet - tall - 2, px + 1, feet - tall + 2, 0xB0FFFFFF);
            }
            if (n <= 400) Avatar.stand(g, font, names.get(i), px, feet, (int) Math.max(2, cw), tall, type != 20);
            else Ui.round(g, px - size / 2, py - size / 2, size, size, color(i));
        }

        if (gone < order.size()) {
            int tx = targetX, ty = targetY;
            switch (type) {
                case 10 -> { // bomb
                    Ui.round(g, tx - 5, ty - 18, 11, 11, 0xFF222222);
                    g.fill(tx + 2, ty - 21, tx + 4, ty - 18, (gone + (int) (part * 6)) % 2 == 0 ? 0xFFFFD040 : 0xFFFF4020);
                }
                case 11 -> { // meteor
                    int my = y + (int) ((ty - y) * part), mx = tx + (int) ((1 - part) * 50);
                    for (int i = 1; i < 6; i++) g.fill(mx + i * 4, my - i * 4, mx + i * 4 + 5 - i / 2, my - i * 4 + 5 - i / 2, 0x90FF9020);
                    Ui.round(g, mx - 5, my - 5, 11, 11, 0xFFB04A20);
                }
                case 12 -> { // dart
                    int dx = x + (int) ((tx - x) * part), dy = y + h + (int) ((ty - y - h) * part);
                    g.fill(dx - 4, dy, dx + 1, dy + 2, Ui.TEXT);
                }
                case 13 -> { // lightning
                    int bx = tx;
                    for (int ly = y; ly < ty; ly += 8) {
                        int next = tx + (int) ((luck(ly, gone) - 0.5) * 14);
                        g.fill(Math.min(bx, next), ly, Math.max(bx, next) + 2, ly + 2, 0xFFFFFFA0);
                        g.fill(next, ly, next + 2, ly + 8, 0xFFFFFFA0);
                        bx = next;
                    }
                }
                case 14 -> g.fill(tx - 8, ty - size, tx + 9, ty - size + 2, 0xFFFFD700); // shove
                case 16 -> { // shark fin
                    int sx = x + (int) ((tx - x) * part);
                    for (int i = 0; i < 9; i++) g.fill(sx - i, ty - 12 + i, sx + 2, ty - 11 + i, 0xFFB8C4CC);
                }
                case 17 -> { // UFO and its beam
                    g.fill(tx - size, y + 14, tx + size, ty, 0x4055FFAA);
                    Ui.round(g, tx - 16, y + 8, 33, 9, 0xFFB0B8C0);
                    Ui.round(g, tx - 7, y + 2, 15, 9, 0xFF55FFAA);
                }
                case 18 -> { // anvil
                    int ay = y + (int) ((ty - y - 10) * part * part);
                    g.fill(tx - 8, ay, tx + 9, ay + 4, 0xFF777B85);
                    g.fill(tx - 3, ay + 4, tx + 4, ay + 8, 0xFF5A5E66);
                    g.fill(tx - 6, ay + 8, tx + 7, ay + 11, 0xFF777B85);
                }
                case 19 -> { // tornado
                    int cx = x + (int) ((tx - x) * part);
                    for (int i = 0; i < 12; i++) {
                        int half = 14 - i, sway = (int) (Math.sin(p * 200 + i) * 3);
                        g.fill(cx - half + sway, ty - 30 + i * 3, cx + half + sway, ty - 28 + i * 3, 0xB0C8CCD4);
                    }
                }
                case 20 -> Ui.round(g, tx - size, ty - size, size * 2, size * 2, ((int) (part * 200) << 24) | 0x9FE8FF);
                default -> { // laser
                    int from = (gone % 2 == 0) ? x : x + w;
                    int end = from + (int) ((tx - from) * Math.min(1, part * 1.5));
                    g.fill(Math.min(from, end), ty - 1, Math.max(from, end), ty + 2, 0xFFFF2040);
                    g.fill(Math.min(from, end), ty, Math.max(from, end), ty + 1, 0xFFFFFFFF);
                }
            }
            label(g, font, "Next: " + names.get(order.get(gone)), x + w / 2, y + h - 10, w - 10, Ui.RED);
        }
        g.drawString(font, "Left: " + (n - Math.min(gone, order.size())), x + 6, y + 5, Ui.TEXT);
        click(gone);
    }

    private static void plinko(GuiGraphics g, Font font, int x, int y, int w, int h, double p) {
        int n = names.size();
        float slot = (w - 10F) / n;
        double goal = x + 5 + (winner + 0.5) * slot;
        int floor = y + h - 24;
        for (int row = 0; row < 7; row++) {
            int py = y + 18 + row * (floor - y - 24) / 7;
            for (int px = x + 12 + (row % 2) * 12; px < x + w - 8; px += 24) g.fill(px, py, px + 3, py + 3, 0xFFCCCCCC);
        }
        for (int i = 0; i < n; i++) {
            int left = x + 5 + (int) (i * slot);
            g.fill(left, floor, left + Math.max(1, (int) slot - 1), floor + 10, color(i));
            if (n <= 400) {
                Avatar.stand(g, font, names.get(i), left + (int) (slot / 2), floor, (int) Math.max(2, slot), 24, false);
            }
        }
        double q = Math.min(1, p / 0.92);
        double wobble = Math.sin(q * Math.PI * 9) * (1 - q) * w * 0.42;
        int bx = (int) Math.max(x + 6, Math.min(x + w - 6, goal + wobble));
        int by = y + 6 + (int) (q * (floor - y - 10)) - (int) (Math.abs(Math.sin(q * Math.PI * 14)) * 6 * (1 - q));
        Ui.round(g, bx - 4, by - 4, 9, 9, 0xFFFFD700);
        int under = Math.max(0, Math.min(n - 1, (int) ((bx - x - 5) / slot)));
        label(g, font, names.get(under), x + w / 2, y + h - 10, w - 10, Ui.TEXT);
        if (p >= 0.92) splat(winner, bx - x, by - y);
        click((int) (q * 28));
    }

    private static void climb(GuiGraphics g, Font font, int x, int y, int w, int h, double p) {
        int n = names.size();
        for (int row = 0; row < h - 20; row += 2) { // the mountain
            int half = 10 + row * (w / 2 - 14) / (h - 20);
            g.fill(x + w / 2 - half, y + 16 + row, x + w / 2 + half, y + 18 + row, row < 20 ? 0xFFE8EEF5 : 0xFF4A4038);
        }
        g.fill(x + w / 2, y + 2, x + w / 2 + 1, y + 16, Ui.TEXT);
        g.fill(x + w / 2 + 1, y + 2, x + w / 2 + 12, y + 8, 0xFFFF4040);
        int leader = 0;
        double best = -1;
        for (int i = 0; i < n; i++) {
            double d = i == winner ? Math.pow(p, 1.2) : (0.4 + luck(i, 30) * 0.52) * Math.sqrt(p);
            double start = (i + 0.5) / n * 2 - 1;
            int py = y + h - 10 - (int) (d * (h - 26));
            int px = x + w / 2 + (int) (start * (1 - d) * (w / 2 - 12));
            if (n <= 400) Avatar.stand(g, font, names.get(i), px, py + 6, 30, n <= 16 ? 26 : 10, p < 1);
            else Ui.round(g, px - 4, py - 4, 8, 8, color(i));
            if (p >= 1 && i != winner) splat(i, px - x, py - y);
            if (d > best) {
                best = d;
                leader = i;
            }
        }
        g.drawString(font, "Leader: " + names.get(leader), x + 6, y + 5, Ui.TEXT);
        click((int) (p * 40));
    }

    private static void cards(GuiGraphics g, Font font, int x, int y, int w, int h, double p) {
        int n = names.size();
        int cols = Math.max(1, (int) Math.ceil(Math.sqrt(n * (double) w / (h * 2))));
        int rows = (n + cols - 1) / cols;
        float cw = (w - 8F) / cols, ch = Math.min(40F, (h - 8F) / rows);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) if (i != winner) order.add(i);
        Collections.shuffle(order, new Random(seed));
        int[] out = new int[n];
        Arrays.fill(out, Integer.MAX_VALUE);
        for (int k = 0; k < order.size(); k++) out[order.get(k)] = k;
        int gone = (int) (Math.min(1, p / 0.96) * order.size());
        for (int i = 0; i < n; i++) {
            int left = x + 4 + (int) (i % cols * cw), top = y + 4 + (int) (i / cols * ch);
            int bw = Math.max(1, (int) cw - 2), bh = Math.max(1, (int) ch - 2);
            boolean dead = out[i] < gone;
            g.fill(left, top, left + bw, top + bh, dead ? 0xFFEDEDED : 0xFF6D28D9);
            if (!dead && bh > 4 && bw > 4) g.fill(left + 2, top + 2, left + bw - 2, top + bh - 2, color(i));
            if (n <= 400 && !dead) Avatar.stand(g, font, names.get(i), left + bw / 2, top + bh - 1, bw - 2, bh - 2, false);
            if (dead) splat(i, left + bw / 2 - x, top + bh - 3 - y);
        }
        click(gone);
    }

    /** The full screen version: a title card and countdown, then the game made big. */
    static void cinema(GuiGraphics g, int width, int height) {
        if (game < 0) return;
        Font font = Minecraft.getInstance().font;
        long now = System.currentTimeMillis();
        g.fillGradient(0, 0, width, height, 0xF0120A24, 0xF0030308);
        int bar = Math.min(22, (int) Math.max(0, (now - startAt + INTRO) / 25)); // film bars slide in
        g.fill(0, 0, width, bar, 0xFF000000);
        g.fill(0, height - bar, width, height, 0xFF000000);
        String title = (testing ? "TEST - " : "") + NAMES[game].toUpperCase(Locale.ROOT);
        if (now < startAt) {
            long left = startAt - now;
            Icons.draw(g, game, width / 2 - 28, height / 2 - 60, 8, color(game));
            g.drawCenteredString(font, title, width / 2, height / 2 + 6, Ui.TEXT);
            g.drawCenteredString(font, names.size() + " players", width / 2, height / 2 + 18, Ui.DIM);
            float size = 3F + (left % 1000) / 500F;
            g.pose().pushMatrix();
            g.pose().translate(width / 2F, height / 2F + 44);
            g.pose().scale(size, size);
            g.drawCenteredString(font, String.valueOf((left + 999) / 1000), 0, -4, 0xFFFFD700);
            g.pose().popMatrix();
            return;
        }
        g.drawCenteredString(font, title, width / 2, 7, 0xFFFFD700);
        float scale = Math.min((width - 12) / 340F, (height - 52) / 150F);
        float zoom = Math.min(1F, 0.6F + (now - startAt) / 1500F); // the stage flies in
        g.pose().pushMatrix();
        g.pose().translate(width / 2F, height / 2F);
        g.pose().scale(scale * zoom, scale * zoom);
        Ui.round(g, -172, -77, 344, 154, color(game));
        draw(g, -170, -75, 340, 150);
        g.pose().popMatrix();
        if (revealed) { // confetti
            double t = (now - revealedAt) / 1000.0;
            for (int i = 0; i < 140; i++) {
                int px = (int) (luck(i, 40) * width + Math.sin(t * 3 + i) * 8);
                int py = (int) ((luck(i, 41) * height + t * (40 + luck(i, 42) * 80)) % height);
                g.fill(px, py, px + 3, py + 5, color(i));
            }
        }
    }

    private static double bounce(double v) {
        double m = v % 2;
        return m > 1 ? 2 - m : m;
    }
}
