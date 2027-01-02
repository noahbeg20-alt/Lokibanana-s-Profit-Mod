package me.donutprofit;

import net.minecraft.client.Minecraft;
import org.joml.Matrix3x2f;

import java.util.*;

import static me.donutprofit.Arena.*;

/** Lava, Claw, Lottery, Plinko, Climb and Cards. */
final class ArenaTricks {
    private static final double TAU = Math.PI * 2;

    // ---------------------------------------------------------------- small helpers

    /** A square of screen pixels, cut off at the edges of the stage. */
    private static void dot(double px, double py, int size, int color) {
        int a = (int) px, b = (int) py;
        if (a >= x && b >= y && a + size <= x + w && b + size <= y + h) g.fill(a, b, a + size, b + size, color);
    }

    private static void rect(int a, int b, int c, int d, int color) {
        g.fill(Math.max(x + 1, a), Math.max(y + 1, b), Math.min(x + w - 1, c), Math.min(y + h - 1, d), color);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private static void cube(double px, double py, double pz, double size, int color) {
        s.box(px, py, pz, size, size, size, color);
    }

    /** A flat circle on the ground, with only as many strips as its size on screen needs. */
    private static void disc(double px, double py, double pz, double radius, int color) {
        int rows = (int) Math.max(3, Math.min(11, radius * s.zoom() * 0.2));
        double[] c = s.project(px, py, pz), r = s.project(px + radius, py, pz), d = s.project(px, py, pz + radius);
        double ux = (r[0] - c[0]) / rows, uy = (r[1] - c[1]) / rows;
        double vx = (d[0] - c[0]) / rows, vy = (d[1] - c[1]) / rows;
        if (ux * vy - uy * vx <= 0.0001) return;
        g.pose().pushMatrix();
        g.pose().mul(new Matrix3x2f((float) ux, (float) uy, (float) vx, (float) vy, (float) c[0], (float) c[1]));
        for (int i = -rows; i < rows; i++) {
            double f = (i + 0.5) / rows;
            int half = (int) Math.round(rows * Math.sqrt(Math.max(0, 1 - f * f)));
            g.fill(-half, i, half, i + 1, color);
        }
        g.pose().popMatrix();
    }

    /** A round platform with a smooth side. */
    private static void drum(double px, double py, double pz, double radius, double height, int top, int side) {
        disc(px, py - height, pz, radius, shaded(side, 0.65));
        disc(px, py - height * 0.45, pz, radius, side);
        disc(px, py, pz, radius, top);
        disc(px, py + 0.1, pz, radius * 0.88, shaded(top, 0.9));
    }

    private static int shaded(int color, double light) {
        return mix(0xFF000000, color, light);
    }

    /** A soft light drawn where it stands in the order, in thick strips; alpha of color is ignored. */
    private static void halo(double px, double py, double pz, double radius, int color, double strength) {
        double[] c = s.project(px, py, pz);
        double r = radius * s.zoom();
        int alpha = (int) (clamp(strength) * 34);
        int thick = (int) Math.max(2, r / 9);
        for (int ring = 3; ring >= 1; ring--) {
            double rr = r * ring / 3;
            for (double at = -rr; at < rr; at += thick) {
                double mid = at + thick / 2.0;
                int half = (int) Math.sqrt(Math.max(0, rr * rr - mid * mid));
                rect((int) c[0] - half, (int) (c[1] + at), (int) c[0] + half, (int) Math.min(c[1] + rr, c[1] + at + thick),
                        alpha << 24 | color & 0xFFFFFF);
            }
        }
    }

    private static void confetti() {
        if (done <= 0) return;
        for (int i = 0; i < 70; i++) {
            double fall = frac(now / (1500.0 + luck(i, 201) * 1500) + luck(i, 202));
            dot(x + luck(i, 203) * w + Math.sin(now / 250.0 + i) * 5, y + fall * h, 2 + i % 2,
                    color(i) | 0xFF000000);
        }
    }

    /** A burst of sparks in screen space; t runs 0 to 1. */
    private static void firework(double cx, double cy, double t, int color) {
        if (t <= 0 || t >= 1) return;
        for (int i = 0; i < 18; i++) {
            double a = i * TAU / 18, far = (1 - (1 - t) * (1 - t)) * 30;
            dot(cx + Math.cos(a) * far, cy + Math.sin(a) * far + t * t * 12, t < 0.6 ? 2 : 1, color);
        }
    }

    // ---------------------------------------------------------------- lava

    static void lava() {
        double level = clamp((p - 0.06) / 0.9) * 64;
        double size = bodySize() * 0.9;
        double[] tops = new double[n];
        double shake = 0;
        for (int i = 0; i < n; i++) {
            tops[i] = i == winner ? 72 : 10 + luck(i, 9) * 52;
            if (level > tops[i] && level - tops[i] < 2.5) shake = 0;
        }
        s.sky(x, y, w, h, 0xFF14030A, 0xFF7A1D08, 0);
        s.skyline(x, y, w, 82, 0xFF2A0D12, 46, false);
        s.skyline(x + 7, y, w - 7, 96, 0xFF1A070C, 34, false);
        Scenery.around(s, 7, now);
        camera(Math.sin(p * 3.5) * 0.45 + shake * Math.sin(now / 25.0) * 0.015, 0.55, 0.95,
                0, 40 + shake * Math.sin(now / 30.0) * 2, 0, homeX(winner), 70, homeZ(winner));

        // the volcano behind, and what it throws up
        for (int k = 0; k < 7; k++) {
            drum(0, 8 + k * 14, -190, 100 - k * 11, 14, k % 2 == 0 ? 0xFF3B2226 : 0xFF321C20, 0xFF2C171B);
        }
        disc(0, 93, -190, 25, 0xFFFF7A10);
        disc(0, 93.5, -190, 16, 0xFFFFD040);
        halo(0, 100, -190, 60 + Math.sin(now / 200.0) * 6, 0xFF6A10, 0.9);
        int bombs = done > 0 ? 22 : 5 + (int) (p * 9);
        for (int i = 0; i < bombs; i++) {
            double t = frac(now / (1300.0 + i % 5 * 220) + luck(i, 60));
            double far = (luck(i, 61) - 0.5) * 200;
            cube(far * t, 95 + t * 190 - t * t * 200, -190 + luck(i, 62) * 40, 9 - t * 4,
                    i % 2 == 0 ? 0xFFFF8A18 : 0xFFFFD040);
        }

        // the lake
        s.blockNow(new Scene3D.Pose(), -700, -20, -420, 700, level, 460, 0xFFD8440A);
        for (int i = 0; i < 16; i++) {
            double bx = luck(i, 30) * 320 - 160 + Math.sin(now / 900.0 + i) * 10;
            double bz = luck(i, 31) * 150 - 75;
            disc(bx, level + 0.2, bz, 13 + luck(i, 32) * 14, 0x90FF8A14);
            disc(bx, level + 0.3, bz, 6 + luck(i, 32) * 6, 0x90FFC42A);
        }
        for (int i = 0; i < 12; i++) { // bubbles that swell and pop
            double t = frac(now / 1100.0 + luck(i, 33));
            double bx = luck(i, 34) * 320 - 160, bz = luck(i, 35) * 150 - 75;
            if (t < 0.85) cube(bx, level + t * 2, bz, 3 + t * 7, 0xFFFFA418);
            else disc(bx, level + 0.4, bz, (t - 0.85) * 90, 0x80FFE060);
        }

        if (p > 0.06 && p < 1) Games.once("pop" + (int) (p * 30), "block.lava.pop", 0.7F + (float) p * 0.5F, 0.8F);
        int alive = 0;
        for (int i = 0; i < n; i++) {
            double px = homeX(i), pz = homeZ(i), top = tops[i];
            if (top <= level) Games.once("sizzle" + i, "block.lava.extinguish", 0.8F, 0.7F);
            double hw = 11 * size, hd = 10 * size;
            if (top > level) {
                alive++;
                boolean gold = i == winner && done > 0;
                disc(px, level + 0.5, pz, hw * 1.7, 0xA0FFD040);
                // one item per pillar so its stripes never fight each other
                s.block(new Scene3D.Pose().move(px, 0, pz), -hw, level, -hd, hw, top - 4, hd,
                        gold ? 0xFFC9961A : 0xFF4E4248);
                s.block(new Scene3D.Pose().move(px, 0, pz), -hw - 2, top - 4, -hd - 2, hw + 2, top, hd + 2,
                        gold ? 0xFFFFD700 : 0xFF8A8590);
                boolean scared = top - level < 12 && done == 0;
                stand(i, px, top + 0.5, pz, Math.sin(now / 500.0 + i) * 0.4, size, scared ? swing(i) : 0);
                tag(i, px, top + 38 * Arena.PEOPLE * size, pz, scared);
                if (scared) halo(px, level + 3, pz, 22 * size, 0xFFD040, 0.8);
            } else {
                splat(i, px, level, pz);
                double t = (level - top) / 9;
                if (t < 1) { // blown sky high in flames
                    double fly = level + Math.sin(t * Math.PI * 0.85) * 55;
                    figure(i, at(px + (px < 0 ? -1 : 1) * t * 40, fly, pz, t * 9, size), swing(i) * 2, 2.6);
                    for (int k = 0; k < 10; k++) {
                        double a = luck(i, 40 + k) * TAU, far = t * (12 + luck(i, 51 + k) * 26);
                        cube(px + Math.cos(a) * far, level + Math.sin(t * Math.PI) * (10 + k * 3),
                                pz + Math.sin(a) * far * 0.5, 7 * (1 - t) + 2,
                                k % 2 == 0 ? 0xFFFFC21E : 0xFFFF5A00);
                    }
                    halo(px, level + 6, pz, 30, 0xFFB020, 1 - t);
                }
            }
        }
        s.flush();
        for (int i = 0; i < 45; i++) { // embers
            double t = frac(now / (2600.0 + luck(i, 70) * 2600) + luck(i, 71));
            dot(x + luck(i, 72) * w + Math.sin(now / 400.0 + i) * 7, y + h - t * h, i % 4 == 0 ? 2 : 1,
                    (int) (230 * (1 - t)) << 24 | (i % 2 == 0 ? 0xFFB030 : 0xFF6020));
        }
        if (done > 0) for (int i = 0; i < 3; i++) {
            firework(x + w * (0.2 + i * 0.3), y + 30 + i % 2 * 18, frac(now / 900.0 + i / 3.0), 0xFFFFD040);
        }
        g.drawString(Minecraft.getInstance().font, "Still standing: " + alive, x + 6, y + 5, Ui.TEXT);
        Games.click(alive);
    }

    // ---------------------------------------------------------------- claw

    static void claw() {
        int decoy = n > 1 ? (winner + 1 + (int) (luck(0, 5) * (n - 1))) % n : winner;
        double size = bodySize() * 0.9;
        double rest = 112, low = 34 * size;
        double cx, cz, reach = rest, grip = 14;
        if (p < 0.34) { // hunting about
            double t = ease(p / 0.34);
            cx = lerp(0, homeX(decoy), t) + Math.sin(p * 31) * 110 * Math.sin(t * Math.PI);
            cz = lerp(0, homeZ(decoy), t) + Math.cos(p * 23) * 45 * Math.sin(t * Math.PI);
        } else if (p < 0.52) { // a teasing dip that misses
            cx = homeX(decoy);
            cz = homeZ(decoy);
            double t = (p - 0.34) / 0.18;
            reach = lerp(rest, low + 10, Math.sin(ease(t) * Math.PI));
            grip = t > 0.5 ? 9 : 14;
        } else {
            double t = ease((p - 0.52) / 0.2);
            cx = lerp(homeX(decoy), homeX(winner), t) + Math.sin(t * Math.PI) * (decoy > winner ? -50 : 50);
            cz = lerp(homeZ(decoy), homeZ(winner), t);
            double down = ease((p - 0.74) / 0.09), up = ease((p - 0.86) / 0.14);
            reach = lerp(lerp(rest, low, down), rest, up);
            grip = p > 0.835 ? 8 : 15;
        }
        boolean held = p >= 0.86;
        if (p > 0 && p < 0.72) Games.once("motor" + (int) (p * 36), "block.piston.extend", 1.4F, 0.2F);
        if (p > 0.34) Games.once("miss", "block.chain.place", 0.7F, 0.9F);
        if (p > 0.74) Games.once("drop", "item.crossbow.loading_middle", 0.6F, 1F);
        if (p > 0.835) Games.once("grab", "block.iron_door.close", 1.4F, 0.9F);
        if (held) Games.once("got", "entity.item.pickup", 0.8F, 1F);

        s.sky(x, y, w, h, 0xFF1A0833, 0xFF431465, 0);
        Scenery.around(s, 8, now);
        for (int i = 0; i < 9; i++) { // neon stripes on the arcade wall
            int sx = x + i * w / 9;
            rect(sx + 5, y + 1, sx + 9, y + h, i % 2 == 0 ? 0x35FF4FD8 : 0x353CF0FF);
        }
        double drama = ease((p - 0.72) / 0.1) * (1 - ease((p - 0.9) / 0.1));
        camera(0, 0.45, 0.95, 0, 44, 0,
                homeX(winner), 70, homeZ(winner));
        s.tiles(162, 80, 27, 0xFF8E4BC2, 0xFF6E329E, 0xFF35164E);
        for (int side = -1; side <= 1; side += 2) {
            s.blockNow(new Scene3D.Pose(), side * 162 - 4, 0, -82, side * 162 + 4, 140, -74, 0xFFE8B820);
        }
        s.blockNow(new Scene3D.Pose(), -162, 134, -82, 162, 148, -74, 0xFFD72660);
        for (int i = 0; i <= 16; i++) { // marquee bulbs
            double[] at = s.project(-160 + i * 20, 141, -73);
            boolean on = (i + now / 160) % 3 == 0;
            dot(at[0] - 1, at[1] - 1, 3, on ? 0xFFFFF6B0 : 0xFF9A7A30);
        }
        for (int i = 0; i < 12; i++) { // other prizes round the edges
            double bx = (i % 2 == 0 ? -1 : 1) * (140 + luck(i, 80) * 12), bz = -60 + (i / 2) * 25;
            disc(bx, 0.8, bz, 10, 0x60000000);
            cube(bx, 8, bz, 15, color(i));
            cube(bx, 18, bz, 7, 0xFFFFF6B0);
        }
        s.box(0, 128, cz, 320, 4, 6, 0xFF9AA0AE);
        s.box(cx, 124, cz, 24, 10, 16, 0xFF5A6072);
        // where the claw is looking
        disc(cx, 1, cz, 22 + Math.sin(now / 120.0) * 2, 0x50FFF3A0);
        disc(cx, 1.1, cz, 13, 0x60FFF3A0);

        for (int i = 0; i < n; i++) {
            boolean up = i == winner && held;
            // a held prize swings from the claw
            double dangle = up && done == 0 ? Math.sin(now / 150.0) * 4 * (1 - ease((p - 0.9) / 0.1)) : 0;
            double px = up ? cx + dangle : homeX(i), pz = up ? cz : homeZ(i);
            double py = up ? Math.max(0, reach - 34 * size) : 0;
            double near = Math.hypot(homeX(i) - cx, homeZ(i) - cz);
            boolean duck = !up && near < 30 && done == 0;
            disc(px, 0.8, pz, 11 * size, 0x60000000);
            double yaw = duck ? Math.sin(now / 60.0) * 0.4 : Math.max(-0.5, Math.min(0.5, (cx - px) / 260));
            stand(i, px, py, pz, done > 0 ? 0 : yaw, size, (up || duck) && done == 0 ? swing(i) : 0);
            tag(i, px, py + 38 * Arena.PEOPLE * size, pz, up || near < 18);
        }
        if (done == 0) {
            double sway = Math.sin(now / 180.0) * (reach < rest - 5 ? 0.5 : 2);
            for (double at = reach + 10; at < 120; at += 7) s.box(cx + sway * (120 - at) / 90, at, cz, 3, 6, 3,
                    0xFFC8CCD8);
            s.box(cx, reach + 7, cz, 14, 8, 14, 0xFFE8B820);
            s.ball(cx, reach + 13, cz, 4, 0xFFFF3050);
            for (int side = -1; side <= 1; side += 2) {
                s.box(cx + side * grip * 0.6, reach + 4, cz, grip, 4, 4, 0xFFE4E8F0);
                s.box(cx + side * grip, reach - 4, cz, 4, 14, 4, 0xFFE4E8F0);
                s.box(cx + side * (grip - 3), reach - 12, cz, 6, 4, 4, 0xFFBFC4D2);
            }
            s.box(cx, reach - 3, cz - grip, 4, 16, 4, 0xFFB0B6C4);
        } else {
            halo(cx, reach - 16, cz - 10, 46, 0xFFE060, 1);
        }
        s.flush();
        if (p > 0.835 && p < 0.9) firework(x + w / 2.0, y + h * 0.4, (p - 0.835) / 0.065, 0xFFFFF6B0);
        confetti();
        if (held) splat(winner, homeX(winner), 10, homeZ(winner));
        Games.click((int) (p * 70));
    }

    // ---------------------------------------------------------------- lottery

    static void lottery() {
        double out = ease((p - 0.76) / 0.18);
        double chute = ease((p - 0.68) / 0.1);
        if (p > 0 && p < 0.65) Games.once("blow" + (int) (p * 40), "block.bubble_column.bubble_pop", 0.8F, 0.9F);
        if (chute > 0) Games.once("chute", "block.dispenser.dispense", 0.8F, 1F);
        if (out > 0) Games.once("ball", "entity.chicken.egg", 0.7F, 1F);
        s.sky(x, y, w, h, 0xFF08102E, 0xFF1D2A66, 30);
        Scenery.around(s, 9, now);
        for (int i = 0; i < 5; i++) { // curtains either side
            int wide = 13 + (int) (Math.sin(now / 900.0 + i) * 2);
            int shade = i % 2 == 0 ? 0xFF9A1430 : 0xFF6E0C22;
            rect(x + i * wide, y + 1, x + (i + 1) * wide, y + h, shade);
            rect(x + w - (i + 1) * wide, y + 1, x + w - i * wide, y + h, shade);
        }
        double yaw = Math.sin(p * 7) * 0.35 * (1 - out);
        camera(yaw, 0.32, 1.02, 0, 52, 0, 0, 26, 112);
        double rx = Math.cos(yaw), rz = -Math.sin(yaw);
        drum(0, -2, 0, 96, 12, 0xFF3A4690, 0xFF252C60);
        drum(0, 5, 0, 48, 7, 0xFFE8B820, 0xFFA87C10);
        for (int i = 0; i < 18; i++) {
            double a = i * TAU / 18;
            double[] at = s.project(Math.sin(a) * 88, -1, Math.cos(a) * 88);
            dot(at[0] - 1, at[1] - 1, 3, (i + now / 140) % 3 == 0 ? 0xFFFFF6B0 : 0xFF6A74B8);
        }
        // the glass globe: a faint fill behind, a bright rim in front
        halo(-rz * -40, 66, -40, 62, 0x9FD8FF, 0.8);
        double spin = (1 - Math.pow(1 - p, 1.6)) * 16;
        for (int i = 0; i < 44; i++) {
            double a = i * TAU / 44 + spin * 0.4;
            double c = Math.cos(a) * 64, up = Math.sin(a) * 60;
            s.box(c * rx, 66 + up, c * rz, 4, 4, 4, i % 11 == 0 ? 0xFFFFF6B0 : 0xFFB8DCF0);
        }
        s.box(-72 * rx, 34, -72 * rz, 8, 70, 8, 0xFFE8B820);
        s.box(72 * rx, 34, 72 * rz, 8, 70, 8, 0xFFE8B820);
        s.ball(-72 * rx, 72, -72 * rz, 8, 0xFFE8B820);
        s.ball(72 * rx, 72, 72 * rz, 8, 0xFFE8B820);

        double size = n > 24 ? 1.45 : 1.9;
        for (int i = 0; i < n + 8 && done == 0; i++) { // the globe is cleared for the winner
            if (i == winner && chute > 0) continue;
            double px = bounce(luck(i, 10) * 2 + spin * (0.4 + luck(i, 11))) * 2 - 1;
            double py = bounce(luck(i, 12) * 2 + spin * (0.5 + luck(i, 13))) * 2 - 1;
            double pz = bounce(luck(i, 15) * 2 + spin * (0.4 + luck(i, 16))) * 2 - 1;
            // squeeze the cube they bounce in into a ball, and let them settle as it slows
            double far = Math.max(1, Math.sqrt(px * px + py * py + pz * pz));
            double settle = ease((p - 0.55) / 0.3);
            px = px / far * 50;
            py = lerp(py / far * 47, -42 + luck(i, 18) * 16, settle * 0.8) + 66;
            pz = pz / far * 46;
            if (i < n) {
                s.head(names.get(i), new Scene3D.Pose().move(px, py, pz).turnY(spin * 2 + i)
                        .turnX(spin + i).move(0, -4 * size, 0).scale(size, size, size));
            } else {
                cube(px, py, pz, 11, color(i));
            }
        }
        if (chute > 0 && out <= 0) { // rolling down the chute
            double py = lerp(20, 26, chute) - Math.sin(chute * Math.PI) * 6, pz = lerp(0, 104, chute);
            s.head(names.get(winner), new Scene3D.Pose().move(0, py, pz).turnX(chute * TAU * 2)
                    .move(0, -9, 0).scale(2.3, 2.3, 2.3));
            halo(0, py, pz - 6, 22, 0xFFE060, 1);
        }
        for (int i = 0; i < 6; i++) s.box(0, 14 - i * 1.2, 52 + i * 9, 20, 3, 10, 0xFFB8C0D8);
        drum(0, 2, 112, 25, 10, 0xFFFFD700, 0xFFB8860B);
        if (out > 0) {
            halo(0, 26, 96, 44, 0xFFE060, 1);
            disc(0, 2.8, 112, 15, 0x60000000);
            stand(winner, 0, 2 + Math.sin(out * Math.PI) * 30, 112, (1 - out) * TAU * 2, lerp(0.5, 1.25, out), 0);
            tag(winner, 0, 37, 112, true);
            splat(winner, 0, 22, 112);
        }
        s.flush();
        for (int side = -1; side <= 1; side += 2) { // sweeping spotlights
            double swing = Math.sin(now / 700.0 + side) * 0.25 * (1 - out) + 0.38;
            for (int k = 0; k < 26; k++) {
                double t = k / 26.0;
                int cx = (int) (x + w / 2.0 + side * (w * 0.42 - t * w * swing)), half = 2 + k;
                rect(cx - half, y + k * 4, cx + half, y + k * 4 + 4, (int) (24 * (1 - t)) << 24 | 0xFFF3B0);
            }
        }
        if (p >= 0.76 && p < 0.86) firework(x + w / 2.0, y + h * 0.35, (p - 0.76) / 0.1, 0xFFFFD700);
        confetti();
        Games.click((int) (spin * 3));
    }

    private static double bounce(double t) {
        t = Math.abs(t) % 2;
        return t > 1 ? 2 - t : t;
    }

    // ---------------------------------------------------------------- plinko

    private static double ballX(double q, double goal) {
        double bx = goal * ease(q * 1.3) + Math.sin(q * Math.PI * 11) * (1 - q) * 125;
        return Math.max(-152, Math.min(152, bx));
    }

    private static double ballY(double q) {
        double fall = q * q * 0.35 + q * 0.65;
        return lerp(196, 40, fall) + Math.abs(Math.sin(q * Math.PI * 16)) * 11 * (1 - q);
    }

    static void plinko() {
        double gap = Math.min(40, 304.0 / n), goal = (winner - (n - 1) / 2.0) * gap;
        double q = clamp(p / 0.9);
        double bx = ballX(q, goal), by = ballY(q);
        if (q > 0 && q < 1) Games.once("peg" + (int) (q * 16), "block.note_block.hat", 0.8F + (float) q, 1F);
        if (q >= 1) Games.once("cup", "block.wood.place", 0.8F, 1F);
        int over = (int) Math.max(0, Math.min(n - 1, Math.round(bx / gap + (n - 1) / 2.0)));
        s.sky(x, y, w, h, 0xFF060A24, 0xFF2A1250, 50);
        s.skyline(x, y, w, h - 1, 0xFF130E34, 90, true);
        camera(Math.sin(p * 5) * 0.28 * (1 - q), 0.1, 0.66, 0, 83, 0, goal, 0, 10);
        s.blockNow(new Scene3D.Pose(), -164, -8, -28, 164, 210, -18, 0xFF18214A);
        for (int k = 0; k < 6; k++) {
            s.blockNow(new Scene3D.Pose(), -158, 48 + k * 27, -18, 158, 61 + k * 27, -17.6, 0x18A070FF);
        }
        for (int side = -1; side <= 1; side += 2) {
            s.blockNow(new Scene3D.Pose(), side * 164 - 5, -8, -28, side * 164 + 5, 214, -8, 0xFFB02A8A);
        }
        s.blockNow(new Scene3D.Pose(), -169, 208, -28, 169, 220, -8, 0xFFD8309C);
        for (int i = 0; i <= 14; i++) {
            for (int side = -1; side <= 1; side += 2) {
                double[] at = s.project(side * 164, i * 15, -7);
                boolean on = (i + now / 120) % 4 == 0;
                dot(at[0] - 1, at[1] - 1, 3, on ? 0xFFFFF6B0 : 0xFF6CE8FF);
            }
        }
        for (int row = 0; row < 7; row++) { // pegs light up as the ball passes
            for (double px = -150 + (row % 2) * 20; px <= 150; px += 40) {
                double py = 56 + row * 20;
                double[] at = s.project(px, py, -4), foot = s.project(px, py, -18);
                boolean hit = done == 0 && Math.hypot(px - bx, py - by) < 22;
                g.fill((int) foot[0], (int) foot[1], (int) foot[0] + 3, (int) foot[1] + 3, 0x80000000);
                if (hit) g.fill((int) at[0] - 4, (int) at[1] - 4, (int) at[0] + 4, (int) at[1] + 4, 0x60FFF3A0);
                g.fill((int) at[0] - 2, (int) at[1] - 1, (int) at[0] + 2, (int) at[1] + 2,
                        hit ? 0xFFFFE860 : 0xFF9FB0E8);
                g.fill((int) at[0] - 1, (int) at[1] - 2, (int) at[0] + 1, (int) at[1] + 1,
                        hit ? 0xFFFFFFFF : 0xFFF0F4FF);
            }
        }
        for (int i = 0; i < n; i++) {
            double px = (i - (n - 1) / 2.0) * gap;
            boolean lit = p >= 0.9 ? i == winner && (p < 1 || now / 200 % 2 == 0 || done > 0) : i == over && q > 0.7;
            s.blockNow(new Scene3D.Pose(), px - gap / 2 + 1, -8, -16, px + gap / 2 - 1, 0, 20,
                    lit ? 0xFFFFE860 : color(i));
            if (lit) s.blockNow(new Scene3D.Pose(), px - gap / 2 + 1, 0, -17, px + gap / 2 - 1, 42, -16, 0x60FFE860);
        }
        for (int i = 0; i <= n; i++) {
            double px = (i - n / 2.0) * gap;
            s.box(px, 14, 2, 3, 28, 36, 0xFFFFD700);
        }
        for (int i = 0; i < n; i++) {
            double px = (i - (n - 1) / 2.0) * gap;
            boolean under = i == over && done == 0 && q > 0.5;
            stand(i, px, 0, 4, 0, Math.min(1.1, gap / 23), under ? swing(i) : 0);
            if (done > 0 && i == winner) tag(i, px, 28, 14, true); // ten names side by side would collide
        }
        if (done == 0) {
            for (int k = 7; k >= 1; k--) { // tail
                double back = Math.max(0, q - k * 0.006);
                if (q < 0.999) cube(ballX(back, goal), ballY(back), 0, 14 - k * 1.6, 0xFFFF9A20);
            }
            halo(bx, by, -2, 26, 0xFFD040, 1);
            s.ball(bx, by, 2, 11, 0xFFFFC818);
            s.label(names.get(over), bx, by + 13, 0, 0xFFFFE860);
        } else {
            halo(goal, 30, -6, 50, 0xFFE060, 1);
        }
        s.flush();
        if (p >= 0.9) {
            double[] at = s.project(goal, 40, 4);
            firework(at[0], at[1], (p - 0.9) / 0.1, 0xFFFFE860);
            if (done > 0) for (int i = 0; i < 2; i++) {
                firework(x + w * (0.18 + i * 0.64), y + 36, frac(now / 900.0 + i * 0.5), color(i + 5));
            }
            splat(winner, goal, 36, 4);
        }
        confetti();
        Games.click((int) (q * 32));
    }

    // ---------------------------------------------------------------- climb

    static void climb() {
        double[] up = new double[n];
        int leader = 0;
        for (int i = 0; i < n; i++) {
            double base = i == winner ? Math.pow(p, 1.1) : (0.4 + luck(i, 3) * 0.48) * Math.pow(p, 0.85);
            double slip = Math.max(0, Math.sin(p * 22 + luck(i, 4) * 9) - 0.6) * 0.09 * Math.sin(p * Math.PI);
            up[i] = clamp(base - slip) * 520;
            if (up[i] > up[leader]) leader = i;
        }
        double gap = Math.min(34, 290.0 / n);
        if (p > 0 && p < 1) Games.once("rung" + (int) (p * 45), "block.ladder.step", 0.9F + (float) p * 0.3F, 1F);
        if (p > 0.05 && p < 0.95 && Math.sin(p * 22 + luck(leader, 4) * 9) > 0.6) {
            Games.once("rock" + (int) ((p * 22 + luck(leader, 4) * 9) / TAU), "block.stone.break", 0.7F, 1F);
        }
        if (p >= 1) Games.once("summit", "entity.player.levelup", 1.2F, 1F);
        double look = Math.max(38, up[leader] - 22);
        double high = clamp(look / 500);
        // the sky darkens to space the higher they get
        s.sky(x, y, w, h, mix(0xFF4A90E8, 0xFF05061A, high), mix(0xFFBFE6FF, 0xFF3A2A70, high),
                (int) (high * 60));
        if (high < 0.5) s.skyline(x, y, w, h + (int) (high * 220), 0xFF5A7CA8, 70, false);
        s.ball(-150, look + 95 - high * 40, -200, 16, mix(0xFFFFE070, 0xFFE8ECF8, high));
        for (int i = 0; i < 9; i++) { // clouds slide past
            int cx = x + (int) (frac(luck(i, 90) + now / (30000.0 + i * 3000)) * (w + 60)) - 30;
            int cy = y + (int) (frac(luck(i, 91) + look * (0.0022 + i % 3 * 0.0007)) * (h + 30)) - 15;
            int wide = 14 + i % 3 * 7, colour = 0x70FFFFFF;
            rect(cx - wide, cy, cx + wide, cy + 6, colour);
            rect(cx - wide / 2, cy - 4, cx + wide / 2, cy, colour);
            rect(cx - wide / 3, cy + 6, cx + wide, cy + 9, colour);
        }
        camera(Math.sin(p * 5) * 0.35, 0.25, 0.95, 0, look, 0, (winner - (n - 1) / 2.0) * gap, 532, 0);
        double bottom = Math.max(0, up[leader] - 210), ceiling = Math.min(520, bottom + 340);
        if (bottom == 0) s.tiles(176, 44, 22, 0xFF5FAE4A, 0xFF4E9A3C, 0xFF5A3E28);
        // the cliff, in strata
        for (int k = (int) (bottom / 26); k * 26 < ceiling; k++) {
            double y0 = k * 26, y1 = Math.min(520, y0 + 26);
            s.blockNow(new Scene3D.Pose(), -166 - k % 3 * 3, y0, -30, 166 + (k + 1) % 3 * 3, y1, -18,
                    k % 2 == 0 ? 0xFF7A5A48 : 0xFF6A4C3E);
            for (int i = 0; i < 5; i++) {
                double rx = luck(k * 7 + i, 92) * 310 - 155, ry = y0 + luck(k * 7 + i, 93) * 16;
                s.blockNow(new Scene3D.Pose(), rx, ry, -18, rx + 10, ry + 7, -15, 0xFF8E6C58);
            }
        }
        for (int i = 0; i < n; i++) {
            double px = (i - (n - 1) / 2.0) * gap;
            for (int side = -1; side <= 1; side += 2) {
                s.blockNow(new Scene3D.Pose(), px + side * 7 - 1.5, bottom, -14, px + side * 7 + 1.5, ceiling, -11,
                        0xFFC08A48);
            }
            for (double rung = Math.ceil(bottom / 18) * 18; rung < ceiling; rung += 18) {
                s.blockNow(new Scene3D.Pose(), px - 6, rung, -13, px + 6, rung + 2.5, -12, 0xFFE0AE66);
            }
        }
        if (look > 330) { // the summit
            s.blockNow(new Scene3D.Pose(), -176, 514, -34, 176, 522, 6, 0xFF8A8590);
            for (int i = 0; i < n; i++) {
                double px = (i - (n - 1) / 2.0) * gap;
                s.box(px, 527, -4, gap - 3, 6, 20, i == winner && p >= 1 ? 0xFFFFD700 : color(i));
            }
            for (int side = -1; side <= 1; side += 2) {
                s.box(side * 168, 555, -20, 4, 70, 4, 0xFFE8ECF8);
                for (int k = 0; k < 5; k++) {
                    s.box(side * (164 - k * 6), 580 + Math.sin(now / 150.0 + k) * 2, -20, 6, 16 - k * 2, 2,
                            0xFFE8304A);
                }
            }
            if (p >= 1) halo((winner - (n - 1) / 2.0) * gap, 548, -10, 45, 0xFFE060, 1);
        }
        for (int mark = 130; mark < 520; mark += 130) { // height flags
            if (mark < bottom || mark > ceiling) continue;
            s.blockNow(new Scene3D.Pose(), -172, mark, -16, 172, mark + 2, -15, 0x90FFE860);
            s.label(mark / 5 + "m", -158, mark + 3, -14, 0xFFFFE860);
        }
        for (int i = 0; i < n; i++) {
            double px = (i - (n - 1) / 2.0) * gap;
            boolean top = i == winner && p >= 1;
            double slip = Math.sin(p * 22 + luck(i, 4) * 9) - 0.6;
            boolean slipping = slip > 0 && p > 0.05 && p < 0.95;
            if (slipping) { // a falling rock knocked them down
                double fall = clamp(slip / 0.4);
                s.ball(px + Math.sin(i * 3.0) * 4, up[i] + 95 - fall * 60, 2, 6, 0xFF8A8084);
            }
            double size = Math.min(1.1, gap / 23);
            stand(i, px + (slipping ? Math.sin(now / 30.0) * 1.5 : 0), top ? 530 : up[i], -2, top ? 0 : Math.PI,
                    size, p > 0 && p < 1 ? swing(i) * (slipping ? 2.4 : 1.6) : 0);
            tag(i, px, (top ? 530 : up[i]) + 36 * Arena.PEOPLE * size, -2, i == leader);
        }
        s.flush();
        if (done > 0) for (int i = 0; i < 3; i++) {
            firework(x + w * (0.2 + i * 0.3), y + 28 + i % 2 * 20, frac(now / 900.0 + i / 3.0), color(i + 1));
        }
        confetti();
        Games.click((int) (up[leader] / 18));
    }

    private static int mix(int a, int b, double t) {
        int out = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= (int) lerp(a >> shift & 255, b >> shift & 255, t) << shift;
        }
        return out;
    }

    // ---------------------------------------------------------------- cards

    static void cards() {
        List<Integer> order = losers();
        double at = clamp((p - 0.06) / 0.88) * order.size();
        int gone = (int) at;
        int cols = cols(), rows = (n + cols - 1) / cols;
        if (p > 0 && p < 0.05) Games.once("deal" + (int) (p * 160), "item.book.page_turn", 1.3F, 0.8F);
        for (int k = 0; k <= gone && k < order.size(); k++) {
            if (at - k > 0.6) Games.once("flip" + k, "item.book.page_turn", 0.7F, 1F);
        }
        double cw = Math.min(46, 296.0 / cols), ch = Math.min(64, 128.0 / rows);
        double size = Math.min(1.15, Math.min(cw / 26, (ch - 8) / 36));
        double wx = (winner % cols - (cols - 1) / 2.0) * cw;
        double wy = (rows - 1) / 2.0 * ch - winner / cols * ch - ch * 0.35;

        s.sky(x, y, w, h, 0xFF05140E, 0xFF0F5A36, 0);
        for (int i = 0; i < 22; i++) { // felt pattern of suits drifting by
            double sx = x + frac(i * 0.137 + now / 60000.0) * w, sy = y + 8 + i * 47 % (h - 16);
            int c = 0x22FFFFFF;
            for (int k = 0; k < 4; k++) rect((int) sx - k, (int) sy - 4 + k, (int) sx + k + 1, (int) sy - 3 + k, c);
            for (int k = 0; k < 4; k++) rect((int) sx - 3 + k, (int) sy + k, (int) sx + 4 - k, (int) sy + 1 + k, c);
        }
        rect(x + 1, y + 1, x + w - 1, y + 4, 0xFFC9961A);
        rect(x + 1, y + h - 4, x + w - 1, y + h - 1, 0xFFC9961A);
        double tense = order.size() - at < 1.5 && done == 0 ? ease(1 - (order.size() - at - 0.5)) : 0;
        camera(Math.sin(p * 4) * 0.26, 0.14, 1.05, 0, 0, 0, wx, wy, 12);
        // chips spinning at the sides
        for (int i = 0; i < 8; i++) {
            double side = i % 2 == 0 ? -1 : 1, cy = -55 + i / 2 * 36 + Math.sin(now / 500.0 + i) * 4;
            Scene3D.Pose chip = new Scene3D.Pose().move(side * 172, cy, -20).turnY(now / 400.0 + i);
            s.block(chip, -8, -8, -2, 8, 8, 2, color(i));
            s.block(chip.turnZ(Math.PI / 4), -7, -7, -1.6, 7, 7, 1.6, 0xFFF4F4F4);
        }

        int next = gone < order.size() ? order.get(gone) : -1;
        for (int i = 0; i < n; i++) {
            int k = order.indexOf(i);
            double since = k < 0 ? -1 : at - k;
            boolean choosing = i == next && since > 0 && since < 0.6 && p > 0.06;
            double turned = k < 0 ? 0 : ease((since - 0.6) / 0.4);
            double px = (i % cols - (cols - 1) / 2.0) * cw, py = (rows - 1) / 2.0 * ch - i / cols * ch - ch * 0.35;
            py += (1 - ease((p - i * 0.03 / n) / 0.025)) * 230; // dealt in from above, one after another
            double wobble = choosing ? Math.sin(now / 55.0) * 0.28 * since / 0.6 : 0;
            double pop = Math.sin(turned * Math.PI) * 18 + (choosing ? 6 : 0);
            if (i == winner && done > 0) pop = 14 * ease(done);
            double hw = cw / 2 - 2, tall = ch - 5;
            // turns about its own middle
            Scene3D.Pose card = new Scene3D.Pose().move(px, py + tall / 2 - 3, pop).turnY(turned * Math.PI + wobble);
            boolean back = turned > 0.5;
            boolean gold = i == winner && done > 0;
            s.block(card, -hw, -tall / 2, -1.2, hw, tall / 2, 1.2,
                    gold ? 0xFFFFD700 : choosing && now / 90 % 2 == 0 ? 0xFFFF4060 : 0xFFF2F0E8);
            if (!back) {
                s.block(card, -hw + 2.5, -tall / 2 + 2.5, 1.3, hw - 2.5, tall / 2 - 2.5, 2.4, color(i));
                figure(i, card.move(0, -tall / 2 + 3, 10).scale(size, size, size),
                        choosing ? swing(i) : 0, gold ? 2.8 : 0);
                tag(i, px, py + ch - 3, pop + 10, choosing);
            } else {
                s.block(card, -hw + 2.5, -tall / 2 + 2.5, -2.4, hw - 2.5, tall / 2 - 2.5, -1.3, 0xFF9A1830);
                double gem = Math.min(hw, tall / 2) * 0.45;
                s.block(card.move(0, 0, -3).turnZ(Math.PI / 4), -gem, -gem, -0.4, gem, gem, 0.4, 0xFFE8B820);
                splat(i, px, py + ch / 2, 0);
            }
            if (choosing) {
                halo(px, py + tall / 2, -8, cw * 0.8, 0xFF4060, 1);
                s.ball(px, py + ch + Math.sin(now / 90.0) * 3, 12, 4.5, 0xFFFF3050);
            }
        }
        if (done > 0) halo(wx, wy + ch / 2, -6, 60 + Math.sin(now / 150.0) * 6, 0xFFE060, 1);
        s.flush();
        if (done > 0) for (int i = 0; i < 2; i++) {
            firework(x + w * (0.16 + i * 0.68), y + 40, frac(now / 900.0 + i * 0.5), 0xFFFFD700);
        }
        confetti();
        if (done == 0) {
            g.drawString(Minecraft.getInstance().font, "Left: " + (n - Math.min(gone, order.size())), x + 6, y + 6,
                    Ui.TEXT);
        }
        Games.click(gone);
    }

    // ---------------------------------------------------------------- boss fights

    static final int BOSS = 50; // the first boss game: you, then the Magma Titan, then the Void Reaper
    private static final double HIT = 0.62;
    private static final String[] BOSS_NAMES = {"", "MAGMA TITAN", "VOID REAPER"};
    private static final int[] BOSS_COLORS = {0xFFFFD23F, 0xFFFF6A1E, 0xFFB45CFF};
    private static long koSeed;
    private static int koSaid = -1;

    private static double[] place(int i) {
        return new double[]{homeX(i) + Math.sin(now / 700.0 + i * 2.1) * 5, homeZ(i) * 0.9 + 24
                + Math.cos(now / 800.0 + i * 1.3) * 3};
    }

    /** The progress at which the k-th victim is hit. The first tenth belongs to the boss's entrance. */
    private static double hitAt(int k, int count) {
        return 0.1 + (k + HIT) / Math.max(1, count) * 0.84;
    }

    /** Where a player is: moving about on their own until the moment they are caught. */
    private static double[] spot(int which, int i, int[] out, int count) {
        double seconds = Settings.gameLength > 0 ? Settings.gameLength : SECONDS[game];
        double until = out[i] < count ? hitAt(out[i], count) : 0.96;
        double at = Math.min(p, until) * seconds;
        return new double[]{Crowd.x(i, at), Crowd.z(i, at)};
    }

    /** Where the boss stands to hit somebody: a little in from them, toward where it came from. */
    private static double[] reach(double[] v, double homeZ) {
        double dx = -v[0], dz = homeZ - v[1], far = Math.max(1, Math.hypot(dx, dz));
        return new double[]{v[0] + dx / far * 46, v[1] + dz / far * 46};
    }

    /** A ring of small blocks spreading over the floor. */
    private static void wave(double cx, double cz, double radius, double size, int color) {
        for (int k = 0; k < 28; k++) {
            double turn = k / 28.0 * TAU;
            s.box(cx + Math.cos(turn) * radius, 1 + size / 2, cz + Math.sin(turn) * radius * 0.65, size, size, size, color);
        }
    }

    /** Pieces thrown out that fall, bounce once and come to rest. age is in seconds. */
    private static void rubble(double cx, double cy, double cz, double age, int amount, double force, int color,
                               int other, int salt) {
        for (int k = 0; k < amount; k++) {
            double turn = luck(k, salt) * TAU, out = force * (0.3 + luck(k, salt + 1));
            double up = force * (0.6 + luck(k, salt + 2) * 1.6), size = 2.5 + luck(k, salt + 3) * 5;
            double air = (up + Math.sqrt(up * up + 2 * 260 * Math.max(1, cy))) / 260;
            double q = Math.min(age, air);
            double py = cy + up * q - 130 * q * q;
            if (age > air) py = size / 2 + Math.max(0, Math.sin((age - air) * 9)) * 9 * Math.max(0, 1 - (age - air) * 2.5);
            double slide = q + Math.min(0.35, Math.max(0, age - air)) * 0.4;
            s.box(cx + Math.cos(turn) * out * slide, Math.max(size / 2, py), cz + Math.sin(turn) * out * slide * 0.6,
                    size, size, size, k % 2 == 0 ? color : other);
        }
    }

    /** A jagged bolt from the sky. */
    private static void bolt(double px, double pz, int salt, int color) {
        double ox = 0;
        for (int k = 0; k < 11; k++) {
            double next = (luck(k, salt + (int) (now / 70)) - 0.5) * 26 * (k == 10 ? 0 : 1);
            for (int j = 0; j < 3; j++) {
                s.box(px + lerp(ox, next, j / 3.0), 210 - (k + j / 3.0) * 19, pz, 4, 8, 4, color);
            }
            ox = next;
        }
    }

    /** Which of its three attacks the boss uses on the k-th victim: new ones arrive with each phase. */
    private static int move(int k, int count) {
        int phase = phase(k, count);
        return phase == 1 ? 0 : phase == 2 ? (k % 2 == 0 ? 1 : 0) : (k % 3 == 0 ? 1 : 2);
    }

    private static int phase(int gone, int count) {
        return count < 3 ? 1 : gone * 3 / count >= 2 ? 3 : gone * 3 / count >= 1 ? 2 : 1;
    }

    private static final String[][] MOVE_SOUND = {
            {"entity.player.attack.sweep", "entity.ravager.roar", "item.trident.thunder"},
            {"entity.iron_golem.attack", "entity.blaze.shoot", "block.lava.extinguish"},
            {"item.trident.throw", "entity.vex.charge", "entity.warden.sonic_boom"}};
    private static final String[] WARN_SOUND = {"block.beacon.power_select", "entity.blaze.ambient", "entity.vex.ambient"};
    private static final String[] TITLE = {"THE KING OF THE ARENA", "BORN FROM THE LAVA LAKE", "HARVESTER OF SOULS"};

    /** One attack, from warning to aftermath. since is seconds from the hit, negative while it is coming. */
    private static void strike(int which, int type, double since, double lead, double[] v, double bx, double by,
                               double bz, int salt) {
        double come = clamp(1 + since / Math.min(0.55, lead)), after = Math.max(0, since);
        double px = v[0], pz = v[1];
        if (since < 0) { // always a warning under the feet first
            double beat = 12 + Math.sin(now / 60.0) * 2;
            wave(px, pz, beat + (-since) * 7, 2.4, 0xFFFF2030);
            disc(px, 0.9, pz, beat, 0x70FF1020);
        }
        if (which == 0 && type == 0) { // a crescent of light cut from the sword
            if (since < 0 && since > -0.55) {
                double dx = px - bx, dz = pz - bz, far = Math.max(1, Math.hypot(dx, dz));
                for (int k = -6; k <= 6; k++) {
                    double bend = Math.abs(k) * Math.abs(k) * 0.35;
                    double cx = bx + dx * come - dz / far * k * 4 - dx / far * bend;
                    double cz = bz + dz * come + dx / far * k * 4 - dz / far * bend;
                    s.box(cx, 24 + k * 1.6, cz, 5, 5, 5, Math.abs(k) < 3 ? 0xFFFFFFFF : 0xFF7AE8FF);
                }
            }
            if (since >= 0 && since < 0.35) {
                halo(px, 20, pz, 46, 0x9AF0FF, 1 - since / 0.35);
            }
        } else if (which == 0 && type == 1) { // the leaping slam: the shockwave
            if (since >= 0 && since < 0.7) {
                wave(px, pz, 8 + since * 130, 7 * (1 - since / 0.7) + 1, 0xFFFFD23F);
                wave(px, pz, 4 + since * 80, 4 * (1 - since / 0.7) + 1, 0xFFFFF6C0);
            }
            if (since >= 0) rubble(px, 2, pz, after, 12, 60, 0xFF6A6478, 0xFF4A4456, salt);
        } else if (which == 0) { // lightning called down
            if (since > -0.12 && since < 0.3) {
                bolt(px, pz, salt, 0xFFFFFFFF);
                bolt(px + 9, pz + 4, salt + 7, 0xFF8AD0FF);
                halo(px, 12, pz, 60, 0xC0E8FF, 1);
            }
            if (since >= 0) disc(px, 0.8, pz, 15, 0xA0101010);
        } else if (which == 1 && type == 0) { // a stone fist from above
            if (since > -0.55 && since < 0.9) {
                double y = since < 0 ? 150 * (1 - come * come) + 14 : 14 + clamp((since - 0.5) / 0.4) * 160;
                s.box(px, y + 10, pz, 30, 22, 26, 0xFF3A2A28);
                s.box(px, y + 26, pz, 18, 14, 16, 0xFF271B1A);
                for (int k = -1; k <= 1; k++) s.box(px + k * 9, y + 2, pz + 14, 7, 9, 5, 0xFF4A3634);
                s.box(px, y + 12, pz + 13.5, 14, 2, 1, 0xFFFF8A18);
            }
            if (since >= 0 && since < 0.6) wave(px, pz, 14 + since * 90, 6 * (1 - since / 0.6) + 1, 0xFF6A4A40);
            if (since >= 0) rubble(px, 3, pz, after, 14, 55, 0xFF3A2A28, 0xFFFF7A18, salt);
        } else if (which == 1 && type == 1) { // a lava bomb lobbed in a high arc
            if (since > -0.55 && since < 0) {
                for (int k = 0; k < 6; k++) {
                    double q = Math.max(0, come - k * 0.04);
                    double big = 15 - k * 2.2;
                    s.box(lerp(bx, px, q), lerp(by + 60, 10, q) + Math.sin(q * Math.PI) * 80, lerp(bz, pz, q), big, big,
                            big, k == 0 ? 0xFF3A2A28 : k < 3 ? 0xFFFF8A18 : 0xFFFFD23F);
                }
            }
            if (since >= 0) {
                disc(px, 0.8, pz, Math.min(24, 8 + since * 60), 0xC0FF5A08);
                if (since < 0.5) halo(px, 12, pz, 55, 0xFF8A18, 1 - since * 2);
                rubble(px, 6, pz, after, 16, 50, 0xFFFF8A18, 0xFFFFD23F, salt);
            }
        } else if (which == 1) { // the floor erupts
            if (since < 0) {
                for (int k = 0; k < 6; k++) {
                    double turn = k * TAU / 6 + salt;
                    for (int j = 1; j < 5; j++) {
                        double far = j * 5 * clamp(1 + since / lead);
                        s.box(px + Math.cos(turn) * far, 1, pz + Math.sin(turn) * far * 0.6, 3, 1, 3, 0xFFFFB030);
                    }
                }
            } else if (since < 1.1) {
                double tall = 150 * ease(since / 0.18) * (1 - clamp((since - 0.6) / 0.5));
                for (int k = 0; k * 11 < tall; k++) {
                    double wide = 20 - k * 0.8 + Math.sin(now / 50.0 + k) * 3;
                    s.box(px, k * 11 + 5, pz, wide, 12, wide * 0.6, k % 2 == 0 ? 0xFFFF6A10 : 0xFFFFC020);
                }
                halo(px, 30, pz, 70, 0xFF6A10, 1 - since);
            }
        } else if (type == 0) { // the scythe sweeps through
            if (since > -0.3 && since < 0.2) {
                double sweep = (since + 0.3) / 0.5;
                for (int k = 0; k < 14; k++) {
                    double turn = (sweep - k * 0.025) * Math.PI * 1.5 - 2.4;
                    double big = 7 - k * 0.4;
                    s.box(px + Math.cos(turn) * 34, 22 - k * 0.5, pz + Math.sin(turn) * 20, big, 3, big,
                            k < 3 ? 0xFFFFFFFF : 0xFFB45CFF);
                }
            }
        } else if (type == 1) { // three souls curving in
            if (since > -0.55 && since < 0) {
                for (int side = -1; side <= 1; side++) {
                    for (int k = 0; k < 5; k++) {
                        double q = Math.max(0, come - k * 0.05);
                        double bend = Math.sin(q * Math.PI) * side * 60;
                        double big = 9 - k * 1.5;
                        s.box(lerp(bx, px, q) + bend, lerp(by + 55, 20, q) + Math.sin(q * Math.PI) * 25 * (1 - Math.abs(side)),
                                lerp(bz, pz, q), big, big, big, k == 0 ? 0xFFE8D0FF : 0xFF8A3AE0);
                    }
                }
            }
            if (since >= 0 && since < 0.6) {
                wave(px, pz, 6 + since * 60, 4 * (1 - since / 0.6) + 1, 0xFFB45CFF);
                halo(px, 20 + since * 60, pz, 34, 0xC890FF, 1 - since / 0.6);
            }
        } else { // hands out of the ground
            if (since > -0.4 && since < 1.2) {
                double rise = ease((since + 0.4) / 0.4) * (1 - clamp((since - 0.6) / 0.6));
                disc(px, 0.85, pz, 20, 0xE0100418);
                for (int k = 0; k < 5; k++) {
                    double turn = k * TAU / 5 + salt, curl = clamp((since + 0.1) / 0.3) * 9;
                    for (int j = 0; j < 6; j++) {
                        double in = j > 2 ? curl * (j - 2) / 3 : 0;
                        s.box(px + Math.cos(turn) * (16 - in), 3 + j * 5 * rise, pz + Math.sin(turn) * (10 - in * 0.6),
                                4, 6, 4, j == 5 ? 0xFFD8C8F0 : 0xFF2A1844);
                    }
                }
            }
        }
    }

    /** One boss hunts everybody down; the last one standing brings the boss down. */
    static void boss(int which) {
        List<Integer> order = losers();
        int count = order.size();
        double at = clamp((p - 0.1) / 0.84) * count;
        int gone = (int) at;
        double t = at - gone;
        boolean attacking = gone < count && p > 0.1;
        int victim = attacking ? order.get(gone) : -1;
        int[] out = new int[n];
        Arrays.fill(out, Integer.MAX_VALUE);
        for (int k = 0; k < count; k++) out[order.get(k)] = k;

        double seconds = Settings.gameLength > 0 ? Settings.gameLength : SECONDS[game];
        double[] deaths = new double[n];
        for (int i = 0; i < n; i++) deaths[i] = out[i] < count ? hitAt(out[i], count) * seconds : 1e9;
        // the other two bosses hold the back of their arena
        Crowd.make(seed, n, seconds, deaths, 0, false, which == 0 ? -75 : -25, 80);
        double slot = 0.84 / Math.max(1, count) * seconds;
        double lead = Math.max(1.0, slot * HIT), follow = Math.max(2.0, slot * (1 - HIT));
        double[] since = new double[count];
        for (int k = 0; k < count; k++) since[k] = (p - hitAt(k, count)) * seconds + late;
        int dead = 0;
        while (dead < count && since[dead] >= 0) dead++;

        boolean middle = which == 0; // you hold the middle of the ring and rush out from it
        double homeZ = middle ? 0 : -75;
        double[] home = middle ? new double[]{0, 0} : new double[]{0, -62};
        double bx, bz;
        if (slot > 1.4) { // time to walk from one to the next
            double[] from = gone > 0 && count > 0 ? reach(spot(which, order.get(Math.min(gone, count) - 1), out, count), homeZ) : home;
            double[] to = attacking ? reach(spot(which, victim, out, count), homeZ) : from;
            double walked = ease(t / 0.45);
            bx = lerp(from[0], to[0], walked);
            bz = lerp(from[1], to[1], walked);
        } else { // a big crowd: glide through the middle of the next few, never jumping
            double sx = 0, sz = 0, sum = 0;
            for (int k = gone - 4; k <= gone + 4; k++) {
                double weight = Math.max(0, 1 - Math.abs(at - (k + 0.5)) / 3.5);
                if (weight <= 0) continue;
                double[] to = k < 0 || k >= count ? home : reach(spot(which, order.get(k), out, count), homeZ);
                sx += to[0] * weight;
                sz += to[1] * weight;
                sum += weight;
            }
            bx = sum > 0 ? sx / sum : home[0];
            bz = sum > 0 ? sz / sum : home[1];
        }

        double intro = p * seconds, introLength = Math.max(1.6, 0.1 * seconds); // the entrance
        double arrive = clamp(intro / introLength);
        double[] look = spot(which, attacking ? victim : count > 0 ? winner : 0, out, count);
        double yaw = arrive < 1 ? 0 : Math.atan2(look[0] - bx, look[1] - bz);
        double untilHit = attacking ? (hitAt(gone, count) - p) * seconds : 99;
        double wind = untilHit > 0 && untilHit < 0.7 ? ease(1 - untilHit / 0.7) : 0;
        int phase = phase(dead, count);
        double[] champ = spot(which, winner, out, count);
        camera(0, 0.46, 0.68, bx * 0.15, 36, 0, champ[0], 0, champ[1]);

        bossStage(which); // each has its own arena, so no shared stadium over the top
        // how the boss got here and how it goes
        double beaten = done > 0 ? late : 0; // seconds since the last blow
        double burst = beaten - 1.7;
        double lift = which == 2 ? 9 + Math.sin(now / 300.0) * 4 : 0;
        double grow = phase == 3 ? 1.12 : phase == 2 ? 1.06 : 1;
        if (arrive < 1) {
            if (which == 0) lift += 230 * (1 - ease(arrive / 0.6) * ease(arrive / 0.6));
            else if (which == 1) lift -= 100 * (1 - ease(arrive / 0.75));
            else grow *= 0.15 + 0.85 * ease(arrive / 0.75);
        }
        if (attacking && which == 0 && move(gone, count) == 1 && untilHit < 0.7 && untilHit > -0.3) {
            lift += Math.sin(clamp((0.7 - untilHit) / 0.7) * Math.PI) * 70; // the leap
        }
        double stagger = beaten > 0.35 && burst < 0 ? Math.sin(beaten * 22) * 0.16 * (1 - beaten / 2) : 0;
        double sink = ease((beaten - 0.9) / 0.8);
        double size3 = (which == 0 ? 2.9 : 2.7) * grow;
        Scene3D.Pose body = at(bx, lift - sink * 14, bz, yaw, size3).turnX(-sink * 0.35).turnZ(stagger);
        boolean walking = slot > 1.4 && attacking && t < 0.45 && arrive >= 1;
        double step = walking ? Math.sin(now / 110.0) * 0.6 : 0;
        double raise = done > 0 ? 0.3 : arrive < 1 ? 2.6 * ease((arrive - 0.6) / 0.3) : untilHit < 0 ? 0.35 : 0.5 + wind * 2.4;
        disc(bx, 0.7, bz, 30 * Math.min(1, grow) * (burst > 0 ? 0 : 1), 0x70000000);
        if (burst <= 0) {
            if (which == 0) lokiBoss(body, step, raise);
            else if (which == 1) magmaBoss(body, step, raise);
            else reaperBoss(body, raise);
        }
        int tint = which == 0 ? 0xFFD23F : which == 1 ? 0xFF5A10 : 0xA040FF;
        if (phase > 1 && done == 0) { // angrier: sparks circle it
            halo(bx, 45 + lift, bz - 8, 52 + phase * 8, tint, 0.35 + phase * 0.12);
            for (int k = 0; k < phase * 6; k++) {
                double turn = now / (420.0 - phase * 60) + k * TAU / (phase * 6);
                s.box(bx + Math.cos(turn) * 36, 10 + (now / 14 + k * 37) % 90 + lift, bz + Math.sin(turn) * 22, 2.6, 2.6,
                        2.6, 0xFF000000 | tint);
            }
        }

        if (arrive < 1 || intro < introLength + 0.6) { // the entrance effects
            double after = intro - introLength * 0.6;
            if (which == 0) {
                if (after > 0 && after < 0.8) {
                    wave(bx, bz, 10 + after * 200, 8 * (1 - after / 0.8) + 1, 0xFFFFD23F);
                    rubble(bx, 2, bz, after, 20, 70, 0xFF6A6478, 0xFFE8B820, 960);
                }
                if (after > -0.1 && after < 0.25) {
                    bolt(bx - 70, bz, 961, 0xFFFFFFFF);
                    bolt(bx + 70, bz, 962, 0xFFFFFFFF);
                }
                Games.once("boss-land", "entity.lightning_bolt.thunder", 1F, 0.9F);
            } else if (which == 1) {
                rubble(bx, 4, bz + 10, intro % 0.9, 22, 70, 0xFFFF7A18, 0xFFFFD23F, 963);
                wave(bx, bz, 40 + Math.sin(intro * 9) * 6, 5, 0xFFFF7A18);
                Games.once("boss-land", "entity.ravager.roar", 0.6F, 1F);
            } else {
                for (int k = 0; k < 46; k++) { // mist spiralling in
                    double q = (intro * 0.7 + luck(k, 964)) % 1, turn = luck(k, 965) * TAU + q * 4;
                    double far = (1 - q) * 120 * (1 - arrive * 0.6);
                    s.box(bx + Math.cos(turn) * far, 8 + luck(k, 966) * 90, bz + Math.sin(turn) * far * 0.6, 4, 4, 4,
                            k % 2 == 0 ? 0xC08A3AE0 : 0xC0301A50);
                }
                Games.once("boss-land", "entity.wither.spawn", 0.9F, 0.6F);
            }
        }

        double size = bodySize();
        for (int i = 0; i < n; i++) {
            double[] v = spot(which, i, out, count);
            int k = out[i];
            if (k < count && since[k] >= 0) { // hit: each attack kills in its own way
                double u = since[k];
                int type = move(k, count);
                double dx = v[0], dz = v[1] - homeZ, far = Math.max(1, Math.hypot(dx, dz));
                if (u < 1.25) {
                    double q = u / 1.25;
                    boolean squash = which == 1 && type == 0;
                    boolean sinks = which == 2 && type == 2;
                    if (squash) {
                        figure(i, at(v[0], 1, v[1], luck(i, 801) * TAU, size).scale(1.5, Math.max(0.12, 1 - u * 9), 1.5), 0, 0);
                    } else if (sinks) {
                        figure(i, at(v[0], -30 * size * ease((u - 0.15) / 0.9), v[1], u * 4, size), swing(i) * 2, 2.8);
                    } else if (which == 0 && type == 2) { // jolted, then toppled
                        double jolt = u < 0.35 ? Math.sin(now / 22.0) * 2.5 : 0;
                        figure(i, at(v[0] + jolt, 0, v[1], yaw + Math.PI, size).turnX(-ease((u - 0.35) / 0.4) * 1.5), 0, 2.8);
                    } else if (which == 2 && type == 0) { // cut down where they stand
                        figure(i, at(v[0], 0, v[1], yaw + Math.PI, size).turnZ(ease((u - 0.1) / 0.45) * 1.55), 0, 1);
                    } else { // thrown, tumbling, landing and sliding
                        double high = which == 1 && type == 2 ? 120 : which == 0 && type == 1 ? 70 : 34;
                        double air = Math.min(1, u / 0.9), slide = Math.min(1, u / 1.1);
                        double px = v[0] + dx / far * slide * 44, pz = v[1] + dz / far * slide * 26;
                        double py = Math.sin(air * Math.PI) * high;
                        figure(i, at(px, py, pz, yaw, size).move(0, 16, 0).turnX(-air * (Math.PI * 2.5)).move(0, -16, 0),
                                swing(i), 2.6);
                    }
                } else if (!(which == 2 && type == 2)) { // where they came to rest
                    boolean thrown = !(which == 1 && type == 0) && !(which == 2 && type == 0) && !(which == 0 && type == 2);
                    double px = v[0] + (thrown ? dx / far * 44 : 0), pz = v[1] + (thrown ? dz / far * 26 : 0);
                    if (Settings.blood) disc(px, 0.6, pz, 10 * size, 0xC0600000);
                    if (which == 1 && type == 0) {
                        figure(i, at(px, 1, pz, luck(i, 801) * TAU, size).scale(1.5, 0.12, 1.5), 0, 0);
                    } else {
                        figure(i, at(px, 4 * size, pz, luck(i, 801) * TAU, size).turnX(-1.5), 0, 0);
                    }
                }
                splat(i, v[0], 14, v[1]);
                if (Settings.blood && u < 0.5) balls(v[0], 16 + u * 20, v[1], 8 + u * 60, 12, 0xFFC00808, 0xFF780000, 930 + k % 20);
                continue;
            }
            disc(v[0], 0.6, v[1], 8 * size, 0x50000000);
            double face = done > 0 ? 0 : Math.atan2(bx - v[0], bz - v[1]);
            boolean scared = i == victim && untilHit < lead;
            double when = Math.min(p, 0.96) * seconds;
            if (done == 0 && !scared && Math.abs(Crowd.legs(i, when)) > 0.15) face = Crowd.yaw(i, when); // running
            stand(i, v[0], done == 0 ? Crowd.up(i, when) : 0, v[1], face, size, done == 0 ? Crowd.legs(i, when) : 0);
            tag(i, v[0], 40 * Arena.PEOPLE * size, v[1], i == victim || count + 1 - dead <= 5);
        }

        for (int k = 0; k < count; k++) { // every attack still being seen, so nothing is cut short
            if (since[k] < -lead || since[k] > follow) continue;
            int type = move(k, count);
            strike(which, type, since[k], Math.min(lead, Math.max(0.35, slot)), spot(which, order.get(k), out, count), bx,
                    lift, bz, 970 + k % 40);
            if (since[k] > -0.75 && since[k] < 0) Games.once("warn" + k, WARN_SOUND[which], 1.2F, 0.6F);
            if (since[k] >= 0 && since[k] < 0.5) Games.once("hit" + k, MOVE_SOUND[which][type], 0.9F, 1F);
        }

        if (done > 0) { // the winner's blow, then it breaks apart
            if (beaten < 0.4) {
                for (int k = 0; k < 7; k++) {
                    double q = Math.max(0, beaten / 0.4 - k * 0.06);
                    s.box(lerp(champ[0], bx, q), lerp(22, 60, q) + Math.sin(q * Math.PI) * 30, lerp(champ[1], bz, q),
                            9 - k, 9 - k, 9 - k, k == 0 ? 0xFFFFFFFF : 0xFFFFE030);
                }
                Games.after("boss-blow", "entity.player.attack.crit", 0.6F, 1F);
            } else if (burst < 0) { // cracks of light open all over it
                int cracks = (int) (beaten * 12);
                for (int k = 0; k < cracks; k++) {
                    s.box(bx + (luck(k, 980) - 0.5) * 40, 8 + luck(k, 981) * 80, bz + 16 + luck(k, 982) * 4, 2,
                            5 + luck(k, 983) * 10, 2, 0xFFFFF6C0);
                }
                halo(bx, 45, bz - 6, 30 + beaten * 40, 0xFFF0B0, clamp(beaten / 1.7));
                Games.after("boss-hurt", "entity.wither.hurt", 0.6F, 1F);
            } else {
                int one = which == 0 ? 0xFFFFC820 : which == 1 ? 0xFF3A2A28 : 0xFF1A1228;
                int two = which == 0 ? 0xFF2A6A9A : which == 1 ? 0xFFFF8A18 : 0xFF8A3AE0;
                rubble(bx, 45, bz, burst, 70, 75, one, two, 990);
                if (burst < 0.8) {
                    halo(bx, 45, bz, 60 + burst * 200, tint, 1 - burst / 0.8);
                    wave(bx, bz, 10 + burst * 220, 9 * (1 - burst / 0.8) + 1, 0xFF000000 | tint);
                }
                Games.after("boss-burst", "entity.generic.explode", 0.7F, 1F);
                Games.after("boss-gone", "entity.ender_dragon.death", 1.2F, 0.5F);
            }
        }
        s.flush();

        var font = Minecraft.getInstance().font;
        if (koSeed != seed) {
            koSeed = seed;
            koSaid = -1;
        }
        if (which == 0 && dead > 0 && since[dead - 1] < 0.7) { // your kills sometimes shout KO
            int hit = order.get(dead - 1);
            if (luck(hit, 901) < 0.45) {
                if (koSaid != dead) {
                    koSaid = dead;
                    Games.ko();
                }
                double[] v = spot(which, hit, out, count);
                double[] on = s.project(v[0], 40, v[1]);
                // a small clean tag that pops in above them and fades away
                double age = since[dead - 1];
                float big = (float) (2.0 - ease(age / 0.12) * 0.4);
                int alpha = (int) (255 * clamp((0.7 - age) / 0.2));
                if (alpha > 8) {
                    g.pose().pushMatrix();
                    g.pose().translate((float) Math.max(x + 30, Math.min(x + w - 30, on[0])),
                            (float) Math.max(y + 40, Math.min(y + h - 50, on[1])));
                    g.pose().scale(big, big);
                    int half = font.width("KO") / 2;
                    g.fill(-half - 5, -7, half + 5, 7, alpha * 3 / 4 << 24 | 0x101216);
                    g.fill(-half - 5, 6, half + 5, 7, alpha << 24 | 0xFF4050);
                    g.drawString(font, "KO", -half, -4, alpha << 24 | 0xFFFFFF, false);
                    g.pose().popMatrix();
                }
            }
        }
        // the boss's name and health, in thirds for the three phases
        String name = which == 0 ? Minecraft.getInstance().getUser().getName() : BOSS_NAMES[which];
        double health = done > 0 ? 0 : 1 - 0.85 * dead / Math.max(1, count);
        int mid = x + w / 2;
        g.fill(mid - 72, y + 3, mid + 72, y + 21, 0xC0000000);
        g.drawCenteredString(font, done > 0 && beaten > 1.7 ? "BOSS DEFEATED" : "BOSS " + name, mid, y + 5, BOSS_COLORS[which]);
        g.fill(mid - 68, y + 15, mid + 68, y + 19, 0xFF3A0A0A);
        g.fill(mid - 68, y + 15, mid - 68 + (int) (136 * health * ease(arrive)), y + 19, 0xFFE02030);
        for (int k = 1; k < 3; k++) g.fill(mid - 68 + k * 45, y + 15, mid - 67 + k * 45, y + 19, 0xFF000000);
        if (done == 0) g.drawString(font, "Left: " + (n - dead), x + 6, y + 6, Ui.TEXT);
        if (arrive < 1 && p > 0) { // name card
            int slide = (int) ((1 - ease(arrive / 0.25)) * w);
            g.fill(x - slide, y + h - 68, x + w - slide, y + h - 28, 0xC8000000);
            g.fill(x - slide, y + h - 68, x + w - slide, y + h - 67, BOSS_COLORS[which]);
            g.fill(x - slide, y + h - 29, x + w - slide, y + h - 28, BOSS_COLORS[which]);
            g.pose().pushMatrix();
            g.pose().translate(mid + slide, y + h - 63);
            g.pose().scale(2F, 2F);
            g.drawCenteredString(font, name, 0, 0, BOSS_COLORS[which]);
            g.pose().popMatrix();
            g.drawCenteredString(font, TITLE[which], mid - slide, y + h - 41, 0xFFFFFFFF);
        }
        for (int k = 2; k <= 3; k++) { // a banner as each new phase begins
            int first = (count * (k - 1) + 2) / 3;
            if (count < 3 || first >= count) continue;
            double up = since[first - 1 < 0 ? 0 : first - 1];
            if (up >= 0 && up < 1.5 && done == 0) {
                g.pose().pushMatrix();
                g.pose().translate(mid, y + 30);
                float big = (float) (2.6 - ease(up * 4));
                g.pose().scale(big, big);
                g.drawCenteredString(font, k == 3 ? "FINAL PHASE" : "PHASE 2", 0, 0, k == 3 ? 0xFFFF4040 : 0xFFFFE030);
                g.pose().popMatrix();
                Games.once("phase" + k, "entity.ender_dragon.growl", 0.7F + k * 0.1F, 0.8F);
            }
        }
        Games.click(gone);
    }

    private static void bossStage(int which) {
        if (which == 0) { // a golden throne hall at night
            s.sky(x, y, w, h, 0xFF0A0620, 0xFF5A2A60, 50);
            s.skyline(x, y + (int) (h * 0.46), w, 0xFF1C1030, 0, 24, true);
            floor(190, 100, 0xFF4A4456, 0xFF26222E);
            s.blockNow(new Scene3D.Pose(), -22, 0.5, -96, 22, 1, 96, 0xFF8A1020);
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 0; k < 3; k++) {
                    double px = side * 176, pz = -76 + k * 70;
                    s.box(px, 30, pz, 16, 60, 16, 0xFF6A6478);
                    s.box(px, 63, pz, 22, 6, 22, 0xFFE8B820);
                    s.box(px, 72 + Math.sin(now / 90.0 + k) * 2, pz, 8, 12, 8, 0xFFFF9A20);
                }
            }
            s.box(0, 40, -96, 54, 80, 8, 0xFF9A1830);
            s.box(0, 84, -96, 64, 8, 10, 0xFFE8B820);
        } else if (which == 1) { // a rock island in a lava lake
            s.sky(x, y, w, h, 0xFF1A0503, 0xFFB83A10, 0);
            s.skyline(x, y + (int) (h * 0.46), w, 0xFF2A0A06, 0, 38, false);
            s.blockNow(new Scene3D.Pose(), -700, -16, -420, 700, -14, 460, 0xFFE85A08);
            floor(190, 100, 0xFF3C2C2A, 0xFF1E1412);
            for (int k = 0; k < 14; k++) { // glowing cracks and bubbles
                double px = luck(k, 940) * 340 - 170, pz = luck(k, 941) * 170 - 85;
                s.blockNow(new Scene3D.Pose(), px, 0.5, pz, px + 16, 0.7, pz + 2, 0xFFFF7A18);
                double rise = (now / 900.0 + luck(k, 942)) % 1;
                s.box((k % 2 == 0 ? -1 : 1) * (200 + luck(k, 943) * 60), -14 + rise * 40, luck(k, 944) * 200 - 100,
                        6, 6, 6, 0xFFFFB020);
            }
        } else { // a graveyard under a purple moon
            s.sky(x, y, w, h, 0xFF06020F, 0xFF32145A, 70);
            s.skyline(x, y + (int) (h * 0.46), w, 0xFF140A26, 0, 30, false);
            floor(190, 100, 0xFF241C30, 0xFF120C1C);
            for (int k = 0; k < 12; k++) {
                double px = (k % 2 == 0 ? -1 : 1) * (160 + luck(k, 950) * 22), pz = -88 + k * 15;
                s.box(px, 10, pz, 14, 20, 5, 0xFF6C6A7C);
                s.box(px, 22, pz, 10, 4, 5, 0xFF6C6A7C);
            }
            for (int k = 0; k < 24; k++) {
                double turn = now / 2400.0 + k * 0.8;
                s.box(Math.cos(turn) * (90 + k * 5), 20 + k % 7 * 11, Math.sin(turn) * 70 - 20, 2, 2, 2, 0xC0C890FF);
            }
        }
    }

    /** You, in your own skin exactly as it is, big, with a great sword. */
    private static void lokiBoss(Scene3D.Pose body, double walk, double raise) {
        s.named = false; // the boss has the health bar instead
        s.playerSteady(Minecraft.getInstance().getUser().getName(), body, walk, raise);
        s.named = true;
        Scene3D.Pose arm = body.move(-6, 22, 0).turnX(-raise);
        s.block(arm, -1, -11, -3, 1, -9, 2, 0xFF5A3418);
        s.block(arm, -3.5, -11.5, 2, 3.5, -8.5, 3.5, 0xFFFFC820);
        for (int k = 0; k < 3; k++) s.block(arm, -0.8, -11.4, 3.5 + k * 6, 0.8, -8.6, 9.5 + k * 6, k == 2 ? 0xFF9AF0FF : 0xFF5AD8F0);
    }

    private static void magmaBoss(Scene3D.Pose body, double walk, double raise) {
        int rock = 0xFF3A2A28, dark = 0xFF271B1A;
        int hot = (now / 220) % 2 == 0 ? 0xFFFF8A18 : 0xFFFFB030;
        s.block(body, -8, 0, -3 + walk * 4, -2, 12, 3 + walk * 4, dark);
        s.block(body, 2, 0, -3 - walk * 4, 8, 12, 3 - walk * 4, dark);
        s.block(body, -9, 12, -5, 9, 26, 5, rock);
        s.block(body, -1, 14, 5, 1, 24, 5.6, hot);
        s.block(body, -6, 19, 5, -1, 20.5, 5.6, hot);
        s.block(body, 1, 16, 5, 6.5, 17.5, 5.6, hot);
        s.block(body, -5, 26, -4, 5, 34, 4, rock);
        s.block(body, -3.6, 30, 4, -1.2, 31.8, 4.6, 0xFFFFE030);
        s.block(body, 1.2, 30, 4, 3.6, 31.8, 4.6, 0xFFFFE030);
        s.block(body, -3, 27, 4, 3, 28.4, 4.6, hot);
        for (int side = -1; side <= 1; side += 2) {
            s.block(body, side * 5, 32, -1.5, side * 5 + 2.5, 35, 1.5, 0xFFD8C8A8);
            s.block(body, side * 6.5, 35, -1, side * 6.5 + 1.8, 39, 1, 0xFFF0E4C8);
            s.block(body, side * 12 - 4.5, 22, -4.5, side * 12 + 4.5, 29, 4.5, dark); // shoulder
            Scene3D.Pose arm = body.move(side * 12, 24, 0).turnX(-raise);
            s.block(arm, -3, -9, -3, 3, 1, 3, rock);
            s.block(arm, -4.5, -18, -4.5, 4.5, -9, 4.5, dark);
            s.block(arm, -2.5, -15, 4.5, 2.5, -13, 5.1, hot);
        }
    }

    private static void reaperBoss(Scene3D.Pose body, double raise) {
        int robe = 0xFF1A1228, edge = 0xFF35205A;
        for (int k = 0; k < 5; k++) { // a ragged robe that narrows upwards
            double half = 10 - k * 1.1, sway = Math.sin(now / 260.0 + k) * (4 - k) * 0.35;
            s.block(body, -half + sway, k * 5, -4.5 + k * 0.2, half + sway, k * 5 + 5, 4.5 - k * 0.2, k % 2 == 0 ? robe : edge);
        }
        s.block(body, -6, 25, -5, 6, 37, 4, robe);              // hood
        s.block(body, -3.8, 26.5, 4, 3.8, 34, 4.8, 0xFFE8E4DC); // skull
        int eye = (now / 300) % 2 == 0 ? 0xFFB45CFF : 0xFFE0B0FF;
        s.block(body, -2.9, 30.5, 4.8, -0.8, 32.6, 5.4, eye);
        s.block(body, 0.8, 30.5, 4.8, 2.9, 32.6, 5.4, eye);
        for (int k = -2; k <= 2; k++) s.block(body, k * 1.3 - 0.4, 27, 4.8, k * 1.3 + 0.4, 28.4, 5.3, 0xFF2A1A30);
        for (int side = -1; side <= 1; side += 2) {
            Scene3D.Pose arm = body.move(side * 8.5, 23, 0).turnX(-raise);
            s.block(arm, -2, -9, -2, 2, 1, 2, edge);
            s.block(arm, -1.2, -13, -1.2, 1.2, -9, 1.2, 0xFFE8E4DC);
        }
        Scene3D.Pose scythe = body.move(-8.5, 23, 0).turnX(-raise).move(0, -11, 0);
        for (int k = 0; k < 4; k++) s.block(scythe, -0.7, -0.7, -6 + k * 7, 0.7, 0.7, 1 + k * 7, 0xFF6A4A30);
        s.block(scythe, -0.6, -1.2, 20, 5, 1.2, 23.5, 0xFFD8D0F0);
        s.block(scythe, 5, -1, 18.5, 11, 1, 22, 0xFFC8B8F8);
        s.block(scythe, 11, -0.8, 15.5, 15, 0.8, 19.5, 0xFFB45CFF);
    }
}
