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
    static final String[] NAMES = {"Wheel", "Case", "Slots", "Horses", "Knockout",
            "Spotlight", "Rockets", "Lava", "Claw", "Lottery",
            "Bomb", "Meteors", "Balloons", "Lightning", "Sumo", "Plinko", "Shark", "UFO",
            "Anvils", "Tornado", "Freeze", "Laser", "Climb", "Cards",
            "Train", "Bulls", "Boulder", "Traffic", "Minecart", "Roller", "Piano", "Stomp", "Icicles", "Axes", "Fist", "Crates", "Candy",
            "Zombies", "Kraken", "Quicksand", "Blackhole", "Flytrap", "Dragon", "Bees", "Bats", "Piranhas", "Geyser", "Cannons", "Sawmill", "Fireworks",
            "Loki Boss", "Magma Boss", "Reaper Boss"};
    private static final int[] COLORS = {0xFF8B5CF6, 0xFFEF4444, 0xFFF59E0B, 0xFF10B981,
            0xFF3B82F6, 0xFFEC4899, 0xFF14B8A6, 0xFFF97316};
    private static long length = 10_000; // fixed when a game starts
    private static final SecureRandom RANDOM = new SecureRandom();

    static int game = -1;
    static boolean test; // try games with made-up names; nobody wins anything
    static boolean testing;
    static final int[] TEST_SIZES = {12, 25, 50, 100, 500};
    static int testPlayers = 50; // how many made-up names a test game gets
    private static final long INTRO = 3_000;
    private static long revealedAt;
    private static final String[] SAMPLES = {"xKaiPlays", "Mossy_", "NovaByte", "pixelRuby", "TheoMC", "zaraaa_",
            "Finnick", "Milo_07", "JuniperYT", "Vexed", "CosmicOwl", "raz0r",
            "Lumi", "DriftyDan", "sunnyskye", "Bracken", "ItzNoor", "frostfern",
            "Orbit9", "MangoJay", "Quillz", "hazel_w", "TurboTod", "inkwell",
            "Poppyy", "Rook", "Saffron_", "blu3jay", "Nimbus", "Tallow",
            "EchoVale", "griffy", "Marlow", "PebblePie", "Sable", "Wren_",
            "Dashiell", "Ozzy2k", "CinderCat", "Lokibanana", "yuki_chan", "Brambles",
            "Kestrel", "Noodlez", "Aspen", "VoltVic", "Marigold", "Skipper"};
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
            "block.note_block.flute", "item.book.page_turn",
            "block.note_block.bass", "block.note_block.basedrum", "block.note_block.basedrum", "block.note_block.bit", "block.note_block.cow_bell", "block.note_block.snare", "block.note_block.harp", "block.note_block.basedrum", "block.note_block.chime", "block.chain.place", "block.note_block.basedrum", "block.note_block.hat", "block.note_block.hat",
            "block.note_block.bass", "block.note_block.flute", "block.sand.place", "block.note_block.pling", "block.note_block.xylophone", "block.note_block.didgeridoo", "block.note_block.guitar", "block.note_block.flute", "block.note_block.iron_xylophone", "block.note_block.banjo", "block.note_block.basedrum", "block.note_block.cow_bell", "block.note_block.chime",
            "block.note_block.basedrum", "block.note_block.basedrum", "block.note_block.didgeridoo"};
    private record Splat(int x, int y, long at, int key) {}
    private static final List<Splat> SPLATS = new ArrayList<>();
    private static final Set<Integer> HIT = new HashSet<>();

    private record Later(long at, String id, float pitch, float volume) {}
    private static final List<Later> QUEUE = new ArrayList<>();
    private static long nextBeat, nextAmbient;

    private static void sound(String id, float pitch) {
        sound(id, pitch, 1F);
    }

    private static void sound(String id, float pitch, float volume) {
        if (!Settings.sound || Settings.gameVolume <= 0) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id)), pitch,
                volume * Settings.gameVolume / 100F));
    }

    static void sfx(String id, float pitch, float volume) {
        sound(id, pitch, volume);
    }

    private static final Set<String> SAID = new HashSet<>();

    /** A sound for a moment that only happens once in a game. */
    static void once(String key, String id, float pitch, float volume) {
        if (playing() && SAID.add(key)) sound(id, pitch, volume);
    }

    /** The same, for moments after the winner is out. */
    static void after(String key, String id, float pitch, float volume) {
        if (SAID.add(key)) sound(id, pitch, volume);
    }

    private static final List<String> GONE = new ArrayList<>(); // who is out, in order, to watch from the side

    private static void later(int ms, String id, float pitch, float volume) {
        if (QUEUE.size() < 60) QUEUE.add(new Later(System.currentTimeMillis() + ms, id, pitch, volume));
    }

    /** Everything you hear when somebody dies, one layer after another. */
    private static void death(int key) {
        float low = 0.75F + Math.floorMod(key * 37, 30) / 100F; // no two sound quite the same
        sound("entity.player.attack.crit", low);
        sound("entity.player.hurt", low);
        later(90, "entity.player.big_fall", 0.8F, 1F);
        if (Settings.blood) { // the wet noises belong to the blood
            sound("entity.slime.squish", 0.6F);
            later(180, "block.honey_block.break", 0.6F, 1F);
            later(320, "entity.slime.attack", 0.5F, 0.8F);
        }
        later(450, "entity.player.death", low, 1F);
    }

    /** The noise under a game: a heartbeat that races towards the end, and things going on around. */
    private static void soundscape(double p) {
        long now = System.currentTimeMillis();
        if (now >= nextBeat) {
            nextBeat = now + (long) (950 - 600 * p);
            sound("entity.warden.heartbeat", (float) (0.9 + p * 0.4), 1F);
        }
        if (now >= nextAmbient) {
            nextAmbient = now + 350 + RANDOM.nextInt(550);
            String[] noises = game >= ArenaTricks.BOSS ? new String[]{"entity.ender_dragon.growl", "entity.wither.ambient",
                    "entity.ravager.roar"} : game >= Extra.FIRST ? Extra.sounds(game) : switch (game) {
                case 10 -> new String[]{"entity.tnt.primed", "entity.generic.explode"};
                case 11 -> new String[]{"entity.blaze.shoot", "entity.generic.explode", "block.fire.ambient"};
                case 13 -> new String[]{"entity.lightning_bolt.thunder", "weather.rain.above"};
                case 16 -> new String[]{"entity.generic.splash", "entity.elder_guardian.ambient"};
                case 17 -> new String[]{"block.beacon.ambient", "entity.enderman.scream", "block.portal.ambient"};
                case 18 -> new String[]{"block.anvil.place", "block.chain.break"};
                case 19 -> new String[]{"entity.phantom.flap", "entity.ghast.shoot"};
                case 20 -> new String[]{"block.glass.break", "block.powder_snow.step"};
                case 21 -> new String[]{"entity.guardian.attack", "block.beacon.deactivate"};
                default -> new String[]{"ambient.cave", "entity.player.breath", "entity.wither.ambient"};
            };
            sound(noises[RANDOM.nextInt(noises.length)], 0.7F + RANDOM.nextFloat() * 0.6F, 0.35F);
        }
    }

    /** Blood and a squelch, once for each key. x and y are measured from the corner of the stage. */
    static void splat(int key, int x, int y) {
        if (!HIT.add(key)) return;
        long now = System.currentTimeMillis();
        if (key >= 0) death(key); // the keys below 0 are only decoration
        if (key >= 0 && key != Arena.winner && Arena.names != null && key < Arena.names.size()) {
            outName = Arena.names.get(key);
            outAt = now;
            GONE.add(outName);
        }
        if (Settings.blood && SPLATS.size() < 20) SPLATS.add(new Splat(x, y, now, key));
    }

    private static void blood(GuiGraphics g, int x, int y) {
        if (!Settings.blood) return;
        for (Splat s : SPLATS) {
            double age = (System.currentTimeMillis() - s.at) / 1000.0, t = Math.min(0.9, age);
            int fade = (int) (255 * Math.max(0, Math.min(1, 1.5 - age)));
            if (fade < 8) continue;
            g.pose().pushMatrix(); // the blood shrinks and grows with the viewer's zoom
            g.pose().translate(x + s.x, y + s.y);
            float size0 = (float) Math.min(1, Arena.viewZoom) * 0.75F;
            g.pose().scale(size0, size0);
            int px = 0, py = 0;
            int dark = (fade * 3 / 4) << 24 | 0x700000, bright = fade << 24 | 0xA80000;
            g.fill(px - 5, py - 2, px + 6, py + 3, dark);
            g.fill(px - 2, py - 5, px + 3, py + 6, dark);
            for (int d = -3; d <= 3; d += 3) g.fill(px + d, py + 3, px + d + 1, py + 5 + (int) (t * (6 + d)), dark);
            Random r = new Random(s.key * 31L + 7);
            for (int i = 0; i < 14; i++) {
                double angle = r.nextDouble() * Math.PI * 2, speed = 8 + r.nextDouble() * 22;
                int dx = px + (int) (Math.cos(angle) * speed * t);
                int dy = py + (int) (Math.sin(angle) * speed * t + 24 * t * t);
                int size = 1 + r.nextInt(2);
                g.fill(dx, dy, dx + size, dy + size, i % 3 == 0 ? dark : bright);
            }
            g.pose().popMatrix();
        }
    }

    private static String outName;
    private static long outAt;

    /** A long black box: the name in white, the rest in red. */
    private static void banner(GuiGraphics g, Font font, int x, int y, int w, int h) {
        if (outName == null || revealed || System.currentTimeMillis() - outAt > 2500) return;
        String rest = " has been eliminated";
        int wide = font.width(outName + rest) + 14;
        g.pose().pushMatrix(); // small, and tucked at the bottom so it hides little of the game
        g.pose().translate(x + w / 2F, y + h - 25);
        g.pose().scale(0.65F, 0.65F);
        Ui.round(g, -wide / 2, 0, wide, 14, 0xD0000000);
        int at = -font.width(outName + rest) / 2;
        g.drawString(font, outName, at, 3, 0xFFFFFFFF);
        g.drawString(font, rest, at + font.width(outName), 3, 0xFFFF3B3B);
        g.pose().popMatrix();
    }

    /** Everyone who is out watches from a row along the bottom, and jumps whenever another joins them. */
    private static void gallery(GuiGraphics g, int x, int y, int w, int h) {
        if (revealed || GONE.isEmpty()) return;
        int count = Math.min(GONE.size(), 60);
        double gap = Math.min(12, (w - 30.0) / count);
        double since = (System.currentTimeMillis() - outAt) / 1000.0;
        g.fillGradient(x + 1, y + h - 13, x + w - 1, y + h - 1, 0x60000000, 0xC0000000);
        Scene3D watch = new Scene3D(g, x + 14, y + h - 2);
        watch.game = true;
        watch.camera(0, 0, 1, 0, 0, 0);
        double size = Math.min(1.15, gap / 8.6);
        for (int i = 0; i < count; i++) {
            String who = GONE.get(GONE.size() - count + i);
            double hop = since < 0.9 ? Math.abs(Math.sin(since * 10 + i * 0.7)) * 4 * (1 - since / 0.9) : 0;
            watch.head(who, new Scene3D.Pose().move(i * gap, hop, 0).turnY(Math.sin(i * 1.7 + since) * 0.4)
                    .scale(size, size, size));
        }
        watch.flush();
    }

    static void ko() {
        sound("entity.player.attack.knockback", 0.7F);
    }

    static boolean playing() {
        return game >= 0 && !revealed;
    }

    static void clear() {
        game = -1;
        SPLATS.clear();
        outName = null;
        HIT.clear();
        QUEUE.clear();
        SAID.clear();
        GONE.clear();
        Cue.clear();
    }

    static boolean play(int which) {
        if (playing()) return false;
        if (!test && (Giveaway.running || Giveaway.entries.isEmpty())) return false;
        List<String> all = test ? samples(testPlayers) : new ArrayList<>(Giveaway.entries.values());
        List<String> eligible = new ArrayList<>(all);
        if (!test && all.size() > 1) eligible.remove(Giveaway.winner); // a redraw gives someone else
        names = all;
        winner = all.indexOf(eligible.get(RANDOM.nextInt(eligible.size())));
        seed = RANDOM.nextLong();
        SPLATS.clear();
        outName = null;
        HIT.clear();
        QUEUE.clear();
        SAID.clear();
        GONE.clear();
        Cue.clear();
        testing = test;
        game = which;
        length = (Settings.gameLength > 0 ? Settings.gameLength : Arena.SECONDS[which]) * 1000L;
        sound("block.note_block.basedrum", 0.6F);
        revealed = false;
        startAt = System.currentTimeMillis() + INTRO;
        if (!testing) Giveaway.winner = null; // keep it off the screen box until the reveal
        return true;
    }

    static void nextTestSize() {
        int i = 0;
        while (i < TEST_SIZES.length - 1 && TEST_SIZES[i] != testPlayers) i++;
        testPlayers = TEST_SIZES[(i + 1) % TEST_SIZES.length];
    }

    /** Made-up names: the plain ones first, then the same with numbers on. */
    static List<String> samples(int count) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(SAMPLES[i % SAMPLES.length] + (i < SAMPLES.length ? "" : String.valueOf(i / SAMPLES.length + 1)));
        }
        return out;
    }

    static void skip() {
        if (playing()) startAt = System.currentTimeMillis() - length;
    }

    static void tick() {
        long time = System.currentTimeMillis();
        for (Iterator<Later> it = QUEUE.iterator(); it.hasNext(); ) {
            Later l = it.next();
            if (time < l.at) continue;
            sound(l.id, l.pitch, l.volume);
            it.remove();
        }
        if (playing()) {
            long left = startAt - time;
            if (left > 0) once("count" + (left + 999) / 1000, "block.note_block.pling", 0.8F, 1F);
            else if (left > -600) {
                once("go", "block.note_block.pling", 1.6F, 1F);
                once("start", "entity.firework_rocket.launch", 1F, 0.7F);
            }
        }
        if (playing() && System.currentTimeMillis() - startAt >= length) {
            revealed = true;
            revealedAt = System.currentTimeMillis();
            if (!testing) Giveaway.reveal(names.get(winner));
            sound("entity.player.levelup", 1F);
            later(250, "ui.toast.challenge_complete", 1F, 0.9F);
            later(700, "entity.firework_rocket.large_blast", 1F, 0.8F);
            later(1100, "entity.firework_rocket.twinkle", 1F, 0.8F);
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
        if (!revealed && now >= startAt) soundscape(p);
        g.enableScissor(x, y, x + w, y + h);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1B2140, 0xFF07080E);
        Arena.draw(g, x, y, w, h, game, names, winner, seed, p, done);
        blood(g, x, y);
        gallery(g, x, y, w, h);
        banner(g, font, x, y, w, h);
        if (!revealed && now >= startAt && p < 0.06) { // GO!
            float big = (float) (4.5 - Arena.ease(p / 0.015) * 1.8);
            g.pose().pushMatrix();
            g.pose().translate(x + w / 2F, y + h * 0.36F);
            g.pose().scale(big, big);
            g.drawCenteredString(font, "GO!", 0, -4, 0xFFFFE030);
            g.pose().popMatrix();
        }
        if (!revealed && now >= startAt && now - startAt < 600) { // the stage fades up from black
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, (int) (255 * (1 - (now - startAt) / 600.0)) << 24);
        }
        if (revealed) fireworks(g, x, y, w, h, now - revealedAt);
        if (revealed) {
            int pulse = (now / 300) % 2 == 0 ? 0xFFFFD700 : 0xFFFFF0A0;
            Ui.round(g, x + w / 2 - 80, y + h - 34, 160, 30, pulse);
            Ui.round(g, x + w / 2 - 78, y + h - 32, 156, 26, 0xF8181400);
            g.drawCenteredString(font, "WINNER!", x + w / 2, y + h - 30, pulse);
            g.drawCenteredString(font, names.get(winner), x + w / 2, y + h - 18, Ui.TEXT);
        }
        g.disableScissor();
    }

    private static void fireworks(GuiGraphics g, int x, int y, int w, int h, long since) {
        for (int i = 0; i < 7; i++) {
            double t = since / 900.0 - i * 0.23;
            if (t < 0) continue;
            int go = (int) t;
            double q = t - go;
            int cx = x + 20 + (int) (Math.abs((i * 97L + go * 61L) * 31) % Math.max(1, w - 40));
            int cy = y + 16 + (int) (Math.abs((i * 53L + go * 29L) * 17) % Math.max(1, h / 3));
            int rgb = Arena.color(i + go) & 0xFFFFFF, alpha = (int) (255 * (1 - q));
            for (int k = 0; k < 22; k++) {
                double turn = k * Math.PI * 2 / 22, far = (1 - (1 - q) * (1 - q)) * (k % 2 == 0 ? 34 : 22);
                int px = (int) (cx + Math.cos(turn) * far), py = (int) (cy + Math.sin(turn) * far + q * q * 14);
                if (px < x + 1 || px > x + w - 3 || py < y + 1 || py > y + h - 3) continue;
                g.fill(px, py, px + 2, py + 2, alpha << 24 | rgb);
            }
        }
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
            Icons.draw(g, game, width / 2 - 56, height / 2 - 62, 112, 56);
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
        float zoom = 1F; // the stage stays put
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
