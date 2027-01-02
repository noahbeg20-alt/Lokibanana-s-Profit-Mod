package me.donutprofit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A whole round of Lava, played out ten steps a second before it is shown. Nobody is picked beforehand:
 * the winner is whoever the lava, the falling rocks, the collapsing ground and the shoving leave standing.
 * No Minecraft code in here.
 */
final class LavaSim {
    static final double STEP = 0.1, TILE = 18, CLIMB = 13, GONE_Y = -40, NEVER = 1e9;
    static final int HALF = 13, SIDE = HALF * 2 + 1;

    record Bomb(double lands, double x, double z, double warn) {}

    final long seed;
    final int n, steps;
    final double radius; // the island: bigger for a bigger crowd
    final double seconds;
    final int[][] height = new int[SIDE][SIDE];       // -1 where there is no island
    final int[][] decor = new int[SIDE][SIDE];        // 0 none, 1 dead tree, 2 rock, 3 ruin, 4 crates
    final double[][] falls = new double[SIDE][SIDE];  // when a tile gives way
    final float[][] xs, ys, zs, yaws, legs;
    final float[] level, camX, camZ, camZoom;
    final double[] died, hurt; // when each went out, and when a rock first caught them
    final List<Bomb> bombs = new ArrayList<>();
    int winner = -1;

    private static LavaSim last;

    static LavaSim get(long seed, int n, double seconds) {
        if (last == null || last.seed != seed || last.n != n || last.seconds != seconds) last = new LavaSim(seed, n, seconds);
        return last;
    }

    static double centre(int cell) {
        return (cell - HALF) * TILE;
    }

    private static int cell(double v) {
        return (int) Math.floor(v / TILE + 0.5) + HALF;
    }

    /** How high the ground is here at this moment; far below if there is none. */
    double ground(double x, double z, double t) {
        int i = cell(x), j = cell(z);
        if (i < 0 || j < 0 || i >= SIDE || j >= SIDE || height[i][j] < 0 || t >= falls[i][j]) return GONE_Y;
        return height[i][j];
    }

    private boolean blocked(double x, double z, double t) {
        return ground(x, z, t) > GONE_Y && decor[cell(x)][cell(z)] != 0;
    }

    private void build(Random random) {
        double[][] hills = new double[6][];
        hills[0] = new double[]{0, 0, 54, 142};
        double turn = random.nextDouble() * Math.PI * 2;
        for (int k = 1; k < hills.length; k++) {
            double a = turn + k * Math.PI * 2 / 5 + random.nextDouble() * 0.6, far = 78 + random.nextDouble() * 45;
            double tall = 18 + random.nextInt(4) * 6;
            hills[k] = new double[]{Math.cos(a) * far, Math.sin(a) * far, tall, tall * 2.4 + 10};
        }
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                double x = centre(i), z = centre(j);
                falls[i][j] = NEVER;
                height[i][j] = -1;
                if (Math.hypot(x, z) > radius + random.nextDouble() * 8) continue;
                double up = 0;
                for (double[] h : hills) up = Math.max(up, h[2] * Math.max(0, 1 - Math.hypot(x - h[0], z - h[1]) / h[3]));
                height[i][j] = 12 + (int) Math.round(up * 0.89 / 6) * 6;
            }
        }
        height[HALF][HALF] = 66; // one last spot
        for (int placed = 0, go = 0; placed < 24 * (radius / 150) * (radius / 150) && go < 900; go++) {
            int i = random.nextInt(SIDE), j = random.nextInt(SIDE);
            if (height[i][j] < 0 || decor[i][j] != 0 || Math.hypot(centre(i), centre(j)) < 45) continue;
            decor[i][j] = 1 + placed++ % 4;
        }
    }

    private LavaSim(long seed, int n, double seconds) {
        this.seed = seed;
        this.n = n;
        radius = 150 * Arena.wider(n) * (Arena.tier(n) == 2 ? 0.95 : 1);
        this.seconds = seconds;
        steps = (int) (seconds / STEP) + 2;
        xs = new float[n][steps];
        ys = new float[n][steps];
        zs = new float[n][steps];
        yaws = new float[n][steps];
        legs = new float[n][steps];
        level = new float[steps];
        camX = new float[steps];
        camZ = new float[steps];
        camZoom = new float[steps];
        died = new double[n];
        hurt = new double[n];
        java.util.Arrays.fill(hurt, NEVER);
        Random random = new Random(seed * 131 + 7);
        build(random);

        double[] x = new double[n], y = new double[n], z = new double[n], vx = new double[n], vz = new double[n],
                vy = new double[n], yaw = new double[n], gx = new double[n], gz = new double[n], think = new double[n],
                pace = new double[n], margin = new double[n], late = new double[n], walked = new double[n];
        for (int i = 0; i < n; i++) { // scattered over the whole island, not on top of each other
            for (int go = 0; go < 60; go++) {
                double a = random.nextDouble() * Math.PI * 2, far = Math.sqrt(random.nextDouble()) * (radius - 12);
                x[i] = Math.cos(a) * far;
                z[i] = Math.sin(a) * far;
                boolean clear = ground(x[i], z[i], 0) > GONE_Y && !blocked(x[i], z[i], 0);
                for (int j = 0; j < i && go < 40; j++) clear &= Math.hypot(x[i] - x[j], z[i] - z[j]) > 16;
                if (clear) break;
            }
            if (ground(x[i], z[i], 0) <= GONE_Y) x[i] = z[i] = 0;
            y[i] = ground(x[i], z[i], 0);
            gx[i] = x[i];
            gz[i] = z[i];
            yaw[i] = random.nextDouble() * Math.PI * 2;
            think[i] = random.nextDouble() * 1.5;
            pace[i] = 22 + random.nextDouble() * 22;
            margin[i] = 3 + random.nextDouble() * 14;
            late[i] = random.nextDouble() * 1.35; // some are slow to look up
            died[i] = NEVER;
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) order.add(i);
        int alive = n;
        double lava = -4, nextBomb = seconds * 0.06, nextFall = seconds * 0.16;
        double cx = 0, cz = 0, zoom = 0.9;

        for (int step = 0; step < steps; step++) {
            double t = step * STEP, u = t / (seconds * 0.9);
            if (alive > 1) lava = -4 + 72 * Math.pow(u, 1.15);
            level[step] = (float) lava;
            boolean ending = t > seconds * 0.8;
            // how many should still be standing by now, so people go out all through the round, not in one lump
            double behind = alive - 1 - (n - 1) * (1 - Math.max(0, Math.min(1, (t / seconds - 0.12) / 0.78)));
            boolean pressing = behind > 0.5;
            if (pressing) nextBomb = Math.min(nextBomb, t + Math.max(0, 0.9 / behind - STEP));

            if (alive > 1 && t >= nextBomb) { // a rock leaves the volcano: half are aimed at somebody
                double tx, tz;
                if (ending || pressing || random.nextDouble() < 0.6) {
                    List<Integer> up = new ArrayList<>();
                    for (int i = 0; i < n; i++) if (died[i] == NEVER) up.add(i);
                    int who = up.get(random.nextInt(up.size()));
                    tx = x[who] + vx[who] * 0.5;
                    tz = z[who] + vz[who] * 0.5;
                } else {
                    tx = (random.nextDouble() * 2 - 1) * (radius - 30);
                    tz = (random.nextDouble() * 2 - 1) * (radius - 30);
                }
                double warn = ending || pressing ? 0.75 : 1.2;
                bombs.add(new Bomb(t + warn, tx, tz, warn));
                nextBomb = t + (pressing ? Math.max(0.1, 0.9 / behind) : ending ? Math.max(0.25, (seconds * 0.92 - t) / Math.max(1, alive - 1))
                        : Math.max(0.35, seconds / 18 * (1.3 - u) * Math.min(1.6, 24.0 / n + 0.4)));
            }
            if (t >= nextFall && t < seconds * 0.8) { // a piece of ground starts to give way
                for (int go = 0; go < 40; go++) {
                    int i = random.nextInt(SIDE), j = random.nextInt(SIDE);
                    if (height[i][j] <= lava + 4 || falls[i][j] != NEVER || Math.hypot(centre(i), centre(j)) < 50) continue;
                    falls[i][j] = t + 1.6;
                    break;
                }
                nextFall = t + seconds / 30 / (radius / 150) / (radius / 150);
            }

            Collections.shuffle(order, random); // nobody always moves first
            for (int i : order) {
                if (died[i] < NEVER) continue;
                think[i] -= STEP;
                double under = ground(x[i], z[i], t + 1.6); // what will still be there shortly
                boolean urgent = under <= lava + margin[i];
                double far = Math.hypot(gx[i] - x[i], gz[i] - z[i]);
                if (think[i] <= 0 || urgent && ground(gx[i], gz[i], t + 1.6) <= lava + margin[i]) {
                    double best = -NEVER;
                    for (int go = 0; go < 16; go++) {
                        double px = x[i] + (random.nextDouble() * 2 - 1) * (urgent ? 110 : 60);
                        double pz = z[i] + (random.nextDouble() * 2 - 1) * (urgent ? 110 : 60);
                        if (go < 3 && urgent) { // uphill, towards the middle
                            px = x[i] * (0.65 - go * 0.25);
                            pz = z[i] * (0.65 - go * 0.25);
                        }
                        double high = ground(px, pz, t + 1.6);
                        if (high <= lava + 3 || blocked(px, pz, t)) continue;
                        double score = random.nextDouble() * 40 - Math.hypot(px - x[i], pz - z[i]) * 0.25
                                + (high - lava) * (urgent ? 2 : 0.25);
                        for (int j = 0; j < n; j++) {
                            if (j != i && died[j] == NEVER && Math.hypot(px - x[j], pz - z[j]) < 16) score -= 7;
                        }
                        if (score > best) {
                            best = score;
                            gx[i] = px;
                            gz[i] = pz;
                        }
                    }
                    think[i] = urgent ? 0.4 + late[i] : 0.8 + random.nextDouble() * 2.6;
                    far = Math.hypot(gx[i] - x[i], gz[i] - z[i]);
                }
                double wantX = 0, wantZ = 0, hurry = urgent ? 1.45 : 1;
                if (far > 4) {
                    wantX = (gx[i] - x[i]) / far * pace[i] * hurry;
                    wantZ = (gz[i] - z[i]) / far * pace[i] * hurry;
                }
                for (Bomb b : bombs) { // run out from under a marked spot, once they have noticed it
                    double left = b.lands - t;
                    if (left < 0 || left > b.warn - late[i]) continue;
                    double dx = x[i] - b.x, dz = z[i] - b.z, gap = Math.max(1, Math.hypot(dx, dz));
                    if (gap > 34) continue;
                    wantX += dx / gap * pace[i] * 2;
                    wantZ += dz / gap * pace[i] * 2;
                }
                for (int j = 0; j < n; j++) { // bodies take up room: a crowded ledge shoves people off
                    if (j == i || died[j] < NEVER || Math.abs(y[i] - y[j]) > 14) continue;
                    double dx = x[i] - x[j], dz = z[i] - z[j], gap = Math.hypot(dx, dz);
                    if (gap >= 11 || gap < 0.001) continue;
                    wantX += dx / gap * (11 - gap) * 9;
                    wantZ += dz / gap * (11 - gap) * 9;
                }
                boolean onGround = y[i] <= ground(x[i], z[i], t) + 0.5;
                double grip = onGround ? 0.4 : 0.05;
                vx[i] += (wantX - vx[i]) * grip;
                vz[i] += (wantZ - vz[i]) * grip;
                double nx = x[i] + vx[i] * STEP, nz = z[i] + vz[i] * STEP;
                boolean calm = Math.hypot(vx[i], vz[i]) < 70; // not thrown
                if (blocked(nx, z[i], t) || ground(nx, z[i], t) > y[i] + CLIMB || calm && ground(nx, z[i], t) <= lava) {
                    nx = x[i];
                    vx[i] = 0;
                    think[i] = Math.min(think[i], 0.2);
                }
                if (blocked(nx, nz, t) || ground(nx, nz, t) > y[i] + CLIMB || calm && ground(nx, nz, t) <= lava) {
                    nz = z[i];
                    vz[i] = 0;
                    think[i] = Math.min(think[i], 0.2);
                }
                double moved = Math.hypot(nx - x[i], nz - z[i]);
                x[i] = nx;
                z[i] = nz;
                double floor = ground(x[i], z[i], t);
                if (onGround && floor > y[i] + 1) vy[i] = 55; // hop up the step
                vy[i] -= 260 * STEP;
                y[i] += vy[i] * STEP;
                if (y[i] <= floor && (y[i] > floor - CLIMB - 8 || vy[i] > 0)) {
                    y[i] = floor;
                    vy[i] = 0;
                }
                walked[i] += moved;
                double face = moved > 0.6 ? Math.atan2(vx[i], vz[i]) : yaw[i];
                yaw[i] += Math.atan2(Math.sin(face - yaw[i]), Math.cos(face - yaw[i])) * 0.6;
                legs[i][step] = (float) (Math.sin(walked[i] * 0.34) * Math.min(1, moved / 2.2) * 0.9);
            }

            boolean[] hit = new boolean[n];
            for (Bomb b : bombs) { // rocks landing now
                if (b.lands < t || b.lands >= t + STEP) continue;
                for (int i = 0; i < n; i++) {
                    if (died[i] < NEVER) continue;
                    double dx = x[i] - b.x, dz = z[i] - b.z, gap = Math.max(1, Math.hypot(dx, dz));
                    if (gap < 12) hit[i] = true;
                    else if (gap < 30) {
                        if (gap < 19) hurt[i] = Math.min(hurt[i], t);
                        vx[i] += dx / gap * (30 - gap) * 7;
                        vz[i] += dz / gap * (30 - gap) * 7;
                        vy[i] = 60;
                    }
                }
            }
            int dying = 0, highest = -1;
            for (int i : order) { // in this step's random order, so a tie never favours the first to enter
                if (died[i] < NEVER) continue;
                if (y[i] <= lava) hit[i] = true;
                if (highest < 0 || y[i] + (hit[i] ? 0 : 1000) > y[highest] + (hit[highest] ? 0 : 1000)) highest = i;
                if (hit[i]) dying++;
            }
            if (dying == alive && highest >= 0) { // somebody has to be left: the best placed one scrambles up
                hit[highest] = false;
                dying--;
                y[highest] = Math.max(y[highest], lava + 6);
                vy[highest] = 0;
            }
            if (t >= seconds * 0.93 && alive - dying > 1) { // one last surge takes all but the highest
                for (int i = 0; i < n; i++) if (died[i] == NEVER && i != highest) hit[i] = true;
                hit[highest] = false;
            }
            for (int i = 0; i < n; i++) {
                if (hit[i] && died[i] == NEVER && alive > 1) {
                    died[i] = t;
                    alive--;
                }
            }
            if (alive == 1) { // safe now: back on top of whatever is left
                for (int i = 0; i < n; i++) {
                    if (died[i] == NEVER && y[i] < lava + 4) {
                        y[i] = lava + 4;
                        vy[i] = 0;
                    }
                }
            }

            double mx = 0, mz = 0;
            for (int i = 0; i < n; i++) {
                xs[i][step] = (float) x[i];
                ys[i][step] = (float) y[i];
                zs[i][step] = (float) z[i];
                yaws[i][step] = (float) yaw[i];
                if (died[i] == NEVER) {
                    mx += x[i] / alive;
                    mz += z[i] / alive;
                }
            }
            double thinned = n > 1 ? 1 - (alive - 1.0) / (n - 1) : 0;
            double wanted = 0.9 + 0.55 * thinned * thinned; // closes in as the crowd thins
            zoom += (wanted - zoom) * 0.03;
            cx += (mx * Math.min(1, thinned) - cx) * 0.03;
            cz += (mz * Math.min(1, thinned) - cz) * 0.03;
            camX[step] = (float) cx;
            camZ[step] = (float) cz;
            camZoom[step] = (float) zoom;
        }
        for (int i = 0; i < n; i++) if (died[i] == NEVER) winner = i;
    }

    double at(float[] track, double t) {
        double at = Math.max(0, Math.min(steps - 1.001, t / STEP));
        int k = (int) at;
        return track[k] + (track[k + 1] - track[k]) * (at - k);
    }

    double yaw(int i, double t) {
        int k = (int) Math.max(0, Math.min(steps - 2, t / STEP));
        double a = yaws[i][k], b = yaws[i][k + 1];
        return a + Math.atan2(Math.sin(b - a), Math.cos(b - a)) * Math.max(0, Math.min(1, t / STEP - k));
    }
}
