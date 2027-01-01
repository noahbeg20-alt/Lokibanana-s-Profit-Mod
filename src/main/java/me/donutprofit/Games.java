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
    static void splat(int key, int x, int y) {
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
        length = (Settings.gameLength > 0 ? Settings.gameLength : Arena.SECONDS[which]) * 1000L;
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

    private static int color(int i) {
        return COLORS[Math.floorMod(i, COLORS.length)];
    }

    /** The same "random" number every frame for one entry. */
    private static double luck(int i, int salt) {
        return new Random(seed + i * 7919L + salt * 104729L).nextDouble();
    }

    static void click(int step) {
        long now = System.currentTimeMillis();
        if (step == lastTick || now - lastSound < 60 || revealed) return;
        lastTick = step;
        lastSound = now;
        sound(TICKS[game], 1.2F);
    }

    static void draw(GuiGraphics g, int x, int y, int w, int h) {
        Ui.round(g, x, y, w, h, 0xF0101218);
        Font font = Minecraft.getInstance().font;
        if (game < 0) {
            String text = Giveaway.running ? "Entries are still open"
                    : Giveaway.entries.isEmpty() ? "No entries yet" : "Click a game to draw a winner";
            g.drawCenteredString(font, text, x + w / 2, y + h / 2 - 4, Ui.DIM);
            return;
        }
        long now = System.currentTimeMillis();
        double p = Math.max(0, Math.min(1, (now - startAt) / (double) length));
        double done = revealed ? Math.max(0.001, Math.min(1, (now - revealedAt) / 1200.0)) : 0;
        g.enableScissor(x, y, x + w, y + h);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1B2140, 0xFF07080E);
        Arena.draw(g, x, y, w, h, game, names, winner, seed, p, done);
        if (revealed) {
            for (int i = 0; i < 6; i++) splat(-1 - i, w / 2 + (i % 3 - 1) * 110, h - 18 - (i / 3) * 90);
        }
        blood(g, x, y);
        if (revealed) {
            int pulse = (now / 300) % 2 == 0 ? 0xFFFFD700 : 0xFFFFF0A0;
            Ui.round(g, x + w / 2 - 80, y + h - 34, 160, 30, pulse);
            Ui.round(g, x + w / 2 - 78, y + h - 32, 156, 26, 0xF8181400);
            g.drawCenteredString(font, "WINNER!", x + w / 2, y + h - 30, pulse);
            g.drawCenteredString(font, names.get(winner), x + w / 2, y + h - 18, Ui.TEXT);
        }
        g.disableScissor();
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
