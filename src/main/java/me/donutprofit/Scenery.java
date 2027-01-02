package me.donutprofit;

import java.util.function.DoubleFunction;

/**
 * The world each survival game is played in. Players stay inside x -170..170 and z -82..82, so every
 * place covers at least that. Flat things are drawn straight away; things that stand up are sorted with
 * the players, so keep those behind or beside the play area.
 */
final class Scenery {
    private static final double TAU = Math.PI * 2;
    private static Scene3D s;
    private static long now;

    private static boolean wet; // a water map: the ship or the dock stays sitting in it

    static void draw(Scene3D scene, int game, double close, long time) {
        wet = false;
        s = scene;
        now = time;
        if (game >= Extra.FIRST) {
            Extra.map(scene, game, time);
            return;
        }
        switch (game) {
            case 4 -> boxing();
            case 10 -> pirateShip();
            case 11 -> volcanoIsland();
            case 12 -> spikeCanyon();
            case 13 -> stormCastle();
            case 14 -> mountainTemple(close);
            case 16 -> lagoon();
            case 17 -> farm();
            case 18 -> skyscraper();
            case 19 -> westernTown();
            case 20 -> frozenLake();
            default -> spaceStation();
        }
    }

    // ---------------------------------------------------------------- the world around each map

    private static final int STANDS = 0, ISLES = 1, CRAGS = 2, PINES = 3, TREES = 4, CITY = 5, MESA = 6,
            TOWERS = 7, SPACE = 8, DEAD = 9, ICE = 10, CANDY = 11;
    // one for each game from 24 on
    private static final int[] EXTRA_WORLDS = {MESA, STANDS, TREES, CITY, CRAGS, STANDS, CITY, TREES, ICE, TOWERS,
            STANDS, CITY, CANDY, DEAD, ISLES, MESA, SPACE, TREES, TOWERS, TREES, DEAD, TREES, CRAGS, STANDS,
            PINES, CITY};

    private static int world(int game) {
        if (game >= Extra.FIRST) return EXTRA_WORLDS[Math.min(EXTRA_WORLDS.length - 1, game - Extra.FIRST)];
        return switch (game) {
            case 4 -> STANDS;
            case 10, 16 -> ISLES;
            case 11, 12 -> CRAGS;
            case 13 -> TOWERS;
            case 14 -> PINES;
            case 17 -> TREES;
            case 18 -> CITY;
            case 19 -> MESA;
            case 20 -> ICE;
            default -> SPACE;
        };
    }

    /**
     * Makes each place much bigger: land stretching away behind the stage, things standing all over it,
     * and stands full of people who get louder as the game goes on. Drawn before the stage itself.
     */
    static void world(Scene3D scene, int game, long time, double excitement) {
        s = scene;
        now = time;
        int kind = world(game);
        int[] ground = {0xFF1C1630, 0xFF14507A, 0xFF2E1A1A, 0xFF3A5A44, 0xFF2E5A2A, 0xFF20222E, 0xFF9A6438,
                0xFF2A2630, 0xFF3C3A50, 0xFF1C2420, 0xFFB8CCE4, 0xFFE8A0C0};
        if (kind == STANDS || kind == PINES || kind == TREES || kind == CITY) {
            lawn(-0.8);
        } else if (ground[kind] != 0) { // one level floor to the edges of the view, darker far off
            for (int band = 0; band < 3; band++) {
                slab(-700, -420 + band * 100, 700, -318 + band * 100, -0.8, tone(ground[kind], 0.7 + band * 0.15));
            }
            slab(-700, -120, 700, 460, -0.8, ground[kind]);
            for (int i = 0; i < 46; i++) {
                double px = -560 + ((i * 0.6180339) % 1) * 1120, pz = -370 + ((i * 0.7548776) % 1) * 520;
                Scene3D.Pose p = new Scene3D.Pose().move(px, -31.9, pz).turnY(i * 0.9);
                s.blockNow(p.move(0, 31.2, 0), -18 - i % 23, 0, -7 - i % 9, 18 + i % 23, 0.05, 7 + i % 9,
                        i % 3 == 0 ? 0x2A000000 : i % 3 == 1 ? 0x16FFFFFF : 0x18000000);
            }
        }
        for (int i = 0; i < 30; i++) { // two rows behind, and some down each side
            double roll = (i * 0.6180339) % 1, roll2 = (i * 0.7548776) % 1;
            double px, pz;
            if (i < 20) {
                px = -430 + (i % 10) * 95 + roll * 46 + (i / 10) * 40;
                pz = i < 10 ? -275 - roll2 * 60 : -165 - roll2 * 40;
            } else {
                px = (i % 2 == 0 ? -1 : 1) * (285 + roll * 70);
                pz = -110 + (i - 20) / 2 * 52;
            }
            prop(kind, i, px, pz, 0.75 + roll2 * 0.55);
        }
        if (kind != SPACE && kind != ISLES) stadium(excitement, -1);
        if (kind == SPACE) {
            s.ball(-230, 120, -330, 46, 0xFF3A6CD8);
            s.ball(250, 60, -300, 24, 0xFFD07A48);
        } else if (game % 3 == 0) {
            for (int side = -1; side <= 1; side += 2) { // hot air balloons drifting by
                double px = side * 250 + Math.sin(now / 2600.0 + side) * 40, py = 105 + Math.sin(now / 900.0 + side) * 6;
                s.ball(px, py, -250, 22, side < 0 ? 0xFFE8484E : 0xFFF2B230);
                s.box(px, py - 32, -250, 10, 9, 10, 0xFF6A4020);
            }
        }
    }

    static boolean space(int game) {
        return game == 6 || game == 21 || game >= Extra.FIRST && game < ArenaTricks.BOSS && world(game) == SPACE;
    }

    private static final int[] CROWD = {0xFF8E4A48, 0xFF45618C, 0xFF4E7A5C, 0xFFA88A4C, 0xFF6C5A86, 0xFF93607A,
            0xFF4C7C86, 0xFFB8B4AC, 0xFFA0663C, 0xFF34363E};
    private static final int[] ROOFS = {0xFF44526E, 0xFF7C4440, 0xFF486254, 0xFF8A7444};

    private static void now(double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        s.blockNow(new Scene3D.Pose(), x0, y0, z0, x1, y1, z1, color);
    }

    /** The horse race's look for every game: roofed stands packed with people behind a white rail fence. */
    private static void stadium(double excitement, double ground) {
        for (int stand = 0; stand < 4; stand++) {
            double sx = -374 + stand * 190;
            int roof = ROOFS[stand];
            for (int row = 3; row >= 0; row--) {
                double z = -126 - row * 13, top = 9 + row * 10;
                now(sx, ground, z - 13, sx + 168, top, z, row % 2 == 0 ? 0xFFB9BCC6 : 0xFFA4A8B4);
                for (int k = 0; k < 13; k++) {
                    int who = stand * 101 + k * 5 + row * 3;
                    double hop = Math.max(0, Math.sin(now / (210.0 - excitement * 110) + who)) * (1.6 + excitement * 5);
                    double cx = sx + 7 + k * 12.6 + row % 2 * 4;
                    now(cx - 3, top + hop, z - 7, cx + 3, top + 8 + hop, z - 4, CROWD[who % CROWD.length]);
                    now(cx - 2.2, top + 8 + hop, z - 7, cx + 2.2, top + 13 + hop, z - 4,
                            who % 3 == 0 ? 0xFF9A6844 : 0xFFE8B890);
                }
            }
            for (int end = 0; end <= 1; end++) {
                now(sx + 3 + end * 160, ground, -180, sx + 6 + end * 160, 76, -177, 0xFFE8EAF0);
            }
            now(sx - 4, 72, -184, sx + 172, 77, -148, roof);
            now(sx - 4, 69, -150, sx + 172, 72, -148, 0xFFF4F4F4);
        }
        for (double px = -364; px <= 364; px += 26) {
            now(px - 1.3, ground, -117, px + 1.3, 14, -114.4, 0xFFF6F7FA);
            if (px < 364) {
                now(px, 11, -116.4, px + 26, 13, -115, 0xFFFFFFFF);
                now(px, 5.5, -116.4, px + 26, 7.5, -115, 0xFFE6E8EE);
            }
        }
    }

    /** Mown stripes of grass to the edges of the view. */
    private static void lawn(double top) {
        for (int band = -18; band < 18; band++) {
            slab(band * 40, -420, band * 40 + 40, 460, top, band % 2 == 0 ? 0xFF5C8A3A : 0xFF568234);
        }
    }

    private static void prop(int kind, int i, double px, double pz, double size) {
        double y = 0;
        switch (kind) {
            case ISLES -> {
                s.box(px, y + 5, pz, 46 * size, 10, 30, 0xFFE8CC8A);
                s.box(px, y + 18 * size, pz, 6, 30 * size, 6, 0xFF8A5A2E);
                s.box(px, y + 34 * size, pz, 32 * size, 5, 14, 0xFF2E9A48);
                s.box(px, y + 37 * size, pz, 14 * size, 5, 28 * size, 0xFF3CB45A);
            }
            case CRAGS, ICE -> {
                int low = kind == ICE ? 0xFF7C9CC8 : 0xFF3E282C, high = kind == ICE ? 0xFFF4FAFF : 0xFF6A4448;
                mountain(px, y, pz, 58 * size, 82 * size, low, high, i);
                boulder(px - 30 * size, y, pz + 20, 13 * size, low, i + 3);
                if (kind == CRAGS && i % 8 == 0) { // smoke off the tops
                    for (int k = 0; k < 3; k++) {
                        double q = (now / 2600.0 + k / 3.0 + i * 0.13) % 1, big = 8 + q * 14;
                        s.box(px + q * 30, y + 84 * size + q * 60, pz, big, big, big,
                                (int) ((1 - q) * 110) << 24 | 0x9A8890);
                    }
                }
            }
            case PINES -> {
                s.box(px, y + 10, pz, 5, 20, 5, 0xFF4A3020);
                for (int tier = 0; tier < 8; tier++) {
                    double wide = (36 - tier * 4.2) * size, at = y + 16 + tier * 6.6 * size;
                    Scene3D.Pose p = new Scene3D.Pose().move(px, at, pz).turnY(i + tier * 0.8);
                    s.block(p, -wide / 2, 0, -wide / 2, wide / 2, 3.5 * size, wide / 2,
                            tier % 2 == 0 ? 0xFF1C4A32 : 0xFF265C3C);
                }
            }
            case TREES -> {
                double sway = Math.sin(now / 900.0 + i) * 2;
                s.box(px, y + 9 * size, pz, 8 * size, 18 * size, 8 * size, 0xFF5A3A20);
                s.box(px, y + 25 * size, pz, 5.5 * size, 16 * size, 5.5 * size, 0xFF6A4626);
                s.block(new Scene3D.Pose().move(px, y + 24 * size, pz).turnZ(0.7), -2, 0, -2, 2, 18 * size, 2, 0xFF5A3A20);
                s.foliage(px - 13 * size + sway, y + 38 * size, pz, 15 * size, 0xFF2C6A30);
                s.foliage(px + 13 * size + sway, y + 40 * size, pz + 2, 14 * size, 0xFF357834);
                s.foliage(px + sway * 1.4, y + 52 * size, pz + 4, 18 * size, 0xFF44883A);
                boulder(px + 24, y, pz + 16, 6 * size, 0xFF6A6C68, i);
            }
            case CITY -> {
                double tall = (45 + (i * 53 % 60)) * size, wide = 30 + i * 7 % 22;
                s.box(px, y + tall / 2, pz, wide, tall, 24, i % 2 == 0 ? 0xFF2A2E48 : 0xFF363252);
                s.box(px, y + 5, pz + 1, wide + 5, 10, 26, 0xFF50546A); // stone ground floor
                s.box(px, y + tall + 1.5, pz + 1, wide + 4, 3, 26, 0xFF5A5E78); // roof ledge
                s.box(px - wide * 0.24, y + tall + 7, pz, 9, 8, 9, 0xFF6A6E80); // plant on the roof
                for (double at = 10; at < tall - 6; at += 13) {
                    for (int k = -1; k <= 1; k++) {
                        if ((i + k + (int) at + (int) (now / 1700)) % 4 == 0) continue;
                        s.box(px + k * wide * 0.28, y + at, pz + 13, 5, 6, 1, 0xFFFFE08A);
                    }
                }
                s.box(px, y + tall + 7, pz, 2, 14, 2, 0xFF8890A8);
                if (now / 600 % 2 == i % 2) s.box(px, y + tall + 15, pz, 5, 5, 5, 0xFFFF3040);
            }
            case MESA -> {
                int[] layer = {0xFF8E4630, 0xFFB0603A, 0xFF9C5034, 0xFFC87848, 0xFFA85A38, 0xFFE09858};
                for (int k = 0; k < 6; k++) { // bands of rock, each a little skewed
                    double wide = (70 - k * 5 + (i * 7 + k * 13) % 9) * size;
                    Scene3D.Pose p = new Scene3D.Pose().move(px, y + k * 9 * size, pz).turnY((i + k * 5) % 7 * 0.05 - 0.15);
                    s.block(p, -wide / 2, 0, -18, wide / 2, 9 * size, 18, layer[k]);
                }
                boulder(px - 42 * size, y, pz + 24, 10 * size, 0xFFA0603C, i);
                if (i % 3 == 0) { // a cactus
                    s.box(px + 45, y + 18, pz + 24, 7, 36, 7, 0xFF3A8A4A);
                    s.box(px + 52, y + 24, pz + 24, 11, 6, 6, 0xFF3A8A4A);
                    s.box(px + 57, y + 31, pz + 24, 6, 16, 6, 0xFF3A8A4A);
                }
            }
            case TOWERS -> {
                s.box(px, y + 32 * size, pz, 28, 64 * size, 24, 0xFF6A6478);
                for (int k = -1; k <= 1; k++) s.box(px + k * 11, y + 68 * size, pz, 7, 9, 24, 0xFF7C768A);
                s.box(px, y + 45 * size, pz + 13, 6, 11, 1, 0xFFFFB030);
                s.box(px, y + 80 * size + Math.sin(now / 90.0 + i) * 2, pz, 7, 10, 7, 0xFFFF8A20);
            }
            case DEAD -> {
                s.box(px, y + 25 * size, pz, 7, 50 * size, 7, 0xFF3A3040);
                s.box(px - 11, y + 36 * size, pz, 20, 4, 4, 0xFF3A3040);
                s.box(px + 10, y + 45 * size, pz, 17, 4, 4, 0xFF3A3040);
                s.box(px + 30, y + 9, pz + 14, 14, 18, 5, 0xFF6C6A7C);
                if (i % 3 == 0) {
                    double glow = y + 20 + Math.sin(now / 500.0 + i) * 8;
                    s.box(px - 26, glow, pz + 10, 4, 4, 4, 0xFF90FFC0);
                }
            }
            case CANDY -> {
                s.box(px, y + 20 * size, pz, 5, 40 * size, 5, 0xFFFFFFFF);
                int sweet = i % 3 == 0 ? 0xFFFF5A9A : i % 3 == 1 ? 0xFF5AD0F0 : 0xFFFFD040; // a square lollipop
                s.box(px, y + 48 * size, pz, 34 * size, 24 * size, 8, sweet);
                s.box(px, y + 48 * size, pz + 1, 24 * size, 34 * size, 8, sweet);
                s.box(px, y + 48 * size, pz + 6, 14 * size, 14 * size, 2, 0xFFFFFFFF);
            }
            case SPACE -> {
                double float_ = Math.sin(now / 1100.0 + i) * 7;
                s.box(px, y + 45 + i * 17 % 70 + float_, pz, 26 * size, 14 * size, 18, 0xFF5A5C72);
                s.box(px, y + 54 + i * 17 % 70 + float_, pz, 14 * size, 6, 12, 0xFF80849A);
            }
            default -> { // floodlights round a stadium
                s.box(px, y + 35 * size, pz, 6, 70 * size, 6, 0xFF555A68);
                s.box(px, y + 72 * size, pz, 28, 13, 8, 0xFFFFF4C0);
            }
        }
    }

    /** More of the place, far behind the show games and the boss fights. Call before the game's flush. */
    static void around(Scene3D scene, int game, long time) {
        s = scene;
        now = time;
        int under = switch (game) {
            case 0 -> 0xFF3A2C58;
            case 1 -> 0xFF34343E;
            case 5 -> 0xFF241C3C;
            case 8 -> 0xFF3A2450;
            case 9 -> 0xFF2A2448;
            default -> 0;
        };
        boolean boss = game == 50 || game == 52; // the third boss stands over lava
        if (under != 0 || boss) lawn(-14);
        stadium(0, under != 0 || boss ? -14 : -1);
        switch (game) {
            case 0 -> { // a funfair: a big wheel and striped tents
                for (int side = -1; side <= 1; side += 2) {
                    double cx = side * 178, cy = 62, turn = time / 2600.0 * side;
                    for (int i = 0; i < 12; i++) {
                        double a = turn + i * TAU / 12;
                        for (int k = 1; k <= 3; k++) {
                            s.box(cx + Math.cos(a) * k * 18, cy + Math.sin(a) * k * 18, -262, 4, 4, 4, 0xFFC8CCE0);
                        }
                        s.box(cx + Math.cos(a) * 60, cy + Math.sin(a) * 60, -256, 14, 12, 8,
                                Arena.COLORS[i % Arena.COLORS.length]);
                    }
                    s.box(cx, 20, -268, 8, 100, 8, 0xFF8890A8);
                    for (int tier = 0; tier < 4; tier++) {
                        s.box(side * 150, tier * 11 - 8, -215, 70 - tier * 17, 11, 40,
                                tier % 2 == 0 ? 0xFFE8384F : 0xFFF8F4EC);
                    }
                }
            }
            case 1 -> { // a factory: turning cogs and smoking chimneys
                for (int i = 0; i < 6; i++) {
                    double px = -300 + i * 120, tall = 60 + i % 3 * 22;
                    s.box(px, tall / 2 - 10, -250, 30, tall, 26, i % 2 == 0 ? 0xFF4A4E60 : 0xFF5A4A48);
                    s.box(px, tall - 6, -250, 36, 7, 30, 0xFFFFB020);
                    for (int k = 0; k < 4; k++) {
                        double q = (time / 2000.0 + k * 0.25 + i * 0.17) % 1, big = 9 + q * 18;
                        s.box(px + q * 30, tall + q * 55, -250, big, big, big, (int) ((1 - q) * 130) << 24 | 0x9A9AA8);
                    }
                    for (int k = 0; k < 8; k++) {
                        double a = time / 900.0 * (i % 2 == 0 ? 1 : -1) + k * TAU / 8;
                        s.box(px + 60 + Math.cos(a) * 24, 18 + Math.sin(a) * 24, -225, 10, 10, 8, 0xFF9AA0B4);
                    }
                }
            }
            case 7 -> { // rock spires and lava falls ringing the crater
                for (int i = 0; i < 12; i++) {
                    double px = -330 + i * 60, tall = 50 + i * 37 % 50;
                    s.box(px, tall / 2 - 75, -430 - i % 2 * 35, 40, tall, 30, i % 2 == 0 ? 0xFF2E1A1C : 0xFF3C2224);
                    if (i % 3 == 1) {
                        for (int k = 0; k < 6; k++) {
                            double q = (time / 900.0 + k / 6.0) % 1;
                            s.box(px, tall - 77 - q * tall, -412, 9, 12, 3, k % 2 == 0 ? 0xFFFF7A18 : 0xFFFFC040);
                        }
                    }
                }
            }
            case 8, 9 -> { // two rows of people watching from the back
                for (int row = 0; row < 2; row++) {
                    double z = -250 - row * 24, floor = -34 + row * 12;
                    for (int i = 0; i < 6; i++) { // the step this row sits on
                        s.box(-200 + i * 80, floor - 14, z, 80, 16, 20, row == 0 ? 0xFF2C2440 : 0xFF382C50);
                    }
                    for (int i = 0; i < 34; i++) {
                        double px = -231 + i * 14 + row * 7;
                        double jump = Math.max(0, Math.sin(time / 150.0 + i * 1.7 + row * 2.1)) * 4;
                        s.box(px, floor + jump, z, 7, 9, 5, Arena.COLORS[(i * 3 + row * 5) % Arena.COLORS.length]);
                        s.box(px, floor + 7.5 + jump, z, 5, 5, 5, 0xFFE0AC80);
                    }
                }
            }
            case 50, 51, 52 -> { // an outer ring of towers with fires on top
                int stone = game == 50 ? 0xFF4A4460 : game == 51 ? 0xFF3A2422 : 0xFF342C48;
                int flame = game == 50 ? 0xFFFFC030 : game == 51 ? 0xFFFF6A18 : 0xFFB45CFF;
                for (int i = 0; i < 9; i++) {
                    double px = -320 + i * 80, tall = 70 + i % 3 * 26;
                    s.box(px, tall / 2 - 20, -210 - i % 2 * 30, 30, tall, 26, stone);
                    s.box(px, tall - 16, -210 - i % 2 * 30, 38, 8, 32, stone);
                    s.box(px, tall - 2 + Math.sin(time / 90.0 + i) * 3, -210 - i % 2 * 30, 12, 18, 12, flame);
                }
            }
            default -> {
            }
        }
    }

    /** A peak built of tilted, turned layers, so no two edges line up; the top ones are the high colour. */
    private static void mountain(double px, double y, double pz, double wide, double tall, int low, int high, int salt) {
        int layers = 7;
        for (int k = 0; k < layers; k++) {
            double f = (double) k / layers, half = wide / 2 * (1 - f * 0.9);
            double lean = Math.sin(salt * 3.7 + k * 2.1) * wide * 0.07;
            Scene3D.Pose p = new Scene3D.Pose().move(px + lean, y + tall * f, pz)
                    .turnY(salt * 1.3 + k * 0.7).turnZ(Math.sin(salt + k * 1.9) * 0.07);
            s.block(p, -half, -2, -half * 0.7, half, tall / layers + 1, half * 0.7,
                    k >= layers - 3 ? high : k % 2 == 0 ? low : tone(low, 1.18));
        }
    }

    private static void boulder(double px, double y, double pz, double big, int color, int salt) {
        Scene3D.Pose p = new Scene3D.Pose().move(px, y + big * 0.4, pz).turnY(salt * 1.7).turnZ(0.25);
        s.block(p, -big, -big * 0.6, -big * 0.7, big, big * 0.6, big * 0.7, color);
        Scene3D.Pose q = new Scene3D.Pose().move(px + big * 0.7, y + big * 0.3, pz + big * 0.5).turnY(salt * 0.9).turnX(0.3);
        s.block(q, -big * 0.55, -big * 0.4, -big * 0.5, big * 0.55, big * 0.4, big * 0.5, tone(color, 0.85));
    }

    /** Things lying on a floor: patches of wear, pebbles, and blades of grass if it is green. */
    private static void litter(double z0, double z1, DoubleFunction<double[]> span, double top, int color) {
        int red = color >> 16 & 255, green = color >> 8 & 255, blue = color & 255;
        boolean grass = green > red * 1.15 && green > blue * 1.15;
        boolean water = blue > red * 1.4 && blue > green * 1.05;
        if (water || color >>> 24 != 255) return;
        double area = z1 - z0;
        for (int i = 0; i < 50; i++) {
            double z = z0 + ((i * 0.7548776 + 0.13) % 1) * area;
            double[] at = span.apply(z);
            double x = at[0] + 4 + ((i * 0.6180339 + 0.31) % 1) * Math.max(0, at[1] - at[0] - 8);
            if (i < 6) { // patches, turned every which way
                Scene3D.Pose p = new Scene3D.Pose().move(x, top + 0.06, z).turnY(i * 1.1);
                s.blockNow(p, -5 - i % 7, 0, -2 - i % 4, 5 + i % 7, 0.04, 2 + i % 4,
                        i % 2 == 0 ? 0x26000000 : 0x18FFFFFF);
            } else if (grass) {
                slab(x - 0.6, z - 0.6, x + 0.6, z + 0.6, top + 2 + i % 3, tone(color, i % 2 == 0 ? 1.35 : 0.8));
                solid(x - 0.5, top, z - 0.5, x + 0.5, top + 2 + i % 3, z + 0.5, tone(color, 0.9));
            } else if (i < 36) {
                solid(x - 1.2, top, z - 1, x + 1.2, top + 0.9, z + 1, tone(color, i % 2 == 0 ? 1.25 : 0.65));
            }
        }
    }

    // ---------------------------------------------------------------- what the ground is made of

    private static int tone(int color, double light) {
        int r = (int) Math.min(255, (color >> 16 & 255) * light), gr = (int) Math.min(255, (color >> 8 & 255) * light);
        int b = (int) Math.min(255, (color & 255) * light);
        return color & 0xFF000000 | r << 16 | gr << 8 | b;
    }

    /** Mottled patches, then whatever suits the colour: grass blades, sand ripples, boards or cracks. */
    private static void texture(double z0, double z1, DoubleFunction<double[]> span, double top, int color) {
        int r = color >> 16 & 255, gr = color >> 8 & 255, b = color & 255;
        double big = Math.min(1, (z1 - z0) / 200.0);
        boolean grass = gr > r + 20 && gr > b + 15, sand = r > 170 && gr > 130 && b < gr - 30;
        boolean wood = r > gr + 25 && gr > b + 10 && r <= 190, white = r > 210 && gr > 225 && b > 235;
        for (int i = 0; i < (int) (70 * big); i++) {
            double z = z0 + ((i * 0.4142135 + 0.3) % 1) * (z1 - z0 - 5);
            double[] at = span.apply(z);
            double px = at[0] + ((i * 0.3247179 + 0.1) % 1) * (at[1] - at[0] - 12);
            if (grass) {
                for (int k = 0; k < 3; k++) {
                    solid(px + k * 2.2, top, z + k % 2, px + k * 2.2 + 1, top + 3 + (i + k) % 3, z + k % 2 + 1,
                            tone(color, 1.15 + k * 0.1));
                }
                if (i % 41 == 0) solid(px, top, z + 3, px + 2.5, top + 3, z + 5.5, i % 2 == 0 ? 0xFFFFE860 : 0xFFF4F4F8);
            } else if (sand) {
                if (i % 2 == 0) slab(px, z, px + 11, z + 0.9, top + 0.06, tone(color, 0.86));
                if (i % 2 == 0) slab(px + 1, z + 1, px + 10, z + 1.8, top + 0.07, tone(color, 1.12));
                else if (i % 7 == 1) solid(px, top, z, px + 3, top + 1.8, z + 2.5, tone(color, 0.72));
            } else if (wood) {
                if (i % 2 == 0) slab(px, z, px + 14, z + 0.7, top + 0.06, tone(color, 0.75));
                else slab(px, z, px + 1.4, z + 1.4, top + 0.07, tone(color, 0.55));
            } else if (white) {
                int glint = (int) (140 + 110 * Math.sin(now / 300.0 + i));
                if (i % 3 == 0) slab(px, z, px + 1.4, z + 1.4, top + 0.06, Math.max(20, glint) << 24 | 0xFFFFFF);
            } else if (i % 3 == 0) {
                solid(px, top, z, px + 2 + i % 3, top + 1.2 + i % 2, z + 2 + i % 3, tone(color, 0.82)); // pebbles
            } else if (i % 5 == 0) {
                slab(px, z, px + 7, z + 0.7, top + 0.06, tone(color, 0.68)); // a crack
                slab(px + 6, z, px + 6.8, z + 4, top + 0.07, tone(color, 0.68));
            }
        }
    }

    // ---------------------------------------------------------------- shapes

    private static void slab(double x0, double z0, double x1, double z1, double y, int c) {
        s.blockNow(new Scene3D.Pose(), x0, y, z0, x1, y, z1, c);
    }

    private static void solid(double x0, double y0, double z0, double x1, double y1, double z1, int c) {
        s.blockNow(new Scene3D.Pose(), x0, y0, z0, x1, y1, z1, c);
    }

    /** Ground of any outline, built from strips back to front. span gives {left, right} at each z. */
    static void land(double z0, double z1, DoubleFunction<double[]> span, double top, double deep,
                             int color, int side) {
        if (top < -12) return; // layers that used to hang underneath
        double sides = top > 0.5 ? deep : 0; // only things that stand up off the ground have sides
        top = Math.max(0, top);
        int strips = 24;
        double d = (z1 - z0) / strips;
        double[] across = span.apply((z0 + z1) / 2);
        if (!wet && top <= 0.5 && color >>> 24 == 255 && across[1] - across[0] >= 360) {
            slab(-700, -112, 700, 460, -0.6, color); // the main floor is the ground itself: no edge to it
        }
        for (int k = 0; sides > 0 && k < strips; k++) {
            double[] at = span.apply(z0 + (k + 0.5) * d);
            solid(at[0], Math.max(0, top - sides), z0 + k * d, at[1], top - 0.5, z0 + (k + 1) * d, side);
        }
        for (int k = 0; k < strips; k++) {
            double[] at = span.apply(z0 + (k + 0.5) * d);
            slab(at[0], z0 + k * d, at[1], z0 + (k + 1) * d + 0.5, top, color);
        }
        if (deep < 2) return;
        double[] middle = span.apply((z0 + z1) / 2);
        if (middle[1] - middle[0] >= 180) {
            texture(z0, z1, span, top, color);
            litter(z0, z1, span, top, color);
        }
    }

    /** A wobbly oval piece of ground. */
    static void island(double cx, double cz, double rx, double rz, double wobble, double top,
                               double deep, int color, int side) {
        land(cz - rz, cz + rz, z -> {
            double f = (z - cz) / rz, half = rx * Math.sqrt(Math.max(0, 1 - f * f));
            return new double[]{cx - half * (1 + wobble * Math.sin(z * 0.09)),
                    cx + half * (1 + wobble * Math.sin(z * 0.13 + 2))};
        }, top, deep, color, side);
    }

    static void sea(int deep, int foam) {
        wet = true;
        for (int k = 0; k < 10; k++) {
            slab(-700, -420 + k * 88, 700, -332 + k * 88, -0.8, tone(deep, 0.72 + k * 0.06));
        }
        for (int i = 0; i < 110; i++) {
            double wx = ((i * 97 + now / (35.0 + i % 4 * 12)) % 720) - 360, wz = (i * 53) % 330 - 145;
            double swell = Math.sin(now / 400.0 + i);
            slab(wx, wz + 2, wx + 20 + swell * 7, wz + 4.5, -0.4, tone(deep, 0.78));
            slab(wx + 2, wz, wx + 14 + swell * 7, wz + 1.4, -0.2, i % 3 == 0 ? foam : 0x50FFFFFF);
            if (i % 9 == 0 && swell > 0.6) slab(wx + 8, wz - 3, wx + 10, wz - 1, -0.1, 0xFFFFFFFF);
        }
    }

    static void palm(double px, double pz, double tall, int lean) {
        for (int i = 0; i < 6; i++) {
            s.box(px + lean * i * i * 0.7, tall * (i + 0.5) / 6, pz, 7 - i * 0.5, tall / 6 + 1, 7,
                    i % 2 == 0 ? 0xFF8A5A2E : 0xFF7A4C26);
        }
        double tx = px + lean * 18, sway = Math.sin(now / 700.0 + px) * 2;
        for (int f = 0; f < 8; f++) { // fronds that arch out and droop
            double a = f * TAU / 8 + px;
            for (int i = 1; i <= 7; i++) {
                double far = i * 5.2, fx = tx + Math.cos(a) * far + sway * i / 7, fz = pz + Math.sin(a) * far * 0.8;
                double fy = tall + 2 + i * 3.4 - i * i * 0.85, wide = 8.5 - Math.abs(i - 3) * 1.2;
                s.box(fx, fy, fz, wide, 1.8, wide, (f + i) % 2 == 0 ? 0xFF2E9A48 : 0xFF3CB45A);
            }
        }
        s.box(tx - 4, tall - 4, pz + 4, 6, 6, 6, 0xFF6A4020);
        s.box(tx + 4, tall - 5, pz + 2, 6, 6, 6, 0xFF6A4020);
    }

    private static void house(double px, double pz, double wide, double tall, int wall, int roof) {
        s.box(px, tall / 2, pz, wide, tall, 26, wall);
        s.box(px, tall + 4, pz, wide + 8, 8, 30, roof);
        s.box(px, tall + 11, pz, wide * 0.6, 7, 22, roof);
        s.box(px, 11, pz + 14, 12, 22, 2, 0xFF3A2416);
        for (int side = -1; side <= 1; side += 2) {
            s.box(px + side * wide * 0.3, tall * 0.65, pz + 14, 11, 10, 2, 0xFFFFE27A);
        }
    }

    // ---------------------------------------------------------------- the places

    private static void boxing() {
        // a giant eight-sided ring on a stepped stage, with a walkway out to the front
        DoubleFunction<double[]> outer = z -> {
            double half = 232 - Math.max(0, Math.abs(z) - 55) * 0.9;
            return new double[]{-half, half};
        };
        land(-118, 118, outer, -8, 20, 0xFF2A2438, 0xFF15101F);
        land(108, 175, z -> new double[]{-38, 38}, -8, 14, 0xFF8E1426, 0xFF4A0A14);
        land(-98, 98, z -> {
            double half = 194 - Math.max(0, Math.abs(z) - 60) * 0.6;
            return new double[]{-half, half};
        }, 0, 8, 0xFF2F62C4, 0xFFA81E30);
        slab(-64, -32, 64, 32, 0.15, 0x30FFFFFF);
        slab(-46, -44, 46, 44, 0.18, 0x24FFFFFF);
        for (int i = 0; i < 3; i++) {
            double ry = 12 + i * 9;
            int c = i == 1 ? 0xFFF5F5F5 : 0xFFE3303F;
            solid(-178, ry, -92, 178, ry + 2, -90, c);
            solid(-179, ry, -90, -177, ry + 2, 84, c);
            solid(177, ry, -90, 179, ry + 2, 84, c);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int z = -1; z <= 1; z += 2) {
                s.box(side * 178, 17, z * 88, 9, 36, 9, 0xFFC9CEDA);
                s.box(side * 178, 31, z * 88, 13, 15, 13, side < 0 ? 0xFFE3303F : 0xFF2F6BE0);
            }
            s.box(side * 214, 26, -96, 10, 60, 10, 0xFF555A68); // floodlight towers
            s.box(side * 214, 62, -96, 28, 14, 10, 0xFFFFF4C0);
        }
    }

    private static void pirateShip() {
        sea(0xFF12486E, 0x90BFE8FF);
        DoubleFunction<double[]> hull = z -> {
            double f = Math.abs(z) / 112;
            return new double[]{-214 - 12 * (1 - f * f), 196 + 66 * (1 - f * f)}; // pointed bow
        };
        land(-108, 108, hull, 0, 24, 0xFFA87440, 0xFF5A3418);
        for (int i = -7; i <= 7; i++) slab(-212, i * 14, 205, i * 14 + 1.2, 0.15, 0xFF80542A);
        solid(-226, 0, -104, -190, 30, -56, 0xFF6E4020); // captain's cabin
        solid(-226, 30, -108, -186, 35, -52, 0xFF4A2A12);
        for (int i = 0; i < 17; i++) s.box(-180 + i * 23, 8, -104, 5, 16, 5, 0xFF6E4020); // railing
        solid(-184, 15, -106, 190, 18, -102, 0xFF8A5A2E);
        for (int m = -1; m <= 1; m += 2) {
            double mx = m * 92;
            s.box(mx, 66, -96, 9, 132, 9, 0xFF5A3418);
            s.box(mx, 108, -92, 112, 4, 4, 0xFF4A2A12);
            double puff = Math.sin(now / 600.0 + m) * 3;
            for (int k = 0; k < 4; k++) {
                s.box(mx, 100 - k * 14, -91 + puff * (k % 3), 100 - k * 4, 14, 2, k % 2 == 0 ? 0xFFF2EAD8 : 0xFFD9363E);
            }
            s.box(mx + 12, 132, -96, 20, 12, 2, 0xFF17171C);
        }
        for (int i = 0; i < 3; i++) { // cannons
            double cx = -130 + i * 130;
            s.box(cx, 8, -92, 24, 12, 14, 0xFF3A2416);
            s.box(cx, 17, -88, 10, 10, 26, 0xFF25272E);
        }
        for (int i = 0; i < 4; i++) s.box(212, 9, -46 + i * 16, 14, 18, 14, 0xFF7A4C26); // barrels
        solid(236, 6, -3, 290, 11, 3, 0xFF6E4020); // bowsprit
    }

    private static void volcanoIsland() {
        slab(-700, -420, 700, 460, -0.7, 0xFFC9A45C); // desert sand all round
        island(0, 0, 252, 142, 0.05, -9, 12, 0xFFF4DC96, 0xFFC9A45C); // beach
        island(0, -8, 218, 116, 0.07, 0, 10, 0xFFE2BC6C, 0xFFA87C40);
        for (int k = 0; k < 8; k++) { // the volcano
            double r = 104 - k * 11;
            island(-40, -138, r, r * 0.42, 0.06, 14 + k * 13, 14, k % 2 == 0 ? 0xFF5A3A30 : 0xFF4A2E28, 0xFF33201C);
        }
        island(-40, -138, 22, 9, 0, 106, 2, 0xFFFF7A18, 0xFFB03008);
        for (int i = 0; i < 12; i++) { // lava running down and rocks flying out
            s.box(-40 + i * 3.4, 105 - i * 8.5, -128 + i * 2.6, 9, 10, 4, i % 2 == 0 ? 0xFFFF8A1E : 0xFFFFC23C);
            double t = (now / 1700.0 + i / 12.0) % 1;
            s.box(-40 + Math.sin(i * 2.4) * 90 * t, 112 + t * 120 - t * t * 150, -138, 8 - t * 4, 8 - t * 4,
                    8 - t * 4, i % 2 == 0 ? 0xFFFF6A10 : 0xFFFFD040);
            s.box(-40 + Math.sin(i) * 14 * t, 112 + t * 70, -150, 12 + t * 22, 10 + t * 14, 10,
                    (int) (150 * (1 - t)) << 24 | 0x504048);
        }
        palm(-204, -40, 58, -1);
        palm(-160, -96, 44, 1);
        palm(146, -92, 62, 1);
        palm(206, -36, 50, 1);
        for (int i = 0; i < 9; i++) { // boulders and shells
            double a = i * 2.4;
            s.box(Math.cos(a) * 200, 3, -Math.abs(Math.sin(a)) * 104, 14, 9, 12, 0xFF6A5A52);
        }
        s.box(196, 6, 40, 22, 12, 16, 0xFF8A5A2E); // treasure chest
        s.box(196, 13, 40, 24, 4, 18, 0xFFFFC83C);
    }

    private static void spikeCanyon() {
        island(0, 0, 250, 138, 0.06, -4, 16, 0xFF6A4630, 0xFF3A2418);
        island(0, 0, 214, 112, 0.04, 0, 3, 0xFF4A2E22, 0xFF6A4630);
        for (int i = 0; i < 78; i++) {
            double sx = -198 + i % 13 * 33 + (i / 13 % 2) * 14, sz = -76 + i / 13 * 30;
            s.box(sx, 3, sz, 9, 6, 9, 0xFF8A909C);
            s.box(sx, 9, sz, 5, 7, 5, 0xFFB4BAC6);
            s.box(sx, 16, sz, 2, 8, 2, 0xFFF2F4FA);
        }
        for (int side = -1; side <= 1; side += 2) { // rock pillars with flags
            for (int k = 0; k < 6; k++) {
                s.box(side * 226, 9 + k * 18, -74, 48 - k * 5, 19, 40 - k * 4, k % 2 == 0 ? 0xFFB5643A : 0xFF9A5030);
            }
            s.box(side * 226, 122, -74, 3, 26, 3, 0xFFE8ECF8);
            s.box(side * 226 + 11, 129, -74, 20, 11, 2, side < 0 ? 0xFFE3303F : 0xFF2F6BE0);
        }
        for (int i = 0; i < 11; i++) { // rope bridge along the back
            double bx = -200 + i * 40, sag = Math.sin(i / 10.0 * Math.PI) * 16;
            s.box(bx, 66 - sag, -104, 30, 4, 20, 0xFF8A6035);
            s.box(bx, 76 - sag, -104, 2, 20, 2, 0xFFD8C090);
        }
    }

    private static void stormCastle() {
        island(0, 6, 262, 150, 0.08, -26, 40, 0xFF2C3040, 0xFF181B26);
        land(-108, 108, z -> new double[]{-200, 200}, 0, 30, 0xFF565E74, 0xFF343A4C);
        for (int i = -6; i <= 6; i++) slab(i * 30, -108, i * 30 + 1.2, 108, 0.15, 0xFF3E4458);
        for (int j = -3; j <= 3; j++) slab(-200, j * 30, 200, j * 30 + 1.2, 0.16, 0xFF3E4458);
        for (int i = 0; i < 13; i++) s.box(-180 + i * 30, 10, -104, 17, 20, 10, 0xFF6A7288); // battlements
        for (int side = -1; side <= 1; side += 2) {
            s.box(side * 214, 40, -88, 46, 110, 42, 0xFF4A5268);
            for (int k = -1; k <= 1; k++) s.box(side * 214 + k * 17, 102, -70, 11, 14, 8, 0xFF6A7288);
            s.box(side * 214, 108, -88, 34, 22, 30, 0xFF7A2A36);
            s.box(side * 214, 127, -88, 20, 16, 18, 0xFF8E3240);
            s.box(side * 214, 144, -88, 3, 18, 3, 0xFFD8DCE8); // lightning rod
            s.box(side * 214, 56, -66, 10, 18, 2, (now / 300) % 5 == 0 ? 0xFFFFFFC0 : 0xFFFFB040);
            for (int k = 0; k < 3; k++) {
                s.box(side * 206, 12 + k * 9, 60 - k * 55, 9, 4, 9, 0xFF6A4326); // braziers
                s.box(side * 206, 18 + k * 9 + Math.sin(now / 90.0 + k) * 2, 60 - k * 55, 6, 9, 6, 0xFFFF9A20);
            }
        }
    }

    private static void mountainTemple(double close) {
        for (int k = 4; k >= 0; k--) {
            island(0, 0, 246 - k * 24, 138 - k * 12, 0.1, -14 - k * 13, 14, 0xFF6E5A72, 0xFF4A3A52);
        }
        island(0, 0, 236, 132, 0.04, -12, 6, 0xFF9AA27A, 0xFF6A5A52);
        double rx = 188 * close, rz = 98 * close;
        island(0, 0, rx + 8, rz + 6, 0, -8, 4, 0xFF6E4A2A, 0xFF4A301A);
        island(0, 0, rx, rz, 0, 0, 8, 0xFFE2BC7C, 0xFF8A6035);
        for (int i = 0; i < 44; i++) { // straw rope
            double a = i * TAU / 44;
            slab(Math.cos(a) * rx * 0.93 - 6, Math.sin(a) * rz * 0.93 - 2, Math.cos(a) * rx * 0.93 + 6,
                    Math.sin(a) * rz * 0.93 + 2, 0.3, 0xFFFFF0C8);
        }
        slab(-22 * close, -2, -8 * close, 2, 0.4, 0xFFFFFFFF);
        slab(8 * close, -2, 22 * close, 2, 0.4, 0xFFFFFFFF);
        for (int k = 0; k < 4; k++) { // pagoda behind
            double y = k * 30, wide = 110 - k * 22;
            s.box(0, y + 10, -140, wide * 0.6, 22, 24, 0xFFE8DCC8);
            s.box(0, y + 24, -140, wide, 6, 40, 0xFFB02A2E);
            s.box(0, y + 29, -140, wide * 0.7, 5, 30, 0xFF2A1A1E);
        }
        s.box(0, 132, -140, 5, 26, 5, 0xFFFFC83C);
        for (int side = -1; side <= 1; side += 2) {
            s.box(side * 204, 24, -52, 9, 56, 9, 0xFFD2382C); // torii and blossom trees
            s.box(side * 154, 24, -104, 9, 56, 9, 0xFFD2382C);
            s.box(side * 179, 52, -78, 66, 8, 60, 0xFF2A1A1E);
            s.box(side * 150, 20, -128, 9, 40, 9, 0xFF5A3A2A);
            s.box(side * 150, 50, -128, 54, 24, 34, 0xFFFF9EC4);
            s.box(side * 150, 68, -128, 32, 16, 24, 0xFFFFC2DA);
            s.box(side * 212, 14, 34, 8, 20, 8, 0xFF6A6A72);
            s.box(side * 212, 27, 34, 14, 10, 14, (now / 400) % 2 == 0 ? 0xFFFFB040 : 0xFFFFC860);
        }
    }

    private static void lagoon() {
        sea(0xFF1478A0, 0x90E8FBFF);
        island(0, 0, 236, 128, 0.06, -15, 1, 0x5060E0D0, 0x0060E0D0); // shallows
        island(-226, -74, 52, 30, 0.12, -6, 14, 0xFFF4DC96, 0xFFC9A45C);
        palm(-232, -78, 56, -1);
        palm(-206, -68, 40, 1);
        island(220, -82, 46, 28, 0.15, -2, 18, 0xFF6A7078, 0xFF454A52); // lighthouse rock
        for (int k = 0; k < 6; k++) s.box(220, 8 + k * 17, -82, 28 - k * 2, 17, 26 - k * 2, k % 2 == 0 ? 0xFFF4F4F4 : 0xFFD9363E);
        s.box(220, 112, -82, 20, 14, 18, 0xFFFFF4A0);
        s.box(220, 123, -82, 26, 6, 22, 0xFF25272E);
        s.box(220 + Math.sin(now / 500.0) * 60, 112, -76, 90, 4, 2, 0x40FFF4A0);
        for (int i = 0; i < 7; i++) { // a wrecked ship sticking out of the water
            s.box(-86 + i * 20, -8 + i * 3.5, -118, 22, 22, 24, i % 2 == 0 ? 0xFF6E4020 : 0xFF5A3418);
        }
        s.box(2, 44, -118, 8, 100, 8, 0xFF4A2A12);
        s.box(22, 66, -116, 40, 34, 2, 0xC0E8E0CC);
        for (int i = 0; i < 6; i++) { // buoys
            double bx = -200 + i * 80, bob = Math.sin(now / 300.0 + i) * 3;
            s.box(bx, -6 + bob, 108, 11, 12, 11, i % 2 == 0 ? 0xFFE3303F : 0xFFFFC414);
        }
    }

    private static void farm() {
        island(0, 0, 252, 140, 0.04, 0, 20, 0xFF3F8240, 0xFF5A3A22);
        island(0, 0, 118, 66, 0, 0.2, 0.3, 0xFF6EAA48, 0xFF6EAA48); // crop circle in the middle
        island(0, 0, 96, 53, 0, 0.4, 0.3, 0xFF3F8240, 0xFF3F8240);
        island(0, 0, 48, 27, 0, 0.6, 0.3, 0xFF6EAA48, 0xFF6EAA48);
        for (int i = 0; i < 60; i++) { // corn
            double cx = -104 + i % 20 * 11, cz = -130 + i / 20 * 13, sway = Math.sin(now / 500.0 + i) * 1.5;
            s.box(cx + sway, 11, cz, 3, 22, 3, 0xFF7AA83C);
            s.box(cx + sway, 24, cz, 5, 7, 5, 0xFFF2C83C);
        }
        house(-184, -86, 66, 46, 0xFFC0362C, 0xFF5A1E1A); // barn
        s.box(176, 38, -96, 30, 76, 28, 0xFFB8BEC8); // silo
        s.box(176, 81, -96, 34, 10, 32, 0xFF7A8290);
        s.box(222, 34, -46, 10, 68, 10, 0xFF9A7044); // windmill
        for (int i = 0; i < 4; i++) {
            double a = now / 900.0 + i * TAU / 4;
            for (int k = 1; k <= 3; k++) {
                s.box(222 + Math.cos(a) * k * 10, 70 + Math.sin(a) * k * 10, -38, 9, 9, 3, 0xFFF4EAD0);
            }
        }
        for (int i = 0; i < 15; i++) s.box(-226 + i * 8 * 4, 9, 118, 4, 18, 4, 0xFF8A6238);
        solid(-228, 12, 117, 224, 15, 119, 0xFF9A7044);
        for (int side = -1; side <= 1; side += 2) {
            s.box(side * 208, 12, 30, 30, 24, 28, 0xFFD9B545);
            s.box(side * 208, 12, 30, 32, 4, 30, 0xFF8F6E22);
        }
    }

    private static void skyscraper() {
        for (int i = 0; i < 12; i++) { // the city a long way down
            double bx = -330 + i * 60, tall = 30 + (i * 37) % 55;
            solid(bx, -190, -150, bx + 40, -190 + tall, -120, i % 2 == 0 ? 0xFF5C6A84 : 0xFF48546C);
        }
        solid(-184, -150, -96, 184, -18, 96, 0xFF3A4660); // the tower
        for (int row = 0; row < 7; row++) {
            for (int i = 0; i < 12; i++) {
                solid(-172 + i * 30, -34 - row * 17, 96, -154 + i * 30, -24 - row * 17, 97,
                        (i * 7 + row * 3) % 5 == 0 ? 0xFFFFE27A : 0xFF7CB8E8);
            }
        }
        land(-108, 108, z -> new double[]{-206, 206}, 0, 16, 0xFF8A8F9A, 0xFFC4521E);
        for (int i = -6; i <= 6; i++) slab(i * 32 - 2, -108, i * 32 + 2, 108, 0.15, 0xFFC4521E);
        land(108, 150, z -> new double[]{120, 150}, -2, 6, 0xFFC4521E, 0xFF8A3414); // girders sticking out
        land(108, 138, z -> new double[]{-160, -132}, -2, 6, 0xFFC4521E, 0xFF8A3414);
        for (int i = 0; i < 14; i++) s.box(-192 + i * 29.5, 9, -104, 4, 18, 4, 0xFFFFC414);
        solid(-194, 16, -106, 194, 19, -102, 0xFFFFC414);
        for (int k = 0; k < 9; k++) s.box(232, -40 + k * 22, -90, 14, 20, 14, k % 2 == 0 ? 0xFFF0B01C : 0xFFD8980E);
        s.box(120, 156, -90, 250, 8, 8, 0xFFF0B01C); // crane arm and hook
        double hook = 40 + Math.sin(now / 1100.0) * 60;
        s.box(hook, 132, -90, 2, 42, 2, 0xFF25272E);
        s.box(hook, 108, -90, 26, 10, 14, 0xFF9297A2);
        s.box(-214, 24, -70, 30, 48, 30, 0xFF2F6BE0); // site cabin
    }

    private static void westernTown() {
        island(0, 0, 262, 146, 0.04, 0, 16, 0xFFD2A860, 0xFF8C6428);
        land(-40, 44, z -> new double[]{-256, 256}, 0.2, 0.3, 0xFFB88A48, 0xFFB88A48); // main street
        for (int i = 0; i < 2; i++) slab(-250, -18 + i * 34, 250, -14 + i * 34, 0.4, 0xFF9A7038);
        house(-150, -108, 70, 48, 0xFFA8683A, 0xFF5A3418);
        house(-62, -114, 62, 66, 0xFF8E4A5A, 0xFF4A2630);
        house(30, -108, 76, 42, 0xFF5A7A8A, 0xFF2E404A);
        house(124, -112, 66, 56, 0xFFC08A40, 0xFF6A4618);
        s.box(30, 62, -92, 54, 14, 3, 0xFF6A4020); // saloon sign
        s.box(30, 62, -90, 44, 6, 2, 0xFFFFE27A);
        for (int side = -1; side <= 1; side += 2) { // water tower legs
            s.box(212 + side * 16, 30, -66, 5, 60, 5, 0xFF6A4020);
        }
        s.box(212, 78, -66, 48, 38, 40, 0xFF9A6A38);
        s.box(212, 101, -66, 54, 9, 44, 0xFF5A3418);
        for (int side = -1; side <= 1; side += 2) { // cacti
            double cx = side * 214;
            s.box(cx, 22, 44, 10, 44, 10, 0xFF3D8B45);
            s.box(cx - 10, 24, 44, 11, 6, 6, 0xFF3D8B45);
            s.box(cx - 14, 33, 44, 6, 18, 6, 0xFF48A052);
            s.box(cx + 10, 30, 44, 11, 6, 6, 0xFF3D8B45);
            s.box(cx + 14, 37, 44, 6, 14, 6, 0xFF48A052);
        }
        for (int i = 0; i < 3; i++) { // tumbleweeds
            double tx = (now / 14.0 + i * 160) % 460 - 230, hop = Math.abs(Math.sin(now / 160.0 + i * 2)) * 9;
            s.box(tx, 6 + hop, -70 + i * 66, 10, 10, 10, 0xB0855A2A);
            s.box(tx, 6 + hop, -70 + i * 66, 15, 5, 5, 0xB0A87A3E);
        }
    }

    private static void frozenLake() {
        island(0, 0, 268, 150, 0.08, -6, 14, 0xFFF4FBFF, 0xFF8AB8D8); // snowy shore
        island(0, 2, 222, 112, 0.05, 0, 5, 0xFFBFE8FA, 0xFF5C9CC4); // the ice
        for (int i = 0; i < 22; i++) {
            double cx = (i * 97) % 340 - 180, cz = (i * 41) % 170 - 85;
            slab(cx, cz, cx + 20, cz + 1.2, 0.15, 0xC0FFFFFF);
            slab(cx + 8, cz + 1, cx + 9.5, cz + 8, 0.17, 0xC0FFFFFF);
        }
        for (int k = 0; k < 4; k++) island(-190, -108, 44 - k * 10, 26 - k * 6, 0, 6 + k * 10, 10, 0xFFF4FBFF, 0xFFC4DCEC); // igloo
        s.box(-190, 8, -80, 18, 16, 10, 0xFF2A4A66);
        for (int i = 0; i < 5; i++) { // icebergs
            double bx = -90 + i * 62, tall = 26 + (i * 29) % 34;
            s.box(bx, tall * 0.3, -138, 44, tall * 0.6, 26, 0xFFA8DCF4);
            s.box(bx + 5, tall * 0.75, -138, 26, tall * 0.5, 18, 0xFFD4F0FF);
            s.box(bx + 2, tall * 1.08, -138, 12, tall * 0.25, 10, 0xFFF4FBFF);
        }
        for (int i = 0; i < 5; i++) { // penguins watching
            double px = i < 3 ? -232 + i * 18 : 196 + (i - 3) * 22, pz = i < 3 ? 34 + i * 12 : -34 + i * 8;
            double hop = Math.max(0, Math.sin(now / 250.0 + i * 2)) * 4;
            s.box(px, 10 + hop, pz, 13, 20, 11, 0xFF1C2230);
            s.box(px, 9 + hop, pz + 6, 8, 14, 2, 0xFFF4F4F4);
            s.box(px, 17 + hop, pz + 7, 5, 3, 4, 0xFFFF9A20);
        }
        s.box(208, 20, -88, 6, 40, 6, 0xFF6A4326);
        for (int i = 0; i < 3; i++) s.box(208, 36 + i * 17, -88, 40 - i * 11, 14, 28 - i * 7, i % 2 == 0 ? 0xFF2F6E58 : 0xFF3A806A);
    }

    private static void spaceStation() {
        // a six-sided deck hanging in space
        DoubleFunction<double[]> hex = z -> {
            double half = 250 - Math.abs(z) * 0.56;
            return new double[]{-half, half};
        };
        land(-116, 116, hex, -6, 22, 0xFF3A3458, 0xFF1A1630);
        DoubleFunction<double[]> deck = z -> {
            double half = 228 - Math.abs(z) * 0.56;
            return new double[]{-half, half};
        };
        land(-100, 100, deck, 0, 5, 0xFF1C1830, 0xFF30F0FF);
        int neon = (now / 500) % 2 == 0 ? 0xFF8A3CFF : 0xFF7430E0;
        for (int i = -5; i <= 5; i++) slab(i * 34 - 0.8, -96, i * 34 + 0.8, 96, 0.15, neon);
        for (int i = -2; i <= 2; i++) slab(-170, i * 34 - 0.8, 170, i * 34 + 0.8, 0.16, neon);
        for (int side = -1; side <= 1; side += 2) {
            solid(side * 250 - 40, 0, -24, side * 250 + 40, 5, 24, 0xFF4A4470); // docking arms
            for (int k = 0; k < 4; k++) { // solar panels
                solid(side * 262 - 26, 0.5, -96 + k * 52, side * 262 + 26, 2, -52 + k * 52, 0xFF2A5AD0);
            }
            s.box(side * 150, 30, -108, 6, 64, 6, 0xFF8C93A6);
            s.box(side * 150, 66, -108, 12, 12, 12, (now / 300 + side) % 2 == 0 ? 0xFFFF3050 : 0xFF30F0FF);
        }
        for (int k = 0; k < 7; k++) { // control tower
            double wide = 90 - Math.abs(k - 3) * 18;
            s.box(0, 10 + k * 10, -132, wide, 10, 30, k == 3 ? 0xFF30F0FF : 0xFF4A4470);
        }
    }
}
