package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import static me.donutprofit.Arena.*;

/** Wheel, Case, Slots, Race, Spotlight and Rockets. */
final class ArenaShows {
    private static final double TAU = Math.PI * 2;
    private static final int GOLD = 0xFFFFD23F, GOLD_DARK = 0xFFB8860B;

    // ---------------------------------------------------------------- effects drawn flat on the screen

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    private static int mix(int a, int b, double t) {
        t = clamp(t);
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int from = a >>> shift & 255, to = b >>> shift & 255;
            out |= (int) (from + (to - from) * t) << shift;
        }
        return out;
    }

    private static int alpha(int color, double a) {
        return (int) (clamp(a) * 255) << 24 | color & 0xFFFFFF;
    }

    private static void turned(double cx, double cy, double angle, int from, int to, int half, int color) {
        g.pose().pushMatrix();
        g.pose().translate((float) cx, (float) cy);
        g.pose().rotate((float) angle);
        g.fill(-half, from, half, to, color);
        g.pose().popMatrix();
    }

    /** Slowly turning rays behind the winner. Draw before the scene. */
    private static void sunburst(int color) {
        if (done <= 0) return;
        double cx = x + w / 2.0, cy = y + h * 0.4;
        for (int i = 0; i < 14; i++) {
            double a = i * TAU / 14 + now % 11310 / 1800.0; // small, as it is turned into a float
            turned(cx, cy, a, 6, (int) (190 * ease(done)), 4, alpha(color, 0.13));
            turned(cx, cy, a, 14, (int) (150 * ease(done)), 10, alpha(color, 0.07));
        }
    }

    private static void confetti(int count) {
        if (done <= 0) return;
        for (int i = 0; i < count; i++) {
            double fall = now / (9.0 + i % 7 * 2) + i * 47;
            int px = x + (int) (i * 83 % w + Math.sin(now / 300.0 + i) * 5);
            int py = y + (int) (fall % h);
            int tall = 2 + (int) (Math.abs(Math.sin(now / 120.0 + i)) * 3);
            g.fill(px, py, px + 2, py + tall, i % 3 == 0 ? GOLD : color(i));
        }
    }

    private static void firework(int cx, int cy, double t, int color) {
        if (t <= 0 || t >= 1) return;
        for (int i = 0; i < 18; i++) {
            double a = i * TAU / 18, far = 26 * Math.sqrt(t);
            for (int k = 0; k < 3; k++) {
                double r = far * (1 - k * 0.16);
                int px = cx + (int) (Math.cos(a) * r), py = cy + (int) (Math.sin(a) * r + t * t * 14);
                g.fill(px, py, px + 2, py + 2, alpha(color, (1 - t) * (1 - k * 0.3)));
            }
        }
    }

    private static void fireworks() {
        if (done <= 0) return;
        for (int i = 0; i < 4; i++) {
            double t = (now / 1100.0 + i * 0.27) % 1;
            firework(x + (i % 2 == 0 ? 34 + i * 16 : w - 34 - i * 14), y + 30 + i * 11, t, color(i + 1));
        }
    }

    /** Darkened edges pull the eye to the middle. */
    private static void vignette() {
        g.fillGradient(x, y, x + w, y + 22, 0x90000000, 0x00000000);
        g.fillGradient(x, y + h - 22, x + w, y + h, 0x00000000, 0x90000000);
        for (int i = 0; i < 5; i++) {
            g.fill(x + i * 4, y, x + i * 4 + 4, y + h, (60 - i * 12) << 24);
            g.fill(x + w - i * 4 - 4, y, x + w - i * 4, y + h, (60 - i * 12) << 24);
        }
    }

    private static void plate(String text, int cy, int color) {
        int half = font().width(text) / 2 + 7, cx = x + w / 2;
        g.fill(cx - half - 1, y + cy - 1, cx + half + 1, y + cy + 12, color);
        g.fillGradient(cx - half, y + cy, cx + half, y + cy + 11, 0xF0201830, 0xF00C0814);
        g.drawCenteredString(font(), text, cx, y + cy + 2, Ui.TEXT);
    }

    /** A cheap soft shadow: two thin crossed slabs on the floor. */
    private static void shade(double px, double py, double pz, double r) {
        s.blockNow(new Scene3D.Pose(), px - r, py, pz - r * 0.5, px + r, py + 0.3, pz + r * 0.5, 0x40000000);
        s.blockNow(new Scene3D.Pose(), px - r * 0.65, py, pz - r * 0.8, px + r * 0.65, py + 0.4, pz + r * 0.8,
                0x40000000);
    }

    private static void slab(double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        s.blockNow(new Scene3D.Pose(), x0, y0, z0, x1, y1, z1, color);
    }

    private static void dot(double px, double py, double pz, int rw, int rh, int color) {
        double[] at = s.project(px, py, pz);
        int sx = (int) at[0], sy = (int) at[1];
        if (sx < x - 4 || sx > x + w + 4 || sy < y - 4 || sy > y + h + 4) return;
        g.fill(sx, sy, sx + rw, sy + rh, color);
    }

    // ---------------------------------------------------------------- the wheel: a fairground carousel

    static void carousel() {
        double radius = 108, step = TAU / n;
        double turn = (TAU * 6 - winner * step) * (1 - Math.pow(1 - p, 3));
        double tense = ease((p - 0.6) / 0.4); // lean in as it slows

        s.sky(x, y, w, h, 0xFF150A36, 0xFF6B2A6E, 34);
        s.skyline(x, y, w, (int) (h * 0.47), 0xFF241046, 40, true);
        Scenery.around(s, 0, now);
        g.fillGradient(x, y + (int) (h * 0.47), x + w, y + h, 0xFF2A1240, 0xFF0C0616);
        for (int i = 0; i < 26; i++) { // strings of party lights
            double f = i / 25.0;
            int lx = x + (int) (f * w), ly = y + 6 + (int) (Math.sin(f * Math.PI * 3) * Math.sin(f * Math.PI * 3) * 9);
            boolean on = (now / 250 + i) % 3 != 0;
            g.fill(lx - 2, ly - 1, lx + 3, ly + 4, alpha(color(i), on ? 0.35 : 0.1));
            g.fill(lx, ly, lx + 1, ly + 2, on ? 0xFFFFF6C0 : color(i));
        }
        sunburst(GOLD);
        camera(Math.sin(p * Math.PI * 2) * 0.22 * (1 - tense), 0.55 - tense * 0.12, 0.9 + tense * 0.18,
                0, 8 + tense * 6, 10 + tense * 35, 0, 14, radius);

        s.drumNow(0, 0, 0, radius + 18, 7.5, 0xFF5B2A86, GOLD_DARK);
        s.discNow(0, 0.6, 0, radius * 0.45, GOLD_DARK);
        slab(-radius * 0.22, 0.6, -radius * 0.22, radius * 0.22, 1.2, radius * 0.22, 0xFF7A35A8);
        for (int i = 0; i < 16; i++) { // painted spokes that turn with it
            double a = turn + i * TAU / 16;
            for (int k = 0; k < 3; k++) {
                double r = radius * (0.52 + k * 0.11);
                slab(Math.sin(a) * r - 2.5, 0.5, Math.cos(a) * r - 2.5, Math.sin(a) * r + 2.5, 1.6,
                        Math.cos(a) * r + 2.5, i % 2 == 0 ? 0xFFFF9AD5 : GOLD);
            }
        }
        for (int i = 0; i < 24; i++) { // bulbs round the rim
            double a = i * TAU / 24;
            boolean on = (now / 160 + i) % 3 == 0;
            s.box(Math.sin(a) * (radius + 17), 1.5, Math.cos(a) * (radius + 17), 4, 4, 4,
                    on ? 0xFFFFF6C0 : 0xFF8A5A14);
        }
        for (int k = 0; k < 7; k++) { // striped pole
            s.box(0, 5 + k * 8, 0, 12, 8, 12, (k + (int) (now / 220)) % 2 == 0 ? 0xFFEF4444 : 0xFFFFF1D0);
        }
        for (int k = 0; k < 4; k++) {
            double wide = 58 - k * 14;
            s.box(0, 61 + k * 6, 0, wide, 6, wide * 0.8, k % 2 == 0 ? 0xFFEF4444 : 0xFFFFF1D0);
        }
        s.box(0, 87, 0, 7, 7, 7, GOLD);
        s.glow(0, 87, 0, 22, GOLD, 0.8);

        double size = Math.min(1.1, 16.0 / n + 0.5);
        int front = 0;
        double best = -2;
        double[] px = new double[n], pz = new double[n];
        for (int i = 0; i < n; i++) {
            double a = turn + i * step;
            px[i] = Math.sin(a) * radius;
            pz[i] = Math.cos(a) * radius;
            if (Math.cos(a) > best) {
                best = Math.cos(a);
                front = i;
            }
        }
        double pad = Math.min(18 * size, TAU * radius / Math.max(n, 12) - 3);
        for (int i = 0; i < n; i++) {
            shade(px[i], 4.5, pz[i], 8 * size);
            s.block(new Scene3D.Pose().move(px[i], 0, pz[i]), -pad / 2, 0, -pad / 2, pad / 2, i == front ? 7 : 4,
                    pad / 2, i == front ? 0xFFFFF3A0 : color(i));
            stand(i, px[i], i == front ? 7 : 4, pz[i], Math.sin(turn + i * step) * 0.5, size, 0);
            tag(i, px[i], 38 * Arena.PEOPLE * size + 8, pz[i], false);
        }
        double bob = Math.sin(now / 150.0) * 3;
        for (int k = 0; k < 4; k++) { // the big arrow over the front
            s.box(0, 49 * size + 10 + k * 4 + bob, radius, 4 + k * 5, 4, 5, k % 2 == 0 ? GOLD : 0xFFFFE680);
        }
        s.box(0, 49 * size + 30 + bob, radius, 7, 12, 5, GOLD);
        s.glow(0, 22, radius - 4, 30, GOLD, 0.35 + tense * 0.4);
        Games.click(Math.floorMod((int) Math.round(turn / step), 1000));
        s.flush();
        vignette();
        if (done <= 0) plate(names.get(front), 4, color(front));
        fireworks();
        confetti(50);
    }

    // ---------------------------------------------------------------- the case: a vault conveyor

    static void conveyor() {
        int target = n * (70 / n + 1) + winner;
        double at = target * (1 - Math.pow(1 - p, 3));
        double tense = ease((p - 0.65) / 0.35);
        int under = (int) Math.floor(at + 0.5);
        int shining = color(under % n);

        s.sky(x, y, w, h, 0xFF101018, 0xFF2A2338, 0);
        Scenery.around(s, 1, now);
        for (int i = 0; i < 9; i++) { // vault wall
            int wx = x + i * 40 - (int) ((at * 9) % 40);
            g.fillGradient(wx + 2, y + 2, wx + 38, y + 84, 0xFF2C2A3C, 0xFF191824);
            for (int k = 0; k < 4; k++) {
                g.fill(wx + 5 + (k % 2) * 29, y + 6 + (k / 2) * 72, wx + 7 + (k % 2) * 29, y + 8 + (k / 2) * 72,
                        0xFF6A6680);
            }
            g.fill(wx + 19, y + 10, wx + 21, y + 74, alpha(color(i), 0.18 + 0.12 * Math.sin(now / 300.0 + i)));
        }
        g.fillGradient(x, y + 84, x + w, y + h, 0xFF16131F, 0xFF07060B);
        for (int i = -1; i <= 1; i++) { // lamps and their light
            turned(x + w / 2.0 + i * 104, y - 4, -i * 0.16 + Math.sin(now / 900.0 + i) * 0.06, 0, 112, 9, 0x10FFF0C0);
            turned(x + w / 2.0 + i * 104, y - 4, -i * 0.16 + Math.sin(now / 900.0 + i) * 0.06, 0, 112, 4, 0x14FFF0C0);
        }
        sunburst(color(winner));
        camera(-0.32 * (1 - p), 0.4 - tense * 0.08, 1.05 + tense * 0.22, 0, 20 + tense * 6, 0, 0, 30, 0);

        slab(-240, -20, -30, 240, -6, 30, 0xFF1C1E25);
        slab(-240, -6, -27, 240, 0, 27, 0xFF33363F);
        double slide = (at * 58) % 22;
        for (double bx = -230 - slide; bx < 230; bx += 22) slab(bx, 0, -22, bx + 7, 0.8, 22, 0xFF565B68);
        for (int side = -1; side <= 1; side += 2) {
            double z = side * 27;
            slab(-240, 0, z - 3, 240, 5, z + 3, 0xFF8D93A5);
            for (int k = -8; k < 8; k++) {
                boolean lit = Math.floorMod(k + (int) (now / 120), 4) == 0;
                slab(k * 30, 5, z - 1.5, k * 30 + 5, 7, z + 1.5, lit ? GOLD : 0xFF5A4A1A);
            }
        }
        for (int k = (int) at - 4; k <= (int) at + 4; k++) {
            if (k < 0) continue;
            int i = k % n;
            double px = (k - at) * 58;
            boolean mine = k == under;
            double lift = mine ? 5 : 0;
            shade(px, 0.9, 0, 24);
            s.box(px, 9 + lift, 0, 40, 16, 32, 0xFF2B2E3A);
            s.box(px, 9 + lift, 0.5, 42, 5, 33, color(i));
            s.box(px - 17, 9 + lift, 1, 4, 17, 33, GOLD_DARK);
            s.box(px + 17, 9 + lift, 1, 4, 17, 33, GOLD_DARK);
            s.box(px, 9 + lift, 17, 8, 8, 2, mine ? 0xFFFFF6C0 : GOLD);
            if (done > 0 && k != target) continue;
            stand(i, px, 17 + lift, 0, 0, mine ? 1.2 : 0.95, 0);
            tag(i, px, mine ? 53 : 41, 0, mine);
        }
        s.glow(0, 30, -10, 46, shining, 0.6 + tense * 0.4);
        double bob = Math.sin(now / 150.0) * 2.5;
        for (int k = 0; k < 3; k++) s.box(0, 73 + k * 4 + bob, 0, 4 + k * 6, 4, 6, GOLD);
        for (int side = -1; side <= 1; side += 2) { // the golden frame that picks
            s.box(side * 31, 30, 24, 4, 62, 4, GOLD);
            s.box(side * 26, 61, 24, 14, 4, 4, GOLD);
            s.box(side * 26, 1, 27, 14, 4, 4, GOLD);
        }
        if (done > 0) { // the crate bursts open
            double t = ease(done);
            s.block(new Scene3D.Pose().move(46 * t, 24 + 50 * t, -14).turnZ(-t * 2.2), -21, -3, -16, 21, 3, 16,
                    color(winner));
            for (int i = 0; i < 26; i++) {
                double life = (now / 900.0 + luck(i, 40)) % 1, a = luck(i, 41) * TAU;
                s.box(Math.cos(a) * life * 55, 20 + Math.sin(life * 2.6) * (35 + luck(i, 42) * 40),
                        Math.sin(a) * life * 30, 4, 4, 2, i % 3 == 0 ? color(i) : GOLD);
            }
        }
        Games.click(under);
        s.flush();
        vignette();
        if (done <= 0) plate(names.get(under % n), 4, shining);
        if (done > 0 && done < 0.5) g.fill(x, y, x + w, y + h, alpha(0xFFFFFF, 0.7 - done * 1.4));
        confetti(60);
    }

    // ---------------------------------------------------------------- slots: a casino machine

    static void drums() {
        boolean all = p >= 1;
        s.sky(x, y, w, h, 0xFF3A0A22, 0xFF12040C, 0);
        for (int i = 0; i < 18; i++) {
            int cx = x + i * 20;
            g.fillGradient(cx, y, cx + 10, y + h, 0x30FF4060, 0x08000000); // velvet curtain
        }
        sunburst(GOLD);
        camera(0.16 * Math.sin(p * 5), 0.12, 1.0, 0, 38, 0, 0, 30, 46);

        slab(-166, -34, -52, 166, 106, -40, 0xFF8E1230); // cabinet
        slab(-158, -28, -40, 158, 100, -37, 0xFF4A0A1C);
        slab(-166, 100, -52, 166, 112, -20, GOLD_DARK);
        slab(-166, -44, -52, 166, -28, 40, GOLD_DARK);
        slab(-166, -30, 40, 166, -28, 42, 0xFFFFE680);

        int stopped = 0;
        int shown = -1;
        for (int r = 0; r < 3; r++) {
            double px = (r - 1) * 100, q = Math.min(1, p / (0.6 + r * 0.2));
            int target = n * (32 / n + 1 + r) + winner;
            double ride = target * (1 - Math.pow(1 - q, 3));
            if (q >= 1) ride += Math.sin(Math.min(1, (p - (0.6 + r * 0.2)) * 14) * Math.PI) * 0.12; // thunk
            else stopped--;
            stopped++;
            slab(px - 43, -26, -37, px + 43, 96, -34, q >= 1 ? GOLD : 0xFF8A8FA0); // reel window
            slab(px - 39, -23, -34, px + 39, 93, -33, 0xFFF2EDE0);
            slab(px - 39, 10, -33, px + 39, 60, -32.5, q >= 1 ? 0xFFFFE890 : 0xFFE4DAC4);
            for (int side = -1; side <= 1; side += 2) {
                slab(px + side * 45 - 4, -28, -36, px + side * 45 + 4, 100, -14, GOLD);
            }
            for (int k = (int) ride - 2; k <= (int) ride + 2; k++) {
                double a = (k - ride) * TAU / 6.4;
                if (Math.cos(a) < 0.12) continue;
                int i = Math.floorMod(k, n);
                double py = 21 + Math.sin(a) * 48, pz = Math.cos(a) * 46;
                boolean middle = Math.abs(a) < 0.5;
                s.box(px, py - 3, pz - 4, 58, 5, 20, color(i));
                s.box(px, py - 3, pz + 6.5, 58, 2, 1, 0xFFFFFFFF);
                boolean cheer = done > 0 && i == winner && k == target;
                figure(i, at(px, py, pz, q < 1 ? 0 : Math.sin(now / 300.0 + r) * 0.2, middle ? 1.02 : 0.8), 0,
                        cheer ? 2.8 : 0);
                if (middle) tag(i, px, py - 12, pz + 22, true);
                if (middle && r == 2) shown = i;
            }
            if (q < 1) { // speed streaks
                for (int k = 0; k < 7; k++) {
                    double sy = 95 - (now / 3.0 + k * 37 + r * 53) % 118;
                    s.box(px - 33 + (k * 29 % 66), sy, 20, 1.5, 16, 1, 0x90FFFFFF);
                }
            } else {
                s.glow(px, 36, 30, 34, GOLD, done > 0 ? 0.9 : 0.35);
            }
            if (r == 2) Games.click((int) ride);
        }
        double pull = p < 0.08 ? Math.sin(p / 0.08 * Math.PI) : 0; // the lever
        s.box(162, 30 - pull * 14, -6 + pull * 10, 6, 44 - pull * 24, 6, 0xFFC9CEDA);
        s.ball(162, 58 - pull * 52, -6 + pull * 20, 9, 0xFFEF4444);
        s.flush();
        for (int i = 0; i < 24; i++) { // marquee bulbs
            int bx = x + 8 + i * 14;
            boolean on = done > 0 ? (now / 110 + i) % 2 == 0 : (now / 180 + i) % 4 == 0;
            g.fill(bx - 2, y + 2, bx + 4, y + 8, on ? 0x50FFE080 : 0x00000000);
            g.fill(bx, y + 4, bx + 2, y + 6, on ? 0xFFFFF6C0 : 0xFF7A5A20);
        }
        vignette();
        if (done <= 0) {
            plate(all ? "JACKPOT!" : "REELS LOCKED " + stopped + "/3", 12, stopped == 2 && (now / 200) % 2 == 0
                    ? 0xFFFF5555 : GOLD);
        } else {
            plate("JACKPOT!", 12, (now / 200) % 2 == 0 ? GOLD : 0xFFFF5555);
            for (int i = 0; i < 44; i++) { // coin shower
                int px = x + 6 + (int) (i * 79 % (w - 12));
                int py = y + (int) ((now / (6.0 + i % 5) + i * 61) % h);
                int wide = 1 + (int) (Math.abs(Math.sin(now / 90.0 + i)) * 2);
                g.fill(px - wide, py - 2, px + wide, py + 3, GOLD);
                g.fill(px - wide + 1, py - 1, px + wide - 1, py + 2, 0xFFFFF6C0);
            }
        }
    }

    // ---------------------------------------------------------------- race: a stadium

    static void race() {
        double length = 1100;
        double[] d = new double[n];
        int leader = 0;
        for (int i = 0; i < n; i++) {
            double base = i == winner ? Math.pow(p, 1.12) : (0.55 + luck(i, 3) * 0.4) * Math.pow(p, 0.9);
            d[i] = clamp(base + Math.sin(p * 30 + luck(i, 4) * 6) * 0.03 * Math.sin(p * Math.PI)) * length;
            if (d[i] > d[leader]) leader = i;
        }
        double gap = Math.min(26, 150.0 / n), half = n * gap / 2 + 8;
        double close = ease((p - 0.82) / 0.18);
        double look = d[leader] - 60 + close * 30;

        s.sky(x, y, w, h, 0xFF2454A8, 0xFFFFB060, 0);
        s.skyline(x, y, w, (int) (h * 0.4), 0xFF3B3A6A, 26, false);
        g.fillGradient(x, y + (int) (h * 0.4), x + w, y + h, 0xFF2F8A3A, 0xFF155020);
        sunburst(0xFFFFF0A0);
        camera(-0.52 + Math.sin(p * 7) * 0.1, 0.46, 0.96 + close * 0.16, look, 12, 0,
                d[winner], 0, (winner - (n - 1) / 2.0) * gap);

        double from = Math.floor((look - 300) / 80) * 80;
        for (double gx = from; gx < look + 320; gx += 80) { // mown grass
            slab(gx, -12, -half - 24, gx + 40, -6, half + 60, 0xFF379447);
            slab(gx + 40, -12, -half - 24, gx + 80, -6, half + 60, 0xFF2C7F3A);
        }
        for (int tier = 2; tier >= 0; tier--) { // grandstand with a crowd
            double z = -half - 26 - tier * 14, top = 12 + tier * 13;
            slab(look - 300, -6, z - 14, look + 320, top, z, tier % 2 == 0 ? 0xFF5B6180 : 0xFF474C68);
            for (double cx = Math.floor((look - 250) / 11) * 11; cx < look + 260; cx += 11) {
                int who = (int) (cx / 11) * 7 + tier * 3;
                double hop = Math.max(0, Math.sin(now / (done > 0 ? 90.0 : 200.0) + who)) * (p > 0.8 ? 5 : 2);
                dot(cx, top + 8 + hop, z - 5, 4, 5, color(who));
                dot(cx, top + 12 + hop, z - 5, 3, 3, 0xFFE8B890);
            }
        }
        slab(from, -10, -half - 3, look + 320, 0, half + 3, 0xFFF0F0F0);
        for (int i = 0; i < n; i++) {
            double pz = (i - (n - 1) / 2.0) * gap;
            slab(from, 0, pz - gap / 2 + 0.6, look + 320, 0.4, pz + gap / 2 - 0.6, i % 2 == 0 ? 0xFFC65A34 : 0xFFB04C2B);
        }
        for (double mark = Math.ceil(from / 220) * 220; mark < look + 320; mark += 220) {
            slab(mark, 0.4, -half, mark + 3, 0.8, half, 0xA0FFFFFF);
        }
        for (int row = 0; row < 10; row++) { // finish line
            for (int col = 0; col < 2; col++) {
                double z0 = -half + row * half / 5;
                slab(length + col * 9, 0.4, z0, length + col * 9 + 9, 1.4, z0 + half / 5,
                        (row + col) % 2 == 0 ? 0xFFFFFFFF : 0xFF111111);
            }
        }
        for (int side = -1; side <= (done > 0 ? -1 : 1); side += 2) { // gate; the near post moves out of the way
            s.box(length + 9, 38, side * (half + 6), 7, 76, 7, GOLD);
            s.ball(length + 9, 80, side * (half + 6), 6, 0xFFEF4444);
        }
        for (int k = 0; k < (done > 0 ? 0 : 14); k++) {
            double z0 = -half - 6 + (k + 0.5) * (half + 6) / 7;
            s.box(length + 9, 70, z0, 4, 12, (half + 6) / 7, k % 2 == 0 ? 0xFFFFFFFF : 0xFFEF4444);
        }
        for (int i = 0; i < n; i++) {
            double pz = (i - (n - 1) / 2.0) * gap;
            double hurdle = d[i] % 220;
            double jump = d[i] > 100 && hurdle < 44 ? Math.sin(hurdle / 44 * Math.PI) * 24 : 0;
            for (double at = 220; at < length - 20; at += 220) {
                if (Math.abs(at + 22 - look) < 300) {
                    s.box(at + 22, 6, pz - gap * 0.3, 3, 12, 2, 0xFFDDDDDD);
                    s.box(at + 22, 6, pz + gap * 0.3, 3, 12, 2, 0xFFDDDDDD);
                    s.box(at + 22, 13, pz, 4, 4, gap - 3, 0xFFEF4444);
                }
            }
            if (d[i] < length * 0.02 + 1) s.box(-14, 3, pz, 8, 6, gap - 4, color(i)); // starting blocks
            shade(d[i], 0.9, pz, 9);
            if (p > 0.01 && p < 1) {
                for (int k = 1; k <= 3; k++) { // dust and a colour streak
                    double puff = (now / 220.0 + k * 0.33 + i * 0.2) % 1;
                    s.box(d[i] - 8 - puff * 30, 2 + puff * 7, pz + Math.sin(k * 7 + i) * 3, 3 + puff * 4,
                            3 + puff * 4, 3, alpha(0xE8C8A0, 0.55 * (1 - puff)));
                }
                s.box(d[i] - 22, 1.5, pz, 24, 1, 3, alpha(color(i), 0.8));
            }
            stand(i, d[i], jump, pz, Math.PI / 2, done > 0 && i == winner ? 1.05 : Math.max(0.85, Math.min(1.05, gap / 18)),
                    p > 0 && p < 1 ? swing(i) * 1.7 : 0);
            s.box(d[i], 35 + jump, pz, 4, 4, 4, color(i));
            if (i == leader && p > 0.01) tag(i, d[i], 33 + jump, pz, true);
            else if (done > 0 && i == winner) tag(i, d[i], 33, pz, true);
        }
        Games.click(leader * 100 + (int) (p * 20));
        s.flush();
        if (done <= 0) { // progress along the top, out of the way of the winner shot
            int bar = w - 100;
            g.fill(x + 48, y + 4, x + 52 + bar, y + 12, 0xB0000000);
            g.fill(x + 50 + bar, y + 2, x + 53 + bar, y + 14, 0xFFFFFFFF);
            for (int i = 0; i < n; i++) {
                int mx = x + 49 + (int) (d[i] / length * bar);
                g.fill(mx, y + 5, mx + 3, y + 11, color(i));
            }
            int mine = x + 49 + (int) (d[leader] / length * bar);
            g.fill(mine - 1, y + 3, mine + 4, y + 5, 0xFFFFFFFF);
        }
        if (done <= 0 && p > 0.01) plate("1st  " + names.get(leader), 16, color(leader));
        if (done > 0 && done < 0.4) g.fill(x, y, x + w, y + h, alpha(0xFFFFFF, 0.6 - done * 1.5));
        fireworks();
        confetti(50);
    }

    // ---------------------------------------------------------------- spotlight: a night club

    static void spotlight() {
        int steps = n * (60 / n + 2), hop = (int) (steps * (1 - Math.pow(1 - p, 2)));
        int lit = p >= 1 ? winner : Math.floorMod(winner - (steps - hop), n);
        double tense = ease((p - 0.65) / 0.35);
        int beat = (int) (now / 400);

        s.sky(x, y, w, h, 0xFF07041A, 0xFF1A0A30, 0);
        for (int i = 0; i < 34; i++) { // equaliser wall
            int tall = 8 + (int) (34 * Math.abs(Math.sin(now / (170.0 + i % 5 * 40) + i * 0.7))
                    * (done > 0 ? 1 : 1 - tense * 0.75));
            g.fillGradient(x + i * 10 + 2, y + 62 - tall, x + i * 10 + 9, y + 62,
                    alpha(color(i + beat), 0.75), alpha(color(i + beat), 0.12));
        }
        for (int i = -1; i <= 1; i += 2) { // sweeping lights
            for (int k = 0; k < 2; k++) {
                double a = i * (0.55 + Math.sin(now / (700.0 + k * 260) + k * 2) * 0.35);
                turned(x + w / 2.0 + i * (150 - k * 50), y - 6, a, 0, 170, 7, alpha(color(beat + k * 3 + i), 0.12));
            }
        }
        sunburst(0xFFFFF3A0);
        camera(Math.sin(p * 6) * 0.32 * (1 - tense * 0.7), 0.6, 1.0 + tense * 0.1, 0, 10, 0,
                homeX(winner), 72, homeZ(winner));
        double size = bodySize();

        slab(-172, -18, -86, 172, -2, 86, 0xFF07060C);
        for (int side = -1; side <= 1; side += 2) {
            slab(-172, -2, side * 84 - 2, 172, 1, side * 84 + 2, color(beat + side));
        }
        int across = n > 24 ? 6 : 10;
        double tile = 330.0 / across;
        for (int i = 0; i < across; i++) {
            for (int j = 0; j < (n > 24 ? 3 : 5); j++) {
                double x0 = -165 + i * tile, z0 = -80 + j * (n > 24 ? 160 / 3.0 : 32);
                double deep = n > 24 ? 160 / 3.0 : 32;
                boolean on = Math.floorMod(i * 3 + j * 5 + beat, 7) == 0;
                slab(x0 + 1, -2, z0 + 1, x0 + tile - 1, 0, z0 + deep - 1,
                        on ? mix(0xFF1B1830, color(i + j), 0.55) : (i + j) % 2 == 0 ? 0xFF1B1830 : 0xFF121020);
            }
        }
        double tx = homeX(lit), tz = homeZ(lit);
        s.discNow(tx, 0.5, tz, 22 * size, 0x90FFF3A0);
        for (int i = 0; i < n; i++) {
            slab(homeX(i) - 11 * size, 0.5, homeZ(i) - 9 * size, homeX(i) + 11 * size, 2, homeZ(i) + 9 * size,
                    i == lit ? 0xFFFFF3A0 : alpha(color(i), 0.75));
        }
        for (int i = 0; i < n; i++) {
            double px = homeX(i), pz = homeZ(i);
            boolean on = i == lit;
            double lift = on ? 5 : 0;
            if (i == winner && done > 0) { // raised up so nobody stands in the way
                lift = 5 + 55 * ease(done);
                s.box(px, lift / 2, pz, 24 * size, lift, 20 * size, GOLD);
                s.box(px, lift - 2, pz + 0.5, 26 * size, 4, 21 * size, 0xFFFFF6C0);
            }
            double dance = on ? 0 : Math.abs(Math.sin(now / 200.0 + i)) * 3 * (1 - tense);
            figure(i, at(px, 2 + lift + dance, pz, Math.sin(now / 300.0 + i) * (on ? 0.1 : 0.4), size * (on ? 1.15 : 1)),
                    on ? 0 : swing(i) * 0.5, on ? 2.6 : (beat + i) % 4 == 0 ? 1.6 : 0);
            tag(i, px, 38 * Arena.PEOPLE * size + 10 + lift, pz, on);
        }
        s.ball(0, 96, -60, 13, 0xFFC8D0E8);
        double[] ball = s.project(0, 96, -60), foot = s.project(tx, 2, tz);
        Games.click(hop);
        s.flush();
        for (int i = 0; i < 12; i++) { // glints on the mirror ball
            double a = i * TAU / 12 + now % 3770 / 600.0;
            turned(ball[0], ball[1], a, 12, 20 + (i % 3) * 7, 1, 0x50FFFFFF);
            g.fill((int) (ball[0] + Math.cos(a * 2) * 7), (int) (ball[1] + Math.sin(a) * 7),
                    (int) (ball[0] + Math.cos(a * 2) * 7) + 2, (int) (ball[1] + Math.sin(a) * 7) + 2, 0xFFFFFFFF);
        }
        double narrow = done > 0 ? 24 : 14 * size + 3;
        int top = y, bottom = (int) foot[1] + 2;
        for (int row = top; row < bottom; row += 3) { // the cone of light
            double f = (row - top) / (double) Math.max(1, bottom - top);
            double cx = lerp(x + w / 2.0, foot[0], f), half = lerp(4, narrow * s.zoom(), f);
            g.fill((int) (cx - half), row, (int) (cx + half), Math.min(bottom, row + 3), done > 0 ? 0x10FFF3A0 : 0x1EFFF3A0);
            if (done <= 0) {
                g.fill((int) (cx - half * 0.55), row, (int) (cx + half * 0.55), Math.min(bottom, row + 3), 0x16FFFFE0);
            }
        }
        g.fill(x + w / 2 - 9, y, x + w / 2 + 9, y + 5, 0xFF55596A);
        vignette();
        if (done <= 0) plate(names.get(lit), 8, color(lit));
        fireworks();
        confetti(60);
    }

    // ---------------------------------------------------------------- rockets: from the pad to space

    static void rockets() {
        double[] alt = new double[n];
        int leader = 0;
        for (int i = 0; i < n; i++) {
            alt[i] = (i == winner ? Math.pow(p, 1.3) : (0.35 + luck(i, 7) * 0.52) * Math.pow(p, 0.8)) * 1400;
            if (alt[i] > alt[leader]) leader = i;
        }
        double high = clamp(alt[leader] / 900);
        double gap = Math.min(52, 290.0 / n), scale = Math.min(1, gap / 34);

        s.sky(x, y, w, h, mix(0xFF2E6FD0, 0xFF02020C, high), mix(0xFFFFC080, 0xFF1A0E3C, high), (int) (high * 55));
        if (high > 0.35) { // a ringed planet and a moon drift down past
            int py = y - 30 + (int) ((high - 0.35) * 150);
            disc(x + 52, py + 8, 17, alpha(0xE0884A, (high - 0.35) * 3));
            disc(x + 47, py + 3, 10, alpha(0xFFB878, (high - 0.35) * 2));
            turned(x + 52, py + 8, 1.25, -28, 28, 1, alpha(0xFFE0B0, (high - 0.35) * 3));
            disc(x + w - 46, py - 8, 11, alpha(0xE8ECF8, (high - 0.35) * 3));
            disc(x + w - 49, py - 11, 3, alpha(0xB8C0D8, (high - 0.35) * 3));
        }
        for (int i = 0; i < 9; i++) { // clouds rushing by
            double cy = (luck(i, 20) * 150 + alt[leader] * (0.35 + luck(i, 21) * 0.3)) % 320 - 40;
            if (alt[leader] > 850 || cy > h) continue;
            int cx = x + (int) (luck(i, 22) * w), yy = y + (int) cy;
            int c = alpha(0xFFFFFF, 0.22 * (1 - high));
            g.fill(cx - 22, yy, cx + 22, yy + 6, c);
            g.fill(cx - 13, yy - 5, cx + 9, yy + 9, c);
        }
        if (p > 0.05 && p < 1) {
            for (int i = 0; i < 26; i++) { // speed lines
                int sx = x + (int) (luck(i, 5) * w), sy = y + (int) ((luck(i, 6) * h + p * (2500 + i * 70)) % h);
                g.fill(sx, sy, sx + 1, sy + 6 + i % 7, 0x40FFFFFF);
            }
        }
        sunburst(GOLD);
        camera(Math.sin(p * 4) * 0.35, 0.16, 1.0, 0, Math.max(26, alt[leader] - 24), 0,
                (winner - (n - 1) / 2.0) * gap, alt[winner], 0);

        if (alt[leader] < 260) { // launch pad and gantries
            slab(-180, -30, -50, 180, -12, 50, 0xFF3C7A3C);
            slab(-165, -12, -34, 165, -4, 34, 0xFF6A6E7A);
            for (int i = 0; i < n; i++) {
                double px = (i - (n - 1) / 2.0) * gap;
                slab(px - gap * 0.4, -4, -20, px + gap * 0.4, -2, 20, 0xFF44474F);
                slab(px - gap * 0.4, -2, 18, px + gap * 0.4, -1, 20, (now / 300 + i) % 2 == 0 ? 0xFFEF4444 : GOLD);
                slab(px - gap * 0.5 - 1.5, -4, -18, px - gap * 0.5 + 1.5, 62, -15, 0xFFB03A30);
                for (int k = 1; k < 6; k++) {
                    slab(px - gap * 0.5, k * 11, -17, px - gap * 0.5 + 8, k * 11 + 1.5, -15, 0xFFB03A30);
                }
            }
        }
        for (int i = 0; i < n; i++) {
            double px = (i - (n - 1) / 2.0) * gap, py = alt[i];
            double boom = 0.72 + luck(i, 14) * 0.24;
            if (i != winner && p > boom) {
                double since = p - boom;
                if (since < 0.07) {
                    double t = since / 0.07;
                    s.glow(px, py + 20, 8, 24 + t * 30, 0xFFFF9020, 1 - t * 0.6);
                    balls(px, py + 20, 0, 10 + t * 46, 18, 0xFFFF9020, 0xFFFFE060, 40 + i);
                    for (int k = 0; k < 6; k++) { // falling bits of hull
                        double a = luck(i * 9 + k, 44) * TAU;
                        s.box(px + Math.cos(a) * t * 40, py + 20 + Math.sin(a) * t * 30 - t * t * 30, 4, 5, 5, 5,
                                k % 2 == 0 ? 0xFFD8DCE6 : color(i));
                    }
                }
                splat(i, px, py + 20, 0);
                continue;
            }
            rocket(px, py, scale, i);
            if (p > 0 && p < 1) {
                double fire = (14 + Math.sin(now / 45.0 + i) * 5) * (i == leader ? 1.35 : 1);
                s.box(px, py - 5 - fire * 0.5, -8, 11 * scale, fire, 9 * scale, 0xFFFF7A10);
                s.box(px, py - 5 - fire * 0.35, -2, 6 * scale, fire * 0.7, 3, 0xFFFFE060);
                s.box(px, py - 5 - fire * 0.2, 0, 3 * scale, fire * 0.4, 2, 0xFFFFFFF0);
                s.glow(px, py - 12, 0, 20 * scale, 0xFFFF9020, 0.7);
                for (int k = 0; k < 7; k++) { // smoke trail
                    double t = (now / 420.0 + k / 7.0 + i * 0.13) % 1;
                    s.box(px + Math.sin(k * 5 + i + t * 4) * 6 * t, py - 18 - t * 75, -12, 5 + t * 12, 5 + t * 12,
                            4, alpha(0xC8CCD8, 0.55 * (1 - t)));
                }
            }
            if (p < 0.07) {
                for (int k = 0; k < 6; k++) { // steam on the pad
                    double t = (now / 500.0 + k / 6.0) % 1, side = k % 2 == 0 ? 1 : -1;
                    s.box(px + side * (6 + t * 20), 1 + t * 8, 10, 6 + t * 10, 5 + t * 8, 6,
                            alpha(0xF0F0F8, 0.6 * (1 - t)));
                }
            }
            stand(i, px, py + 1, 6, 0, Math.max(0.75, scale), 0);
            tag(i, px, py + 33, 6, i == leader);
        }
        Games.click((int) (p * 90));
        s.flush();
        g.fill(x + w - 12, y + 18, x + w - 6, y + h - 12, 0x90000000); // height meter
        int tall = h - 34;
        for (int i = 0; i < n; i++) {
            if (i != winner && p > 0.72 + luck(i, 14) * 0.24) continue;
            int my = y + h - 16 - (int) (alt[i] / 1400 * tall);
            g.fill(x + w - 13, my, x + w - 5, my + 2, color(i));
        }
        vignette();
        g.drawString(font(), (int) alt[leader] * 10 + " m", x + 6, y + 5, Ui.TEXT);
        if (p < 0.07 && p > 0) plate("IGNITION", 14, (now / 150) % 2 == 0 ? 0xFFFF5555 : GOLD);
        else if (done <= 0 && p > 0) plate("Highest  " + names.get(leader), 14, color(leader));
        fireworks();
        confetti(50);
    }

    private static void disc(int cx, int cy, int r, int color) {
        for (int row = -r; row < r; row++) {
            int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - (row + 0.5) * (row + 0.5))));
            g.fill(cx - half, cy + row, cx + half, cy + row + 1, color);
        }
    }

    private static void rocket(double px, double py, double scale, int i) {
        double z = -9;
        s.box(px, py + 14, z, 18 * scale, 34, 12, 0xFFE4E8F2);
        s.box(px, py + 1, z + 0.5, 19 * scale, 5, 12.5, color(i));
        s.box(px, py + 32, z, 14 * scale, 5, 10, color(i));
        s.box(px, py + 37, z, 9 * scale, 5, 8, color(i));
        s.box(px, py + 41.5, z, 4 * scale, 5, 5, GOLD);
        for (int side = -1; side <= 1; side += 2) {
            s.box(px + side * 11 * scale, py + 2, z + 1, 5 * scale, 14, 7, color(i));
            s.box(px + side * 14 * scale, py - 3, z + 1, 4 * scale, 7, 6, color(i));
        }
        s.box(px, py - 5, z, 9 * scale, 5, 8, 0xFF55596A);
    }
}
