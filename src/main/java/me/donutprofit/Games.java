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
    private static final long INTRO = 5_000; // the title, a look round the arena, then 3 2 1

    /** What is about to happen, in the same order as NAMES. */
    private static final String[] ABOUT = {"The wheel spins. Whoever it stops on wins.",
            "The reel rolls past. The name it stops on wins.", "The reels spin. The name they land on wins.",
            "First past the finish line wins.", "Dodge the gloves. Last one standing wins.",
            "When the light stops on you, you win.", "The rocket that flies highest wins.",
            "The lava is rising. Stay above it to survive.", "The claw picks one player. They win.",
            "One ball is drawn from the machine. That wins.", "Dodge the bombs. Last one standing wins.",
            "Meteors are coming down. Don't get hit.", "Darts are flying. Stay in the air.",
            "Lightning strikes. Be the last one left.", "The ring is shrinking. Stay inside it.",
            "The ball drops through the pegs. Where it lands wins.", "Stay on your raft. Sharks are circling.",
            "The UFOs are taking players. Don't be one.", "Anvils are falling. Watch the sky.",
            "Stay out of the tornado.", "Dodge the freeze rays.", "Avoid the lasers sweeping the floor.",
            "First to the top wins.", "Cards are knocked out one by one. Last card wins.",
            "Trains are coming through. Stay off the line.", "The bulls are charging. Get out of the way.",
            "Boulders are rolling. Don't get flattened.", "Traffic is coming. Don't get run over.",
            "Runaway minecarts. Keep off the rails.", "The road roller is on its way.",
            "Pianos are dropping. Look up.", "Giant feet are stomping. Don't get squashed.",
            "Icicles are falling. Stay clear.", "Axes are flying. Time it right.",
            "A giant fist is smashing down.", "Crates are dropping from the crane.",
            "Giant sweets are raining down.", "The zombies are coming. Survive them.",
            "The Kraken is dragging players under.", "Don't get pulled into the sand.",
            "The black hole is pulling. Hold on.", "Giant flytraps are snapping shut.",
            "A dragon is strafing the arena.", "The bees are angry. Keep away.", "Bats are swooping in.",
            "Piranhas are leaping. Stay out of reach.", "Geysers are erupting underfoot.",
            "The cannons are firing. Take cover.", "Keep away from the saw blades.",
            "Fireworks are going off. Don't get caught.", "Survive the boss. The last one brings it down.",
            "Survive the boss. The last one brings it down.", "Survive the boss. The last one brings it down."};

    /** The games played on a floor that is built to fit the crowd; the rest are shows and races. */
    static boolean hasArena(int which) {
        return which == 4 || which == 7 || which >= 10 && which != 15 && which != 22 && which != 23;
    }

    /** Each kind of game opens its own way: a colour, a sound and how the view settles. */
    private record Opening(int color, String sound, double zoom, double panX, double panY) {}

    private static Opening opening(int which) {
        return switch (which) {
            case 50, 51, 52 -> new Opening(0xFFFF3B3B, "entity.ender_dragon.growl", -1, 0, -1);
            case 16, 38, 45 -> new Opening(0xFF3BB8FF, "ambient.underwater.enter", 1, 1, 0);
            case 7, 11, 46 -> new Opening(0xFFFF7A1E, "item.firecharge.use", 1, 0, 1);
            case 3, 24, 27, 28 -> new Opening(0xFFFFC23A, "block.bell.use", 1, -1, 0);
            case 8, 15, 29, 48 -> new Opening(0xFFB8C4D8, "block.piston.extend", 1, 1, 0.3);
            case 13, 18, 30, 31, 32, 34, 35, 36 -> new Opening(0xFFB48CFF, "entity.phantom.flap", 1, 0, -1);
            default -> new Opening(0xFF52E0B0, "block.beacon.activate", 1, 0, 0);
        };
    }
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
            String[] noises = game == 7 ? new String[]{"block.lava.ambient", "block.fire.ambient", "entity.ghast.shoot"}
                    : game >= ArenaTricks.BOSS ? new String[]{"entity.ender_dragon.growl", "entity.wither.ambient",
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
            String who = Arena.names.get(key);
            GONE.add(who);
            FEED.add(new Out(who, now));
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

    private record Out(String name, long at) {}

    private static final List<Out> FEED = new ArrayList<>();
    private static final int[] CALLS = {50, 25, 10, 5, 3, 2}; // how many are left when it is shouted out
    private static int shown; // how many were left last frame
    private static String call;
    private static long calledAt;
    private static boolean hot;

    /** The newest eliminations, top right, each with the player's head. */
    private static void feed(GuiGraphics g, Font font, int x, int y, int w) {
        long now = System.currentTimeMillis();
        FEED.removeIf(o -> now - o.at > 3500);
        if (revealed || FEED.isEmpty()) return;
        int first = Math.max(0, FEED.size() - 4);
        Scene3D faces = new Scene3D(g, x, y);
        faces.game = true;
        faces.camera(0, 0, 1, 0, 0, 0);
        for (int i = FEED.size() - 1, row = 0; i >= first; i--, row++) {
            Out o = FEED.get(i);
            String name = font.plainSubstrByWidth(o.name, 90);
            int wide = (int) (font.width(name) * 0.65F) + 30, top = y + 6 + row * 13;
            int slide = (int) (Math.max(0, 1 - (now - o.at) / 180.0) * 40);
            int left = x + w - 5 - wide + slide;
            Ui.round(g, left, top, wide, 11, 0xC0101014);
            g.fill(left + wide - 2, top + 2, left + wide - 1, top + 9, 0xFFFF4A55);
            faces.head(o.name, new Scene3D.Pose().move(left + 8 - x, y - top - 10, 0).scale(1.05, 1.05, 1.05));
            small(g, font, name, left + 17, top + 3, 0.65F, 0xFFFFFFFF);
        }
        faces.flush();
    }

    /** "12 left" in the corner, and a big call when the numbers get low. */
    private static void counter(GuiGraphics g, Font font, int x, int y, int w, int h) {
        if (revealed || GONE.isEmpty() || names == null) return;
        long now = System.currentTimeMillis();
        int left = Math.max(1, names.size() - GONE.size());
        String text = left + " left";
        Ui.round(g, x + 5, y + 6, font.width(text) + 12, 14, 0xC0101014);
        g.drawString(font, text, x + 11, y + 9, left <= 3 ? 0xFFFF6A72 : 0xFFFFD23F);
        for (int mark : CALLS) {
            if (shown > mark && left <= mark && left > 1) {
                call = left == 2 ? "1 VS 1" : left <= 5 ? "FINAL " + left : left + " LEFT";
                hot = left <= 3;
                calledAt = now;
                sound("block.note_block.bass", hot ? 0.7F : 1F, 0.9F);
            }
        }
        shown = left;
        long age = now - calledAt;
        if (calledAt == 0 || age > 1700) return;
        int alpha = (int) (255 * Math.min(1, Math.min(age / 120.0, (1700 - age) / 300.0)));
        if (alpha < 8) return;
        int ink = hot ? 0xFF5560 : 0xFFD23F, top = y + h / 5;
        g.fill(x + w / 2 - 70, top, x + w / 2 + 70, top + 26, alpha * 2 / 3 << 24 | 0x0C0C12);
        g.fill(x + w / 2 - 50, top + 25, x + w / 2 + 50, top + 26, alpha << 24 | ink);
        big(g, font, call, x + w / 2F, top + 6, 2F, alpha << 24 | ink);
    }

    /** Over the arena before the round: the title and what happens, then 3 2 1. */
    private static void intro(GuiGraphics g, Font font, int x, int y, int w, int h) {
        long left = startAt - System.currentTimeMillis(), since = INTRO - left;
        Opening open = opening(game);
        int cx = x + w / 2, ink = open.color & 0xFFFFFF;
        double in = Arena.ease(since / 450.0), out = Arena.ease((since - 1_900) / 300.0);
        g.fillGradient(x, y, x + w, y + 40, 0xB0000000, 0x00000000);
        g.fillGradient(x, y + h - 60, x + w, y + h, 0x00000000, 0xD0000000);
        // the title slides in near the bottom, then tucks up to the top for the countdown
        int top = (int) (y + h - 44 + (1 - in) * 10 - out * (h - 52));
        int alpha = Math.max(8, (int) (255 * in));
        int half = (int) (font.width(NAMES[game].toUpperCase(Locale.ROOT)) * 0.9 * in) + 12;
        g.fill(cx - half, top + 20, cx + half, top + 21, alpha << 24 | ink);
        big(g, font, NAMES[game].toUpperCase(Locale.ROOT), cx, top, 2F, alpha << 24 | 0xFFFFFF);
        if (since < 2_100) {
            int fade = Math.max(8, (int) (255 * Arena.ease((since - 300) / 400.0) * (1 - out)));
            big(g, font, ABOUT[game], cx, y + h - 19, 1F, fade << 24 | 0xFFFFFF);
        }
        String prize = testing || Settings.prize.isBlank() ? "" : "  -  " + Settings.prize.trim();
        String count = (testing ? "TEST  -  " : "") + names.size() + " PLAYERS"
                + (hasArena(game) ? "  -  " + Arena.SIZES[Arena.tier(names.size())] + " ARENA" : "") + prize;
        if (since >= 2_100) big(g, font, count, cx, top + 25, 0.8F, 0xFF000000 | ink);
        if (left <= 3_000) {
            double part = (left % 1000) / 1000.0, pop = 1 - Arena.ease((1 - part) * 4);
            big(g, font, String.valueOf((left + 999) / 1000), cx, y + h / 2F - (float) (14 + pop * 6),
                    (float) (3 + pop * 1.4), 0xFFFFFFFF);
            g.fill(cx - (int) (26 * part), y + h / 2 + 18, cx + (int) (26 * part), y + h / 2 + 20, open.color);
        }
        if (since < 350) g.fill(x, y, x + w, y + h, (int) (255 * (1 - since / 350.0)) << 24); // up from black
    }

    private static void big(GuiGraphics g, Font font, String text, float cx, float y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, y);
        g.pose().scale(scale, scale);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popMatrix();
    }

    private static void small(GuiGraphics g, Font font, String text, int x, int y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawString(font, text, 0, 0, color);
        g.pose().popMatrix();
    }

    static void ko() {
        sound("entity.player.attack.knockback", 0.7F);
    }

    static boolean playing() {
        return game >= 0 && !revealed;
    }

    static void clear() {
        GameMusic.stop();
        game = -1;
        SPLATS.clear();
        FEED.clear();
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
        length = (Settings.gameLength > 0 ? Settings.gameLength : Arena.SECONDS[which]) * 1000L;
        if (which == 7) { // Lava isn't drawn first: the round is played out and whoever survives it wins
            List<String> in = new ArrayList<>(eligible);
            java.util.Collections.shuffle(in, RANDOM);
            names = new ArrayList<>(in.subList(0, Math.min(in.size(), Arena.CAPS[which])));
            winner = LavaSim.get(seed, names.size(), seconds()).winner;
        }
        SPLATS.clear();
        FEED.clear();
        HIT.clear();
        QUEUE.clear();
        SAID.clear();
        GONE.clear();
        Cue.clear();
        testing = test;
        game = which;
        FEED.clear();
        shown = names.size();
        calledAt = 0;
        sound("block.note_block.basedrum", 0.6F);
        sound(opening(which).sound, 1F, 0.6F);
        revealed = false;
        startAt = System.currentTimeMillis() + INTRO;
        if (!testing) Giveaway.winner = null; // keep it off the screen box until the reveal
        return true;
    }

    static double seconds() {
        return length / 1000.0;
    }

    private static final long CHEER = 1_800; // a moment on the arena before the podium

    private static void ceremony(GuiGraphics g, int x, int y, int w, int h, long since) {
        List<String> everyone = Arena.names, out = new ArrayList<>(GONE);
        String champion = everyone.get(Arena.winner);
        if (game == 7) { // Lava knows the exact order they went in, even if the show was skipped
            LavaSim sim = LavaSim.get(seed, everyone.size(), seconds());
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < everyone.size(); i++) if (i != sim.winner) order.add(i);
            order.sort(java.util.Comparator.comparingDouble(i -> sim.died[i]));
            out = new ArrayList<>();
            for (int i : order) out.add(everyone.get(i));
        }
        List<String> places = Ceremony.places(champion, out, everyone, seed);
        List<String> others = new ArrayList<>(everyone);
        others.removeAll(places);
        Ceremony.draw(g, x, y, w, h, places, others, testing ? "" : Settings.prize.trim(), seed, since);
        if (since < 400) g.fill(x, y, x + w, y + h, (int) (255 * (1 - since / 400.0)) << 24);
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
            GameMusic.keep(game);
            long left = startAt - time;
            if (left > 3_000) { // the title card has its own sound
            } else if (left > 0) once("count" + (left + 999) / 1000, "block.note_block.pling", 0.8F, 1F);
            else if (left > -600) {
                once("go", "block.note_block.pling", 1.6F, 1F);
                once("start", "entity.firework_rocket.launch", 1F, 0.7F);
            }
        }
        if (playing() && System.currentTimeMillis() - startAt >= length) {
            revealed = true;
            revealedAt = System.currentTimeMillis();
            GameMusic.victory();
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
        Scene3D.stageLeft = x;
        Scene3D.stageTop = y;
        Scene3D.stageRight = x + w;
        Scene3D.stageBottom = y + h;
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
        if (revealed && now - revealedAt > CHEER) { // the prize giving
            ceremony(g, x, y, w, h, now - revealedAt - CHEER);
            g.disableScissor();
            return;
        }
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1B2140, 0xFF07080E);
        // while the round is being introduced the view eases into place
        float stretch = Scene3D.stretch;
        g.pose().pushMatrix();
        if (now < startAt) {
            Opening open = opening(game);
            double rest = 1 - Arena.ease((now - (startAt - INTRO)) / 4_200.0);
            float zoom = (float) (1 + rest * (open.zoom > 0 ? 0.16 : 0.24));
            float cx = x + w / 2F, cy = y + h / 2F;
            g.pose().translate(cx + (float) (open.panX * rest * w * 0.06), cy + (float) (open.panY * rest * h * 0.06));
            g.pose().scale(zoom, zoom);
            g.pose().translate(-cx, -cy);
            Scene3D.stretch = stretch * zoom;
        }
        Arena.draw(g, x, y, w, h, game, names, winner, seed, p, done);
        blood(g, x, y);
        g.pose().popMatrix();
        Scene3D.stretch = stretch;
        if (now < startAt) {
            intro(g, font, x, y, w, h);
        } else {
            counter(g, font, x, y, w, h);
            feed(g, font, x, y, w);
            g.fill(x, y, x + (int) (w * p), y + 1, 0xFFFFA020); // how far through the round
        }
        if (!revealed && now >= startAt && now - startAt < 900) { // GO!
            float big = (float) (4.5 - Arena.ease((now - startAt) / 250.0) * 1.8);
            g.pose().pushMatrix();
            g.pose().translate(x + w / 2F, y + h * 0.36F);
            g.pose().scale(big, big);
            g.drawCenteredString(font, "GO!", 0, -4, 0xFFFFE030);
            g.pose().popMatrix();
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
        g.fill(0, 0, width, height, 0xFF07080E);
        // the arena fills the whole screen, whatever its shape
        int tall = Math.max(150, Math.min(230, Math.round(340F * height / width)));
        float scale = Math.max(width / 340F, height / (float) tall);
        g.pose().pushMatrix();
        g.pose().translate(width / 2F, height / 2F);
        g.pose().scale(scale, scale);
        Scene3D.stretch = scale; // name tags are sized in real pixels, whatever the stretch
        draw(g, -170, -tall / 2, 340, tall);
        Scene3D.stretch = 1;
        g.pose().popMatrix();
        if (revealed && now - revealedAt <= CHEER) { // confetti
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
