package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.*;

/** The 24 games in 3D. The winner is already chosen; these only show it. */
final class Arena {
    // in the same order as Games.NAMES: how long each game lasts, and how many it shows at once
    static final int[] SECONDS = {20, 22, 20, 35, 35, 24, 30, 35, 28, 26, 35, 35,
            32, 32, 40, 24, 38, 36, 34, 36, 34, 30, 38, 26};
    static final int[] CAPS = {32, 48, 48, 14, 48, 48, 12, 30, 36, 48, 36, 36,
            24, 36, 36, 12, 30, 36, 36, 36, 36, 36, 12, 24};
    static final int[] COLORS = {0xFF8B5CF6, 0xFFEF4444, 0xFFF59E0B, 0xFF10B981,
            0xFF3B82F6, 0xFFEC4899, 0xFF14B8A6, 0xFFF97316};
    static final double TAU = Math.PI * 2;

    static GuiGraphics g;
    static Scene3D s;
    static int x, y, w, h, n, winner, game;
    static long seed, now;
    static double p, done; // done runs 0 to 1 just after the winner is shown
    static List<String> names;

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
        cast(all, winnerAt);
        s = new Scene3D(g, x + w / 2.0, y + h * 0.58);
        switch (game) {
            case 0 -> ArenaShows.carousel();
            case 1 -> ArenaShows.conveyor();
            case 2 -> ArenaShows.drums();
            case 3 -> ArenaShows.race();
            case 5 -> ArenaShows.spotlight();
            case 6 -> ArenaShows.rockets();
            case 7 -> ArenaTricks.lava();
            case 8 -> ArenaTricks.claw();
            case 9 -> ArenaTricks.lottery();
            case 15 -> ArenaTricks.plinko();
            case 22 -> ArenaTricks.climb();
            case 23 -> ArenaTricks.cards();
            default -> ArenaSurvival.survival();
        }
        s.flush();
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

    /** Sets the view; once somebody has won it closes in on them. */
    static void camera(double yaw, double pitch, double zoom, double lx, double ly, double lz,
                               double wx, double wy, double wz) {
        double t = ease(done);
        s.camera(lerp(yaw, yaw * 0.3, t), lerp(pitch, 0.25, t), lerp(zoom, Math.max(zoom, 1.9), t),
                lerp(lx, wx, t), lerp(ly, wy + 5, t), lerp(lz, wz, t));
    }

    static Scene3D.Pose at(double px, double py, double pz, double yaw, double size) {
        return new Scene3D.Pose().move(px, py, pz).turnY(yaw).scale(size, size, size);
    }

    static void figure(int i, Scene3D.Pose pose, double walk, double raise) {
        s.player(names.get(i), pose, walk, raise);
    }

    /** A player standing at a spot; the winner jumps for joy once the game is over. */
    static void stand(int i, double px, double py, double pz, double yaw, double size, double walk) {
        boolean cheering = done > 0 && i == winner;
        if (cheering) py += Math.abs(Math.sin(now / 160.0)) * 9;
        figure(i, at(px, py, pz, yaw, size), cheering ? 0 : walk, cheering ? 2.8 : 0);
    }

    static void tag(int i, double px, double py, double pz, boolean always) {
        if (always || n <= 14 || i == winner && done > 0) {
            s.label(names.get(i), px, py, pz, i == winner && done > 0 ? 0xFFFFD700 : Ui.TEXT);
        }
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
        return (i % cols - (inRow - 1) / 2.0) * Math.min(44, 270.0 / cols);
    }

    static double homeZ(int i) {
        int cols = cols(), rows = (n + cols - 1) / cols;
        return (i / cols - (rows - 1) / 2.0) * Math.min(48, 120.0 / rows);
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
