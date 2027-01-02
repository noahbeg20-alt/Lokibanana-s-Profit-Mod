package me.donutprofit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static me.donutprofit.Arena.*;

/** Draws a round of Lava from above: a volcanic island, the rising lake and everyone trying to stay out of it. */
final class Lava {
    private record Thing(double depth, Runnable draw) {}

    private static final double SIZE = 0.8;

    static void draw() {
        LavaSim sim = LavaSim.get(seed, n, Games.seconds());
        double t = p * sim.seconds, lava = sim.at(sim.level, t);
        if (done <= 0) winner = sim.winner;
        for (int i = 0; i < n; i++) hurtAt[i] = sim.hurt[i] / sim.seconds; // only a rock that caught them

        s = new Scene3D(g, x + w / 2.0, y + h * 0.54);
        s.game = true;
        double turn = Math.sin(t * 0.09 + (seed & 7)) * 0.38;
        double over = ease(done);
        double zoom = lerp(sim.at(sim.camZoom, t) / Math.pow(Arena.wider(sim.n), 0.4), 2.1, over) * viewZoom;
        double lx = lerp(sim.at(sim.camX, t), sim.at(sim.xs[winner], t), over);
        double lz = lerp(sim.at(sim.camZ, t), sim.at(sim.zs[winner], t), over);
        double ly = lerp(Math.max(16, lava * 0.75 + 8), sim.at(sim.ys[winner], t) + 12, over);
        s.camera(turn, 0.78, zoom, lx, ly, lz);
        double sin = Math.sin(turn), cos = Math.cos(turn);

        // the lake: seen from above it fills the picture, with brighter patches drifting on it
        double sea = Math.max(-16, lava);
        g.fillGradient(x, y, x + w, y + h, 0xFF8E2408, 0xFFE0540E);
        for (int i = 0; i < 22; i++) {
            double a = luck(i, 30) * TAU, far = (i % 4 == 0 ? 20 : 170) + luck(i, 31) * 130;
            double px = Math.cos(a) * far + Math.sin(now / 1500.0 + i) * 8, pz = Math.sin(a) * far;
            double r = 6 + luck(i, 32) * 11;
            s.discNow(px, sea + 0.3, pz, r, 0x50FF8A14);
            s.discNow(px, sea + 0.5, pz, r * (0.35 + 0.15 * Math.sin(now / 400.0 + i * 2)), 0x90FFC83A);
        }

        List<Thing> things = new ArrayList<>();
        for (int i = 0; i < LavaSim.SIDE; i++) {
            for (int j = 0; j < LavaSim.SIDE; j++) {
                int high = sim.height[i][j];
                double gives = sim.falls[i][j], cx = LavaSim.centre(i), cz = LavaSim.centre(j);
                if (high < 0 || t > gives + 0.7) continue;
                double sink = t > gives ? (t - gives) * 90 : 0, top = high - sink;
                if (top <= sea) continue;
                int ci = i, cj = j;
                double deep = (cx - lx) * sin + (cz - lz) * cos;
                things.add(new Thing(deep, () -> tile(sim, ci, cj, cx, cz, top, sea, lava, t, gives)));
            }
        }
        for (LavaSim.Bomb b : sim.bombs) {
            double left = b.lands() - t;
            if (left > b.warn() || left < -0.5) continue;
            double floor = Math.max(sea, sim.ground(b.x(), b.z(), t));
            double deep = depth(sim, b.x(), b.z(), lx, lz, sin, cos) + 0.2;
            things.add(new Thing(deep, () -> rock(b, left, floor)));
        }
        int alive = 0;
        for (int i = 0; i < n; i++) {
            double gone = t - sim.died[i];
            if (gone < 0) alive++;
            if (gone > 1.1) {
                // already out: nothing left to draw, but count them if the view skipped past it
                splat(i, sim.at(sim.xs[i], sim.died[i]), sim.at(sim.ys[i], sim.died[i]), sim.at(sim.zs[i], sim.died[i]));
                continue;
            }
            double when = gone < 0 ? t : sim.died[i];
            double px = sim.at(sim.xs[i], when), py = sim.at(sim.ys[i], when), pz = sim.at(sim.zs[i], when);
            double yaw = sim.yaw(i, when), walk = gone < 0 ? sim.at(sim.legs[i], t) : 0;
            double deep = Math.max((px - lx) * sin + (pz - lz) * cos, depth(sim, px, pz, lx, lz, sin, cos) + 0.5);
            int who = i;
            things.add(new Thing(deep, () -> person(who, px, py, pz, yaw, walk, gone)));
        }
        things.sort(Comparator.comparingDouble(Thing::depth));
        for (Thing thing : things) {
            thing.draw.run();
            s.flush(); // one thing at a time, far to near, so nothing shows through a ledge
        }

        for (int i = 0; i < 40; i++) { // embers
            double q = (now / (2800.0 + luck(i, 70) * 2600) + luck(i, 71)) % 1;
            int ex = x + (int) (luck(i, 72) * w + Math.sin(now / 500.0 + i) * 7), ey = y + h - (int) (q * h);
            g.fill(ex, ey, ex + 1, ey + 1, (int) (220 * (1 - q)) << 24 | 0xFFA030);
        }
        if (p > 0.04 && p < 1) Games.once("pop" + (int) (p * 24), "block.lava.pop", 0.7F + (float) p * 0.5F, 0.8F);
        Games.click(alive);
    }

    /** Where the tile under a spot sorts, so that whatever stands on it is drawn after it. */
    private static double depth(LavaSim sim, double px, double pz, double lx, double lz, double sin, double cos) {
        double cx = Math.round(px / LavaSim.TILE) * LavaSim.TILE, cz = Math.round(pz / LavaSim.TILE) * LavaSim.TILE;
        return (cx - lx) * sin + (cz - lz) * cos;
    }

    private static void tile(LavaSim sim, int i, int j, double cx, double cz, double top, double sea, double lava,
                             double t, double gives) {
        double half = LavaSim.TILE / 2;
        int high = sim.height[i][j];
        int color = high >= 60 ? 0xFF77747C : high >= 42 ? 0xFF64606A : high >= 30 ? 0xFF54505A
                : high >= 20 ? 0xFF47434C : 0xFF3A3640; // cold basalt, paler the higher it is
        if ((i + j) % 2 == 0) color = mix(color, 0xFF000000, 0.08);
        boolean cracking = gives < LavaSim.NEVER && t > gives - 1.6;
        if (cracking) Games.once("crack" + (int) (gives * 10), "block.stone.break", 0.6F, 0.8F);
        if (t > gives) Games.once("drop" + (int) (gives * 10), "block.gravel.break", 0.5F, 1F);
        if (cracking && (int) (t * 6) % 2 == 0) color = mix(color, 0xFFFF3010, 0.5);
        if (top - sea < 40) { // a glowing line where the lava laps the rock
            s.blockNow(new Scene3D.Pose(), cx - half - 0.5, sea, cz - half - 0.5, cx + half + 0.5, sea + 1.2,
                    cz + half + 0.5, 0xB0FFB428);
        }
        s.blockNow(new Scene3D.Pose(), cx - half, sea - 1, cz - half, cx + half, top, cz + half, color);
        if (high - lava < 8) { // heating: a glow laid over the rock, so it still looks like rock
            int glow = (int) (130 * (1 - Math.max(0, high - lava) / 8));
            s.blockNow(new Scene3D.Pose(), cx - half + 1, top, cz - half + 1, cx + half - 1, top + 0.3, cz + half - 1,
                    glow << 24 | 0xFF5A10);
        }
        if (cracking) {
            s.blockNow(new Scene3D.Pose(), cx - half + 1, top, cz - 1, cx + half - 1, top + 0.4, cz + 0.5, 0xFF1A0E0E);
            s.blockNow(new Scene3D.Pose(), cx - 2, top, cz - half + 1, cx - 0.5, top + 0.4, cz + half - 1, 0xFF1A0E0E);
        }
        if (high >= 66) s.discNow(cx, top + 0.4, cz, 6, 0xB0FF7A18); // the vent the rocks come from
        Scene3D.Pose here = new Scene3D.Pose().move(cx, top, cz);
        switch (sim.decor[i][j]) {
            case 1 -> { // a burnt tree
                s.block(here, -2, 0, -2, 2, 24, 2, 0xFF2A1E1A);
                s.block(here, -9, 16, -1, -2, 18, 1, 0xFF2A1E1A);
                s.block(here, 2, 20, -1, 8, 22, 1, 0xFF2A1E1A);
                s.block(here, -9, 18, -1, -7, 25, 1, 0xFF2A1E1A);
            }
            case 2 -> { // a boulder
                s.block(here, -7, 0, -6, 7, 9, 6, 0xFF4A4448);
                s.block(here, -4, 9, -4, 3, 14, 3, 0xFF5A5458);
            }
            case 3 -> { // what is left of a stone house
                s.block(here, -8, 0, -7, -4, 17, 7, 0xFF6E6660);
                s.block(here, -4, 0, -7, 8, 9, -3, 0xFF625A56);
                s.block(here, 4, 9, -7, 8, 14, -3, 0xFF625A56);
            }
            case 4 -> { // supply crates
                s.block(here, -6, 0, -5, 3, 9, 4, 0xFF8A6234);
                s.block(here, 1, 0, 0, 7, 6, 6, 0xFF75522C);
                s.block(here, -4, 9, -3, 1, 14, 2, 0xFF9C7440);
            }
            default -> {}
        }
    }

    private static void rock(LavaSim.Bomb b, double left, double floor) {
        if (left > 0) {
            if (left < 0.7) Games.once("fall" + (int) (b.lands() * 10), "entity.blaze.shoot", 0.6F, 0.35F); // the warning ring closes on the spot as the rock comes down
            double near = 1 - left / b.warn();
            s.discNow(b.x(), floor + 0.8, b.z(), 14, 0x50FF2010);
            s.discNow(b.x(), floor + 1, b.z(), 3 + 11 * near, 0x90FF3018);
            if (left < 0.7) {
                double up = floor + left * 190, size = 9;
                s.box(b.x() + left * 30, up, b.z() - left * 20, size, size, size, 0xFF3A2420);
                s.box(b.x() + left * 36, up + 9, b.z() - left * 24, 6, 6, 6, 0xC0FF7A14);
                s.box(b.x() + left * 42, up + 17, b.z() - left * 28, 4, 4, 4, 0x90FFC030);
            }
        } else {
            double q = -left / 0.5;
            Games.once("boom" + (int) (b.lands() * 10), "entity.generic.explode", 1.3F, 0.35F);
            s.discNow(b.x(), floor + 1, b.z(), 8 + q * 24, (int) (150 * (1 - q)) << 24 | 0xFFB040);
            for (int k = 0; k < 10; k++) {
                double a = k * TAU / 10, far = 4 + q * 24, size = 5 * (1 - q) + 1;
                s.box(b.x() + Math.cos(a) * far, floor + 4 + Math.sin(q * Math.PI) * (8 + k % 3 * 5),
                        b.z() + Math.sin(a) * far, size, size, size, k % 2 == 0 ? 0xFFFF6A10 : 0xFF3A2A26);
            }
        }
    }

    private static void person(int i, double px, double py, double pz, double yaw, double walk, double gone) {
        if (gone < 0) {
            s.discNow(px, py + 0.4, pz, 6, 0x60000000);
            if (done > 0 && i == winner) stand(i, px, py, pz, yaw, SIZE, 0);
            else figure(i, at(px, py, pz, yaw, SIZE), walk, 0);
            tag(i, px, py + 39 * PEOPLE * SIZE, pz, false);
            return;
        }
        splat(i, px, py, pz);
        Games.once("sizzle" + i, "block.lava.extinguish", 0.8F, 0.7F);
        s.named = false; // they go up in flames, then under
        double fly = py + Math.sin(Math.min(1, gone / 0.8) * Math.PI) * 30 - Math.max(0, gone - 0.8) * 60;
        figure(i, at(px, fly, pz, yaw + gone * 9, SIZE), Math.sin(now / 60.0), 2.6);
        for (int k = 0; k < 6; k++) {
            double a = k * TAU / 6 + gone * 3, far = 4 + gone * 14, size = 5 * Math.max(0, 1 - gone) + 1;
            s.box(px + Math.cos(a) * far, py + 6 + gone * (18 + k * 4), pz + Math.sin(a) * far, size, size, size,
                    k % 2 == 0 ? 0xFFFFC21E : 0xFFFF5A00);
        }
        s.flush();
        s.named = true;
    }

    private static int mix(int a, int b, double f) {
        int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * f);
        int gr = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * f);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * f);
        return 0xFF000000 | r << 16 | gr << 8 | bl;
    }
}
