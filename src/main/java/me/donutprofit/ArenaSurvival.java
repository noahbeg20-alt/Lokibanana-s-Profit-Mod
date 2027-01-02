package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import java.util.*;

import static me.donutprofit.Arena.*;

/**
 * The twelve last-one-standing games. Each draws in this order: sky and backdrop, the floor, the players
 * and props (sorted by the scene), then effects painted on top.
 */
final class ArenaSurvival {
    private static final double TAU = Math.PI * 2;
    private static final double HIT = 0.62; // the moment in an attack when it lands
    private static double[] ax = new double[0], az = new double[0], facing = new double[0];
    private static double seconds; // how long the game lasts
    private static double[] diedAt = new double[0]; // progress at which each one was caught

    private static double[] jump = new double[0], stride = new double[0];

    /** Whether this game's floor has cover standing on it in the bigger sizes. */
    private static boolean blocked() {
        return game != 12 && game != 14 && game != 16 && game != 38 && game != 45;
    }

    /** A stack of crates, stone or ice to run round, whichever suits the place. */
    private static void obstacle(double[] c) {
        int body = switch (game) {
            case 20, 32 -> 0xFFB8D8F8;
            case 11, 39, 40, 47 -> 0xFF6E6660;
            case 36 -> 0xFFE8709C;
            default -> 0xFF9A6E3C;
        };
        double r = c[2];
        shadowAt(c[0], c[1], r * 1.2, 0x60000000);
        s.box(c[0], r * 0.7, c[1], r * 1.7, r * 1.4, r * 1.5, body);
        s.box(c[0], r * 0.7, c[1], r * 1.76, r * 0.18, r * 1.56, mix(body, 0xFF000000, 0.35));
        s.box(c[0] - r * 0.2, r * 1.85, c[1], r * 1.1, r * 0.9, r, mix(body, 0xFFFFFFFF, 0.12));
    }

    /** Moves everybody along. Whoever is out stays where they were caught. */
    private static void run(int[] out, int count) {
        if (ax.length < n) {
            ax = new double[n];
            az = new double[n];
            facing = new double[n];
            diedAt = new double[n];
            jump = new double[n];
            stride = new double[n];
        }
        seconds = Settings.gameLength > 0 ? Settings.gameLength : SECONDS[game];
        double[] deaths = new double[n];
        for (int i = 0; i < n; i++) {
            diedAt[i] = out[i] < count ? 0.05 + (out[i] + HIT) / count * 0.91 : 1;
            deaths[i] = out[i] < count ? diedAt[i] * seconds : 1e9;
            // whoever is going out gets hurt a few seconds first; the winner sometimes does too
            if (out[i] < count) {
                Arena.hurtAt[i] = Math.max(0.02, diedAt[i] - (3 + luck(i, 820) * 9) / seconds);
            }
        }
        // rafts, balloons and the closing ring keep their floor clear
        double deep = 70 * deeper(n);
        Crowd.make(seed, n, seconds, deaths, game == 16 ? 1 : game == 12 ? 2 : 0, game == 14, -deep, deep,
                152 * wider(n), blocked() ? cover(n) : new double[0][]);
        for (int i = 0; i < n; i++) {
            double at = Math.min(Math.min(1, p), diedAt[i]) * seconds;
            ax[i] = Crowd.x(i, at);
            az[i] = Crowd.z(i, at);
            facing[i] = Crowd.yaw(i, at);
            jump[i] = p < diedAt[i] ? Crowd.up(i, at) : 0;
            stride[i] = Crowd.legs(i, at);
        }
    }


    /** Knockout, Bomb, Meteors, Balloons, Lightning, Sumo, Shark, UFO, Anvils, Tornado, Freeze and Laser. */
    static void survival() {
        List<Integer> order = losers();
        double at = clamp((p - 0.05) / 0.91) * order.size();
        int gone = (int) at, count = order.size();
        double t = at - gone; // how far through the current attack
        boolean attacking = gone < count && p > 0.05;
        int victim = gone < count ? order.get(gone) : -1;
        int[] out = new int[n];
        Arrays.fill(out, Integer.MAX_VALUE);
        for (int k = 0; k < count; k++) out[order.get(k)] = k;

        double size = bodySize() * 1.06;
        double close = game == 14 ? 1 - ease(p) * 0.4 : 1; // the sumo ring closes in
        double lift = game == 12 ? 46 : 0; // balloons float
        run(out, count);
        double aimX = victim < 0 ? 0 : ax[victim], aimZ = victim < 0 ? 0 : az[victim];
        double pull = 0; // the view holds still
        double shake = 0;
        double wide = game == 12 ? 0.9 : game == 13 || game == 17 || game == 19 ? 1.0 : 1.08;
        camera(Math.sin(p * 5.5) * 0.36, 0.52, wide * 0.62 / Math.pow(wider(n), 0.85) * (1 + pull), aimX * pull + Math.sin(now / 17.0) * shake,
                26 + lift * 0.5 + Math.cos(now / 13.0) * shake, aimZ * pull,
                ax[winner], lift, az[winner]);

        backdrop();
        s.spreadX = wider(n);
        s.spreadZ = deeper(n);
        Scenery.world(s, game, now, clamp((p - 0.6) / 0.4));
        Scenery.draw(s, game, close, now);
        s.spreadX = s.spreadZ = 1;
        if (blocked()) for (double[] c : cover(n)) obstacle(c);
        // real seconds since each one's hit, so nothing speeds up or cuts off in a big crowd
        double[] since = new double[count];
        for (int k = 0; k < count; k++) since[k] = (p - diedAt[order.get(k)]) * seconds + late;
        // each attack happens at its own real speed, however long there is until the next one
        double lead = Acts.lead(game), follow = 1.9;
        int next = -1;
        for (int k = 0; k < count; k++) {
            if (since[k] < 0) {
                next = k;
                break;
            }
        }
        for (int k = 0; k < count; k++) {
            if (since[k] < 0 || since[k] > 0.5) continue;
            int i = order.get(k);
            Arena.scareX = ax[i];
            Arena.scareZ = az[i];
            Arena.scare = 1 - since[k] / 0.5;
        }
        severed();

        for (int i = 0; i < n; i++) {
            double px = ax[i], pz = az[i];
            double py = lift + (game == 12 ? Math.sin(now / 400.0 + i) * 4 : 0);
            if (game == 16) {
                py = Math.sin(now / 350.0 + i) * 1.5;
                raft(px, py, pz, size);
            }
            int k = out[i] < count ? out[i] : -1;
            double tau = k < 0 ? -1e9 : since[k];
            boolean target = k >= 0 && k == next && p > 0.05;
            if (k >= 0 && tau >= 0) {
                splat(i, px, py + 14, pz);
                double u = tau / Acts.dying(game);
                if (u < 1) {
                    int side = k % 2 == 0 ? -1 : 1;
                    if (!Acts.die(game, i, px, pz, size, u, side)) {
                        if (game >= Extra.FIRST) Extra.struck(s, game, i, px, pz, size, u, side);
                        else struck(i, px, py, pz, size, u);
                    }
                    continue;
                }
                // nothing is left standing between the camera and the winner
                boolean inTheWay = done > 0 && Math.abs(px - ax[winner]) < 45 && pz > az[winner] - 4;
                if (!inTheWay) remains(i, px, pz, size);
                continue;
            }
            if (game != 16 && game != 12) shadowAt(px, pz, 7.5 * size, 0x50000000);
            if (game == 12) shadowAt(px, pz, 6 * size, 0x30000000);
            if (done > 0 && i == winner) {
                s.glow(px, py + 20 * size, pz - 6, 38, 0xFFE070, ease(done) * (0.8 + 0.2 * Math.sin(now / 150.0)));
                for (int c = 0; c < 5; c++) { // a crown drops on to their head
                    double top = py + 36 * Arena.PEOPLE * size + 90 * Math.max(0, 1 - late * 1.6);
                    s.box(px + (c - 2) * 3.4, top + 2 + (c % 2 == 0 ? 2 : 0), pz + 2, 3, c % 2 == 0 ? 7 : 4, 3, 0xFFFFD020);
                }
            }
            // they face where they're running; those nearby turn to watch the one in danger
            double yaw = done > 0 ? Math.sin(now / 600.0 + i * 2) * 0.45 : facing[i];
            double scared = target ? clamp(1 + tau / lead) : 0;
            if (!target && done == 0 && next >= 0 && since[next] > -0.9 && i % 3 == 0 && Math.abs(stride[i]) < 0.15) {
                int v = order.get(next);
                double dx = ax[v] - px, dz = az[v] - pz;
                if (dx * dx + dz * dz < 95 * 95) yaw = Math.atan2(dx, dz);
            }
            double jitter = Math.sin(now / 28.0) * scared * 1.4;
            double walk = done == 0 ? stride[i] : 0;
            double hop = done == 0 ? jump[i] : done > 0 && i == winner ? 0 : Math.abs(Math.sin(now / 240.0 + i * 1.7)) * 2;
            if (target && scared > 0.6) figure(i, at(px + jitter, py + hop, pz, yaw, size), walk, 2.3 + swing(i) * 0.5);
            else stand(i, px + jitter, py + hop, pz, yaw, size, walk);
            tag(i, px, py + 39 * Arena.PEOPLE * size, pz, target || count + 1 - gone <= 5); // names up for the last few
            if (game == 12) balloon(px, py, pz, size, color(i));
        }
        for (int k = 0; k < count; k++) { // every danger that is on its way or still settling
            double tau = since[k];
            if (tau < -lead || tau > follow) continue;
            int v = order.get(k), side = k % 2 == 0 ? -1 : 1;
            if (game >= Extra.FIRST) Acts.act(game, ax[v], az[v], tau, side, k);
            else {
                double phase = tau < 0 ? HIT * (1 + tau / lead) : HIT + (1 - HIT) * tau / follow;
                attack(ax[v], lift, az[v], size, clamp(phase), k, order);
                Acts.wreck(game, ax[v], az[v], tau, side, k, color(v));
            }
        }
        if (done == 0 && p > 0) solidExtras(size); // nothing dangerous during the intro
        s.flush(); // everything solid is down; effects go over the top
        for (int k = 0; k < count; k++) {
            double tau = since[k];
            if (game >= Extra.FIRST || tau < -lead || tau > follow) continue;
            int v = order.get(k);
            double phase = tau < 0 ? HIT * (1 + tau / lead) : HIT + (1 - HIT) * tau / follow;
            effects(ax[v], lift, az[v], size, clamp(phase), k);
        }
        if (next >= 0 && p > 0.05) {
            int v = order.get(next);
            double phase = HIT * clamp(1 + since[next] / lead);
            if (since[next] > -lead) marker(ax[v], lift, az[v], size, phase);
        }
        if (done == 0 && p > 0) extras(size);
        weather();
        // darker and colder than daylight, closing in at the edges
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x30080004);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h / 3, 0x90000000, 0x00000000);
        g.fillGradient(x + 1, y + h * 2 / 3, x + w - 1, y + h - 1, 0x00000000, 0xA0000000);
        for (int k = 0; k < count; k++) {
            double after = since[k] / 0.75;
            if (after < 0 || after >= 1) continue;
            int v = order.get(k);
            if (Settings.blood) {
                burst(ax[v], lift + 24 * size, az[v], after * 1.1, 30, 80, 95, 0xFFA00000, 0xFF600000, 710 + k % 20);
                burst(ax[v], lift + 14 * size, az[v], after * 1.6, 18, 50, 60, 0xFFC00808, 0xFF780000, 740 + k % 20);
                int red = (int) (150 * Math.max(0, 1 - after * 1.6));
                if (red > 0) { // the screen bleeds at the edges
                    g.fillGradient(x + 1, y + 1, x + w - 1, y + 30, red << 24 | 0x900000, 0x00900000);
                    g.fillGradient(x + 1, y + h - 30, x + w - 1, y + h - 1, 0x00900000, red << 24 | 0x900000);
                }
            }
            flash(HIT + since[k] * 0.4);
        }
        if (next >= 0 && p > 0.05 && done == 0) Cue.play(game, next, since[next]);
        if (next != 0 && count > 0 && done == 0) {
            int last = (next < 0 ? count : next) - 1;
            if (last >= 0) Cue.play(game, last, since[last]);
        }

        Font font = Minecraft.getInstance().font;
        int alive = n - Math.min(gone, count);
        if (done == 0 && alive > 1 && alive <= 3 && n > 3) {
            String last = alive == 2 ? "FINAL 2: " + names.get(winner) + " vs " + names.get(victim) : "FINAL 3";
            // don't let the order of the names give the winner away
            if (alive == 2 && (seed & 1) == 0) last = "FINAL 2: " + names.get(victim) + " vs " + names.get(winner);
            words(last, x + w / 2.0, y + 12, 1.5 + 0.15 * Math.abs(Math.sin(now / 160.0)), 0xFFFFD23F);
        }
        Games.click(gone);
    }

    private static boolean shakes() {
        return game >= Extra.FIRST && Extra.charges(game) || game == 4 || game == 10 || game == 11 || game == 13 || game == 14 || game == 18;
    }

    // ---------------------------------------------------------------- the rest of the chaos

    /** Where stray hazard k is in its current go, and how far through it (0 to 1). */
    private static double[] stray(int k, double every) {
        double f = now / every + k * 0.37;
        int go = (int) ((long) f % 997);
        return new double[]{(luck(k, 500 + go) * 280 - 140) * wider(n), (luck(k, 1600 + go) * 130 - 65) * deeper(n), f - Math.floor(f)};
    }

    private static void solidExtras(double size) {
        for (int k = 0; k < 3 + tier(n) * 2; k++) { // more going on in a bigger place
            double[] at = stray(k, 1900);
            double u = at[2], side = k % 2 == 0 ? -1 : 1;
            switch (game) {
                case 4 -> { // loose gloves flying across the ring
                    double gx = side * (220 - u * 440) * wider(n), gy = 30 + Math.sin(u * 9) * 8;
                    s.box(gx, gy, at[1], 20, 17, 15, 0xFFE02A3C);
                    s.box(gx + side * 12, gy, at[1], 6, 13, 13, 0xFFF5F5F5);
                }
                case 18 -> anvil(at[0], u < 0.5 ? lerp(190, 4, u * u * 4) : 4, at[1], size * 0.8);
                default -> {
                }
            }
        }
    }

    private static void extras(double size) {
        for (int k = 0; k < 4 + tier(n) * 3; k++) {
            double[] at = stray(k, 2100);
            double px = at[0], pz = at[1], u = at[2], side = k % 2 == 0 ? -1 : 1;
            switch (game) {
                case 10 -> { // spare bombs lobbed in
                    if (u < 0.6) {
                        double f = u / 0.6, bx = lerp(side * 200, px, f), by = 8 + Math.sin(f * Math.PI) * 90;
                        dot(bx, by, pz, 6, 0xFF14141A);
                        light(bx, by + 8, pz, 6, 0xFFC040, 1);
                    } else {
                        explosion(px, 8, pz, (u - 0.6) / 0.4, 600 + k);
                    }
                }
                case 11 -> { // a meteor shower
                    if (u < 0.6) {
                        double f = u / 0.6, mx = px + 110 * (1 - f), my = lerp(210, 6, f * f);
                        line3(mx, my, pz, mx + 30, my + 45, pz, 5, 0x90FF7A18);
                        dot(mx, my, pz, 8, 0xFF5A2410);
                        light(mx, my, pz, 16, 0xFF8020, 1);
                    } else {
                        shockwave(px, 0, pz, (u - 0.6) / 0.4, 45, 0xFF9030);
                        burst(px, 4, pz, (u - 0.6) / 0.4, 12, 45, 55, 0xFFFFC040, 0xFFFF5A10, 610 + k);
                    }
                }
                case 12 -> { // darts whizzing past
                    double dx = side * (230 - u * 460), dy = 60 + k * 16;
                    line3(dx, dy, pz, dx + side * 22, dy, pz, 2.5, 0xFFE8ECF8);
                    line3(dx + side * 18, dy, pz, dx + side * 27, dy, pz, 5, 0xFFEF4444);
                }
                case 13 -> { // lightning striking all around
                    if (u < 0.18) {
                        bolt(px, 150, 0, pz, 620 + k, 2.6);
                        light(px, 4, pz, 30, 0xBFD8FF, 1 - u / 0.18);
                    }
                    shockwave(px, 0, pz, u / 0.4, 38, 0xBFD8FF);
                }
                case 16 -> { // more fins circling
                    double a = now / 900.0 * side + k * 1.6, r = 70 + k * 28;
                    double[] q = s.project(Math.cos(a) * r * 1.3, -4, Math.sin(a) * r * 0.55);
                    double z = s.zoom();
                    for (int row = 0; row < 14; row++) {
                        int wide = (int) Math.max(1, (row + 1) * 0.7 * z);
                        g.fill((int) q[0] - wide / 2, (int) (q[1] - (14 - row) * z), (int) q[0] + wide / 2 + 1,
                                (int) (q[1] - (13 - row) * z) + 1, 0xFF566E80);
                    }
                }
                case 17 -> { // a whole fleet hunting
                    double a = now / 1300.0 + k * TAU / 4;
                    if (k < 2) {
                        saucer(Math.sin(a) * 125, Math.cos(a * 1.4 + k) * 55, size * 0.8,
                                k == 1 ? 0.36 + 0.5 * u : 0.62, side);
                    }
                }
                case 19 -> {
                    if (k < 2) funnel(Math.sin(now / 1100.0 + k * 3) * 135, k == 0 ? -62 : 55);
                }
                case 20 -> { // stray freeze rays
                    if (u < 0.3) ray(0, 30, -82, px, 4, pz, 1.4, 0x80DCFF);
                    burst(px, 6, pz, (u - 0.25) * 2, 10, 30, 30, 0xFFFFFFFF, 0xFF9FE0FF, 630 + k);
                }
                case 21 -> { // lasers sweeping the floor
                    if (k < 2) {
                        double sweep = Math.sin(now / 700.0 + k * 2.2) * 140;
                        ray(side * 158, 33, -62, sweep, 0, 20 + Math.cos(now / 520.0 + k) * 45, 1.1,
                                k == 0 ? 0xFF2040 : 0x30F0FF);
                    }
                }
                default -> {
                }
            }
        }
    }

    // ---------------------------------------------------------------- little drawing tools

    /** A flat rectangle lying at height py: one piece, so it is cheap enough to use everywhere. */
    private static void slab(double x0, double z0, double x1, double z1, double py, int c) {
        s.blockNow(new Scene3D.Pose(), x0, py, z0, x1, py, z1, c);
    }

    private static void shadowAt(double px, double pz, double r, int c) {
        for (int k = 1; k <= 2; k++) { // the long soft shadow from a low sun
            slab(px - r * 0.6 + k * r * 0.7, pz - r * 0.4 - k * r * 0.35, px + r * 0.5 + k * r * 0.7,
                    pz + r * 0.3 - k * r * 0.35, 0.25, (c >>> 25) << 24 | c & 0xFFFFFF);
        }
        slab(px - r, pz - r * 0.55, px + r, pz + r * 0.55, 0.3, c);
        slab(px - r * 0.65, pz - r * 0.85, px + r * 0.65, pz + r * 0.85, 0.35, c & 0x7FFFFFFF);
    }

    /** A filled oval on the screen. */
    private static void oval(double cx, double cy, double rx, double ry, int c) {
        int rows = (int) Math.max(1, Math.round(ry));
        for (int i = -rows; i < rows; i++) {
            double f = (i + 0.5) / rows;
            int half = (int) Math.round(rx * Math.sqrt(Math.max(0, 1 - f * f)));
            if (half > 0) {
                g.fill((int) Math.round(cx) - half, (int) Math.round(cy) + i, (int) Math.round(cx) + half,
                        (int) Math.round(cy) + i + 1, c);
            }
        }
    }

    /** A straight line between two screen points, as thick as asked. */
    private static void line(double ax, double ay, double bx, double by, double thick, int c) {
        double len = Math.hypot(bx - ax, by - ay);
        if (len < 0.5) return;
        g.pose().pushMatrix();
        g.pose().translate((float) ax, (float) ay);
        g.pose().rotate((float) Math.atan2(by - ay, bx - ax));
        g.pose().scale((float) (len / 64), (float) (thick / 8));
        g.fill(0, -4, 64, 4, c);
        g.pose().popMatrix();
    }

    private static void line3(double ax, double ay, double az, double bx, double by, double bz, double thick, int c) {
        double[] a = s.project(ax, ay, az), b = s.project(bx, by, bz);
        line(a[0], a[1], b[0], b[1], thick, c);
    }

    /** A line of light: a wide faint halo, a colour and a white-hot middle. */
    private static void ray(double ax, double ay, double az, double bx, double by, double bz, double thick, int rgb) {
        line3(ax, ay, az, bx, by, bz, thick * 3.4, 0x40000000 | rgb);
        line3(ax, ay, az, bx, by, bz, thick * 1.8, 0xB0000000 | rgb);
        line3(ax, ay, az, bx, by, bz, thick * 0.7, 0xFFFFFFFF);
    }

    private static void dot(double px, double py, double pz, double r, int c) {
        double[] a = s.project(px, py, pz);
        double q = r * s.zoom();
        oval(a[0], a[1], q, q, c);
    }

    private static void light(double px, double py, double pz, double r, int rgb, double strength) {
        int alpha = (int) (clamp(strength) * 55);
        for (int i = 3; i >= 1; i--) dot(px, py, pz, r * i / 3.0, alpha << 24 | rgb);
    }

    private static void spark(double px, double py, double pz, double r, int c) {
        double[] a = s.project(px, py, pz);
        int q = (int) Math.max(1, Math.round(r * s.zoom()));
        g.fill((int) a[0] - q / 2, (int) a[1] - q / 2, (int) a[0] - q / 2 + q, (int) a[1] - q / 2 + q, c);
    }

    /** Bits thrown out from a point and pulled down again. u runs 0 to 1. */
    private static void burst(double px, double py, double pz, double u, int count, double spread, double rise,
                              int a, int b, int salt) {
        if (u <= 0 || u >= 1) return;
        for (int i = 0; i < count; i++) {
            double angle = luck(i, salt) * TAU, far = (0.25 + luck(i, salt + 1) * 0.75) * spread * u;
            double up = (0.3 + luck(i, salt + 2)) * rise * u - rise * 1.2 * u * u;
            spark(px + Math.cos(angle) * far, Math.max(0, py + up), pz + Math.sin(angle) * far * 0.6,
                    (2 + luck(i, salt + 3) * 4) * (1 - u * 0.6), i % 2 == 0 ? a : b);
        }
    }

    /** A ring racing out across the floor. */
    private static void shockwave(double px, double py, double pz, double u, double reach, int rgb) {
        if (u <= 0 || u >= 1) return;
        double r = reach * (1 - (1 - u) * (1 - u));
        int c = (int) ((1 - u) * 220) << 24 | rgb;
        for (int i = 0; i < 24; i++) {
            double a = i * TAU / 24, b = (i + 1) * TAU / 24;
            line3(px + Math.cos(a) * r, py + 1, pz + Math.sin(a) * r * 0.75, px + Math.cos(b) * r, py + 1,
                    pz + Math.sin(b) * r * 0.75, 3.5 * (1 - u) + 0.5, c);
        }
    }

    /** Soft puffs of smoke or dust that swell and fade. */
    private static void smoke(double px, double py, double pz, double u, int count, int rgb, int salt) {
        if (u <= 0 || u >= 1) return;
        for (int i = 0; i < count; i++) {
            double angle = luck(i, salt) * TAU, far = 6 + u * 26 * luck(i, salt + 1);
            dot(px + Math.cos(angle) * far, py + u * 34 * luck(i, salt + 2), pz + Math.sin(angle) * far * 0.5,
                    (5 + luck(i, salt + 3) * 6) * (0.5 + u), (int) ((1 - u) * 130) << 24 | rgb);
        }
    }

    private static void words(String text, double sx, double sy, double scale, int c) {
        Font font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate((float) sx, (float) sy);
        g.pose().scale((float) scale, (float) scale);
        g.drawCenteredString(font, text, 1, -3, 0xFF000000);
        g.drawCenteredString(font, text, 0, -4, c);
        g.pose().popMatrix();
    }

    private static int mix(int a, int b, double f) {
        int r = (int) lerp(a >> 16 & 255, b >> 16 & 255, f), gr = (int) lerp(a >> 8 & 255, b >> 8 & 255, f);
        return 0xFF000000 | r << 16 | gr << 8 | (int) lerp(a & 255, b & 255, f);
    }

    private static void sun(double sx, double sy, double r, int rgb) {
        oval(x + sx, y + sy, r * 2.2, r * 2.2, 0x18000000 | rgb);
        oval(x + sx, y + sy, r * 1.5, r * 1.5, 0x30000000 | rgb);
        oval(x + sx, y + sy, r, r, 0xFF000000 | rgb);
    }

    private static void cloud(double cx, double cy, double r, int c) {
        oval(cx, cy, r * 1.7, r * 0.6, c);
        oval(cx - r * 0.5, cy - r * 0.35, r * 0.75, r * 0.65, c);
        oval(cx + r * 0.45, cy - r * 0.25, r * 0.6, r * 0.5, c);
    }

    private static void mountain(double cx, int base, double half, double tall, int c, int cap) {
        for (int row = 0; row < tall; row += 2) {
            double spread = half * (row + 2) / tall;
            int left = (int) Math.max(x + 1, x + cx - spread), right = (int) Math.min(x + w - 1, x + cx + spread);
            if (right > left) {
                g.fill(left, (int) (y + base - tall + row), right, (int) (y + base - tall + row + 2),
                        cap != 0 && row < tall * 0.28 ? cap : c);
            }
        }
    }

    /** The far ground below the horizon, so the arena doesn't hang in the sky. */
    private static void land(int from, int top, int bottom) {
        g.fillGradient(x + 1, y + from, x + w - 1, y + h - 1, top, bottom);
    }

    // ---------------------------------------------------------------- the scenery

    private static void backdrop() {
        if (game >= Extra.FIRST) {
            Extra.backdrop(s, game, x, y, w, h);
            return;
        }
        switch (game) {
            case 4 -> { // a packed hall, or out in the open on a sunny day
                s.sky(x, y, w, h, 0xFF07050F, 0xFF241238, 0);
                if (Scene3D.daylight) return;
                for (int row = 0; row < 4; row++) {
                    g.fill(x + 1, y + 20 + row * 9, x + w - 1, y + 29 + row * 9, mix(0xFF150E24, 0xFF2A1A3C, row / 3.0));
                    for (int i = 0; i < 30; i++) {
                        double bob = Math.max(0, Math.sin(now / 140.0 + i * 1.7 + row * 2.3)) * (p > 0 ? 2 : 0.5);
                        int cx = x + 4 + i * 11 + row % 2 * 5, cy = y + 22 + row * 9 - (int) bob;
                        int head = mix(0xFF7A5242, 0xFFD8A878, luck(i + row * 40, 200));
                        int shirt = mix(color(i * 3 + row), 0xFF101018, 0.55);
                        g.fill(cx, cy, cx + 5, cy + 4, head);
                        g.fill(cx - 2, cy + 4, cx + 7, cy + 9, shirt);
                    }
                }
                for (int i = 0; i < 6; i++) { // camera flashes
                    long beat = now / 120 + i * 13;
                    if (beat % 9 != 0) continue;
                    int cx = x + 6 + (int) (Math.abs(beat * 7919 % (w - 12))), cy = y + 22 + (int) (beat % 31);
                    g.fill(cx - 3, cy, cx + 4, cy + 1, 0xE0FFFFFF);
                    g.fill(cx, cy - 3, cx + 1, cy + 4, 0xE0FFFFFF);
                }
                land(56, 0xFF1A1026, 0xFF08060E);
                g.fill(x + 1, y + 1, x + w - 1, y + 6, 0xFF33303F);
                for (int i = 0; i < 6; i++) { // lamps and their beams
                    int cx = x + 30 + i * 56;
                    for (int row = 0; row < 7; row++) {
                        g.fill(cx - 3 - row * 3, y + 6 + row * 7, cx + 3 + row * 3, y + 13 + row * 7,
                                (26 - row * 3) << 24 | (i % 2 == 0 ? 0xFFB0C0 : 0xB0D0FF));
                    }
                    g.fill(cx - 5, y + 4, cx + 5, y + 8, 0xFFFFF4C0);
                }
            }
            case 10 -> {
                s.sky(x, y, w, h, 0xFF2A1445, 0xFFFF7A3C, 20);
                sun(262, 36, 14, 0xFFD060);
                s.skyline(x, y, w, 56, 0xFF4A1F3E, 30, true);
                s.skyline(x, y, w, 62, 0xFF24101F, 18, false);
                land(60, 0xFF3A1A22, 0xFF120A10);
            }
            case 11 -> {
                s.sky(x, y, w, h, 0xFF100420, 0xFF8A2410, 60);
                mountain(70, 62, 90, 40, 0xFF2A0E16, 0);
                mountain(268, 62, 95, 52, 0xFF1C0810, 0);
                for (int i = 0; i < 9; i++) { // the volcano smoking
                    double f = (now / 2600.0 + i / 9.0) % 1;
                    oval(x + 268 + Math.sin(i * 2.1) * 8 * f, y + 12 - f * 10, 5 + f * 13, 3 + f * 8,
                            (int) (90 * (1 - f)) << 24 | 0x6A4050);
                }
                oval(x + 268, y + 11, 18, 4, 0x80FF6A10);
                oval(x + 268, y + 11, 9, 2, 0xFFFFC040);
                line(x + 265, y + 12, x + 252, y + 40, 2, 0xC0FF5A10);
                line(x + 272, y + 12, x + 283, y + 46, 2, 0xC0FF7A20);
                land(60, 0xFF44140C, 0xFF140604);
            }
            case 12 -> {
                s.sky(x, y, w, h, 0xFF2E86E8, 0xFFBDE9FF, 0);
                sun(40, 26, 12, 0xFFF0A0);
                for (int i = 0; i < 6; i++) {
                    double cx = x + 20 + (i * 71 + now / (90.0 + i * 12)) % (w - 40);
                    cloud(cx, y + 20 + i * 23 % 52, 9 + i % 3 * 3, 0xB0FFFFFF);
                }
                mountain(110, 122, 150, 30, 0xFF6FB87A, 0);
                mountain(280, 122, 130, 24, 0xFF58A566, 0);
                land(120, 0xFF58A556, 0xFF2E6B34);
            }
            case 13 -> {
                s.sky(x, y, w, h, 0xFF070A14, 0xFF323C55, 0);
                s.skyline(x, y, w, 60, 0xFF161C2B, 38, true);
                land(59, 0xFF171C29, 0xFF080A10);
                for (int i = 0; i < 9; i++) {
                    double cx = x + 25 + (i * 47 + now / 120.0) % (w - 50);
                    cloud(cx, y + 9 + i % 3 * 5, 13 + i % 2 * 5, mix(0xFF1B2132, 0xFF39435C, i / 9.0));
                }
            }
            case 14 -> {
                s.sky(x, y, w, h, 0xFF5B3A8E, 0xFFFFB489, 0);
                sun(232, 30, 17, 0xFF6A50);
                mountain(110, 62, 110, 48, 0xFF6B4A86, 0xFFF4EAF6);
                mountain(292, 62, 80, 24, 0xFF4E356B, 0);
                land(60, 0xFF5E4A3A, 0xFF241A16);
                for (int i = 0; i < 22; i++) { // cherry petals
                    double f = (now / 5200.0 + luck(i, 201)) % 1;
                    int cx = x + 2 + (int) ((luck(i, 202) * w + f * 60 + Math.sin(now / 400.0 + i) * 5) % (w - 5));
                    int cy = y + 2 + (int) (f * (h - 5));
                    g.fill(cx, cy, cx + 2, cy + 2, 0xD0FFB7D0);
                }
            }
            case 16 -> {
                s.sky(x, y, w, h, 0xFF1F8FE0, 0xFFCFF2FF, 0);
                sun(284, 20, 11, 0xFFF4B0);
                cloud(x + 60 + now / 200.0 % 90, y + 16, 11, 0xC0FFFFFF);
                cloud(x + 190 + now / 300.0 % 60, y + 26, 8, 0xA0FFFFFF);
                g.fillGradient(x + 1, y + 42, x + w - 1, y + h - 1, 0xFF1693B8, 0xFF04284A);
                oval(x + 58, y + 43, 30, 5, 0xFFF0D590); // island with a palm
                line(x + 56, y + 42, x + 63, y + 21, 3, 0xFF8A5A2E);
                for (int i = 0; i < 5; i++) {
                    double a = -Math.PI + i * Math.PI / 4 + Math.sin(now / 700.0) * 0.08;
                    line(x + 63, y + 21, x + 63 + Math.cos(a) * 15, y + 22 + Math.sin(a) * 8, 2.5, 0xFF2E9A48);
                }
            }
            case 17 -> {
                s.sky(x, y, w, h, 0xFF02041A, 0xFF1B2A5A, 70);
                sun(52, 24, 12, 0xE8F0FF);
                oval(x + 47, y + 20, 3, 3, 0xFFC2CCE6);
                oval(x + 56, y + 28, 2, 2, 0xFFC2CCE6);
                mountain(90, 62, 140, 20, 0xFF0F2438, 0);
                mountain(270, 62, 150, 26, 0xFF0A1A2C, 0);
                land(60, 0xFF16301F, 0xFF07120C);
            }
            case 18 -> {
                s.sky(x, y, w, h, 0xFF4B8FD8, 0xFFE8E2C8, 0);
                cloud(x + 250 - now / 250.0 % 120, y + 20, 10, 0xB0FFFFFF);
                s.skyline(x, y, w, 60, 0xFF6C7A92, 34, true);
                land(59, 0xFF77706A, 0xFF34302C);
            }
            case 19 -> {
                s.sky(x, y, w, h, 0xFF8A5A3A, 0xFFF3D08A, 0);
                sun(272, 24, 12, 0xFFF0B0);
                for (int i = 0; i < 4; i++) { // flat-topped rocks
                    int cx = x + 22 + i * 88, tall = 18 + i * 7 % 16;
                    g.fill(cx - 12, y + 60 - tall, cx + 18, y + 61, 0xFFA5532E);
                    g.fill(cx - 12, y + 60 - tall, cx + 18, y + 63 - tall, 0xFFC96F3C);
                    g.fill(cx - 18, y + 52, cx + 24, y + 61, 0xFF8E4426);
                }
                land(60, 0xFFD3A45C, 0xFF7A5428);
            }
            case 20 -> {
                s.sky(x, y, w, h, 0xFF030A22, 0xFF1E5A7A, 45);
                for (int i = 0; i < 48; i++) { // northern lights
                    double wave = Math.sin(i * 0.23 + now / 900.0), tall = 16 + 12 * Math.sin(i * 0.41 - now / 700.0);
                    int top = y + 12 + (int) (wave * 8);
                    g.fillGradient(x + 2 + i * 7, top, x + 9 + i * 7, top + (int) tall + 8,
                            i % 16 < 8 ? 0x7040FFB0 : 0x6070B0FF, 0x0040FFB0);
                }
                mountain(60, 62, 80, 34, 0xFF5E86A8, 0xFFF2FBFF);
                mountain(190, 62, 70, 22, 0xFF6F98BA, 0xFFF2FBFF);
                mountain(300, 62, 90, 42, 0xFF4C7296, 0xFFF2FBFF);
                land(60, 0xFFB6DCF0, 0xFF4E7C9C);
            }
            default -> { // neon city
                s.sky(x, y, w, h, 0xFF05010F, 0xFF3A0A52, 40);
                oval(x + 170, y + 48, 40, 40, 0x28FF3CA0);
                for (int row = -30; row < 14; row += 2) {
                    int half = (int) Math.sqrt(30 * 30 - row * row);
                    if (row > -8 && (row / 2 & 1) == 0) continue; // stripes
                    g.fill(x + 170 - half, y + 46 + row, x + 170 + half, y + 48 + row,
                            mix(0xFFFFE060, 0xFFFF2E88, (row + 30) / 44.0));
                }
                s.skyline(x, y, w, 62, 0xFF12061F, 34, true);
                land(61, 0xFF1A0630, 0xFF05020A);
                for (int i = 0; i < 6; i++) {
                    int gy = y + 64 + i * i * 3;
                    if (gy < y + h - 2) g.fill(x + 1, gy, x + w - 1, gy + 1, 0x80C040FF);
                }
            }
        }
    }

    private static void hazardEdge(double halfW, double halfD) {
        for (int i = 0; i < 22; i++) {
            double x0 = -halfW + i * halfW / 11;
            slab(x0, halfD - 7, x0 + halfW / 11, halfD - 1, 0.25, i % 2 == 0 ? 0xFFFFC414 : 0xFF17171A);
            slab(x0, -halfD + 1, x0 + halfW / 11, -halfD + 7, 0.25, i % 2 == 0 ? 0xFF17171A : 0xFFFFC414);
        }
    }

    private static void pine(double px, double pz, double tall) {
        s.box(px, tall * 0.1, pz, 5, tall * 0.2, 5, 0xFF6A4326);
        for (int i = 0; i < 3; i++) {
            double wide = 22 - i * 6;
            s.box(px, tall * (0.28 + i * 0.24), pz, wide, tall * 0.18, wide * 0.7, 0xFF2F6E58);
            s.box(px, tall * (0.39 + i * 0.24), pz, wide * 0.75, 2.5, wide * 0.55, 0xFFF4FBFF);
        }
    }

    private static void cactus(double px, double pz) {
        s.box(px, 22, pz, 9, 44, 9, 0xFF3D8B45);
        s.box(px - 9, 22, pz, 10, 6, 6, 0xFF3D8B45);
        s.box(px - 13, 30, pz, 6, 16, 6, 0xFF48A052);
        s.box(px + 9, 28, pz, 10, 6, 6, 0xFF3D8B45);
        s.box(px + 13, 34, pz, 6, 12, 6, 0xFF48A052);
    }

    /** A flat oval of the sumo ring, drawn straight away. */
    private static void ring(double px, double py, double pz, double rx, double rz, int c) {
        int strips = 22;
        for (int k = 0; k < strips; k++) {
            double f = (k + 0.5) / strips * 2 - 1;
            double half = rx * Math.sqrt(1 - f * f), z0 = -rz + k * rz * 2 / strips;
            slab(px - half, pz + z0, px + half, pz + z0 + rz * 2 / strips + 0.6, py, c);
        }
    }

    private static void raft(double px, double py, double pz, double size) {
        slab(px - 17 * size, pz - 14 * size, px + 17 * size, pz + 14 * size, -6.5, 0x60FFFFFF); // foam
        for (int i = -1; i <= 1; i++) {
            s.box(px + i * 9 * size, py - 3, pz, 8.4 * size, 5, 23 * size, i == 0 ? 0xFFB07C44 : 0xFF96662F);
        }
    }

    private static void balloon(double px, double py, double pz, double size, int c) {
        double sway = Math.sin(now / 500.0 + px) * 2.5;
        s.box(px + sway * 0.4, py + 27 * size, pz, 1, 12 * size, 1, 0xFFFFFFFF);
        s.box(px + sway, py + 35 * size, pz, 7, 4, 7, c);
        s.box(px + sway, py + 40 * size, pz, 14, 7, 13, c);
        s.box(px + sway, py + 47 * size, pz, 17, 7, 15, c);
        s.box(px + sway, py + 53 * size, pz, 12, 5, 11, c);
        s.box(px + sway - 4, py + 49 * size, pz + 8, 3, 6, 1, 0xB0FFFFFF); // shine
    }

    private static void corpse(int i, Scene3D.Pose pose) {
        pose.scale(Arena.PEOPLE, Arena.PEOPLE, Arena.PEOPLE);
        s.named = false; // bodies on the floor have no name tag
        s.player(names.get(i), pose, 0, 0, Arena.lostArm(i));
        s.named = true;
    }

    /** The arms that have come off, lying in blood where it happened. */
    private static void severed() {
        if (!Settings.blood || game == 16) return;
        Arena.wounds().forEach((i, w) -> {
            double lift = game == 12 ? 46 : 0, ground = w[3] - lift, q = Math.min(1, (System.currentTimeMillis() - w[4]) / 700.0);
            double px = w[0] + (luck(i, 821) - 0.5) * 44 * q, pz = w[2] + 8 * q;
            double py = Math.max(ground + 2, w[1] * (1 - q) + ground * q + Math.sin(q * Math.PI) * 18);
            shadowAt(w[0], w[2], 9 + q * 5, 0xC0600000);
            for (int k = 0; k < 9; k++) {
                double a = luck(i * 13 + k, 822) * TAU, far = (8 + luck(i * 13 + k, 823) * 26) * q;
                double bx = w[0] + Math.cos(a) * far, bz = w[2] + Math.sin(a) * far * 0.6, r = 1 + luck(k, 824) * 2;
                slab(bx - r, bz - r * 0.6, bx + r, bz + r * 0.6, ground + 0.45, 0xD0700000);
            }
            s.box(px, py, pz, 12, 3.5, 3.5, 0xFFC68C6C);
            s.box(px - 6.5, py, pz, 2, 4, 4, 0xFF9A0000);
        });
    }

    /** What is left behind after someone is out. */
    private static void remains(int i, double px, double pz, double size) {
        boolean body = luck(i, 800) < 0.2; // one in five is left lying there, squashed
        if (body) {
            if (Settings.blood) {
                shadowAt(px, pz, 24 * size, 0xD0500000);
                shadowAt(px - 4, pz + 2, 15 * size, 0xE8700000);
            }
            corpse(i, at(px, game == 16 ? -5 : 0.6, pz, luck(i, 801) * TAU, size).scale(1.5, 0.12, 1.5));
        }
        if (Settings.blood && game != 16 && game != 12) { // a pool that spreads where they fell
            double age = Math.max(0, p - diedAt[i]) * seconds, spread = (9 + Math.min(1, age / 3) * 14) * size;
            shadowAt(px, pz, spread, 0xB0480000);
            shadowAt(px + 3, pz + 1, spread * 0.6, 0xD06A0000);
            for (int k = 0; k < 7; k++) { // spatter around it
                double a = luck(i * 11 + k, 700) * TAU, far = spread * (1 + luck(i * 11 + k, 701));
                double bx = px + Math.cos(a) * far, bz = pz + Math.sin(a) * far * 0.6, q = 1 + luck(k, 702) * 2.5;
                slab(bx - q, bz - q * 0.6, bx + q, bz + q * 0.6, 0.45, 0xC0580000);
            }
        }
        if (body && (game == 18 || game == 20)) return; // not under an anvil or frozen upright
        switch (game) {
            case 4 -> shadowAt(px, pz, 11 * size, 0x48400010);
            case 10, 11 -> {
                shadowAt(px, pz, 17 * size, 0x90100804);
                int ember = game == 11 ? 0xFFFF7A18 : 0xFF8A4A20;
                slab(px - 5, pz - 3, px + 6, pz + 3, 0.4, mix(0xFF1A0A04, ember, (Math.sin(now / 250.0 + i) + 1) / 2));
                s.box(px, 5 + (now / 55 + i * 11) % 30, pz, 5, 5, 5, 0x50807880);
            }
            case 13 -> { // charred, lying down
                shadowAt(px, pz, 15 * size, 0x70000000);
                s.box(px - 5 * size, 2.5, pz, 18 * size, 4, 10 * size, 0xFF17151A);
                s.box(px + 9 * size, 3.5, pz, 9 * size, 7, 9 * size, 0xFF222026);
                s.box(px, 7 + (now / 60 + i * 11) % 24, pz, 4, 4, 4, 0x60A0A8B8);
            }
            case 14 -> shadowAt(px, pz, 11 * size, 0x38503010);
            case 16 -> { // red water and a lonely hat of bubbles
                slab(px - 17, pz - 8, px + 17, pz + 8, -5.6, 0x90B00818);
                slab(px - 9, pz - 13, px + 9, pz + 13, -5.5, 0x70C01020);
                s.box(px + Math.sin(now / 300.0 + i) * 5, -4, pz, 3, 3, 3, 0xB0FFFFFF);
            }
            case 17 -> { // crop circle
                shadowAt(px, pz, 15 * size, 0x60C8F060);
                shadowAt(px, pz, 8 * size, 0x80244824);
            }
            case 18 -> {
                shadowAt(px, pz, 17 * size, 0x70000000);
                corpse(i, at(px, 0.5, pz, 0, size).scale(1.6, 0.1, 1.6));
                anvil(px, 4, pz, size);
            }
            case 19 -> shadowAt(px, pz, 13 * size, 0x50704818);
            case 20 -> { // frozen solid
                shadowAt(px, pz, 14 * size, 0x50307098);
                corpse(i, at(px, 0, pz, 0, size));
                ice(px, 0, pz, size, 1);
            }
            case 21 -> {
                shadowAt(px, pz, 11 * size, 0x90000000);
                slab(px - 4, pz - 3, px + 4, pz + 3, 0.4, 0xFFFF2040);
                s.box(px, 3 + (now / 45 + i * 7) % 26, pz, 2.5, 2.5, 2.5, 0xC0FF5070);
            }
            default -> {
                if (game >= Extra.FIRST) Extra.remains(s, game, i, px, pz, size);
            }
        }
    }

    private static void ice(double px, double py, double pz, double size, double grow) {
        double tall = 40 * size * grow;
        s.box(px, py + tall / 2, pz, 20 * size, tall, 13 * size, 0x789FE4FF);
        s.box(px - 10 * size, py + tall * 0.3, pz + 4 * size, 7 * size, tall * 0.6, 6 * size, 0x90BFF0FF);
        s.box(px + 11 * size, py + tall * 0.22, pz + 2 * size, 6 * size, tall * 0.44, 6 * size, 0x90BFF0FF);
        s.box(px - 5 * size, py + tall * 0.68, pz + 7 * size, 2, tall * 0.35, 1, 0xC0FFFFFF);
    }

    /** How the one being attacked reacts. t runs from 0 to 1 after the hit. */
    private static void struck(int i, double px, double py, double pz, double size, double t) {
        double away = px >= 0 ? 1 : -1;
        switch (game) {
            case 19 -> { // whirled up inside the funnel
                double a = t * 16, r = 8 + t * 34;
                figure(i, at(px + Math.sin(a) * r + away * t * t * 90, py + t * 110, pz + Math.cos(a) * r * 0.5,
                        a, size * (1 - t * 0.35)).move(0, 16, 0).turnZ(t * 7).move(0, -16, 0), swing(i), 2.4);
            }
            case 14 -> { // staggers backwards arms going, loses their footing and goes over the edge
                double slide = (1 - Math.pow(1 - clamp(t * 1.4), 2)) * 95, off = clamp((t - 0.45) / 0.55);
                double stumble = Math.sin(t * 34) * (1 - clamp(t * 1.6));
                figure(i, at(px + away * slide, py + Math.abs(stumble) * 4 - off * off * 60, pz + stumble * 5, -away * 1.5, size)
                        .turnX(-ease((t - 0.3) / 0.45) * 1.7), stumble * 2, 2.9);
            }
            case 12, 16 -> {
                // falling faster and faster with arms and legs going
                figure(i, at(px, py - t * t * 55, pz, t * 2, size).turnZ(-away * t * 1.5), Math.sin(t * 28), 2.6 + Math.sin(t * 22) * 0.5);
            }
            case 17 -> figure(i, at(px, py + ease(t) * 92, pz, t * 12, size * (1 - t * 0.6)), swing(i), 2.8);
            case 18 -> figure(i, at(px, py, pz, 0, size).scale(1.6, 0.1, 1.6), 0, 0);
            case 20 -> {
                figure(i, at(px, py, pz, 0, size), 0, 0);
                ice(px, py, pz, size, clamp(t * 2.2));
            }
            case 21 -> { // burns away into pixels
                if (t < 0.45) {
                    double thin = 1 - t / 0.45 * 0.9;
                    figure(i, at(px + Math.sin(now / 15.0) * 2, py, pz, 0, size).scale(thin, 1 + t, thin), 0, 2.6);
                }
            }
            case 13 -> figure(i, at(px + Math.sin(now / 14.0) * 2, py + Math.sin(t * Math.PI) * 14, pz, 0, size)
                    .turnZ(-away * clamp((t - 0.3) / 0.6) * Math.PI / 2), swing(i), 2.5);
            default -> figure(i, at(px, py, pz, 0, size).turnZ(-away * Math.min(1, t * 1.6) * Math.PI / 2), 0, 1.2);
        }
    }

    private static void anvil(double px, double py, double pz, double size) {
        s.box(px, py, pz, 20 * size, 5, 15 * size, 0xFF3F424C);
        s.box(px, py + 5.5, pz, 10 * size, 6, 8 * size, 0xFF30333B);
        s.box(px, py + 11.5, pz, 27 * size, 7, 15 * size, 0xFF595E70);
        s.box(px + 17 * size, py + 12, pz, 8 * size, 5, 9 * size, 0xFF6B7084);
    }

    /** Solid props that belong to the current attack, sorted in with the players. */
    private static void attack(double px, double py, double pz, double size, double t, int gone,
                               List<Integer> order) {
        double in = clamp(t / HIT), after = clamp((t - HIT) / (1 - HIT));
        double side = gone % 2 == 0 ? -1 : 1;
        if (game >= Extra.FIRST) {
            Extra.attack(s, game, px, pz, t, gone, now);
            return;
        }
        switch (game) {
            case 4 -> { // a giant boxing glove on a spring arm
                double wind = t < 0.4 ? t / 0.4 : 1;
                double reach = t < 0.4 ? lerp(240, 110, ease(wind)) + wind * 10
                        : t < HIT ? lerp(120, 12, Math.pow((t - 0.4) / (HIT - 0.4), 3)) : lerp(12, 240, ease(after));
                double gx = px + side * reach, gy = 21 * size + py;
                s.box(gx, gy, pz, 30, 27, 24, 0xFFE02A3C);
                s.box(gx - side * 2, gy + 15, pz, 22, 8, 19, 0xFFF24A58);
                s.box(gx - side * 8, gy - 5, pz + 13, 13, 12, 9, 0xFFC41F30);
                s.box(gx + side * 18, gy, pz, 8, 21, 20, 0xFFF5F5F5);
                for (int i = 0; i < 7; i++) {
                    s.box(gx + side * (27 + i * 11), gy + (i % 2 == 0 ? 5 : -5), pz, 5, 13, 5, 0xFFB9BFCC);
                }
            }
            case 14 -> { // a wrestler charges in
                double away = px >= 0 ? 1 : -1;
                double ax = t < HIT ? px - away * lerp(120, 22, in * in) : px - away * 22 + away * ease(after * 2) * 16;
                double bob = t < HIT ? Math.abs(Math.sin(now / 70.0)) * 3 : 0;
                if (after < 0.85) {
                    shadowAt(ax, pz, 20, 0x60000000);
                    s.box(ax, 7 + bob, pz - 7, 12, 14, 10, 0xFFD9946A);
                    s.box(ax, 7 + bob, pz + 7, 12, 14, 10, 0xFFD9946A);
                    s.box(ax, 19 + bob, pz, 25, 9, 27, 0xFF23202A);
                    s.box(ax + away * 2, 32 + bob, pz, 28, 18, 30, 0xFFE8A578);
                    s.box(ax + away * 4, 47 + bob, pz, 15, 13, 15, 0xFFEDB084);
                    s.box(ax + away * 3, 55 + bob, pz, 9, 5, 9, 0xFF17141A);
                    double push = t > 0.5 ? 12 : 3;
                    s.box(ax + away * (13 + push), 34 + bob, pz - 11, 18, 8, 8, 0xFFE8A578);
                    s.box(ax + away * (13 + push), 34 + bob, pz + 11, 18, 8, 8, 0xFFE8A578);
                }
            }
            case 16 -> { // the shark bursts out of the water
                if (t >= 0.52) {
                    double f = clamp((t - 0.52) / 0.46), jump = Math.sin(f * Math.PI) * 58 - 30;
                    double open = f < 0.28 ? 0.75 : Math.max(0.06, 0.75 - (f - 0.28) * 5);
                    Scene3D.Pose body = new Scene3D.Pose().move(px - side * 10, jump, pz + 4).turnZ(-side * 0.28);
                    s.block(body, -16, -38, -13, 16, 6, 13, 0xFF6F8494);
                    s.block(body, -12, -36, 13, 12, 2, 15, 0xFFE8EEF2); // pale belly
                    Scene3D.Pose upper = body.move(-13, 6, 0).turnZ(open);
                    s.block(upper, -3, 0, -12, 12, 30, 12, 0xFF7D93A4);
                    Scene3D.Pose lower = body.move(13, 6, 0).turnZ(-open);
                    s.block(lower, -12, 0, -12, 3, 26, 12, 0xFF93A8B6);
                    for (int i = 0; i < 4; i++) {
                        s.block(upper, 12, 3 + i * 7, 7, 16, 7 + i * 7, 11, 0xFFFFFFFF);
                        s.block(lower, -16, 3 + i * 6, 7, -12, 7 + i * 6, 11, 0xFFFFFFFF);
                    }
                    s.block(upper, 1, 8, 12, 7, 14, 14, 0xFF101014); // eye
                    s.block(body, -30, -22, -2, -16, -8, 2, 0xFF5E7282); // side fins
                    s.block(body, 16, -22, -2, 30, -8, 2, 0xFF5E7282);
                }
            }
            case 18 -> {
                if (t < HIT) {
                    double fall = Math.pow(clamp((t - 0.38) / (HIT - 0.38)), 2);
                    shadowAt(px, pz, 5 + 15 * in, 0x70000000);
                    anvil(px, py + lerp(108, 20 * size, fall), pz, size);
                } else {
                    anvil(px, 4, pz, size);
                }
            }
            case 21 -> { // turrets swing round
                for (int dir = -1; dir <= 1; dir += 2) {
                    s.box(dir * 158, 8, -62, 22, 16, 22, 0xFF3C3F52);
                    s.box(dir * 158, 23, -62, 15, 15, 15, 0xFF5A5F78);
                    s.box(dir * 158, 33, -62, 9, 5, 9, dir == side ? 0xFFFF2040 : 0xFF30F0FF);
                }
            }
            case 20 -> {
                s.box(0, 10, -100, 40, 20, 24, 0xFF44627C);
                s.box(0, 29, -100, 26, 20, 20, 0xFF6FB6E0);
                s.box(0, 29, -86, 13, 13, 9, t > 0.25 && t < 0.7 ? 0xFFEFFFFF : 0xFF2A5470);
                s.box(0, 43, -100, 7, 10, 7, 0xFFC8F4FF);
            }
            default -> {
            }
        }
    }

    /** A pulsing target under the one about to be hit and an arrow bobbing above them. */
    private static void marker(double px, double py, double pz, double size, double t) {
        double r = lerp(34, 16, clamp(t / HIT)) * size;
        double turn = now / 300.0;
        // just a red ring on the floor that tightens and quickens as it arrives
        int c = (int) (170 + 70 * Math.sin(now / (t > 0.4 ? 70.0 : 170.0))) << 24 | 0xD02030;
        double floorY = game == 16 ? -2 : 0.8;
        for (int i = 0; i < 12; i++) {
            double a = turn + i * TAU / 12, b = a + TAU / 20;
            line3(px + Math.cos(a) * r, floorY, pz + Math.sin(a) * r * 0.8, px + Math.cos(b) * r, floorY,
                    pz + Math.sin(b) * r * 0.8, 2.2, c);
        }
    }

    /** Light, fire, water and everything else painted over the scene. */
    private static void effects(double px, double py, double pz, double size, double t, int gone) {
        List<Integer> order = losers();
        double in = clamp(t / HIT), after = clamp((t - HIT) / (1 - HIT));
        double side = gone % 2 == 0 ? -1 : 1;
        int salt = 300 + gone % 40 * 7;
        switch (game) {
            case 4 -> {
                burst(px, 22 * size, pz, after * 1.3, 16, 70, 60, 0xFFC00818, 0xFF8A0000, salt);
            }
            case 10 -> {
                if (t < HIT) { // the bomb hops from head to head, then sits and fizzes
                    int step = (int) Math.min(4, in * 5);
                    double f = clamp(in * 5 - step);
                    int from = order.get(Math.max(0, Math.min(order.size() - 1, gone + 5 - step)));
                    int to = order.get(Math.min(order.size() - 1, gone + 4 - step));
                    if (step == 4) to = order.get(gone);
                    double bx = lerp(ax[from], ax[to], f), bz = lerp(az[from], az[to], f);
                    double by = 44 * size + Math.sin(f * Math.PI) * 32;
                    double swell = 1 + (t > 0.45 ? 0.2 * Math.abs(Math.sin(now / 55.0)) : 0);
                    double r = 9 * swell;
                    dot(bx, by, bz, r, 0xFF0C0C10);
                    dot(bx - 1.5, by + 1.5, bz, r * 0.72, t > 0.45 && now / 90 % 2 == 0 ? 0xFFB01820 : 0xFF2A2C38);
                    dot(bx - 3.5, by + 3.5, bz, r * 0.22, 0xC0FFFFFF);
                    line3(bx, by + r, bz, bx + 5, by + r + 7, bz, 2, 0xFFC8A060);
                    light(bx + 5, by + r + 8, bz, 9, 0xFFC040, 1);
                    for (int i = 0; i < 6; i++) {
                        double a = now / 60.0 + i * TAU / 6;
                        spark(bx + 5 + Math.cos(a) * 7, by + r + 8 + Math.sin(a) * 7, bz, 2, i % 2 == 0 ? 0xFFFFF080 : 0xFFFF7020);
                    }
                } else {
                    explosion(px, 16, pz, after, salt);
                }
            }
            case 11 -> {
                if (t < HIT) {
                    double f = in * in, mx = px + side * (1 - f) * 150, my = lerp(190, 16, f);
                    for (int i = 9; i >= 1; i--) { // burning tail
                        double back = i * 0.032;
                        double f2 = Math.max(0, f - back);
                        dot(px + side * (1 - f2) * 150, lerp(190, 16, f2), pz, 13 - i,
                                (200 - i * 18) << 24 | (i < 4 ? 0xFFD040 : 0xFF5A10));
                    }
                    light(mx, my, pz, 30, 0xFF8020, 1);
                    dot(mx, my, pz, 13, 0xFF3A1C12);
                    dot(mx - 2, my + 2, pz, 9, 0xFF6A3018);
                    dot(mx + 3, my - 3, pz, 3, 0xFFFFA030);
                    dot(mx - 5, my - 1, pz, 2, 0xFFFF7010);
                } else {
                    explosion(px, 6, pz, after, salt);
                    burst(px, 4, pz, after, 14, 90, 110, 0xFF4A2A1E, 0xFF6A3A28, salt + 9);
                }
            }
            case 12 -> {
                double by = py + 47 * size;
                if (t < HIT) {
                    double from = side * 210, dx = lerp(from, px + side * 8, in), dy = lerp(6, by, in);
                    line3(dx, dy, pz + 8, dx + side * 22, dy - (by - 6) * 0.1, pz + 8, 2.5, 0xFFE8ECF8);
                    dot(dx, dy, pz + 8, 2, 0xFF505868);
                    line3(dx + side * 18, dy - (by - 6) * 0.08 + 5, pz + 8, dx + side * 26, dy - (by - 6) * 0.12, pz + 8, 3, 0xFFEF4444);
                    line3(dx + side * 18, dy - (by - 6) * 0.08 - 5, pz + 8, dx + side * 26, dy - (by - 6) * 0.12, pz + 8, 3, 0xFFEF4444);
                } else {
                    int c = color(order.get(gone));
                    burst(px, by, pz, after * 1.5, 22, 60, 60, c, 0xFFFFFFFF, salt);
                    shockwave(px, by, pz, after * 2.2, 30, 0xFFFFFF);
                    if (after < 0.5) {
                        double[] a = s.project(px, by, pz);
                    }
                    burst(px, 6, pz, (after - 0.55) * 2.2, 12, 40, 40, 0xFFE02030, 0xFFFFFFFF, salt + 5);
                }
            }
            case 13 -> {
                for (int i = -2; i <= 2; i++) { // a thunderhead gathers
                    double grow = Math.min(1, in * 1.8);
                    dot(px + i * 14, 118 + (i & 1) * 7, pz, (15 - Math.abs(i) * 2) * grow,
                            t > 0.5 && t < 0.8 && now / 70 % 2 == 0 ? 0xFFC8D0F0 : i % 2 == 0 ? 0xFF4A5270 : 0xFF3A415C);
                }
                if (t > 0.25 && t < HIT - 0.06) { // crackles before it comes
                    for (int i = 0; i < 6; i++) {
                        long beat = now / 80 + i;
                        double a = (beat * 37 % 100) / 100.0 * TAU, r = 10 + beat * 13 % 12;
                        line3(px + Math.cos(a) * r, 2 + beat * 7 % 30, pz + Math.sin(a) * r * 0.5,
                                px + Math.cos(a + 0.5) * r, 8 + beat * 11 % 30, pz + Math.sin(a + 0.5) * r * 0.5, 1.2, 0xFFBFE0FF);
                    }
                }
                if (t >= HIT - 0.06 && t < 0.8 && (t < 0.68 || now / 50 % 2 == 0)) {
                    bolt(px, 112, py + 18, pz, salt, 4.2);
                    light(px, 18, pz, 44, 0xBFD8FF, 1);
                }
                shockwave(px, 0, pz, after * 1.4, 70, 0xBFD8FF);
                burst(px, 4, pz, after * 1.5, 22, 60, 80, 0xFFFFF7A0, 0xFF9FD0FF, salt);
                smoke(px, 8, pz, after, 7, 0x303440, salt + 11);
            }
            case 14 -> {
                double away = px >= 0 ? 1 : -1;
                if (t > 0.2 && t < HIT) { // dust kicked up by the charge
                    for (int i = 1; i <= 4; i++) {
                        dot(px - away * (lerp(120, 22, in * in) + i * 13), 5 + i * 2, pz + (i % 2) * 8, 4 + i,
                                (110 - i * 20) << 24 | 0xF0D8A8);
                    }
                }
                smoke(px, 2, pz, after, 8, 0xE8CC98, salt);
            }
            case 16 -> {
                if (t < 0.52) { // the fin circles closer, cutting a wake
                    double f = t / 0.52, a = f * TAU * 2.2, r = lerp(100, 26, f);
                    for (int i = 14; i >= 1; i--) {
                        double b = a - i * 0.1;
                        spark(px + Math.cos(b) * r, -4, pz + Math.sin(b) * r * 0.55, 6 - i * 0.3, (220 - i * 14) << 24 | 0xFFFFFF);
                    }
                    double fx = px + Math.cos(a) * r, fz = pz + Math.sin(a) * r * 0.55;
                    double[] q = s.project(fx, -4, fz);
                    double z = s.zoom();
                    for (int row = 0; row < 16; row++) {
                        int wide = (int) Math.max(1, (row + 1) * 0.75 * z);
                        int back = (int) ((16 - row) * 0.45 * z) * (Math.sin(a) > 0 ? 1 : -1);
                        g.fill((int) q[0] - wide / 2 + back, (int) (q[1] - (16 - row) * z), (int) q[0] + wide / 2 + 1 + back,
                                (int) (q[1] - (15 - row) * z) + 1, 0xFF5E7688);
                    }
                } else {
                    double f = clamp((t - 0.52) / 0.46);
                    burst(px, -4, pz, f * 1.6, 26, 70, 90, 0xFFFFFFFF, 0xFF9FE8FF, salt);
                    burst(px, -4, pz, (f - 0.68) * 3.2, 26, 70, 90, 0xFFFFFFFF, 0xFF9FE8FF, salt + 7);
                    shockwave(px, -6, pz, f * 1.5, 55, 0xFFFFFF);
                    shockwave(px, -6, pz, (f - 0.6) * 2.4, 65, 0xFFFFFF);
                    burst(px, 20, pz, after * 1.4, 18, 55, 50, 0xFFC00818, 0xFFE83040, salt + 13);
                    if (f > 0.3 && f < 0.75) {
                        double[] q = s.project(px, 62, pz);
                    }
                }
            }
            case 17 -> saucer(px, pz, size, t, side);
            case 18 -> {
                if (t < 0.38) { // hanging from the crane while it takes aim
                    line3(px, 220, pz, px, 124, pz, 1.4, 0xFF33363F);
                } else if (t < HIT) {
                    double fall = Math.pow((t - 0.38) / (HIT - 0.38), 2), ay = lerp(108, 20 * size, fall);
                    for (int i = -1; i <= 1; i++) {
                        line3(px + i * 9, ay + 26, pz, px + i * 9, ay + 26 + 50 * fall, pz, 1.5, 0xA0FFFFFF);
                    }
                }
                if (t < HIT) { // the crane arm overhead
                    line3(px - 150, 132, pz, px + 30, 132, pz, 5, 0xFFF0B020);
                    line3(px - 150, 142, pz, px + 30, 132, pz, 1.5, 0xFF8A6410);
                    if (t < 0.38) line3(px, 132, pz, px, 124, pz, 7, 0xFF33363F);
                }
                shockwave(px, 0, pz, after * 1.5, 65, 0xFFFFFF);
                smoke(px, 2, pz, after, 9, 0xD8D4CC, salt);
                burst(px, 6, pz, after * 1.6, 14, 70, 60, 0xFFFFE060, 0xFFB8BCC8, salt + 3);
                if (after > 0 && after < 0.55) {
                    double[] a = s.project(px, 34, pz);
                }
            }
            case 19 -> {
                double away = px >= 0 ? 1 : -1;
                double tx = t < HIT ? lerp(px + side * 170, px, ease(in)) : px + away * after * after * 110;
                funnel(tx, pz);
            }
            case 20 -> {
                if (t > 0.32 && t < 0.72) {
                    double reach = clamp((t - 0.32) / 0.2);
                    double ex = lerp(0, px, reach), ey = lerp(30, 24 * size, reach), ez = lerp(-82, pz, reach);
                    ray(0, 30, -82, ex, ey, ez, 3.5, 0x80DCFF);
                    light(ex, ey, ez, 22, 0xBFF0FF, 1);
                    for (int i = 0; i < 16; i++) {
                        double f = (luck(i, salt) + now / 600.0) % 1 * reach, a = now / 90.0 + i * 1.7;
                        spark(lerp(0, px, f) + Math.cos(a) * 9, lerp(30, 24 * size, f) + Math.sin(a) * 9, lerp(-82, pz, f),
                                2.6, 0xFFFFFFFF);
                    }
                } else if (t <= 0.32) {
                    light(0, 30, -80, 8 + t * 40, 0xBFF0FF, 1);
                }
                shockwave(px, 0, pz, after * 1.5, 50, 0xC8F4FF);
                burst(px, 24, pz, after * 1.4, 20, 55, 55, 0xFFFFFFFF, 0xFF9FE0FF, salt);
                if (after > 0.1 && after < 0.6) {
                    double[] a = s.project(px, 48 * size, pz);
                }
            }
            case 21 -> {
                double gx = side * 158;
                if (t > 0.15 && t < 0.4) { // taking aim
                    line3(gx, 25, -54, px, 22 * size, pz, 0.8, now / 60 % 2 == 0 ? 0xC0FF2040 : 0x60FF2040);
                    light(px, 22 * size, pz + 7, 6, 0xFF2040, 1);
                }
                if (t >= 0.4 && t < 0.55) light(gx, 25, -54, (t - 0.4) * 140, 0xFF4060, 1);
                if (t >= 0.54 && t < 0.86) {
                    double thick = t < HIT ? (t - 0.54) / (HIT - 0.54) * 5 : 5 * (1 - (t - HIT) / 0.24);
                    ray(gx, 25, -54, px, 22 * size, pz, Math.max(0.6, thick + Math.sin(now / 25.0) * 0.6), 0xFF2040);
                    ray(-gx, 25, -54, px, 22 * size, pz, Math.max(0.5, thick * 0.7), 0x30F0FF);
                    light(px, 22 * size, pz, 38, 0xFF4070, 1);
                }
                if (after > 0) { // pixels floating away
                    for (int i = 0; i < 44; i++) {
                        double rise = after * (30 + luck(i, salt) * 80);
                        spark(px + (luck(i, salt + 1) - 0.5) * (18 + after * 50), luck(i, salt + 2) * 32 * size + rise,
                                pz + (luck(i, salt + 3) - 0.5) * 20, 3.5 * (1 - after),
                                i % 3 == 0 ? 0xFFFFFFFF : i % 3 == 1 ? 0xFFFF3060 : 0xFF30F0FF);
                    }
                    shockwave(px, 0, pz, after * 1.6, 55, 0xFF3070);
                }
            }
            default -> {
            }
        }
    }

    private static void explosion(double px, double py, double pz, double u, int salt) {
        if (u <= 0) return;
        smoke(px, py + 10, pz, u, 10, 0x40343A, salt + 17);
        if (u < 0.65) {
            double grow = Math.sqrt(u / 0.65), fade = 1 - u / 0.65;
            light(px, py + 6, pz, 30 + grow * 55, 0xFF8A20, fade + 0.2);
            for (int i = 0; i < 9; i++) {
                double a = luck(i, salt) * TAU, far = grow * 26 * luck(i, salt + 1);
                double bx = px + Math.cos(a) * far, by = py + luck(i, salt + 2) * 30 * grow, bz = pz + Math.sin(a) * far * 0.5;
                int alpha = (int) (255 * Math.min(1, fade * 1.6));
                dot(bx, by, bz, (9 + 8 * luck(i, salt + 3)) * grow, alpha << 24 | 0xFF5A10);
                dot(bx, by, bz, (6 + 5 * luck(i, salt + 3)) * grow * fade, alpha << 24 | 0xFFC830);
            }
            dot(px, py + 6, pz, 14 * fade * grow + 2, 0xFFFFF8D0);
        }
        shockwave(px, 0, pz, u * 1.5, 95, 0xFFD080);
        burst(px, py, pz, u * 1.25, 30, 100, 110, 0xFFFFD040, 0xFFFF6A10, salt);
    }

    private static void bolt(double px, double from, double to, double pz, int salt, double thick) {
        double bx = px, by = from;
        for (int i = 1; i <= 7; i++) {
            double ny = lerp(from, to, i / 7.0);
            double nx = i == 7 ? px : px + (luck(i + (int) (now / 70 % 5) * 20, salt) - 0.5) * 34;
            ray(bx, by, pz, nx, ny, pz, thick * (1 - i * 0.06), 0x8AB4FF);
            if (i == 3 || i == 5) ray(nx, ny, pz, nx + (i == 3 ? 26 : -24), ny - 22, pz, thick * 0.4, 0x8AB4FF);
            bx = nx;
            by = ny;
        }
    }

    private static void saucer(double px, double pz, double size, double t, double side) {
        double come = ease(t / 0.35), leave = clamp((t - 0.9) / 0.1);
        double ux = lerp(px - side * 220, px, come) + side * leave * 220;
        double uy = 92 + Math.sin(now / 200.0) * 3 + leave * 60;
        if (t > 0.34 && t < 0.92) { // the tractor beam
            double open = clamp((t - 0.34) / 0.1) * clamp((0.92 - t) / 0.06);
            double[] top = s.project(px, uy - 8, pz), base = s.project(px, 0, pz);
            for (double sy = top[1]; sy < base[1]; sy += 2) {
                double f = (sy - top[1]) / Math.max(1, base[1] - top[1]);
                double half = lerp(8, 22 * size, f) * s.zoom() * open;
                g.fill((int) (top[0] - half), (int) sy, (int) (top[0] + half), (int) sy + 2, 0x3860FFB0);
                g.fill((int) (top[0] - half * 0.5), (int) sy, (int) (top[0] + half * 0.5), (int) sy + 2, 0x28C0FFE0);
            }
            for (int i = 0; i < 4; i++) {
                double f = 1 - (now / 500.0 + i / 4.0) % 1;
                double half = lerp(8, 22 * size, f) * s.zoom() * open;
                double sy = lerp(top[1], base[1], f);
                line(top[0] - half, sy, top[0] + half, sy, 1.5, 0xA0D0FFE8);
            }
            light(px, 0, pz, 30 * open, 0x60FFB0, 1);
        }
        double[] c = s.project(ux, uy, pz);
        double z = s.zoom();
        light(ux, uy - 6, pz, 44, 0x60FFD0, 0.7);
        oval(c[0], c[1] - 9 * z, 17 * z, 13 * z, 0xE070FFD0); // dome
        oval(c[0] - 6 * z, c[1] - 14 * z, 5 * z, 3 * z, 0xC0FFFFFF);
        oval(c[0], c[1] - 7 * z, 6 * z, 6 * z, 0xFF2E8A50); // pilot
        oval(c[0] - 2.5 * z, c[1] - 8 * z, 1.8 * z, 2.4 * z, 0xFF101010);
        oval(c[0] + 2.5 * z, c[1] - 8 * z, 1.8 * z, 2.4 * z, 0xFF101010);
        oval(c[0], c[1] + 3 * z, 44 * z, 10 * z, 0xFF585E76);
        oval(c[0], c[1], 44 * z, 9 * z, 0xFFB4BCD4);
        oval(c[0], c[1] - 2.5 * z, 30 * z, 5 * z, 0xFFDCE2F2);
        oval(c[0], c[1] + 10 * z, 16 * z, 4 * z, 0xFF40465C);
        for (int i = 0; i < 9; i++) {
            int lamp = (now / 130 + i) % 3 == 0 ? 0xFFFFF080 : (now / 130 + i) % 3 == 1 ? 0xFFFF5060 : 0xFF50D0FF;
            oval(c[0] + (i - 4) * 9.4 * z, c[1] + (4.5 - Math.abs(i - 4) * 0.8) * z, 2.6 * z, 2.2 * z, lamp);
        }
    }

    private static void funnel(double tx, double pz) {
        double[] base = s.project(tx, 0, pz);
        double z = s.zoom();
        oval(base[0], base[1], 26 * z, 7 * z, 0x70C8A870);
        for (int i = 0; i < 24; i++) {
            double f = i / 23.0, wide = (7 + f * f * 44 + f * 8) * z;
            double lean = Math.sin(now / 240.0 + f * 4) * 10 * f;
            double[] c = s.project(tx + lean, f * 108, pz);
            oval(c[0], c[1], wide, 4 * z + f * 3, 0x58000000 | (i % 2 == 0 ? 0xE8DCC0 : 0xB8A88C));
            for (int k = 0; k < 2; k++) { // streaks racing round
                double a = now / (70.0 + f * 50) + i * 0.8 + k * Math.PI;
                line(c[0] + Math.cos(a) * wide, c[1] + Math.sin(a) * 4 * z, c[0] + Math.cos(a + 0.7) * wide,
                        c[1] + Math.sin(a + 0.7) * 4 * z, 1.4, Math.sin(a) > 0 ? 0xD0FFF4DC : 0x70807058);
            }
        }
        for (int i = 0; i < 18; i++) { // junk caught in the wind
            double f = luck(i, 220), a = now / (90.0 + f * 90) + i * 2.3, r = 12 + f * 46;
            spark(tx + Math.cos(a) * r, 6 + f * 96 + Math.sin(a * 2) * 4, pz + Math.sin(a) * r * 0.5,
                    2.5 + luck(i, 221) * 3, i % 3 == 0 ? 0xFF6A4A24 : i % 3 == 1 ? 0xFF8F7A50 : 0xFF3D8B45);
        }
    }

    /** Rain and snow falling in front of everything. */
    private static void weather() {
        if (game == 13) {
            for (int i = 0; i < 70; i++) {
                double f = (now / 420.0 + luck(i, 230)) % 1;
                double sx = x + 8 + luck(i, 231) * (w - 16), sy = y + 4 + f * (h - 14);
                line(sx, sy, sx - 2.5, sy + 8, 0.7, 0x80B8D0FF);
            }
        } else if (game == 20) {
            for (int i = 0; i < 70; i++) {
                double f = (now / (3200.0 + i % 5 * 500) + luck(i, 232)) % 1;
                int sx = x + 3 + (int) ((luck(i, 233) * w + Math.sin(now / 700.0 + i) * 8 + w) % (w - 7));
                int sy = y + 2 + (int) (f * (h - 6));
                int big = i % 5 == 0 ? 2 : 1;
                g.fill(sx, sy, sx + big, sy + big, 0xE0FFFFFF);
            }
        }
    }

    private static void flash(double t) {
        int rgb = switch (game) {
            case 4, 18, 14 -> 0xFFFFFF;
            case 10, 11 -> 0xFFD080;
            case 13 -> 0xDCE8FF;
            case 20 -> 0xC8F4FF;
            case 21 -> 0xFF4060;
            default -> -1;
        };
        if (rgb < 0 || t < HIT || t > HIT + 0.07) return;
        double f = 1 - (t - HIT) / 0.07;
        int alpha = (int) (f * (game == 13 ? 70 : 32)); // a flicker of light, not a white-out
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, alpha << 24 | rgb);
    }
}
