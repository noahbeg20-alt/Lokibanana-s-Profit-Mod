package me.donutprofit;

import java.util.Random;

/**
 * Players who move like people rather than a formation. The whole round is worked out once, ten steps a
 * second: everyone has their own pace, stops to look about, picks somewhere new to go, jumps, keeps off
 * each other, runs from danger they notice (some notice late) and gets knocked back by blows close by.
 * A new round is always different. No Minecraft code in here.
 */
final class Crowd {
    private static final double STEP = 0.1;
    private static float[][] xs, zs, yaws, ups, legs;
    private static long made;
    private static int steps;

    /**
     * Works the round out, unless this one is already done. deaths[i] is the second player i is caught, or
     * a huge number for the winner. mode: 0 runs about, 1 stays nearly put (rafts), 2 drifts (balloons).
     */
    static void make(long seed, int n, double seconds, double[] deaths, int mode, boolean closing,
                     double minZ, double maxZ,
                     double half, double[][] cover) {
        // a number that changes whenever the round does, cheap enough to check every frame
        long key = seed * 31 + n;
        key = key * 31 + Double.doubleToLongBits(seconds) + mode * 7 + (closing ? 13 : 0) + (long) minZ + (long) half * 101 + cover.length;
        for (int i = 0; i < n; i++) key = key * 31 + (long) (deaths[i] * 10);
        if (key == made && xs != null && xs.length == n) return;
        made = key;
        steps = (int) (seconds / STEP) + 2;
        xs = new float[n][steps];
        zs = new float[n][steps];
        yaws = new float[n][steps];
        ups = new float[n][steps];
        legs = new float[n][steps];
        Random random = new Random(seed * 31 + mode);
        double midZ = (minZ + maxZ) / 2, deep = (maxZ - minZ) / 2;
        double room = Math.max(10, Math.min(34, Math.sqrt(2 * half * 2 * deep / Math.max(1, n)) * 0.8));
        double[] x = new double[n], z = new double[n], vx = new double[n], vz = new double[n], yaw = new double[n];
        double[] tx = new double[n], tz = new double[n], wait = new double[n], air = new double[n], walked = new double[n];
        double[] pace = new double[n], sharp = new double[n], bouncy = new double[n], late = new double[n];
        for (int i = 0; i < n; i++) { // scattered, but not on top of each other
            for (int go = 0; go < 30; go++) {
                x[i] = (random.nextDouble() * 2 - 1) * (half - 4);
                z[i] = midZ + (random.nextDouble() * 2 - 1) * deep;
                boolean clear = true;
                for (int j = 0; j < i; j++) clear &= Math.hypot(x[i] - x[j], z[i] - z[j]) > room;
                for (double[] c : cover) clear &= Math.hypot(x[i] - c[0], z[i] - c[1]) > c[2] + 8;
                if (clear) break;
            }
            tx[i] = x[i];
            tz[i] = z[i];
            yaw[i] = (random.nextDouble() - 0.5) * 2.6;
            wait[i] = random.nextDouble() * 0.9;
            pace[i] = 38 + random.nextDouble() * 34;
            sharp[i] = 3 + random.nextDouble() * 5;
            bouncy[i] = random.nextDouble();
            late[i] = random.nextDouble();
        }
        for (int t = 0; t < steps; t++) {
            double now = t * STEP;
            double close = closing ? 1 - 0.4 * Math.min(1, now / seconds) : 1;
            for (int i = 0; i < n; i++) {
                if (now > deaths[i]) { // out: stays where it happened
                    keep(i, t);
                    continue;
                }
                double wantX = 0, wantZ = 0, hurry = 1;
                wait[i] -= STEP;
                double far = Math.hypot(tx[i] - x[i], tz[i] - z[i]);
                if (wait[i] <= 0 && (far < 6 || random.nextDouble() < 0.02)) {
                    if (random.nextDouble() < 0.4) { // stand a moment and look around
                        wait[i] = 0.2 + random.nextDouble() * 1.1;
                        tx[i] = x[i];
                        tz[i] = z[i];
                    } else if (random.nextDouble() < 0.08 && n > 1) { // go over to somebody
                        int j = random.nextInt(n);
                        tx[i] = x[j] + random.nextDouble() * 20 - 10;
                        tz[i] = z[j] + random.nextDouble() * 20 - 10;
                    } else {
                        double reach = random.nextDouble() < 0.25 ? half * 1.3 : half * 0.55;
                        tx[i] = x[i] + (random.nextDouble() * 2 - 1) * reach;
                        tz[i] = z[i] + (random.nextDouble() * 2 - 1) * reach * 0.6;
                    }
                }
                tx[i] = Math.max(2 - half, Math.min(half - 2, tx[i]));
                tz[i] = Math.max(minZ, Math.min(maxZ, tz[i]));
                far = Math.hypot(tx[i] - x[i], tz[i] - z[i]);
                if (far > 4) {
                    wantX = (tx[i] - x[i]) / far * pace[i];
                    wantZ = (tz[i] - z[i]) / far * pace[i];
                }
                // danger: others about to be hit nearby send people running, each after their own delay
                boolean scared = false;
                for (int v = 0; v < n; v++) {
                    double due = deaths[v] - now;
                    if (v == i || due < 0 || due > 1.5 - late[i] * 1.2) continue;
                    double dx = x[i] - x[v], dz = z[i] - z[v], gap = Math.max(1, Math.hypot(dx, dz));
                    if (gap > 60) continue;
                    wantX += dx / gap * pace[i] * 1.5;
                    wantZ += dz / gap * pace[i] * 1.5;
                    scared = true;
                }
                if (scared) hurry = 1.5;
                double mine = deaths[i] - now;
                if (mine < 0.9) hurry *= Math.max(0, mine - 0.15); // caught: they stumble where the danger lands
                for (int j = 0; j < n; j++) { // keep off each other
                    if (j == i) continue;
                    double dx = x[i] - x[j], dz = z[i] - z[j], gap = Math.hypot(dx, dz);
                    if (gap >= room || gap < 0.001) continue;
                    double push = (room - gap) / room * (now > deaths[j] ? 30 : 70);
                    wantX += dx / gap * push;
                    wantZ += dz / gap * push;
                }
                for (double[] c : cover) { // steer round things in the way
                    double dx = x[i] - c[0], dz = z[i] - c[1], gap = Math.max(0.01, Math.hypot(dx, dz)), near = c[2] + 12;
                    if (gap >= near) continue;
                    double push = (near - gap) / near * 160;
                    wantX += dx / gap * push;
                    wantZ += dz / gap * push;
                }
                double quick = mode == 1 ? 0.08 : mode == 2 ? 0.25 : 1;
                double turn = Math.min(1, sharp[i] * STEP); // no instant changes of direction
                vx[i] += (wantX * hurry * quick - vx[i]) * turn;
                vz[i] += (wantZ * hurry * quick - vz[i]) * turn;
                for (int v = 0; v < n; v++) { // a blow close by knocks them back
                    if (v == i || deaths[v] > now || deaths[v] <= now - STEP) continue;
                    double dx = x[i] - x[v], dz = z[i] - z[v], gap = Math.max(1, Math.hypot(dx, dz));
                    if (gap > 42) continue;
                    vx[i] += dx / gap * (42 - gap) * 2.4 * quick;
                    vz[i] += dz / gap * (42 - gap) * 2.4 * quick;
                    if (air[i] <= 0 && mode == 0) air[i] = 0.45;
                }
                x[i] = Math.max(-half * close, Math.min(half * close, x[i] + vx[i] * STEP));
                z[i] = Math.max(midZ - deep * close, Math.min(midZ + deep * close, z[i] + vz[i] * STEP));
                for (double[] c : cover) { // and never through them
                    double dx = x[i] - c[0], dz = z[i] - c[1], gap = Math.max(0.01, Math.hypot(dx, dz));
                    if (gap >= c[2] + 3) continue;
                    x[i] = c[0] + dx / gap * (c[2] + 3);
                    z[i] = c[1] + dz / gap * (c[2] + 3);
                }
                double speed = Math.hypot(vx[i], vz[i]);
                walked[i] += speed * STEP;
                double face = yaw[i];
                if (speed > 5) face = Math.atan2(vx[i], vz[i]);
                else if (random.nextDouble() < 0.06) face += (random.nextDouble() - 0.5) * 3; // a glance
                double swing = Math.atan2(Math.sin(face - yaw[i]), Math.cos(face - yaw[i]));
                yaw[i] += swing * Math.min(1, 7 * STEP);
                if (air[i] <= 0 && mode == 0 && mine > 0.9
                        && random.nextDouble() < (scared ? 0.08 : speed > 10 ? 0.018 * bouncy[i] : 0.006 * bouncy[i])) {
                    air[i] = 0.5;
                }
                double up = 0;
                if (air[i] > 0) {
                    up = Math.sin(Math.PI * (0.5 - air[i]) / 0.5) * 9;
                    air[i] -= STEP;
                }
                xs[i][t] = (float) x[i];
                zs[i][t] = (float) z[i];
                yaws[i][t] = (float) yaw[i];
                ups[i][t] = (float) Math.max(0, up);
                // legs go with the ground covered, so nobody moonwalks or runs on the spot
                legs[i][t] = (float) (Math.sin(walked[i] * 0.22) * Math.min(1, speed / 36) * 0.9);
            }
        }
    }

    private static void keep(int i, int t) {
        int from = Math.max(0, t - 1);
        xs[i][t] = xs[i][from];
        zs[i][t] = zs[i][from];
        yaws[i][t] = yaws[i][from];
        ups[i][t] = 0;
        legs[i][t] = 0;
    }

    private static double read(float[] track, double seconds) {
        double at = Math.max(0, Math.min(steps - 1.001, seconds / STEP));
        int k = (int) at;
        return track[k] + (track[k + 1] - track[k]) * (at - k);
    }

    static double x(int i, double seconds) {
        return read(xs[i], seconds);
    }

    static double z(int i, double seconds) {
        return read(zs[i], seconds);
    }

    static double up(int i, double seconds) {
        return read(ups[i], seconds);
    }

    static double legs(int i, double seconds) {
        return read(legs[i], seconds);
    }

    static double yaw(int i, double seconds) {
        int k = (int) Math.max(0, Math.min(steps - 2, seconds / STEP));
        double a = yaws[i][k], b = yaws[i][k + 1];
        return a + Math.atan2(Math.sin(b - a), Math.cos(b - a)) * Math.max(0, Math.min(1, seconds / STEP - k));
    }
}
