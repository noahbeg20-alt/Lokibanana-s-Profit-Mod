package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.*;

/** The 50 games in 3D. The winner is already chosen; these only show it. */
final class Arena {
    // in the same order as Games.NAMES: how long each game lasts, and how many it shows at once
    static final int[] SECONDS = {20, 22, 20, 35, 35, 24, 30, 35, 28, 26, 35, 35,
            32, 32, 40, 24, 38, 36, 34, 36, 34, 30, 38, 26,
            35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35, 35,
            40, 40, 40};
    static final int[] CAPS = new int[SECONDS.length];
    static {
        java.util.Arrays.fill(CAPS, 60); // so a test with 50 shows all 50
    }
    static final int[] COLORS = {0xFF8B5CF6, 0xFFEF4444, 0xFFF59E0B, 0xFF10B981,
            0xFF3B82F6, 0xFFEC4899, 0xFF14B8A6, 0xFFF97316};
    static final double TAU = Math.PI * 2;

    static GuiGraphics g;
    static Scene3D s;
    static int x, y, w, h, n, winner, game;
    static long seed, now;
    static double p, done; // done runs 0 to 1 just after the winner is shown
    static double late; // real seconds since the winner was shown
    private static long wonAt;
    static List<String> names;

    static double[] hurtAt = new double[0]; // progress at which each one loses an arm; 2 means never
    private static final java.util.Map<Integer, double[]> WOUNDS = new java.util.LinkedHashMap<>(); // where
    static final java.util.Map<Integer, double[]> UNNAMED = new java.util.HashMap<>();
    private static long woundSeed;

    static void draw(GuiGraphics graphics, int left, int top, int width, int height, int which,
                     List<String> all, int winnerAt, long random, double progress, double finished) {
        g = graphics;
        x = left;
        y = top;
        w = width;
        h = height;
        game = which;
        seed = random;
        p = progress;
        done = finished;
        now = System.currentTimeMillis();
        if (done <= 0) wonAt = 0;
        else if (wonAt == 0) wonAt = now;
        late = wonAt == 0 ? 0 : (now - wonAt) / 1000.0;
        cast(all, winnerAt);
        s = new Scene3D(g, x + w / 2.0, y + h * 0.58);
        s.game = true;
        if (seed != woundSeed) {
            woundSeed = seed;
            WOUNDS.clear();
        }
        UNNAMED.clear();
        scare = 0;
        if (hurtAt.length < n) hurtAt = new double[n];
        // injuries never change when anyone goes out, so the game takes just as long
        for (int i = 0; i < n; i++) hurtAt[i] = game != 3 && luck(i, 810) < 0.55 ? 0.08 + luck(i, 811) * 0.7 : 2;
        Scene3D.daylight = !Scenery.space(game) && game < ArenaTricks.BOSS; // bosses keep their own skies
        switch (game) {
            case 0 -> ArenaShows.carousel();
            case 1 -> ArenaShows.conveyor();
            case 2 -> ArenaShows.drums();
            case 3 -> ArenaShows.race();
            case 5 -> ArenaShows.spotlight();
            case 6 -> ArenaShows.rockets();
            case 7 -> Lava.draw();
            case 8 -> ArenaTricks.claw();
            case 9 -> ArenaTricks.lottery();
            case 15 -> ArenaTricks.plinko();
            case 22 -> ArenaTricks.climb();
            case 23 -> ArenaTricks.cards();
            case 50, 51, 52 -> ArenaTricks.boss(game - ArenaTricks.BOSS);
            default -> ArenaSurvival.survival();
        }
        // anyone injured whose name isn't showing gets it now, so the warning sign is always there
        UNNAMED.forEach((i, at) -> {
            if (n <= 14 || p - hurtAt[i] < 0.07) s.warning(names.get(i), at[0], at[1], at[2], Ui.TEXT);
        });
        s.flush();
        s.names();
        if (all.size() > n) {
            String text = n + " finalists of " + all.size();
            g.drawString(Minecraft.getInstance().font, text, x + w - 6 - Minecraft.getInstance().font.width(text),
                    y + 5, Ui.DIM);
        }
    }

    /** With a huge crowd only some are shown. The winner was already picked from everybody. */
    static void cast(List<String> all, int winnerAt) {
        int cap = CAPS[game];
        if (all.size() <= cap) {
            names = all;
            winner = winnerAt;
        } else {
            Random r = new Random(seed);
            List<String> others = new ArrayList<>(all);
            String lucky = others.remove(winnerAt);
            Collections.shuffle(others, r);
            List<String> shown = new ArrayList<>(others.subList(0, cap - 1));
            winner = r.nextInt(cap);
            shown.add(winner, lucky);
            names = shown;
        }
        n = names.size();
    }

    // ---------------------------------------------------------------- shared pieces

    static int color(int i) {
        return COLORS[Math.floorMod(i, COLORS.length)];
    }

    static double luck(int i, int salt) {
        return new Random(seed + i * 7919L + salt * 104729L).nextDouble();
    }

    static double ease(double t) {
        t = clamp(t);
        return t * t * (3 - 2 * t);
    }

    static double clamp(double t) {
        return Math.max(0, Math.min(1, t));
    }

    static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** The viewer's own zoom, set with the scroll wheel. */
    static double viewZoom = 1;

    // three sizes of every arena, picked by how many are playing before anything is built
    static final String[] SIZES = {"MEDIUM", "LARGE", "HUGE"};
    private static final double[] WIDER = {1, 1.24, 1.5}, DEEPER = {1, 1.17, 1.34};

    static int tier(int players) {
        return players >= 50 ? 2 : players >= 30 ? 1 : 0;
    }

    static double wider(int players) {
        return WIDER[tier(players)];
    }

    static double deeper(int players) {
        return DEEPER[tier(players)];
    }

    /** Things to run round in the bigger arenas, as {x, z, radius}. A medium floor is left clear. */
    static double[][] cover(int players) {
        double wx = 150 * wider(players), dz = 70 * deeper(players);
        return switch (tier(players)) {
            case 0 -> new double[0][];
            case 1 -> new double[][]{{-wx * 0.7, -dz * 0.1, 13}, {wx * 0.7, dz * 0.25, 13}};
            default -> new double[][]{{-wx * 0.74, -dz * 0.45, 13}, {wx * 0.74, -dz * 0.4, 13},
                    {-wx * 0.45, dz * 0.4, 13}, {wx * 0.48, dz * 0.45, 13}, {0, -dz * 0.62, 15}};
        };
    }

    static void scrollZoom(double notches) {
        viewZoom = Math.max(0.35, Math.min(2.2, viewZoom * Math.pow(1.12, notches)));
    }

    /** Sets a steady view: no shaking or zooming. Once somebody has won it slides across to them. */
    static void camera(double yaw, double pitch, double zoom, double lx, double ly, double lz,
                               double wx, double wy, double wz) {
        double t = ease(done);
        s.camera(0, pitch, // it stays facing forwards: no swinging round
                zoom * 0.86 * viewZoom, // only your scroll wheel zooms
                lerp(lx, wx, t), lerp(ly, wy + 13, t), lerp(lz, wz, t));
    }

    static Scene3D.Pose at(double px, double py, double pz, double yaw, double size) {
        return new Scene3D.Pose().move(px, py, pz).turnY(yaw).scale(size, size, size);
    }

    /** How big people are next to their surroundings. */
    static final double PEOPLE = 0.54;

    static void figure(int i, Scene3D.Pose pose, double walk, double raise) {
        pose.scale(PEOPLE, PEOPLE, PEOPLE);
        s.player(names.get(i), pose, walk, raise, lostArm(i));
        if (!hurt(i)) return;
        UNNAMED.put(i, pose.at(0, 39, 0));
        if (Settings.blood) bleed(i, pose);
    }

    static java.util.Map<Integer, double[]> wounds() {
        return WOUNDS;
    }

    static boolean hurt(int i) {
        return p >= hurtAt[i];
    }

    /** Which arm is gone: -1 or 1, or 0 for neither. With Blood off nobody loses one. */
    static int lostArm(int i) {
        return Settings.blood && hurt(i) ? luck(i, 812) < 0.5 ? -1 : 1 : 0;
    }

    /** Blood pumping out of the stump and splashing about, with a big spray the moment it happens. */
    private static void bleed(int i, Scene3D.Pose pose) {
        int side = lostArm(i);
        double[] from = pose.at(side * 6, 20, 0), out = pose.at(side * 16, 20, 0), feet = pose.at(0, 0, 0);
        if (!WOUNDS.containsKey(i)) {
            WOUNDS.put(i, new double[]{from[0], from[1], from[2], feet[1], System.currentTimeMillis()});
            splat(5000 + i, from[0], from[1], from[2]);
        }
        double age = (System.currentTimeMillis() - WOUNDS.get(i)[4]) / 1000.0;
        int drops = age < 1.2 ? 26 : 8;
        for (int k = 0; k < drops; k++) {
            double q = (now / 550.0 + k / (double) drops + i * 0.37) % 1;
            double reach = (0.5 + luck(i * 31 + k, 813) * 1.6) * (age < 1.2 ? 2.2 : 1);
            double px = from[0] + (out[0] - from[0]) * q * reach + (luck(i * 31 + k, 814) - 0.5) * 14 * q;
            double pz = from[2] + (out[2] - from[2]) * q * reach + (luck(i * 31 + k, 815) - 0.5) * 14 * q;
            double py = from[1] + q * (14 + luck(i * 31 + k, 816) * 18) - q * q * 48;
            double big = 2.6 - q * 1.2;
            s.box(px, Math.max(feet[1] + 0.5, py), pz, big, big, big, k % 3 == 0 ? 0xFF700000 : 0xFFC00000);
        }
    }

    /** A player standing at a spot; the winner jumps for joy once the game is over. */
    static void stand(int i, double px, double py, double pz, double yaw, double size, double walk) {
        boolean cheering = done > 0 && i == winner;
        if (cheering) { // big jumps, spinning round on every other one
            double hop = now / 380.0;
            py += Math.abs(Math.sin(hop * Math.PI)) * 9;
            if ((long) hop % 2 == 1) yaw += (hop % 1) * TAU;
            figure(i, at(px, py, pz, yaw, size), 0, 2.8);
            return;
        }
        double dx = px - scareX, dz = pz - scareZ, away = Math.hypot(dx, dz);
        double fright = away > 1 && away < 90 ? scare * (1 - away / 90) : 0;
        double raise = 0;
        if (fright > 0.05) { // somebody went out close by: leap back with their arms up
            px += dx / away * fright * 16;
            pz += dz / away * fright * 10;
            py += Math.sin(Math.min(1, fright) * Math.PI) * 9;
            yaw = Math.atan2(-dx, -dz);
            raise = fright * 2.4;
        }
        if (walk != 0 && done == 0 && n <= 24 && py < 2) dust(i, px, py, pz, yaw, size);
        figure(i, at(px, py, pz, yaw, size), walk, raise);
    }

    // where the last blow landed and how fresh it is, set by the game that wants people to jump
    static double scareX, scareZ, scare;

    private static void dust(int i, double px, double py, double pz, double yaw, double size) {
        for (int k = 0; k < 2; k++) {
            double q = (now / 320.0 + k * 0.5 + i * 0.31) % 1;
            double back = (5 + q * 13) * size, side = (k * 2 - 1) * 3 * size;
            double big = (1 - q) * 3.4 * size;
            s.box(px - Math.sin(yaw) * back + Math.cos(yaw) * side, py + 1 + q * 5 * size,
                    pz - Math.cos(yaw) * back - Math.sin(yaw) * side, big, big, big,
                    (int) ((1 - q) * 170) << 24 | 0xD8CCB4);
        }
    }

    static void tag(int i, double px, double py, double pz, boolean always) {
        UNNAMED.remove(i);
        int color = i == winner && done > 0 ? 0xFFFFD700 : Ui.TEXT;
        // the sign shows while the injury is fresh, so a crowd is not buried under them
        if (hurt(i) && (n <= 14 || p - hurtAt[i] < 0.07)) s.warning(names.get(i), px, py, pz, color);
        else if (always || n <= 14 || i == winner && done > 0) s.label(names.get(i), px, py, pz, color);
    }

    static double swing(int i) {
        return Math.sin(now / 130.0 + i) * 0.7;
    }

    static void splat(int key, double px, double py, double pz) {
        double[] at = s.project(px, py, pz);
        Games.splat(key, (int) at[0] - x, (int) at[1] - y);
    }

    static void floor(double halfW, double halfD, int top, int side) {
        s.blockNow(new Scene3D.Pose(), -halfW, -10, -halfD, halfW, 0, halfD, side);
        s.blockNow(new Scene3D.Pose(), -halfW + 3, 0, -halfD + 3, halfW - 3, 0.5, halfD - 3, top);
    }

    // crowd layout: rows on the floor
    static int cols() {
        return Math.max(1, Math.min(n, (int) Math.ceil(Math.sqrt(n * 3.0))));
    }

    static double homeX(int i) {
        int cols = cols(), rows = (n + cols - 1) / cols, row = i / cols;
        int inRow = row == rows - 1 ? n - row * cols : cols;
        // nobody lines up perfectly: each stands a bit off their place
        double space = Math.min(44, 270.0 / cols);
        return (i % cols - (inRow - 1) / 2.0) * space + (luck(i, 850) - 0.5) * space * 0.35;
    }

    static double homeZ(int i) {
        int cols = cols(), rows = (n + cols - 1) / cols;
        double space = Math.min(48, 120.0 / rows);
        return (i / cols - (rows - 1) / 2.0) * space + (luck(i, 851) - 0.5) * space * 0.45;
    }

    static double bodySize() {
        return Math.max(0.55, Math.min(1.1, Math.min(44, 270.0 / cols()) / 30));
    }

    static void balls(double px, double py, double pz, double spread, int count, int a, int b, int salt) {
        for (int i = 0; i < count; i++) { // an explosion or a splash made of little cubes
            double angle = luck(i, salt) * TAU, far = (0.3 + luck(i, salt + 1) * 0.7) * spread;
            double size = 2 + luck(i, salt + 2) * 5;
            s.box(px + Math.cos(angle) * far, py + (luck(i, salt + 3) - 0.3) * spread,
                    pz + Math.sin(angle) * far * 0.6, size, size, size, i % 2 == 0 ? a : b);
        }
    }

    static List<Integer> losers() {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) if (i != winner) order.add(i);
        Collections.shuffle(order, new Random(seed));
        return order;
    }

}
