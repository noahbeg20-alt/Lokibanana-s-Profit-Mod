package me.donutprofit;

import static me.donutprofit.Arena.*;

/**
 * What actually happens in each elimination game. Everything here runs on real seconds from the moment
 * of the hit (tau: negative before it), so trains, falls and splashes take the same time with 5 players or 50.
 */
final class Acts {
    private static final double TAU = Math.PI * 2, G = 300;

    // ---------------------------------------------------------------- timing

    /** How long before the hit this game's danger can be seen. */
    static double lead(int game) {
        return switch (game) {
            case 37 -> 2.2;
            case 39, 38, 32 -> 1.8;
            case 24, 25, 29, 30, 35, 41, 43, 47 -> 1.6;
            default -> 1.25;
        };
    }

    /** How long the one who was hit takes to finish dying. */
    static double dying(int game) {
        return game == 39 ? 2.6 : game == 40 || game == 38 || game == 41 ? 1.9 : 1.4;
    }

    // ---------------------------------------------------------------- physics bits

    /** Where something thrown up at vy is after a while, bouncing off the floor with less each time. */
    static double bounced(double vy, double from, double t, double keep) {
        double y = from, v = vy;
        for (int hops = 0; hops < 4; hops++) {
            double land = (v + Math.sqrt(v * v + 2 * G * y)) / G;
            if (t <= land) return y + v * t - G * t * t / 2;
            t -= land;
            v = (G * land - v) * keep;
            y = 0;
            if (v < 12) break;
        }
        return 0;
    }

    /** Chunks thrown out from a hit: they fly, fall, bounce and slide to rest. */
    static void chunks(double px, double py, double pz, double t, int count, double speed, double up,
                       double size, int a, int b, double keep, int salt) {
        if (t < 0 || t > 1.6) return;
        double fade = t < 1.2 ? 1 : (1.6 - t) / 0.4;
        double slid = (1 - Math.exp(-2.2 * t)) / 2.2; // drag slows them
        for (int i = 0; i < count; i++) {
            double angle = luck(i, salt) * TAU, v = speed * (0.35 + luck(i, salt + 1) * 0.65);
            double big = size * (0.6 + luck(i, salt + 2) * 0.8) * fade;
            s.box(px + Math.cos(angle) * v * slid, big / 2 + bounced(up * (0.4 + luck(i, salt + 3) * 0.6), py, t, keep),
                    pz + Math.sin(angle) * v * slid * 0.6, big, big * (0.6 + luck(i, salt + 4) * 0.6), big,
                    i % 2 == 0 ? a : b);
        }
    }

    /** Rings spreading across water or dust. */
    static void ripple(double px, double py, double pz, double t, double reach, int rgb) {
        for (int ring = 0; ring < 2; ring++) {
            double u = (t - ring * 0.22) / 0.9;
            if (u <= 0 || u >= 1) continue;
            double r = reach * (1 - (1 - u) * (1 - u));
            int c = (int) ((1 - u) * 200) << 24 | rgb;
            for (int i = 0; i < 20; i++) {
                double a = i * TAU / 20;
                s.box(px + Math.cos(a) * r, py + 0.7, pz + Math.sin(a) * r * 0.6, 4, 1, 3, c);
            }
        }
    }

    /** Soft puffs that rise, swell and fade. */
    static void puffs(double px, double py, double pz, double t, int count, int rgb, int salt) {
        double u = t / 1.2;
        if (u <= 0 || u >= 1) return;
        for (int i = 0; i < count; i++) {
            double a = luck(i, salt) * TAU, far = 5 + 26 * Math.sqrt(u) * luck(i, salt + 1);
            double big = (6 + luck(i, salt + 2) * 8) * (0.5 + u);
            s.box(px + Math.cos(a) * far, py + 4 + u * 40 * luck(i, salt + 3), pz + Math.sin(a) * far * 0.5,
                    big, big * 0.8, big * 0.6, (int) ((1 - u) * 120) << 24 | rgb);
        }
    }

    /** Cracks running out from a heavy landing; they stay while it is fresh. */
    static void cracks(double px, double pz, double t, double reach, int salt) {
        if (t < 0 || t > 2.2) return;
        int c = (int) (220 * Math.min(1, (2.2 - t) / 0.6)) << 24 | 0x140C08;
        double grow = Math.min(1, t * 7);
        for (int i = 0; i < 7; i++) {
            double a = i * TAU / 7 + luck(i, salt), x0 = px, z0 = pz;
            for (int k = 1; k <= 3; k++) {
                a += (luck(i * 5 + k, salt) - 0.5) * 0.9;
                double x1 = x0 + Math.cos(a) * reach * grow / 3, z1 = z0 + Math.sin(a) * reach * grow * 0.6 / 3;
                for (int m = 0; m < 3; m++) {
                    double mx = lerp(x0, x1, m / 3.0), mz = lerp(z0, z1, m / 3.0);
                    s.blockNow(new Scene3D.Pose(), mx - 2.2, 0.5, mz - 0.8, mx + 2.2, 0.75, mz + 0.8, c);
                }
                x0 = x1;
                z0 = z1;
            }
        }
    }

    /** The warning on the floor: a flashing ring that closes in, and an exclamation mark. */
    static void warn(double px, double pz, double tau, double from) {
        if (tau >= 0 || tau < -from) return;
        double u = 1 + tau / from, r = lerp(42, 15, u);
        int c = (now / (u > 0.6 ? 80 : 170)) % 2 == 0 ? 0xFFFF2030 : 0xFFFFD020;
        for (int i = 0; i < 16; i++) {
            double a = i * TAU / 16 + now % 100000 / 400.0;
            s.box(px + Math.cos(a) * r, 1, pz + Math.sin(a) * r * 0.7, 5, 1.4, 4, c);
        }
    }

    /** A soft shadow that grows as something comes down. */
    private static void shadow(double px, double pz, double r, double dark) {
        int c = (int) (clamp(dark) * 150) << 24;
        s.blockNow(new Scene3D.Pose(), px - r, 0.52, pz - r * 0.45, px + r, 0.62, pz + r * 0.45, c);
        s.blockNow(new Scene3D.Pose(), px - r * 0.65, 0.54, pz - r * 0.7, px + r * 0.65, 0.66, pz + r * 0.7, c);
    }

    private static void box(double x, double y, double z, double w, double h, double d, int c) {
        s.box(x, y, z, w, h, d, c);
    }

    /** A chain of blocks along a curve, thinning toward its tip: tentacles, necks, stems. */
    private static void limb(double ax, double ay, double az, double bx, double by, double bz, double cx, double cy,
                             double cz, int links, double thick, double thin, int color, int spot, double wave) {
        for (int k = 0; k <= links; k++) {
            double f = k / (double) links, q = 1 - f;
            double sway = Math.sin(now / 190.0 - f * 6) * wave * f;
            double px = q * q * ax + 2 * q * f * bx + f * f * cx + sway, py = q * q * ay + 2 * q * f * by + f * f * cy;
            double pz = q * q * az + 2 * q * f * bz + f * f * cz;
            double big = lerp(thick, thin, f);
            box(px, py, pz, big, big, big * 0.9, color);
            if (spot != 0 && k % 2 == 1) box(px, py - big * 0.3, pz + big * 0.5, big * 0.35, big * 0.35, 2, spot);
        }
    }

    // ---------------------------------------------------------------- games 25 to 50

    /** The danger for one elimination. side is where it comes from, -1 or 1; k tells them apart. */
    static void act(int game, double px, double pz, double tau, int side, int k) {
        int salt = 2000 + k % 40 * 11;
        double come = clamp(1 + tau / lead(game)); // 0 when first seen, 1 at the hit
        switch (game) {
            case 24 -> { // train: crossing lamps, then it storms in and brakes with sparks
                boolean lamp = now / 180 % 2 == 0;
                if (tau < 0.2) {
                    for (int e = -1; e <= 1; e += 2) {
                        box(e * 214, 22, pz - 30, 4, 44, 4, 0xFF30323A);
                        box(e * 214 - 6, 46, pz - 30, 9, 9, 5, lamp ? 0xFFFF2020 : 0xFF501010);
                        box(e * 214 + 6, 46, pz - 30, 9, 9, 5, lamp ? 0xFF501010 : 0xFFFF2020);
                    }
                    warn(px, pz, tau, 1.6);
                }
                if (tau < -0.95 || tau > 1.9) return;
                double gone = tau < 0 ? 380 * tau : tau < 1 ? 380 * tau - 130 * tau * tau : 250 + (tau - 1) * (120 + 500 * (tau - 1));
                double x = px - side * gone;
                Extra.thing(game, x, 0, pz, -side);
                if (tau > 0.1 && tau < 1.1) { // brakes screaming
                    for (int w = 0; w < 10; w++) {
                        double f = (now / 160.0 + w * 0.37) % 1;
                        box(x + side * (f * 30 + w % 3 * 22 - 20), 2 + f * 11 * (w % 2 + 1), pz + 20, 2, 2, 2, 0xFFFFC840);
                    }
                }
            }
            case 25 -> { // bull: paws the ground, lowers its head, then charges
                warn(px, pz, tau, 1.2);
                double start = px + side * 230;
                if (tau < -0.75) {
                    double paw = Math.max(0, Math.sin(now / 90.0));
                    Extra.thing(game, start, paw * 2, pz, -side);
                    box(start - side * 22, 3 + paw * 6, pz + 10, 6, 5, 6, 0xFF2A1810);
                    puffs(start + side * 24, 0, pz, now % 700 / 700.0, 5, 0xD8B878, salt);
                } else if (tau < 1.3) {
                    double x = tau < 0 ? lerp(start, px, Math.pow(1 + tau / 0.75, 2)) : px - side * (520 * tau - 130 * tau * tau);
                    Extra.thing(game, x, Math.abs(Math.sin(now / 75.0)) * 5, pz, -side);
                    for (int d = 1; d <= 4; d++) box(x + side * (26 + d * 15), 3 + d * 2, pz + (d % 2) * 8, 4 + d * 2,
                            4 + d * 2, 5, (130 - d * 26) << 24 | 0xE8CC98);
                }
                if (tau >= 0) chunks(px, 4, pz, tau, 8, 110, 120, 4, 0xFFC89050, 0xFF8A6030, 0.25, salt);
            }
            case 26 -> { // boulder: gathers speed, bounces, grinds the floor
                warn(px, pz, tau, 1.25);
                if (tau > -1.25 && tau < 1.5) {
                    double d = tau < 0 ? -330 * Math.pow(-tau / 1.25, 1.6) : 300 * tau + 60 * tau * tau;
                    double x = px - side * d;
                    double hop = Math.abs(Math.sin(d / 46.0)) * 9 * (tau < 0 ? 1 : Math.max(0, 1 - tau));
                    Extra.thing(game, x, hop, pz, -side);
                    for (int m = 1; m <= 5; m++) box(x + side * (18 + m * 17), 4 + m, pz + (m % 3 - 1) * 9, 5 + m * 2,
                            4 + m, 6, (140 - m * 24) << 24 | 0xA89C88);
                }
                cracks(px, pz, tau, 44, salt);
                chunks(px, 12, pz, tau, 12, 150, 110, 6, 0xFF7A7468, 0xFF565048, 0.3, salt);
            }
            case 27 -> { // traffic: headlights, a horn, brakes and skid marks
                warn(px, pz, tau, 1.0);
                if (tau > 0) {
                    for (int m = 0; m < 9; m++) {
                        double at = m * 13 * Math.min(1, tau * 3);
                        for (int w = -1; w <= 1; w += 2) s.blockNow(new Scene3D.Pose(), px - side * at - 7, 0.5,
                                pz + w * 12 - 2, px - side * at + 7, 0.7, pz + w * 12 + 2, 0xB0101014);
                    }
                }
                if (tau < -1.1 || tau > 1.4) return;
                double gone = tau < 0 ? 340 * tau : tau < 0.9 ? 340 * tau - 160 * tau * tau : 176 + 900 * (tau - 0.9);
                double x = px - side * gone, bob = Math.sin(now / 55.0) * 0.8, dive = tau > 0 && tau < 0.5 ? 3 : 0;
                Extra.thing(game, x, bob - dive, pz, -side);
                for (int b = 1; b <= 4; b++) { // headlight beams
                    box(x - side * (32 + b * 18), 15 - b, pz, 18, 4 + b * 4, 12 + b * 5, (60 - b * 11) << 24 | 0xFFF4B0);
                }
                chunks(px, 22, pz, tau, 10, 130, 130, 3.5, 0xFFBFE8FF, 0xFFE8A81E, 0.4, salt);
            }
            case 28 -> { // minecart: rattles down its rail and goes off
                warn(px, pz, tau, 1.25);
                if (tau < 0) {
                    for (int m = -2; m <= 14; m++) {
                        double rx = px + side * m * 26;
                        if (Math.abs(rx) > 250) continue;
                        s.blockNow(new Scene3D.Pose(), rx - 3, 0.5, pz - 13, rx + 3, 0.9, pz + 13, 0xFF6A4628);
                        s.blockNow(new Scene3D.Pose(), rx - 13, 0.9, pz - 10, rx + 13, 1.4, pz - 7, 0xFFC8CCD8);
                        s.blockNow(new Scene3D.Pose(), rx - 13, 0.9, pz + 7, rx + 13, 1.4, pz + 10, 0xFFC8CCD8);
                    }
                    if (tau > -1.25) {
                        double x = px + side * 300 * Math.pow(-tau / 1.25, 1.35);
                        Extra.thing(game, x, Math.abs(Math.sin(x / 9.0)) * 2.5, pz + Math.sin(x / 17.0) * 2, -side);
                        box(x + side * 22, 3, pz + 12, 3, 3, 3, now / 60 % 2 == 0 ? 0xFFFFE860 : 0xFFFF7A18);
                    }
                } else {
                    if (tau < 0.35) {
                        double big = 20 + tau * 130;
                        box(px, 24, pz, big, big * 0.8, big * 0.6, (int) ((1 - tau / 0.35) * 210) << 24 | 0xFF9A20);
                        box(px, 24, pz + 6, big * 0.55, big * 0.5, big * 0.4, (int) ((1 - tau / 0.35) * 240) << 24 | 0xFFF090);
                    }
                    puffs(px, 10, pz, tau, 10, 0x50484C, salt);
                    chunks(px, 16, pz, tau, 14, 170, 170, 5, 0xFF6A6E7A, 0xFFD9363E, 0.35, salt);
                }
            }
            case 29 -> { // steamroller: slow, heavy and impossible to stop
                warn(px, pz, tau, 1.6);
                double d = 105 * tau; // one steady crawl
                if (tau < -1.6 || tau > 2.0) return;
                double x = px - side * d;
                double len = clamp((d + 170) / 400) * 150;
                s.blockNow(new Scene3D.Pose(), x + side * 20 - 2, 0.45, pz - 24, x + side * (20 + len), 0.65, pz + 24, 0x60201C18);
                Extra.thing(game, x, Math.abs(Math.sin(now / 45.0)) * 0.8, pz, -side);
                for (int m = 0; m < 4; m++) { // exhaust
                    double f = (now / 500.0 + m / 4.0) % 1;
                    box(x + side * (2 + f * 18), 62 + f * 34, pz, 6 + f * 12, 6 + f * 10, 6, (int) ((1 - f) * 150) << 24 | 0x505058);
                }
                chunks(px, 2, pz, tau, 8, 70, 60, 3, 0xFF9A948A, 0xFF55575E, 0.3, salt);
            }
            case 30 -> { // grand piano: sways on a rope, the rope snaps, keys everywhere
                warn(px, pz, tau, 1.6);
                if (tau < -1.6) return;
                if (tau < 0) {
                    double snap = -0.62, fall = clamp((tau - snap) / -snap);
                    double sway = tau < snap ? Math.sin(now / 240.0 + k) * 16 : Math.sin(k) * 16 * (1 - fall);
                    double py = 170 * (1 - fall * fall);
                    shadow(px, pz, 14 + 22 * come, come);
                    Extra.thing(game, px + sway, py, pz, side);
                    if (tau < snap) box(px + sway * 0.5, py + 130, pz, 2, 150, 2, 0xFF8A6A40);
                    else {
                        box(px, 300 - fall * 20, pz, 2, 90, 2, 0xFF8A6A40); // the loose end whips up
                        box(px + sway, py + 70, pz, 2, 26, 2, 0xFF8A6A40);
                    }
                } else {
                    cracks(px, pz, tau, 52, salt);
                    puffs(px, 0, pz, tau, 9, 0xC8C0B0, salt);
                    chunks(px, 20, pz, tau, 16, 170, 180, 5, 0xFFF8F8F8, 0xFF131316, 0.5, salt);
                    chunks(px, 26, pz, tau, 5, 90, 150, 13, 0xFF131316, 0xFF22222A, 0.35, salt + 5);
                }
            }
            case 31 -> { // stomp: a shadow, the slam, a ring of dust, then the foot lifts away
                warn(px, pz, tau, 1.25);
                shadow(px, pz, 12 + 30 * come, tau < 0.9 ? come : 0);
                if (tau > -0.6 && tau < 1.3) {
                    double py = tau < 0 ? 260 * (1 - Math.pow(1 + tau / 0.6, 3)) : tau < 0.55 ? 0 : 260 * Math.pow((tau - 0.55) / 0.75, 2);
                    Extra.thing(game, px, py, pz, side);
                }
                cracks(px, pz, tau, 66, salt);
                ripple(px, 0, pz, tau, 90, 0xD8C8A0);
                puffs(px, 0, pz, tau, 10, 0xA89870, salt);
                chunks(px, 3, pz, tau, 10, 140, 130, 5, 0xFF6A4A2C, 0xFF6A9A44, 0.25, salt);
            }
            case 32 -> { // icicles: trembles and drips frost, then drops and shatters
                warn(px, pz, tau, 1.8);
                if (tau < -1.8) return;
                if (tau < 0) {
                    double drop = clamp((tau + 0.45) / 0.45);
                    double shake = drop > 0 ? 0 : Math.sin(now / 28.0) * 2.2 * clamp((tau + 1.5) / 1.0);
                    double py = 150 * (1 - drop * drop);
                    shadow(px, pz, 6 + 12 * come, come);
                    Extra.thing(game, px + shake, py, pz, side);
                    for (int m = 0; m < 6; m++) {
                        double f = (now / 420.0 + m / 6.0 + k * 0.1) % 1;
                        box(px + Math.sin(m * 2.3) * 14, 160 - f * 150, pz + Math.cos(m * 2.3) * 8, 2, 4, 2, 0xC0E8FAFF);
                    }
                } else {
                    ripple(px, 0, pz, tau, 60, 0xE0F8FF);
                    chunks(px, 12, pz, tau, 20, 210, 120, 4.5, 0xE0D8F4FF, 0xC090D8FF, 0.45, salt);
                    chunks(px, 20, pz, tau, 4, 60, 90, 11, 0xD0C8F0FF, 0xD090D8FF, 0.3, salt + 5);
                    puffs(px, 0, pz, tau, 5, 0xE8F8FF, salt);
                }
            }
            case 33 -> { // axes: thrown, turning end over end, and left stuck in the floor
                warn(px, pz, tau, 1.0);
                if (tau < -0.9 || tau > 1.3) return;
                double f = clamp(1 + tau / 0.9), after = Math.max(0, tau);
                double x = tau < 0 ? lerp(px + side * 280, px, f) : px - side * Math.min(0.14, after) * 260;
                double py = tau < 0 ? lerp(30, 22, f) + Math.sin(f * Math.PI) * 95 : Math.max(6, 22 - after * 200);
                double spin = tau < 0 ? -side * (1 - f) * TAU * 3 + side * 2.5 : side * 2.5;
                Scene3D.Pose a = new Scene3D.Pose().move(x, py, pz).turnZ(spin);
                s.block(a, -2.5, -26, -2.5, 2.5, 26, 2.5, 0xFF6A4628);
                s.block(a, -side * 20, 8, -2, -side * 2, 30, 2, 0xFFC8CCD8);
                s.block(a, -side * 25, 5, -1, -side * 20, 33, 1, 0xFFF4F6FC);
                s.block(a, side * 2, 14, -2, side * 9, 24, 2, 0xFF8C93A6);
                if (tau < 0) {
                    for (int m = 1; m <= 3; m++) {
                        double g2 = Math.max(0, f - m * 0.05);
                        box(lerp(px + side * 280, px, g2), lerp(30, 22, g2) + Math.sin(g2 * Math.PI) * 95, pz - 3, 10 - m * 2,
                                3, 2, (90 - m * 22) << 24 | 0xFFFFFF);
                    }
                }
                chunks(px, 2, pz, tau, 8, 100, 90, 3, 0xFF9297A2, 0xFFFFE080, 0.4, salt);
            }
            case 34 -> { // fist: hangs there, winds up, slams
                warn(px, pz, tau, 1.25);
                shadow(px, pz, 14 + 24 * come, tau < 0.8 ? come : 0);
                if (tau < -1.25 || tau > 1.4) return;
                double py = tau < -0.5 ? 150 + Math.sin(now / 160.0) * 4 : tau < -0.25 ? 150 + ease((tau + 0.5) / 0.25) * 50
                        : tau < 0 ? 200 * (1 - Math.pow(1 + tau / 0.25, 2)) : tau < 0.5 ? 0 : Math.pow((tau - 0.5) / 0.9, 2) * 280;
                Extra.thing(game, px, py, pz, side);
                if (tau > -0.22 && tau < 0) for (int m = -1; m <= 1; m++) box(px + m * 18, py + 140, pz + 20, 3, 60, 2, 0x70FFFFFF);
                cracks(px, pz, tau, 70, salt);
                ripple(px, 0, pz, tau, 95, 0xFFFFFF);
                chunks(px, 3, pz, tau, 12, 170, 150, 6, 0xFFF4F8FF, 0xFFB8CCE8, 0.3, salt);
            }
            case 35 -> { // crates: swings from the crane, the chain lets go, planks burst
                warn(px, pz, tau, 1.6);
                if (tau < 0) {
                    double let = -0.55, fall = clamp((tau - let) / -let);
                    double swing = Math.sin(now / 280.0 + k) * 28 * (1 - fall);
                    double py = 140 * (1 - fall * fall);
                    if (tau > -1.6) {
                        shadow(px, pz, 14 + 18 * come, come);
                        box(px + swing, py + 25, pz, 50, 50, 44, 0xFFB07C44);
                        for (int e = -1; e <= 1; e += 2) {
                            box(px + swing + e * 22, py + 25, pz + 23, 6, 50, 2, 0xFF7A5028);
                            box(px + swing, py + 25 + e * 22, pz + 23, 50, 6, 2, 0xFF7A5028);
                        }
                        box(px + swing, py + 25, pz + 24, 22, 12, 1, 0xFFD9363E);
                        if (tau < let) for (int m = 0; m < 8; m++) box(px + swing * (1 - m / 9.0), py + 56 + m * 14, pz, 4, 9, 4,
                                m % 2 == 0 ? 0xFF55596A : 0xFF8C93A6);
                    }
                } else {
                    puffs(px, 0, pz, tau, 8, 0xC8B088, salt);
                    chunks(px, 18, pz, tau, 14, 160, 170, 7, 0xFFB07C44, 0xFF7A5028, 0.4, salt);
                    chunks(px, 8, pz, tau, 10, 120, 210, 4, 0xFFFFD040, 0xFF40D860, 0.6, salt + 5);
                }
            }
            case 36 -> { // candy: a shower of sweets and one giant gumdrop that wobbles like jelly
                warn(px, pz, tau, 1.25);
                int[] sweet = {0xFFFF4060, 0xFF40C8FF, 0xFFFFD020, 0xFF60D860, 0xFFB060FF, 0xFFFF8AC0};
                for (int m = 0; m < 14; m++) {
                    double at = tau + 1.1 - luck(m, salt) * 0.9;
                    if (at < 0 || at > 1.7) continue;
                    double y = bounced(0, 190, at, 0.6), big = 6 + luck(m, salt + 3) * 5;
                    box(px + (luck(m, salt + 1) - 0.5) * 150 + side * at * 12, y + big / 2,
                            pz + (luck(m, salt + 2) - 0.5) * 70, big, big, big, sweet[(m + k) % 6]);
                }
                if (tau < -0.65 || tau > 1.4) return;
                double y = tau < 0 ? 210 * (1 - Math.pow(1 + tau / 0.65, 2)) : bounced(120, 0, tau, 0.45);
                double squash = tau < 0 ? 0 : Math.sin(tau * 22) * Math.exp(-tau * 4) * 0.45;
                Scene3D.Pose jelly = new Scene3D.Pose().move(px, y, pz).scale(1 + squash, 1 - squash, 1 + squash);
                int c = sweet[k % 6];
                s.block(jelly, -26, 0, -23, 26, 28, 23, c);
                s.block(jelly, -20, 28, -18, 20, 45, 18, c);
                s.block(jelly, -12, 45, -11, 12, 56, 11, c | 0xFF606060);
            }
            case 37 -> { // zombies: they shamble over from the dark, swiping
                warn(px, pz, tau, 1.2);
                if (tau < -2.2 || tau > 1.6) return;
                for (int m = 0; m < 3; m++) {
                    double ang = (m - 1) * 2.2 + side * 0.5 + k;
                    double from = 120 + m * 22, go = clamp(1 + (tau + m * 0.12) / 2.2);
                    double far = lerp(from, 19, go);
                    double zx = px + Math.sin(ang) * far + Math.sin(now / 210.0 + m) * 4;
                    double zz = pz + Math.cos(ang) * far * 0.6;
                    double rise = tau > 0.9 ? -(tau - 0.9) * 90 : 0; // and sink back into the grave
                    zombie(zx, rise, zz, Math.atan2(px - zx, pz - zz), go < 1 ? now / 170.0 + m * 2 : 0,
                            tau > -0.25 && tau < 0.9 ? Math.max(0, Math.sin(now / 80.0 + m * 2)) : 0);
                }
            }
            case 38 -> { // kraken: huge arms rise out of the sea, wrap and drag
                warn(px, pz, tau, 1.4);
                if (tau < -1.8 || tau > 1.9) return;
                double up = ease((tau + 1.8) / 1.1), reach = ease((tau + 0.65) / 0.65), drag = ease((tau - 0.35) / 1.4);
                for (int e = -1; e <= 1; e += 2) {
                    double bx = e * 236, bz = pz - 40 + e * 14;
                    if (e != side && tau > 0) { // the second arm waves in the air
                        limb(bx, -30, bz, bx * 1.04, 190 * up, bz, bx * 0.78, 110 * up - drag * 130, bz, 15, 32, 9,
                                0xFF8A3A7A, 0xFFFFA8D8, 10);
                        continue;
                    }
                    double hoverX = px + e * 20, tipX = lerp(lerp(bx * 0.8, hoverX, reach), bx, drag);
                    double tipY = lerp(lerp(150 * up, e == side ? 16 : 95, reach), -40, drag);
                    double tipZ = lerp(lerp(bz, pz, reach), bz, drag);
                    limb(bx, -34, bz, lerp(bx, px, 0.35), 190 * up * (1 - drag * 0.8), bz, tipX, tipY, tipZ, 17, 34, 9,
                            0xFF9A3A8A, 0xFFFFA8D8, 7);
                    ripple(bx, -6, bz, (now % 900) / 900.0, 40, 0xE0F8FF);
                }
                chunks(e(side) * 236, 4, pz - 30, tau + 1.8, 14, 90, 170, 4, 0xC09FE8FF, 0xE0FFFFFF, 0.1, salt);
                chunks(e(side) * 232, 4, pz - 30, tau - 1.3, 18, 120, 190, 5, 0xC09FE8FF, 0xE0FFFFFF, 0.1, salt + 5);
            }
            case 39 -> { // quicksand: the ground starts to turn and swallow
                if (tau < -1.8) return;
                double open = clamp((tau + 1.8) / 1.4) * clamp((2.6 - tau) / 0.7);
                for (int ring = 3; ring >= 1; ring--) {
                    double r = ring * 11 * open, y = 0.45 + (4 - ring) * 0.06;
                    s.blockNow(new Scene3D.Pose(), px - r, y, pz - r * 0.5, px + r, y + 0.05, pz + r * 0.5,
                            ring == 3 ? 0xC0C89850 : ring == 2 ? 0xD0A87830 : 0xE0825A20);
                }
                for (int m = 0; m < 14; m++) {
                    double f = (now / 1300.0 + m / 14.0) % 1, r = (38 - f * 30) * open, a = m * 0.9 + f * 5 + now % 100000 / 500.0;
                    box(px + Math.cos(a) * r, 1.6, pz + Math.sin(a) * r * 0.55, 6, 2.4, 4, 0xFFD8AC58);
                }
                for (int m = 0; m < 4; m++) { // bubbles blistering up
                    double f = (now / 650.0 + m * 0.27 + k * 0.13) % 1;
                    if (f < 0.7) box(px + Math.sin(m * 2.1) * 18, f * 6, pz + Math.cos(m * 2.1) * 9, 3 + f * 8 * open,
                            3 + f * 6, 3 + f * 8 * open, 0xFFB88838);
                }
                if (tau < 0) warn(px, pz, tau, 1.0);
            }
            case 40 -> { // black hole: dust and rocks spiral in before it takes them
                warn(px, pz, tau, 1.25);
                if (tau < -1.25 || tau > 1.9) return;
                double open = ease((tau + 1.25) / 0.8) * (1 - ease((tau - 1.4) / 0.5));
                double hy = 96, spin = now % 100000 / 140.0;
                for (int ring = 3; ring >= 0; ring--) {
                    for (int m = 0; m < 12 + ring * 3; m++) {
                        double a = m * TAU / (12 + ring * 3) + spin * (1.6 - ring * 0.3), r = (20 + ring * 11) * open;
                        box(px + Math.cos(a) * r, hy + Math.sin(a) * r * 0.36, pz - 20 + Math.sin(a) * 8, 7, 5, 6,
                                ring == 0 ? 0xFFFFF0C0 : ring == 1 ? 0xFFFF8A30 : ring == 2 ? 0xFFB050FF : 0x904830A0);
                    }
                }
                box(px, hy, pz - 6, 30 * open, 30 * open, 14, 0xFF000000);
                for (int m = 0; m < 16; m++) { // everything loose gets pulled in
                    double f = (now / 900.0 + luck(m, salt)) % 1, r = (1 - f) * (110 + luck(m, salt + 1) * 60) * open;
                    double a = luck(m, salt + 2) * TAU + f * 4.5;
                    double big = (1 - f) * 6 + 1.5;
                    if (open > 0.3) box(px + Math.cos(a) * r, lerp(2, hy, f * f), pz + Math.sin(a) * r * 0.45, big, big, big,
                            m % 3 == 0 ? 0xFF8C93A6 : m % 3 == 1 ? 0xFFA8ACBA : 0xFF55596A);
                }
                if (tau > 1.4 && tau < 1.9) ripple(px, hy, pz - 6, tau - 1.4, 70, 0xD0B0FF);
            }
            case 41 -> { // flytrap: the stalk snakes up, gapes, snaps shut and chews
                warn(px, pz, tau, 1.2);
                if (tau < -1.6 || tau > 1.9) return;
                double up = ease((tau + 1.6) / 0.9) * (1 - ease((tau - 1.3) / 0.6));
                double gape = tau < -0.08 ? ease((tau + 1.2) / 0.5) : tau < 0.05 ? 1 - (tau + 0.08) / 0.13
                        : tau < 1.1 ? Math.abs(Math.sin(tau * 11)) * 0.16 : 0;
                double headX = tau < -0.25 ? px + side * 46 : tau < 0 ? lerp(px + side * 46, px, ease((tau + 0.25) / 0.25)) : px;
                double headY = (tau < -0.25 ? 92 + Math.sin(now / 200.0) * 5 : tau < 0 ? lerp(92, 24, ease((tau + 0.25) / 0.25))
                        : 24 + ease((tau - 0.15) / 0.5) * 56) * up;
                limb(px + side * 66, -10, pz - 22, px + side * 84, headY * 1.25, pz - 20, headX, headY - 10 * up, pz - 6,
                        10, 15, 9, 0xFF3A8A34, 0, 3);
                if (up < 0.05) return;
                for (int half = -1; half <= 1; half += 2) {
                    Scene3D.Pose jaw = new Scene3D.Pose().move(headX + side * 14, headY - 6, pz - 4).scale(up, up, up)
                            .turnZ(half * side * -gape * 0.95);
                    s.block(jaw, -side * 38, half < 0 ? -15 : 1, -18, side * 6, half < 0 ? -1 : 15, 18, 0xFF48A83C);
                    s.block(jaw, -side * 36, half < 0 ? -3 : 1, -15, side * 2, half < 0 ? -1 : 3, 15, 0xFFC02A48);
                    for (int f = 0; f < 5; f++) s.block(jaw, -side * (36 - f * 8) - 1.5, half * 1, 15, -side * (36 - f * 8) + 1.5,
                            half * -8, 17, 0xFFF4F4D8);
                }
                chunks(px, 20, pz, tau - 0.5, 7, 60, 80, 3.5, 0xFF48A83C, 0xFFC02A48, 0.3, salt);
            }
            case 42 -> { // dragon: a banking pass with beating wings and a river of fire
                warn(px, pz, tau, 1.25);
                double x = px + side * (-330 * (tau + 0.35) + 60);
                double y = 108 + 70 * Math.pow(clamp(Math.abs(tau + 0.1) / 1.25), 2);
                if (tau > -1.25 && tau < 1.2) dragon(x, y, pz - 26, -side);
                if (tau > -0.5 && tau < 0.45) {
                    double mx = x - side * 62;
                    for (int m = 0; m < 22; m++) {
                        double f = (now / 300.0 + m / 22.0) % 1, out = Math.min(1, (tau + 0.5) / 0.25);
                        double wide = 5 + f * 20;
                        box(mx + (px - mx) * f * out + Math.sin(m * 7 + now / 60.0) * f * 14, y + 14 - (y + 8) * f * out,
                                pz - 26 + 26 * f + Math.cos(m * 5 + now / 75.0) * f * 10, wide, wide, wide * 0.7,
                                f < 0.25 ? 0xF0FFF4C0 : f < 0.6 ? 0xE0FF9A20 : m % 2 == 0 ? 0xC0D8340C : 0xB0A020C0);
                    }
                }
                if (tau > -0.15 && tau < 2.0) { // the floor keeps burning
                    double die = clamp((2.0 - tau) / 0.8);
                    for (int m = 0; m < 9; m++) {
                        double f = (now / 430.0 + m * 0.31) % 1, fx = px + Math.sin(m * 2.4) * 26, fz = pz + Math.cos(m * 2.4) * 12;
                        box(fx, 4 + f * 24, fz, (9 - f * 7) * die, (11 - f * 8) * die, 5, f < 0.5 ? 0xFFFF8A18 : 0xFFFFD040);
                    }
                }
                puffs(px, 10, pz, tau - 0.4, 7, 0x302428, salt);
            }
            case 43, 44 -> { // bees and bats: a flock that wheels about, closes in, then scatters
                boolean bee = game == 43;
                warn(px, pz, tau, 1.2);
                if (tau < -1.6 || tau > 1.7) return;
                double in = ease((tau + 1.6) / 1.4), leave = Math.max(0, tau - 0.9);
                double fromX = bee ? side * 172 : side * 280, fromY = bee ? 46 : 120, fromZ = bee ? -74 : pz - 50;
                double hx = lerp(fromX, px, in) + Math.sin(in * Math.PI) * side * -40 + side * -leave * leave * 300;
                double hy = lerp(fromY, 22, in) + Math.sin(in * Math.PI) * (bee ? 40 : -25) + leave * leave * 220;
                double hz = lerp(fromZ, pz, in);
                for (int m = 0; m < 22; m++) {
                    double a = now % 100000 / (95.0 + m % 5 * 23) + m * 2.4, far = 9 + luck(m, salt) * 24 + (1 - in) * 14;
                    double wig = Math.sin(now / 60.0 + m * 5) * 3;
                    Extra.thing(game, hx + Math.cos(a) * far + wig, Math.max(5, hy + Math.sin(a * 1.6 + m) * far * 0.7),
                            hz + Math.sin(a) * far * 0.5, -Math.sin(a) < 0 ? -1 : 1);
                }
            }
            case 45 -> { // piranhas: fins circle, then they leap clean out of the water in arcs
                warn(px, pz, tau, 1.25);
                if (tau < -1.25 || tau > 1.8) return;
                if (tau < -0.4) {
                    double close = clamp(1 + (tau + 0.4) / 0.85);
                    for (int m = 0; m < 5; m++) {
                        double a = now % 100000 / 260.0 + m * TAU / 5, r = lerp(70, 28, close);
                        box(px + Math.cos(a) * r, 4, pz + Math.sin(a) * r * 0.55, 5, 9, 2, 0xFF2E5260);
                        ripple(px + Math.cos(a) * r, 0, pz + Math.sin(a) * r * 0.55, (now / 500.0 + m * 0.2) % 1, 12, 0xE0FFFFFF);
                    }
                } else {
                    for (int m = 0; m < 12; m++) {
                        double f = (tau + 0.4 - luck(m, salt) * 0.9) / 0.65;
                        if (f <= 0 || f >= 1) continue;
                        double a = luck(m, salt + 1) * TAU, r = 55;
                        double dir = Math.cos(a) > 0 ? -1 : 1;
                        double fx = px + Math.cos(a) * r * (1 - 2 * f), fz = pz + Math.sin(a) * r * 0.45 * (1 - 2 * f);
                        Extra.thing(game, fx, Math.sin(f * Math.PI) * (34 + luck(m, salt + 2) * 36), fz, dir);
                        if (f < 0.25) ripple(px + Math.cos(a) * r, 0, pz + Math.sin(a) * r * 0.45, f * 2, 18, 0xFFFFFF);
                        if (f > 0.75) ripple(px - Math.cos(a) * r, 0, pz - Math.sin(a) * r * 0.45, (f - 0.75) * 2, 18, 0xFFFFFF);
                    }
                }
                chunks(px, 4, pz, tau, 12, 90, 150, 3.5, 0xC09FE8FF, 0xE0FFFFFF, 0.1, salt);
            }
            case 46 -> { // geyser: it bubbles and steams, then blows
                if (tau < -1.25 || tau > 2.0) return;
                warn(px, pz, tau, 1.25);
                if (tau < 0) {
                    for (int m = 0; m < 8; m++) {
                        double f = (now / (420.0 - come * 220) + m * 0.31) % 1;
                        box(px + Math.sin(m * 2.4) * 17, 1 + f * 10 * come, pz + Math.cos(m * 2.4) * 9, 3 + f * 6,
                                3 + f * 6, 3 + f * 6, 0xC0BFF0FF);
                    }
                    puffs(px, 0, pz, (now % 900) / 900.0 * 1.2, (int) (2 + come * 5), 0xF0FFFF, salt);
                }
                double high = tau < -0.12 ? 0 : tau < 0.18 ? ease((tau + 0.12) / 0.3) : 1 - ease((tau - 0.8) / 0.7);
                if (high > 0.02) {
                    for (int m = 0; m < 12; m++) {
                        double y = m * 13 * high, wob = Math.sin(now / 55.0 + m * 1.7) * (2 + m * 0.4);
                        box(px + wob, y + 7, pz - 5, 14 + m * 1.6, 15, 12 + m, m % 2 == 0 ? 0xB0D8F4FF : 0xC0FFFFFF);
                    }
                }
                for (int m = 0; m < 22; m++) { // spray raining back down
                    double at = tau - luck(m, salt) * 0.7;
                    if (at < 0 || at > 1.3) continue;
                    double a = luck(m, salt + 1) * TAU, v = 20 + luck(m, salt + 2) * 60;
                    double y = 140 + at * 60 - G * at * at / 2;
                    if (y > 0) box(px + Math.cos(a) * v * at, y, pz + Math.sin(a) * v * at * 0.5, 3, 6, 3, 0xD0C8F0FF);
                }
                ripple(px, 0, pz, tau - 0.9, 70, 0xD8F4FF);
            }
            case 47 -> { // cannons: fuse, boom, recoil, smoke and an arcing ball
                warn(px, pz, tau, 1.2);
                if (tau < -1.6 || tau > 1.6) return;
                double cx = side * 214, cz = -62, shot = -0.75, since = tau - shot;
                double kick = since > 0 ? 18 * Math.exp(-since * 4) * Math.min(1, since * 20) : 0;
                double aim = Math.atan2(px - cx, pz - cz);
                Scene3D.Pose gun = new Scene3D.Pose().move(cx, 0, cz).turnY(aim).move(0, 0, -kick);
                s.block(gun, -11, 8, -18, 11, 26, 4, 0xFF25262C);
                s.block(gun, -8, 12, 4, 8, 24, 30, 0xFF1C1D22);
                s.block(gun, -10, 11, 30, 10, 25, 36, 0xFF3A3C44);
                for (int e = -1; e <= 1; e += 2) s.block(gun, e * 12 - 3, 0, -14, e * 12 + 3, 18, 4, 0xFF7A4C26);
                if (since < 0) box(cx - side * 2, 32, cz - 10, 5, 5, 5, now / 50 % 2 == 0 ? 0xFFFFF080 : 0xFFFF7020);
                else {
                    double[] muzzle = gun.at(0, 18, 40);
                    if (since < 0.12) box(muzzle[0], muzzle[1], muzzle[2], 30, 30, 26, 0xE0FFC840);
                    puffs(muzzle[0], muzzle[1] - 10, muzzle[2], since, 9, 0xB8B8C0, salt);
                    if (tau < 0) {
                        double f = since / -shot;
                        for (int m = 3; m >= 0; m--) {
                            double g2 = Math.max(0, f - m * 0.07);
                            double big = m == 0 ? 20 : 12 - m * 2;
                            box(lerp(muzzle[0], px, g2), lerp(muzzle[1], 20, g2) + Math.sin(g2 * Math.PI) * 90, lerp(muzzle[2], pz, g2),
                                    big, big, big, m == 0 ? 0xFF1C1D22 : (120 - m * 30) << 24 | 0xFF9A20);
                        }
                        shadow(lerp(muzzle[0], px, f), lerp(muzzle[2], pz, f), 12, 0.6);
                    }
                }
                if (tau >= 0) {
                    cracks(px, pz, tau, 46, salt);
                    puffs(px, 4, pz, tau, 9, 0x484048, salt + 5);
                    chunks(px, 10, pz, tau, 14, 180, 160, 5, 0xFF8A8478, 0xFFFF8A18, 0.3, salt);
                }
            }
            case 48 -> { // sawmill: a blade running its slot, throwing chips
                warn(px, pz, tau, 1.25);
                if (tau < -1.25 || tau > 1.4) return;
                s.blockNow(new Scene3D.Pose(), -238, 0.5, pz - 3, 238, 0.7, pz + 3, 0xFF100C08);
                double d = tau < 0 ? 240 * tau : 240 * tau + 200 * tau * tau;
                double x = px - side * d, a = now % 100000 / 40.0 * -side;
                if (Math.abs(x) < 300) {
                    Scene3D.Pose blade = new Scene3D.Pose().move(x, 25, pz).turnZ(a);
                    for (int m = 0; m < 12; m++) {
                        Scene3D.Pose tooth = blade.turnZ(m * TAU / 12);
                        s.block(tooth, -5, 27, -2, 4, 38, 2, 0xFFF4F6FC);
                    }
                    for (int m = 0; m < 3; m++) s.block(blade.turnZ(m * Math.PI / 3), -28, -9, -2.5 - m * 0.2, 28, 9, 2.5 + m * 0.2, 0xFFB8BEC8);
                    s.block(blade, -6, -6, -4, 6, 6, 4, 0xFF55575E);
                    for (int m = 0; m < 14; m++) { // chips spraying behind
                        double f = (now / 320.0 + m / 14.0) % 1;
                        box(x + side * (20 + f * 70), 3 + Math.sin(f * Math.PI) * (20 + m % 4 * 9), pz + (m % 5 - 2) * 6 * f, 3.5, 2.5, 3,
                                m % 2 == 0 ? 0xFFE8C890 : 0xFFB07C44);
                    }
                }
                chunks(px, 16, pz, tau, 12, 130, 140, 5, 0xFFE8C890, 0xFF8A5A2E, 0.35, salt);
            }
            case 49 -> { // fireworks: every rocket goes off in its own shape and colours
                warn(px, pz, tau, 1.2);
                if (tau > -1.25 && tau < 1.0) {
                    double f = clamp(1 + tau / 1.25);
                    double x = tau < 0 ? px + side * 240 * (1 - f * f) : px;
                    double y = tau < 0 ? 4 : tau * tau * 190;
                    Extra.thing(game, x, y, pz - 8, -side);
                    for (int m = 1; m <= 5; m++) box(tau < 0 ? x + side * m * 13 : x + Math.sin(m * 3 + now / 70.0) * 4,
                            tau < 0 ? y + 2 : y - m * 16, pz - 8, 9 - m, 9 - m, 6, (180 - m * 30) << 24 | 0xFFD040);
                }
                burstShape(px + side * -10, 170, pz - 20, tau - 1.0, k);
            }
            default -> {
                Extra.attack(s, game, px, pz, tau < 0 ? 0.6 * (1 + tau / lead(game)) : 0.6 + 0.4 * tau, k, now);
            }
        }
    }

    private static int e(int side) {
        return side;
    }

    /** Sphere, ring, star, willow or heart. */
    private static void burstShape(double px, double py, double pz, double t, int kind) {
        if (t < 0 || t > 1.3) return;
        double open = (1 - Math.exp(-4 * t)) * 78, drop = t * t * 30, fade = clamp((1.3 - t) / 0.5);
        int one = ArenaShade.crowd(kind), two = ArenaShade.crowd(kind + 3), shape = kind % 5;
        if (t < 0.12) box(px, py, pz, 40, 40, 10, 0xD0FFFFFF);
        for (int m = 0; m < 30; m++) {
            double a = m * TAU / 30, x, y;
            switch (shape) {
                case 1 -> { // ring
                    x = Math.cos(a);
                    y = Math.sin(a) * 0.45;
                }
                case 2 -> { // star
                    double r = 0.45 + 0.55 * Math.abs(Math.cos(a * 2.5));
                    x = Math.sin(a) * r;
                    y = Math.cos(a) * r;
                }
                case 4 -> { // heart
                    x = Math.pow(Math.sin(a), 3);
                    y = (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 16;
                }
                default -> {
                    double r = m % 2 == 0 ? 1 : 0.6;
                    x = Math.cos(a) * r;
                    y = Math.sin(a) * r;
                }
            }
            double fall = shape == 3 ? t * t * 95 : drop;
            for (int trail = 0; trail < (shape == 3 ? 3 : 2); trail++) {
                double back = 1 - trail * 0.14, big = (5 - trail * 1.4) * fade + 0.5;
                box(px + x * open * back, py + y * open * back - fall * back, pz, big, big, 3,
                        (int) (255 * fade * (1 - trail * 0.3)) << 24 | (shape == 3 ? 0xFFC850 : (m % 2 == 0 ? one : two) & 0xFFFFFF));
            }
        }
    }

    /** A zombie on the shamble, arms out. */
    private static void zombie(double x, double y, double z, double yaw, double walk, double swipe) {
        Scene3D.Pose p = new Scene3D.Pose().move(x, y, z).turnY(yaw);
        double stride = walk == 0 ? 0 : Math.sin(walk) * 0.55, bob = Math.abs(Math.cos(walk)) * 1.5;
        for (int e = -1; e <= 1; e += 2) {
            Scene3D.Pose leg = p.move(e * 4.5, 20, 0).turnX(stride * e);
            s.block(leg, -3.5, -20, -3.5, 3.5, 0, 3.5, 0xFF33336A);
        }
        Scene3D.Pose body = p.move(0, 20 + bob, 0).turnX(0.2).turnZ(Math.sin(walk * 0.5) * 0.08);
        s.block(body, -8, 0, -4.5, 8, 22, 4.5, 0xFF2A8A8A);
        Scene3D.Pose head = body.move(0, 22, 0).turnZ(0.18).turnX(swipe * 0.3);
        s.block(head, -7.5, 0, -7.5, 7.5, 15, 7.5, 0xFF5A9A48);
        s.block(head, -5, 7, 7.5, -1.5, 10, 8.5, 0xFF101810);
        s.block(head, 1.5, 7, 7.5, 5, 10, 8.5, 0xFF101810);
        for (int e = -1; e <= 1; e += 2) {
            Scene3D.Pose arm = body.move(e * 11, 19, 0).turnX(-1.45 - swipe * (e > 0 ? 0.9 : -0.5) + Math.sin(walk + e) * 0.15);
            s.block(arm, -3, -11, -3, 3, 2, 3, 0xFF2A8A8A);
            s.block(arm, -2.8, -21, -2.8, 2.8, -11, 2.8, 0xFF5A9A48);
        }
    }

    /** A dragon in flight, dir being the way it faces. */
    private static void dragon(double x, double y, double z, int dir) {
        double beat = Math.sin(now / 130.0);
        y -= beat * 7; // the body lifts on every down stroke
        int hide = 0xFF2A1438, wing = 0xFF6A2A9A, bone = 0xFF34184A;
        box(x, y, z, 50, 24, 24, hide);
        box(x, y - 12, z, 40, 6, 18, 0xFF8A4AC0);
        box(x + dir * 30, y + 8, z, 20, 16, 16, hide);
        box(x + dir * 45, y + 14, z, 24, 20, 20, bone);
        box(x + dir * 62, y + 11, z, 16, 10, 14, bone);
        box(x + dir * 59, y + 4 - Math.abs(beat) * 3, z, 18, 5, 12, bone); // jaw
        box(x + dir * 51, y + 20, z + 11, 5, 5, 2, 0xFFFF40FF);
        for (int e = -1; e <= 1; e += 2) {
            box(x + dir * 40, y + 28, z + e * 8, 5, 12, 5, 0xFFD8C8E8);
            Scene3D.Pose root = new Scene3D.Pose().move(x - dir * 2, y + 9, z + e * 12).turnX(-e * beat * 0.85);
            s.block(root, -20, -2, e < 0 ? -34 : 0, 16, 2, e < 0 ? 0 : 34, wing);
            s.block(root, dir * 12 - 3, -3.5, e < 0 ? -34 : 0, dir * 12 + 3, 3.5, e < 0 ? 0 : 34, bone);
            Scene3D.Pose tip = root.move(0, 0, e * 34).turnX(-e * (beat * 0.6 - 0.15));
            s.block(tip, -24, -1.5, e < 0 ? -36 : 0, 12, 1.5, e < 0 ? 0 : 36, wing);
            s.block(tip, dir * 8 - 2, -3, e < 0 ? -36 : 0, dir * 8 + 2, 3, e < 0 ? 0 : 36, bone);
        }
        for (int k = 1; k <= 6; k++) {
            box(x - dir * (24 + k * 11), y + Math.sin(now / 150.0 - k * 0.7) * k * 1.6, z, 14, 17 - k * 2, 16 - k * 2,
                    k % 2 == 0 ? hide : bone);
        }
    }

    // ---------------------------------------------------------------- how they go

    /** Deaths that belong to one game only. u runs 0 to 1. False to use the ordinary one. */
    static boolean die(int game, int i, double px, double pz, double size, double u, int side) {
        double dir = -side;
        switch (game) {
            case 4, 10, 24, 26, 27, 28, 47 -> { // thrown: a real arc, a bounce and a skid, tumbling less each time
                double t = u * dying(game);
                double slid = (1 - Math.exp(-2 * t)) / 2;
                double far = game == 24 ? 330 : game == 26 ? 210 : game == 4 ? 230 : game == 10 ? 190 : 260;
                double y = bounced(game == 47 || game == 28 || game == 10 ? 180 : game == 4 ? 105 : 140, 2, t, 0.35);
                double spin = (1 - Math.exp(-2.4 * t)) * 7;
                double lie = clamp((u - 0.65) / 0.25);
                figure(i, at(px + dir * far * slid, y + lie * 2, pz + 30 * slid, t * 3, size)
                        .move(0, 16 * (1 - lie), 0).turnZ(-dir * lerp(spin, Math.round(spin / TAU) * TAU + Math.PI / 2, lie))
                        .move(0, -16 * (1 - lie), 0), Math.sin(t * 24) * (1 - u), 2.8 * (1 - u));
            }
            case 25 -> { // tossed on the horns
                double t = u * dying(game), y = bounced(230, 2, t, 0.3);
                double flip = Math.min(t, 1.15) * 9;
                figure(i, at(px + dir * 110 * (1 - Math.exp(-2 * t)) / 2, y, pz, 0, size).move(0, 16, 0)
                        .turnX(-flip).turnZ(clamp((u - 0.75) / 0.2) * Math.PI / 2).move(0, -16, 0), Math.sin(t * 26), 2.9);
            }
            case 29 -> { // rolled flat from the side the roller came
                double flat = clamp(u * 7);
                figure(i, at(px, 0.5, pz, 0, size).turnZ(-dir * flat * 1.5).scale(1 + flat * 0.4, 1, 1 - flat * 0.9), 0, flat * 3);
            }
            case 33 -> { // knocked spinning off their feet
                double t = u * dying(game);
                figure(i, at(px + dir * 40 * Math.min(1, t * 2), 0, pz + 8, t < 0.6 ? t * 11 : 6.6, size)
                        .turnZ(-dir * ease((t - 0.15) / 0.6) * Math.PI / 2), Math.sin(t * 20) * (1 - u), 2.4 * (1 - u));
            }
            case 38 -> { // lifted, carried off and under
                double lift = Math.sin(clamp(u / 0.7) * Math.PI / 2) * 40, drag = ease((u - 0.2) / 0.8);
                figure(i, at(lerp(px, side * 240, drag), lift * (1 - drag) - drag * 55, lerp(pz + 10, pz - 30, drag),
                        u * 5, size).turnZ(Math.sin(u * 22) * 0.3), Math.sin(u * 40), 2.8);
            }
            case 39 -> { // sinking slowly, arms reaching, until only a hand is left
                double deep = ease(u / 0.92) * 36 * Arena.PEOPLE * size;
                double struggle = (1 - u) * (1 - u);
                figure(i, at(px + Math.sin(u * 50) * 2.5 * struggle, -deep, pz + 6, Math.sin(u * 9) * 0.5, size)
                        .turnZ(Math.sin(u * 23) * 0.18 * struggle), Math.sin(u * 60) * struggle, 2.8 + Math.sin(u * 45) * 0.4);
            }
            case 40 -> { // drawn up in a tightening spiral, stretched thin
                double f = u * u, r = (1 - u) * 34 * Math.min(1, u * 5), a = u * 17;
                figure(i, at(px + Math.cos(a) * r, f * 88, pz + Math.sin(a) * r * 0.4 - f * 14, a,
                        size * (1 - f * 0.85)).scale(1 - u * 0.4, 1 + u * 0.9, 1 - u * 0.4), Math.sin(u * 30), 2.8);
            }
            case 41 -> { // caught in the jaws and gulped
                if (u > 0.72) return true;
                double lift = ease((u - 0.08) / 0.3) * 40, gulp = clamp((u - 0.4) / 0.32);
                figure(i, at(px, lift, pz + 6, 0.4, size * (1 - gulp * 0.8)).scale(1, 1 - gulp * 0.5, 1), Math.sin(u * 55), 2.9);
            }
            case 49 -> { // carried off under the rocket
                double t = u * dying(game);
                if (t > 1.0) return true;
                figure(i, at(px, t * t * 190 + 6, pz, t * 13, size), Math.sin(t * 30), 2.9);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- extras for games 5 to 22

    /** Physical leftovers on top of the first twelve games' own effects. */
    static void wreck(int game, double px, double pz, double tau, int side, int k, int color) {
        int salt = 3000 + k % 40 * 13;
        switch (game) {
            case 4 -> { // knockout: a mouthguard and stars of sweat
                chunks(px - side * 6, 24, pz, tau, 8, 120, 130, 2.5, 0xFFFFFFFF, 0xFFBFE8FF, 0.4, salt);
                if (tau > 0.25 && tau < 1.6) for (int m = 0; m < 4; m++) {
                    double a = now % 100000 / 160.0 + m * TAU / 4;
                    box(px + Math.cos(a) * 14, 14 + Math.sin(a * 2) * 2, pz + Math.sin(a) * 8, 4, 4, 2, 0xFFFFE040);
                }
            }
            case 10 -> {
                chunks(px, 14, pz, tau, 12, 190, 190, 4, 0xFF25262C, 0xFFFF8A18, 0.35, salt);
                cracks(px, pz, tau, 40, salt);
            }
            case 11 -> {
                cracks(px, pz, tau, 55, salt);
                chunks(px, 8, pz, tau, 10, 150, 200, 6, 0xFF4A2A1E, 0xFFFF7A18, 0.3, salt);
            }
            case 12 -> chunks(px, 74, pz, tau, 12, 110, 60, 3.5, color, 0xFFFFFFFF, 0.15, salt); // rubber scraps
            case 13 -> chunks(px, 2, pz, tau, 8, 90, 130, 2.5, 0xFFFFF7A0, 0xFF9FD0FF, 0.5, salt);
            case 14 -> ripple(px, 0, pz, tau, 55, 0xF0D8A8);
            case 16 -> {
                ripple(px, -5, pz, tau, 80, 0xFFFFFF);
                chunks(px, 0, pz, tau, 16, 90, 190, 3.5, 0xC09FE8FF, 0xE0FFFFFF, 0.05, salt);
            }
            case 17 -> ripple(px, 0, pz, tau, 50, 0x90FFC0);
            case 18 -> {
                cracks(px, pz, tau, 50, salt);
                chunks(px, 4, pz, tau, 10, 140, 120, 4, 0xFF9A9CA6, 0xFF55575E, 0.35, salt);
            }
            case 19 -> chunks(px, 20, pz, tau, 14, 160, 210, 4, 0xFF8F7A50, 0xFF3D8B45, 0.4, salt);
            case 20 -> chunks(px, 20, pz, tau - 0.15, 12, 110, 100, 3.5, 0xD0E8FAFF, 0xC09FE4FF, 0.5, salt);
            case 21 -> chunks(px, 22, pz, tau, 14, 120, 150, 3, 0xFFFF3060, 0xFF30F0FF, 0.6, salt);
            default -> {
            }
        }
    }
}
