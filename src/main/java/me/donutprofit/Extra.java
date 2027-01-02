package me.donutprofit;

import java.util.function.DoubleFunction;

/** Games 25 to 50. Each has its own place, its own danger and its own way of going out. */
final class Extra {
    static final int FIRST = 24;
    private static final double TAU = Math.PI * 2, HIT = 0.6;
    // how the danger arrives
    private static final int CHARGE = 0, FALL = 1, GRAB = 2, FLAME = 3, SWARM = 4, LAUNCH = 5;

    private record Game(int kind, int skyTop, int skyBottom, int stars, String... sounds) {}

    private static final Game[] ALL = {
            new Game(CHARGE, 0xFF4A6FA8, 0xFFE8C8A0, 0, "block.note_block.didgeridoo", "entity.minecart.riding"), // Train
            new Game(CHARGE, 0xFFE8804A, 0xFFFFD890, 0, "entity.ravager.roar", "entity.ravager.step"), // Bulls
            new Game(CHARGE, 0xFF1E4A38, 0xFF7AB878, 0, "block.stone.break", "entity.ravager.step"), // Boulder
            new Game(CHARGE, 0xFF1A1440, 0xFFB05A8A, 25, "entity.minecart.riding", "block.note_block.didgeridoo"), // Traffic
            new Game(CHARGE, 0xFF0C0806, 0xFF2A1C14, 0, "entity.minecart.inside", "block.stone.break"), // Minecart
            new Game(CHARGE, 0xFF6AA8E0, 0xFFD8E8F0, 0, "block.piston.extend", "block.anvil.place"), // Roller
            new Game(FALL, 0xFF6A88C8, 0xFFF0C8B0, 0, "block.note_block.harp", "entity.generic.explode"), // Piano
            new Game(FALL, 0xFF2A5A48, 0xFFB8D890, 0, "entity.ender_dragon.growl", "entity.ravager.step"), // Stomp
            new Game(FALL, 0xFF06101E, 0xFF1A4A70, 20, "block.glass.break", "ambient.cave"), // Icicles
            new Game(CHARGE, 0xFF0A080C, 0xFF241C28, 0, "block.chain.break", "ambient.cave"), // Axes
            new Game(FALL, 0xFF4AA0F0, 0xFFD8F0FF, 0, "entity.iron_golem.attack", "entity.phantom.flap"), // Fist
            new Game(FALL, 0xFF384860, 0xFFC0A890, 0, "block.chain.break", "block.barrel.close"), // Crates
            new Game(FALL, 0xFFFF9AD0, 0xFFFFE8B8, 0, "block.slime_block.place", "block.note_block.pling"), // Candy
            new Game(GRAB, 0xFF05070F, 0xFF243048, 45, "entity.zombie.ambient", "ambient.cave"), // Zombies
            new Game(GRAB, 0xFF101C30, 0xFF4A6070, 0, "entity.elder_guardian.ambient", "entity.generic.splash"), // Kraken
            new Game(GRAB, 0xFFC87838, 0xFFFFDC98, 0, "block.sand.break", "entity.husk.ambient"), // Quicksand
            new Game(LAUNCH, 0xFF000004, 0xFF12102A, 90, "block.portal.ambient", "block.beacon.deactivate"), // Blackhole
            new Game(GRAB, 0xFF18301C, 0xFF5A7040, 10, "entity.evoker_fangs.attack", "entity.frog.ambient"), // Flytrap
            new Game(FLAME, 0xFF1A0404, 0xFF7A1C08, 30, "entity.ender_dragon.growl", "entity.blaze.shoot"), // Dragon
            new Game(SWARM, 0xFF5AB0F8, 0xFFE0F8C8, 0, "entity.bee.loop_aggressive", "entity.bee.sting"), // Bees
            new Game(SWARM, 0xFF0A0616, 0xFF3A2858, 40, "entity.bat.ambient", "entity.bat.takeoff"), // Bats
            new Game(SWARM, 0xFF1C5A60, 0xFFA8E0B8, 0, "entity.generic.splash", "entity.salmon.flop"), // Piranhas
            new Game(LAUNCH, 0xFF3A78C0, 0xFFC8E8F8, 0, "block.lava.extinguish", "entity.generic.splash"), // Geyser
            new Game(CHARGE, 0xFF384A70, 0xFFF0A868, 0, "entity.generic.explode", "entity.firework_rocket.blast"), // Cannons
            new Game(CHARGE, 0xFF486878, 0xFFD8C8A0, 0, "block.grindstone.use", "entity.item.break"), // Sawmill
            new Game(LAUNCH, 0xFF030418, 0xFF281858, 60, "entity.firework_rocket.launch", "entity.firework_rocket.blast")}; // Fireworks

    private static Scene3D s;
    private static long now;

    static String[] sounds(int game) {
        return ALL[game - FIRST].sounds;
    }

    static boolean charges(int game) {
        return ALL[game - FIRST].kind == CHARGE || ALL[game - FIRST].kind == FALL;
    }

    static void backdrop(Scene3D scene, int game, int x, int y, int w, int h) {
        Game d = ALL[game - FIRST];
        scene.sky(x, y, w, h, d.skyTop, d.skyBottom, d.stars);
        scene.skyline(x, y, w, h * 2 / 5, (d.skyTop & 0xFEFEFE) >> 1 | 0xFF000000, 24,
                game == 27 || game == 30 || game == 49);
    }

    // ---------------------------------------------------------------- drawing help

    private static void box(double x, double y, double z, double w, double h, double d, int c) {
        s.box(x, y, z, w, h, d, c);
    }

    private static void slab(double x0, double z0, double x1, double z1, double y, int c) {
        s.blockNow(new Scene3D.Pose(), x0, y, z0, x1, y, z1, c);
    }

    private static void rect(double hx, double hz, int top, int side) {
        Scenery.land(-hz, hz, z -> new double[]{-hx, hx}, 0, 18, top, side);
    }

    private static void oval(double rx, double rz, int top, int side) {
        Scenery.island(0, 0, rx, rz, 0.05, 0, 18, top, side);
    }

    /** Corners cut off. */
    private static void octagon(double rx, double rz, int top, int side) {
        DoubleFunction<double[]> span = z -> {
            double half = rx - Math.max(0, Math.abs(z) - rz * 0.4) * 1.1;
            return new double[]{-half, half};
        };
        Scenery.land(-rz, rz, span, 0, 18, top, side);
    }

    private static void under(int color) {
        slab(-700, -112, 700, 460, -0.7, color);
    }

    private static void tree(double px, double pz, double tall, int trunk, int leaves) {
        box(px, tall * 0.3, pz, 10, tall * 0.6, 10, trunk);
        box(px, tall * 0.72, pz, 42, tall * 0.3, 30, leaves);
        box(px, tall * 0.96, pz, 26, tall * 0.22, 20, leaves);
    }

    private static void pillar(double px, double pz, double tall, int c, int cap) {
        box(px, tall / 2, pz, 22, tall, 22, c);
        box(px, tall + 4, pz, 30, 8, 30, cap);
        box(px, 4, pz, 30, 8, 30, cap);
    }

    private static void building(double px, double tall, int wall) {
        box(px, tall / 2, -124, 56, tall, 24, wall);
        box(px, tall + 3, -124, 62, 6, 28, 0xFF30303A);
        for (int k = 14; k < tall - 8; k += 18) {
            box(px - 13, k, -111, 10, 9, 2, 0xFFFFE88A);
            box(px + 13, k, -111, 10, 9, 2, 0xFF8CC8F0);
        }
    }

    // ---------------------------------------------------------------- the 26 places

    static void map(Scene3D scene, int game, long time) {
        s = scene;
        now = time;
        switch (game) {
            case 24 -> { // station platform with the line running through
                under(0xFF5A4A38);
                rect(244, 108, 0xFFB8B0A4, 0xFF6A5A4A);
                for (int i = -13; i <= 13; i++) slab(i * 18, -26, i * 18 + 7, 26, 0.15, 0xFF6A4628);
                for (int k = -1; k <= 1; k += 2) slab(-244, k * 17 - 2, 244, k * 17 + 2, 0.2, 0xFFD8DCE8);
                for (int k = -1; k <= 1; k += 2) slab(-244, k * 36 - 2, 244, k * 36 + 2, 0.22, 0xFFFFD21E);
                building(-150, 62, 0xFFA8503C);
                box(70, 34, -108, 170, 6, 38, 0xFF2E6A5A);
                for (int i = 0; i < 4; i++) box(0 + i * 48, 16, -96, 5, 32, 5, 0xFF2A2A30);
                box(70, 48, -96, 34, 20, 4, 0xFFF4F0E0);
            }
            case 25 -> { // bullring
                oval(250, 134, 0xFFE0A85C, 0xFF9A6A34);
                for (int i = 0; i < 21; i++) {
                    double px = -220 + i * 22, pz = -106 - 24 * Math.sin(i / 20.0 * Math.PI);
                    box(px, 10, pz, 21, 20, 8, i % 2 == 0 ? 0xFFC0362C : 0xFF8E261E);
                    box(px, 27, pz - 8, 14, 14, 10, ArenaShade.crowd(i));
                }
                Scenery.island(0, 0, 70, 38, 0, 0.2, 0.3, 0xFFF0C078, 0xFFF0C078);
            }
            case 26 -> { // jungle temple
                under(0xFF163A24);
                octagon(244, 120, 0xFF7E8A62, 0xFF47523A);
                for (int k = 0; k < 4; k++) box(0, 8 + k * 17, -134, 190 - k * 44, 17, 30, k % 2 == 0 ? 0xFF8A8A6A : 0xFF6E7054);
                box(0, 24, -116, 34, 40, 4, 0xFF14160E);
                for (int side = -1; side <= 1; side += 2) {
                    tree(side * 196, -96, 92, 0xFF5A3A22, 0xFF2E7A34);
                    tree(side * 224, -24, 64, 0xFF5A3A22, 0xFF3C9440);
                }
            }
            case 27 -> { // motorway junction at dusk
                rect(256, 116, 0xFF3A3C44, 0xFF5A5C66);
                for (int k = -2; k <= 2; k++) {
                    for (int i = -8; i <= 8; i++) slab(i * 30, k * 38 - 1.5, i * 30 + 16, k * 38 + 1.5, 0.15, k == 0 ? 0xFFFFD21E : 0xFFE8ECF4);
                }
                for (int i = 0; i < 5; i++) building(-200 + i * 100, 50 + i * 37 % 46, i % 2 == 0 ? 0xFF4A4A6A : 0xFF6A4A5A);
                for (int side = -1; side <= 1; side += 2) {
                    box(side * 236, 30, 60, 6, 60, 6, 0xFF8C93A6);
                    box(side * 236, 66, 60, 14, 26, 12, 0xFF17181C);
                    box(side * 236, 66 + ((now / 700) % 3 - 1) * 8, 67, 8, 7, 2, (now / 700) % 3 == 2 ? 0xFF30FF60 : 0xFFFF4030);
                }
            }
            case 28 -> { // mine
                under(0xFF140E0A);
                octagon(248, 122, 0xFF6A5040, 0xFF30221A);
                for (int k = -1; k <= 1; k++) {
                    for (int i = -12; i <= 12; i++) slab(i * 19, k * 44 - 11, i * 19 + 6, k * 44 + 11, 0.15, 0xFF4A3018);
                    slab(-240, k * 44 - 8, 240, k * 44 - 5, 0.2, 0xFFA8ACB8);
                    slab(-240, k * 44 + 5, 240, k * 44 + 8, 0.2, 0xFFA8ACB8);
                }
                for (int i = 0; i < 5; i++) {
                    double px = -180 + i * 90;
                    box(px - 22, 30, -112, 10, 60, 10, 0xFF7A5430);
                    box(px + 22, 30, -112, 10, 60, 10, 0xFF7A5430);
                    box(px, 64, -112, 62, 10, 14, 0xFF8A6238);
                    box(px, 51, -108, 6, 9, 6, (now / 200 + i) % 6 == 0 ? 0xFFFFF0B0 : 0xFFFFB040);
                    box(px + 40, 14 + i % 2 * 20, -124, 14, 14, 10, i % 2 == 0 ? 0xFF38E0E8 : 0xFFFFD83C);
                }
            }
            case 29 -> { // road works
                under(0xFF5A8A48);
                rect(240, 112, 0xFF55575E, 0xFF8A6A40);
                Scenery.land(-112, -40, z -> new double[]{40, 240}, 0.3, 0.4, 0xFF27282E, 0xFF27282E);
                for (int i = 0; i < 12; i++) {
                    box(-220 + i * 40, 7, -104, 12, 3, 12, 0xFFFF7A18);
                    box(-220 + i * 40, 14, -104, 7, 12, 7, 0xFFFF9A30);
                    box(-220 + i * 40, 15, -104, 8, 4, 8, 0xFFF4F4F4);
                }
                box(-214, 22, -74, 40, 26, 30, 0xFFFFC414);
                box(-214, 44, -74, 28, 20, 26, 0xFF8CC8F0);
                box(206, 16, 56, 44, 32, 30, 0xFFB09060);
            }
            case 30 -> { // city pavement under the windows
                rect(236, 110, 0xFF9A9CA6, 0xFF55575E);
                for (int i = -7; i <= 7; i++) slab(i * 32, -110, i * 32 + 1.4, 110, 0.15, 0xFF777984);
                Scenery.land(112, 168, z -> new double[]{-300, 300}, -8, 8, 0xFF34353C, 0xFF222228);
                for (int i = 0; i < 7; i++) building(-192 + i * 64, 72 + i * 53 % 60, new int[]{0xFFB05A48, 0xFF4A7A9A, 0xFFC8A050}[i % 3]);
                for (int side = -1; side <= 1; side += 2) tree(side * 212, 30, 52, 0xFF6A4628, 0xFF48A052);
            }
            case 31 -> { // dinosaur valley
                under(0xFF2A4A30);
                oval(258, 138, 0xFF6A9A44, 0xFF5A3E28);
                for (int i = 0; i < 6; i++) Scenery.island(-170 + i * 68, -20 + i * 37 % 70, 20, 10, 0.3, 0.3, 0.4, 0xFF48702E, 0xFF48702E);
                for (int i = 0; i < 6; i++) Scenery.palm(-210 + i * 84, -108 - i % 2 * 20, 52 + i * 17 % 30, i % 2 == 0 ? 1 : -1);
                for (int i = 0; i < 6; i++) box(188 + i * 9, 5 + Math.sin(i * 0.9) * 10, 46, 6, 22 - Math.abs(i - 3) * 4, 6, 0xFFEAE4D0); // ribcage
                box(-206, 9, 50, 24, 18, 20, 0xFFEADFC0); // egg
                box(-206, 22, 50, 16, 10, 14, 0xFFF4ECD0);
            }
            case 32 -> { // ice cave
                under(0xFF0A2438);
                octagon(246, 120, 0xFFA8DCF8, 0xFF3A6A94);
                for (int i = 0; i < 17; i++) {
                    double px = -224 + i * 28, tall = 30 + i * 47 % 60;
                    box(px, tall * 0.35, -120, 24, tall * 0.7, 20, 0xFF6AB0E0);
                    box(px, tall * 0.85, -120, 12, tall * 0.35, 10, 0xFFD8F4FF);
                }
                for (int side = -1; side <= 1; side += 2) {
                    box(side * 214, 20, -10, 14, 40, 14, 0xC070D8FF);
                    box(side * 226, 12, 6, 10, 24, 10, 0xC0B0ECFF);
                }
            }
            case 33 -> { // dungeon
                rect(228, 112, 0xFF4A4450, 0xFF221E28);
                for (int i = -7; i <= 7; i++) for (int j = -3; j <= 3; j++) {
                    if ((i + j & 1) == 0) slab(i * 30 - 15, j * 30 - 15, i * 30 + 15, j * 30 + 15, 0.15, 0xFF575160);
                }
                for (int i = 0; i < 9; i++) {
                    box(-200 + i * 50, 34, -118, 48, 68, 10, i % 2 == 0 ? 0xFF4A4450 : 0xFF3E3944);
                    if (i % 2 == 1) {
                        box(-200 + i * 50, 40, -110, 5, 16, 5, 0xFF7A5430);
                        box(-200 + i * 50, 52 + Math.sin(now / 90.0 + i) * 2, -110, 8, 10, 8, 0xFFFF9A20);
                    }
                }
                for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 7; k++) box(side * 226, 14, -96 + k * 26, 4, 28, 4, 0xFF9297A2);
            }
            case 34 -> { // on top of the clouds
                for (int i = 0; i < 18; i++) {
                    double cx = ((i * 131 + now / 80.0) % 640) - 320;
                    slab(cx - 46, (i * 61) % 280 - 100 - 14, cx + 46, (i * 61) % 280 - 100 + 14, -0.4, 0xB0FFFFFF);
                }
                for (int i = 0; i < 7; i++) Scenery.island(-180 + i * 60, i % 2 == 0 ? -46 : 46, 74, 56, 0.12, -6, 14, 0xFFE4EEFF, 0xFFB8CCE8);
                oval(206, 102, 0xFFF8FBFF, 0xFFC8D8F0);
                for (int side = -1; side <= 1; side += 2) pillar(side * 176, -96, 76, 0xFFFFF0C8, 0xFFFFC83C);
                for (int k = 0; k < 7; k++) box(-90 + k * 30, 40 + Math.sin(k / 6.0 * Math.PI) * 46, -130, 30, 9, 4,
                        new int[]{0xFFFF4050, 0xFFFF9A20, 0xFFFFE040, 0xFF40D860, 0xFF40A0FF, 0xFF6860FF, 0xFFC060FF}[k]);
            }
            case 35 -> { // harbour
                Scenery.sea(0xFF1A4A68, 0x90BFE8FF);
                rect(232, 106, 0xFF9A7448, 0xFF4A3018);
                for (int i = -7; i <= 7; i++) slab(-232, i * 14, 232, i * 14 + 1.2, 0.15, 0xFF6E4E2A);
                for (int i = 0; i < 9; i++) {
                    int c = new int[]{0xFFC0362C, 0xFF2F6BE0, 0xFF3D8B45, 0xFFE0A21C}[i % 4];
                    box(-196 + i * 48, 13, -116, 44, 26, 22, c);
                    if (i % 3 == 0) box(-196 + i * 48, 39, -116, 44, 24, 22, 0xFF8C93A6);
                }
                for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 4; k++) box(side * 230, 7, -80 + k * 54, 11, 16, 11, 0xFF2A2A30);
            }
            case 36 -> { // candy land
                under(0xFFFF8AC0);
                oval(250, 132, 0xFFFFF0F6, 0xFF8A4A2A);
                for (int i = 0; i < 70; i++) slab((i * 97 % 400) - 200, (i * 53 % 190) - 95, (i * 97 % 400) - 195, (i * 53 % 190) - 93, 0.2,
                        new int[]{0xFFFF4060, 0xFF40C8FF, 0xFFFFD020, 0xFF60D860}[i % 4]);
                for (int i = 0; i < 5; i++) {
                    double px = -196 + i * 98, pz = i % 2 == 0 ? -108 : -128;
                    box(px, 24, pz, 6, 48, 6, 0xFFF8F8F8);
                    box(px, 60, pz, 34, 34, 10, i % 2 == 0 ? 0xFFFF4A90 : 0xFF40C8FF);
                    box(px, 60, pz + 6, 18, 18, 3, 0xFFFFF0F6);
                }
                for (int side = -1; side <= 1; side += 2) {
                    for (int k = 0; k < 5; k++) box(side * 222, 5 + k * 10, 20, 12, 10, 12, k % 2 == 0 ? 0xFFE8304A : 0xFFFFFFFF);
                }
            }
            case 37 -> { // graveyard
                oval(248, 134, 0xFF2E4434, 0xFF1A1A14);
                for (int i = 0; i < 14; i++) {
                    double px = -208 + i * 32, pz = -102 - i % 2 * 18;
                    box(px, 11, pz, 16, 22, 6, 0xFF8A909C);
                    box(px, 24, pz, 10, 5, 6, 0xFF9CA2AE);
                }
                for (int side = -1; side <= 1; side += 2) {
                    box(side * 212, 34, -36, 9, 68, 9, 0xFF3A2A22);
                    box(side * 198, 58, -36, 30, 5, 5, 0xFF3A2A22);
                    box(side * 222, 68, -36, 22, 4, 4, 0xFF3A2A22);
                    box(side * 206, 7, 46, 12, 14, 12, 0xFFFF8A18); // pumpkin
                }
                box(0, 30, -140, 80, 60, 30, 0xFF55596A);
                box(0, 66, -140, 94, 12, 36, 0xFF3A3E4C);
            }
            case 38 -> { // pier over deep water
                Scenery.sea(0xFF0C2A40, 0x707AB8D8);
                rect(206, 100, 0xFF7A5A38, 0xFF3A2614);
                for (int i = -10; i <= 10; i++) slab(i * 20, -100, i * 20 + 1.4, 100, 0.15, 0xFF543A20);
                Scenery.land(100, 156, z -> new double[]{-34, 34}, -1, 8, 0xFF7A5A38, 0xFF3A2614);
                for (int i = 0; i < 12; i++) box(-198 + i * 36, 8, -100, 8, 22, 8, 0xFF4A3018);
                for (int side = -1; side <= 1; side += 2) { // tentacles waiting
                    for (int k = 0; k < 7; k++) {
                        box(side * 244 + Math.sin(now / 500.0 + k * 0.7) * k * 3, -10 + k * 14, -84, 22 - k * 2, 15, 18 - k * 2, 0xFF8A3A7A);
                    }
                }
            }
            case 39 -> { // desert with pyramids
                under(0xFFC89850);
                oval(260, 140, 0xFFEAC272, 0xFFB08438);
                for (int i = 0; i < 3; i++) {
                    double px = -160 + i * 160, big = i == 1 ? 130 : 96;
                    for (int k = 0; k < 5; k++) box(px, 7 + k * 14, -150, big - k * big / 5, 14, 30, k % 2 == 0 ? 0xFFD8A850 : 0xFFC8963E);
                }
                for (int i = 0; i < 4; i++) Scenery.island(-120 + i * 80, i % 2 == 0 ? -30 : 34, 30, 17, 0.1, 0.3, 0.4, 0xFFC89A50, 0xFFC89A50);
                for (int side = -1; side <= 1; side += 2) pillar(side * 214, -20, 40, 0xFFD8B870, 0xFF2F8AA8);
            }
            case 40 -> { // the moon
                oval(256, 136, 0xFFA8ACBA, 0xFF55596A);
                for (int i = 0; i < 11; i++) {
                    double cx = (i * 97 % 400) - 200, cz = (i * 53 % 180) - 90, r = 10 + i * 7 % 18;
                    Scenery.island(cx, cz, r, r * 0.6, 0, 0.3, 0.4, 0xFF80849A, 0xFF80849A);
                    Scenery.island(cx, cz + 1, r * 0.6, r * 0.34, 0, 0.4, 0.5, 0xFF969AAC, 0xFF969AAC);
                }
                box(-196, 20, -92, 5, 40, 5, 0xFFE8ECF8);
                box(-178, 34, -92, 32, 20, 2, 0xFFE8304A);
                box(192, 16, -96, 40, 24, 30, 0xFFE8B83C);
                box(192, 34, -96, 24, 12, 20, 0xFFD8DCE8);
                box(120, 104, -170, 44, 44, 10, 0xFF3A8AE8); // earth
                box(126, 110, -162, 18, 16, 2, 0xFF48B858);
            }
            case 41 -> { // swamp
                under(0xFF23402A);
                oval(244, 130, 0xFF4E6A30, 0xFF2A2A18);
                for (int i = 0; i < 9; i++) Scenery.island((i * 97 % 380) - 190, (i * 61 % 170) - 85, 24, 12, 0.25, 0.3, 0.4, 0xFF2E4A34, 0xFF2E4A34);
                for (int i = 0; i < 6; i++) {
                    double px = -210 + i * 84;
                    box(px, 22, -112, 6, 44, 6, 0xFF3A6A2A);
                    box(px - 9, 50, -112, 16, 20, 14, 0xFFC02A48);
                    box(px + 9, 50, -112, 16, 20, 14, 0xFFC02A48);
                    box(px, 48, -104, 22, 4, 2, 0xFFF4F4E0);
                }
                for (int side = -1; side <= 1; side += 2) tree(side * 218, -30, 78, 0xFF3A2A18, 0xFF35592A);
            }
            case 42 -> { // dragon's lair
                under(0xFFC2360A);
                octagon(240, 122, 0xFF3A2430, 0xFF180C12);
                for (int i = 0; i < 16; i++) slab((i * 97 % 360) - 180, (i * 53 % 180) - 90, (i * 97 % 360) - 160, (i * 53 % 180) - 88, 0.15, 0xFFFF6A18);
                for (int side = -1; side <= 1; side += 2) {
                    pillar(side * 196, -98, 96, 0xFF2A1A28, 0xFF7A3AD0);
                    for (int k = 0; k < 14; k++) { // hoard of gold
                        box(side * (176 + k * 31 % 50), 3 + k % 3 * 5, 30 + k * 17 % 60, 12, 7, 10, k % 3 == 0 ? 0xFFFFE860 : 0xFFE8B020);
                    }
                }
            }
            case 43 -> { // flower meadow
                under(0xFF4A9A3C);
                oval(258, 138, 0xFF7AC850, 0xFF6A4A2C);
                for (int i = 0; i < 90; i++) {
                    double fx = (i * 97 % 440) - 220, fz = (i * 53 % 210) - 105;
                    slab(fx, fz, fx + 4, fz + 3, 0.2, new int[]{0xFFFF5070, 0xFFFFE040, 0xFFFFFFFF, 0xFFB060FF}[i % 4]);
                }
                for (int side = -1; side <= 1; side += 2) {
                    tree(side * 188, -100, 88, 0xFF7A5430, 0xFF48A848);
                    box(side * 172, 44, -82, 20, 26, 18, 0xFFE8A828); // hive
                    box(side * 172, 44, -72, 22, 4, 2, 0xFF8A5A14);
                }
            }
            case 44 -> { // haunted mansion roof
                rect(220, 108, 0xFF3A2E4A, 0xFF1E1828);
                for (int i = -8; i <= 8; i++) slab(i * 26, -108, i * 26 + 2, 108, 0.15, 0xFF2A2038);
                box(0, 40, -132, 200, 80, 30, 0xFF2E2440);
                box(0, 90, -132, 120, 20, 28, 0xFF1C1428);
                for (int k = -3; k <= 3; k++) box(k * 28, 44, -115, 12, 22, 2, (k * 7 + now / 900) % 4 == 0 ? 0xFF181020 : 0xFFFFC850);
                for (int side = -1; side <= 1; side += 2) {
                    box(side * 140, 58, -124, 44, 116, 36, 0xFF3A2E50);
                    box(side * 140, 124, -124, 52, 16, 42, 0xFF1C1428);
                    box(side * 140, 140, -124, 24, 16, 20, 0xFF1C1428);
                }
                box(150, 150, -170, 36, 36, 6, 0xFFF4F0D0); // moon
            }
            case 45 -> { // jungle river with lily pads
                under(0xFF17605A);
                rect(232, 112, 0xFF1E7A74, 0xFF0E4A48);
                for (int i = 0; i < 20; i++) {
                    double cx = (i * 97 % 390) - 195, cz = (i * 53 % 180) - 90;
                    Scenery.island(cx, cz, 28, 17, 0.06, 0.4, 0.5, 0xFF4EA83C, 0xFF35782A);
                    if (i % 5 == 0) slab(cx - 4, cz - 3, cx + 4, cz + 3, 0.6, 0xFFFF90C8);
                }
                for (int i = 0; i < 7; i++) tree(-222 + i * 74, -132, 70 + i * 23 % 40, 0xFF4A3220, 0xFF227A38);
            }
            case 46 -> { // geyser basin
                under(0xFF3A5A38);
                oval(254, 136, 0xFFD8CCA8, 0xFF8A7048);
                for (int i = 0; i < 8; i++) {
                    double cx = (i * 113 % 360) - 180, cz = (i * 67 % 160) - 80;
                    Scenery.island(cx, cz, 28, 17, 0.1, 0.3, 0.4, 0xFFE89030, 0xFFE89030);
                    Scenery.island(cx, cz, 20, 12, 0.1, 0.4, 0.5, 0xFF30B8C8, 0xFF30B8C8);
                }
                for (int i = 0; i < 9; i++) tree(-220 + i * 55, -120 - i % 2 * 16, 54 + i * 31 % 30, 0xFF5A3A22, 0xFF2E6A48);
            }
            case 47 -> { // castle under siege
                under(0xFF4A7A38);
                rect(220, 104, 0xFF8A8478, 0xFF4A4640);
                for (int i = -7; i <= 7; i++) slab(i * 30, -104, i * 30 + 1.2, 104, 0.15, 0xFF68645A);
                for (int i = 0; i < 9; i++) {
                    box(-200 + i * 50, 24, -114, 50, 48, 18, 0xFF9A948A);
                    box(-200 + i * 50, 54, -114, 22, 14, 18, 0xFFA8A298);
                }
                for (int side = -1; side <= 1; side += 2) {
                    box(side * 232, 46, -96, 44, 92, 40, 0xFF8A8478);
                    box(side * 232, 100, -96, 54, 18, 48, 0xFF2F5AC0);
                    box(side * 232, 118, -96, 30, 18, 28, 0xFF2F5AC0);
                }
            }
            case 48 -> { // sawmill
                rect(238, 110, 0xFFC89858, 0xFF6A4420);
                for (int i = -7; i <= 7; i++) slab(-238, i * 15, 238, i * 15 + 1.4, 0.15, 0xFF9A7038);
                for (int k = -1; k <= 1; k += 2) slab(-238, k * 38 - 3, 238, k * 38 + 3, 0.2, 0xFF55575E);
                for (int i = 0; i < 4; i++) {
                    double px = -170 + i * 110;
                    for (int k = 0; k < 3; k++) box(px, 8 + k * 14, -112, 76 - k * 22, 14, 20, k % 2 == 0 ? 0xFF8A5A2E : 0xFF7A4C26);
                    box(px + 40, 9, -104, 4, 18, 18, 0xFFE8C890);
                }
                house(-214, -40);
                house(214, -40);
            }
            default -> { // night fairground
                octagon(250, 124, 0xFF3A2A5A, 0xFF181030);
                for (int i = -6; i <= 6; i++) slab(i * 34 - 2, -90, i * 34 + 2, 90, 0.15, i % 2 == 0 ? 0xFF6A48A8 : 0xFFA84888);
                for (int i = 0; i < 16; i++) { // big wheel
                    double a = i * TAU / 16 + now / 2600.0;
                    box(-130 + Math.cos(a) * 66, 78 + Math.sin(a) * 66, -140, 13, 13, 6, ArenaShade.crowd(i));
                    box(-130 + Math.cos(a) * 33, 78 + Math.sin(a) * 33, -142, 5, 5, 3, 0xFFD8DCE8);
                }
                for (int i = 0; i < 4; i++) {
                    double px = 30 + i * 58;
                    box(px, 16, -116, 46, 32, 24, i % 2 == 0 ? 0xFFE8304A : 0xFF2FA8E0);
                    box(px, 37, -116, 54, 10, 30, 0xFFF4F4F4);
                    box(px, 46, -116, 30, 8, 20, i % 2 == 0 ? 0xFFE8304A : 0xFF2FA8E0);
                }
                for (int i = 0; i < 16; i++) box(-225 + i * 30, 70 + Math.sin(i * 0.8) * 5, -108, 5, 5, 5,
                        (now / 300 + i) % 2 == 0 ? 0xFFFFF0A0 : ArenaShade.crowd(i));
            }
        }
    }

    private static void house(double px, double pz) {
        box(px, 20, pz, 36, 40, 30, 0xFF8A3A2A);
        box(px, 45, pz, 44, 10, 36, 0xFF4A2418);
    }

    // ---------------------------------------------------------------- the dangers

    /** The thing itself, standing at (x, y, z). dir is the way it is heading, -1 or 1. */
    private static void thing(int game, double x, double y, double z, double dir) {
        double spin = now / 90.0;
        switch (game) {
            case 24 -> { // train
                for (int car = 0; car < 3; car++) {
                    double cx = x - dir * car * 66;
                    box(cx, y + 28, z, 62, 36, 34, car == 0 ? 0xFFC02A28 : 0xFF2A5AB0);
                    box(cx, y + 50, z, 54, 8, 30, 0xFF25262C);
                    for (int w = -1; w <= 1; w += 2) box(cx + w * 20, y + 8, z + 16, 15, 15, 5, 0xFF17181C);
                    for (int w = -1; w <= 1; w++) box(cx + w * 17, y + 33, z + 18, 11, 11, 2, 0xFFFFE890);
                }
                box(x + dir * 34, y + 20, z, 6, 16, 32, 0xFFFFD21E);
                box(x + dir * 12, y + 64, z, 12, 22, 12, 0xFF17181C);
                for (int k = 0; k < 4; k++) box(x - dir * k * 16, y + 82 + k * 9, z, 12 + k * 4, 11, 10, 0x80E8E8F0);
            }
            case 25 -> { // bull
                double run = Math.sin(spin) * 5;
                box(x, y + 24, z, 44, 24, 24, 0xFF4A2A1C);
                box(x + dir * 30, y + 30, z, 20, 20, 20, 0xFF3A2016);
                for (int k = -1; k <= 1; k += 2) {
                    box(x + dir * 34, y + 43, z + k * 13, 5, 12, 5, 0xFFF4ECD8);
                    box(x + dir * 41, y + 32, z + k * 6, 2, 4, 4, 0xFFFF2020);
                    box(x + k * 15 + run * k, y + 7, z + 7, 7, 15, 7, 0xFF2A1810);
                    box(x + k * 15 - run * k, y + 7, z - 7, 7, 15, 7, 0xFF2A1810);
                }
                box(x - dir * 28, y + 30, z, 14, 4, 4, 0xFF2A1810);
            }
            case 26 -> { // rolling boulder
                for (int k = 0; k < 8; k++) {
                    double a = k * TAU / 8 + x / 24.0 * dir;
                    box(x + Math.cos(a) * 17, y + 28 + Math.sin(a) * 17, z, 22, 22, 36, k % 2 == 0 ? 0xFF7A7468 : 0xFF625C52);
                }
                box(x, y + 28, z + 4, 40, 40, 36, 0xFF8A8478);
            }
            case 27 -> { // speeding car
                box(x, y + 17, z, 58, 16, 30, 0xFFE8A81E);
                box(x - dir * 5, y + 32, z, 30, 14, 26, 0xFF8CD0F8);
                box(x - dir * 5, y + 41, z, 30, 4, 28, 0xFFE8A81E);
                for (int w = -1; w <= 1; w += 2) box(x + w * 19, y + 8, z + 14, 14, 14, 7, 0xFF17181C);
                box(x + dir * 30, y + 18, z + 9, 3, 7, 8, 0xFFFFFFE0);
                box(x + dir * 30, y + 18, z - 9, 3, 7, 8, 0xFFFFFFE0);
            }
            case 28 -> { // runaway minecart full of TNT
                box(x, y + 20, z, 40, 24, 28, 0xFF6A6E7A);
                box(x, y + 34, z, 44, 5, 32, 0xFF9297A2);
                for (int k = -1; k <= 1; k++) box(x + k * 12, y + 44, z, 10, 16, 14, 0xFFD9363E);
                box(x, y + 44, z + 8, 34, 5, 1, 0xFFF4F4F4);
                for (int w = -1; w <= 1; w += 2) box(x + w * 14, y + 6, z + 14, 12, 12, 5, 0xFF25272E);
                box(x, y + 56 + Math.sin(spin) * 2, z, 5, 6, 5, 0xFFFFD040);
            }
            case 29 -> { // steamroller
                for (int k = 0; k < 2; k++) box(x + dir * 20, y + 16, z, k == 0 ? 30 : 22, k == 0 ? 22 : 32, 48, 0xFF8C93A6);
                box(x - dir * 18, y + 28, z, 34, 22, 34, 0xFFFFC414);
                box(x - dir * 22, y + 50, z, 22, 22, 26, 0xFF8CC8F0);
                box(x - dir * 22, y + 63, z, 30, 4, 32, 0xFFFFC414);
                box(x - dir * 26, y + 12, z + 20, 26, 26, 8, 0xFF25272E);
                box(x - dir * 2, y + 50, z, 7, 20, 7, 0xFF25272E);
            }
            case 30 -> { // grand piano
                box(x, y + 30, z, 58, 18, 40, 0xFF131316);
                box(x - 4, y + 44, z - 6, 50, 5, 30, 0xFF22222A);
                box(x, y + 30, z + 23, 50, 5, 8, 0xFFF8F8F8);
                for (int k = -5; k <= 5; k += 2) box(x + k * 4.4, y + 33, z + 25, 3, 2, 5, 0xFF101014);
                for (int w = -1; w <= 1; w += 2) box(x + w * 22, y + 11, z + 12, 6, 22, 6, 0xFF131316);
            }
            case 31 -> { // dinosaur foot
                box(x, y + 12, z, 46, 22, 42, 0xFF4A7A3A);
                for (int k = -1; k <= 1; k++) {
                    box(x + k * 16, y + 7, z + 27, 13, 12, 16, 0xFF426E34);
                    box(x + k * 16, y + 5, z + 38, 7, 8, 8, 0xFFF0E8D0);
                }
                box(x, y + 52, z - 6, 28, 62, 26, 0xFF548A42);
                box(x, y + 100, z - 8, 38, 36, 32, 0xFF4A7A3A);
            }
            case 32 -> { // huge icicle
                for (int k = 0; k < 6; k++) box(x, y + 7 + k * 14, z, 6 + k * 7, 15, 6 + k * 6, k % 2 == 0 ? 0xD0C8F0FF : 0xD090D8FF);
            }
            case 33 -> { // swinging axe
                double lean = Math.sin(spin * 0.7) * 6;
                box(x, y + 82, z, 6, 110, 6, 0xFF6A4628);
                box(x + dir * 14 + lean, y + 30, z, 30, 42, 7, 0xFFC8CCD8);
                box(x + dir * 31 + lean, y + 30, z, 8, 56, 5, 0xFFF4F6FC);
                box(x - dir * 12 + lean, y + 30, z, 20, 22, 7, 0xFF8C93A6);
                box(x + dir * 30 + lean, y + 16, z + 4, 6, 16, 2, 0xFFA00000);
            }
            case 34 -> { // giant fist
                box(x, y + 26, z, 50, 42, 40, 0xFFE8B088);
                for (int k = -1; k <= 2; k++) box(x + k * 12 - 6, y + 12, z + 23, 11, 26, 9, 0xFFDCA078);
                box(x - 30, y + 24, z + 6, 14, 22, 22, 0xFFDCA078);
                box(x, y + 66, z, 38, 40, 30, 0xFFE8B088);
                box(x, y + 94, z, 48, 20, 38, 0xFFFFD040);
            }
            case 35 -> { // shipping crate
                box(x, y + 25, z, 50, 50, 44, 0xFFB07C44);
                for (int k = -1; k <= 1; k += 2) {
                    box(x + k * 22, y + 25, z + 23, 6, 50, 2, 0xFF7A5028);
                    box(x, y + 25 + k * 22, z + 23, 50, 6, 2, 0xFF7A5028);
                }
                box(x, y + 25, z + 24, 22, 12, 1, 0xFFD9363E);
                box(x, y + 110, z, 3, 120, 3, 0xFF25272E);
            }
            case 36 -> { // giant gumdrop
                box(x, y + 14, z, 52, 28, 46, 0xFFFF3A80);
                box(x, y + 36, z, 40, 18, 36, 0xFFFF5A98);
                box(x, y + 50, z, 24, 12, 22, 0xFFFF80B0);
                for (int k = 0; k < 7; k++) box(x - 20 + k * 7, y + 12 + k * 13 % 30, z + 25, 3, 3, 2, 0xFFFFFFFF);
            }
            case 37 -> { // zombie bursting out
                box(x, y + 22, z - 2, 22, 30, 12, 0xFF2A8A8A);
                box(x, y + 47, z - 2, 20, 20, 18, 0xFF5A9A48);
                for (int k = -1; k <= 1; k += 2) {
                    box(x + k * 5, y + 49, z + 8, 5, 4, 2, 0xFF101810);
                    box(x + k * 16, y + 34, z + 8, 8, 8, 30, 0xFF5A9A48);
                    box(x + k * 16, y + 34, z + 25, 10, 9, 6, 0xFF3A6A30);
                }
                for (int k = 0; k < 6; k++) box(x + Math.cos(k) * 26, y + 4, z + Math.sin(k) * 18, 10, 8, 10, 0xFF4A3420);
            }
            case 38 -> { // tentacle
                for (int k = 0; k < 8; k++) {
                    double sway = Math.sin(spin * 0.5 + k * 0.6) * k * 2.4;
                    box(x + 18 * dir + sway - dir * Math.max(0, k - 4) * 9, y + 6 + k * 11, z, 24 - k * 2, 13, 22 - k * 2, 0xFF9A3A8A);
                    box(x + 18 * dir + sway - dir * Math.max(0, k - 4) * 9, y + 6 + k * 11, z + 12 - k, 8, 7, 3, 0xFFFFA8D8);
                }
            }
            case 39 -> { // hands of sand
                for (int k = -1; k <= 1; k += 2) {
                    box(x + k * 20, y + 18, z, 12, 36, 12, 0xFFC89A50);
                    for (int f = -1; f <= 1; f++) box(x + k * 20 + f * 6 - k * 5, y + 42, z, 5, 16, 5, 0xFFB88838);
                }
                for (int k = 0; k < 10; k++) {
                    double a = k * TAU / 10 + spin * 0.3;
                    box(x + Math.cos(a) * 30, y + 3, z + Math.sin(a) * 18, 11, 6, 8, k % 2 == 0 ? 0xFFA87E38 : 0xFFD8AC58);
                }
            }
            case 40 -> { // black hole
                for (int k = 0; k < 18; k++) {
                    double a = k * TAU / 18 + spin * 0.6, r = 24 + k % 3 * 10;
                    box(x + Math.cos(a) * r, y + 88 + Math.sin(a) * r * 0.45, z + Math.sin(a) * 14, 9, 7, 7,
                            k % 2 == 0 ? 0xFFB050FF : 0xFFFF8A30);
                }
                box(x, y + 88, z + 16, 30, 30, 20, 0xFF000000);
            }
            case 41 -> { // flytrap jaws
                double gape = 12 + Math.abs(Math.sin(spin * 0.4)) * 10;
                for (int k = -1; k <= 1; k += 2) {
                    box(x + k * gape, y + 26, z, 12, 50, 36, 0xFF3A8A34);
                    box(x + k * (gape - 6), y + 26, z, 2, 42, 30, 0xFFC02A48);
                    for (int f = 0; f < 5; f++) box(x + k * (gape - 2), y + 55, z - 16 + f * 8, 5, 12, 4, 0xFFF4F4D8);
                }
                box(x, y + 4, z, 40, 8, 30, 0xFF2E6A28);
            }
            case 42 -> { // dragon
                double flap = Math.sin(spin * 0.45) * 16;
                box(x, y + 20, z, 54, 26, 26, 0xFF2A1438);
                box(x + dir * 38, y + 24, z, 24, 20, 20, 0xFF34184A);
                box(x + dir * 54, y + 18, z, 14, 10, 14, 0xFF34184A);
                box(x + dir * 44, y + 30, z + 11, 5, 5, 2, 0xFFFF40FF);
                for (int k = 1; k <= 3; k++) {
                    box(x - dir * (26 + k * 13), y + 18 + k * 2, z, 16 - k * 3, 12 - k * 2, 12 - k * 2, 0xFF2A1438);
                    box(x - 6, y + 32 + flap * k / 3, z + k * 16, 38 - k * 7, 4, 16, 0xFF6A2A9A);
                    box(x - 6, y + 32 + flap * k / 3, z - k * 16, 38 - k * 7, 4, 16, 0xFF6A2A9A);
                }
            }
            case 43 -> { // one bee
                box(x, y, z, 11, 9, 9, 0xFFFFC820);
                box(x - 2, y, z, 3, 10, 10, 0xFF1A1408);
                box(x + dir * 6, y, z, 5, 7, 7, 0xFF1A1408);
                box(x, y + 7 + Math.sin(spin * 2 + x) * 2, z, 7, 2, 11, 0x90FFFFFF);
            }
            case 44 -> { // one bat
                double flap = Math.sin(spin + x * 0.1) * 5;
                box(x, y, z, 7, 8, 7, 0xFF171020);
                box(x - 9, y + flap, z, 12, 4, 3, 0xFF2E2440);
                box(x + 9, y + flap, z, 12, 4, 3, 0xFF2E2440);
                box(x, y + 2, z + 4, 4, 1, 1, 0xFFFF3030);
            }
            case 45 -> { // one piranha
                box(x, y, z, 13, 10, 7, 0xFF4A7A8A);
                box(x + dir * 2, y - 3, z, 11, 4, 8, 0xFFD9363E);
                box(x + dir * 7, y - 1, z, 3, 5, 6, 0xFFF4F4F4);
                box(x - dir * 9, y, z, 6, 11, 2, 0xFF2E5260);
            }
            case 46 -> { // geyser
                for (int k = 0; k < 9; k++) {
                    double wob = Math.sin(spin + k) * 3;
                    box(x + wob, y + k * 14, z, 16 + k * 2, 15, 14 + k, k % 2 == 0 ? 0xC0D8F4FF : 0xC0FFFFFF);
                }
            }
            case 47 -> { // cannonball
                box(x, y + 24, z, 26, 26, 22, 0xFF1C1D22);
                box(x, y + 24, z + 2, 32, 16, 20, 0xFF25262C);
                box(x - 6, y + 31, z + 14, 6, 6, 2, 0xFF8C93A6);
                for (int k = 1; k <= 4; k++) box(x - dir * k * 16, y + 24, z, 16 - k * 3, 16 - k * 3, 8, 0x90FF8A18);
            }
            case 48 -> { // saw blade
                for (int k = 0; k < 12; k++) {
                    double a = k * TAU / 12 + spin * dir;
                    box(x + Math.cos(a) * 30, y + 30 + Math.sin(a) * 30, z, 10, 10, 5, 0xFFF4F6FC);
                }
                box(x, y + 30, z, 46, 34, 4, 0xFFB8BEC8);
                box(x, y + 30, z, 34, 46, 4, 0xFFB8BEC8);
                box(x, y + 30, z + 3, 12, 12, 3, 0xFF55575E);
                box(x + dir * 12, y + 18, z + 4, 10, 8, 2, 0xFFA00000);
            }
            default -> { // giant rocket
                box(x, y + 40, z, 18, 44, 18, 0xFFE8304A);
                box(x, y + 40, z + 1, 20, 10, 18, 0xFFF4F4F4);
                box(x, y + 68, z, 14, 12, 14, 0xFFFFD040);
                box(x, y + 79, z, 6, 10, 6, 0xFFFFD040);
                box(x, y + 12, z, 5, 24, 5, 0xFF8A5A2E);
                box(x, y - 4 + Math.sin(spin * 3) * 3, z, 10, 18, 10, 0xFFFF8A18);
            }
        }
    }

    /** The danger on its way to the spot, arriving at HIT and carrying on after. */
    static void attack(Scene3D scene, int game, double px, double pz, double t, int gone, long time) {
        s = scene;
        now = time;
        double in = Math.min(1, t / HIT), after = Math.max(0, (t - HIT) / (1 - HIT));
        double side = gone % 2 == 0 ? -1 : 1;
        switch (ALL[game - FIRST].kind) {
            case CHARGE -> {
                if (t < 0.15) return;
                double come = Math.min(1, (t - 0.15) / (HIT - 0.15));
                double x = t < HIT ? px + side * 380 * (1 - come * come) : px - side * 380 * after;
                thing(game, x, 0, pz, -side);
            }
            case FALL -> {
                if (t < 0.22) return;
                double drop = Math.min(1, (t - 0.22) / (HIT - 0.22));
                thing(game, px, t < HIT ? 240 * (1 - drop * drop) : 0, pz, side);
            }
            case GRAB -> {
                // it comes up out of the ground just beside them, then drags them down
                double grow = t < HIT ? Math.max(0, (in - 0.5) * 2) : 1 - Math.max(0, after - 0.6) * 2.5;
                if (grow > 0.05) thing(game, px, -46 * (1 - grow), pz - 4, side);
            }
            case FLAME -> {
                double x = px + side * (260 * (1 - Math.min(1, in * 1.4)) - 70) - (t > 0.85 ? side * (t - 0.85) * 1400 : 0);
                thing(game, x, 92, pz - 20, -side);
                if (t > 0.42 && t < 0.86) {
                    for (int k = 0; k < 14; k++) {
                        double f = (now / 260.0 + k / 14.0) % 1;
                        double reach = Math.min(1, (t - 0.42) / 0.16);
                        box(x - side * 60 + (px - (x - side * 60)) * f * reach + Math.sin(k * 7 + now / 70.0) * f * 16,
                                108 - 104 * f * reach, pz - 20 + 20 * f, 6 + f * 18, 6 + f * 16, 6 + f * 12,
                                k % 3 == 0 ? 0xE0FF40C0 : k % 3 == 1 ? 0xE0FF8A18 : 0xE0FFE040);
                    }
                }
            }
            case SWARM -> {
                for (int k = 0; k < 18; k++) {
                    double a = k * 2.4 + now / (130.0 + k % 4 * 30), far = 16 + k % 5 * 5 + 200 * (1 - in);
                    double lift = game == 45 ? 8 + Math.abs(Math.sin(now / 150.0 + k)) * 40 * in : 20 + k % 6 * 7 + Math.sin(a * 2) * 6;
                    double leave = Math.max(0, after - 0.65) * 500;
                    thing(game, px + Math.cos(a) * (far + leave), lift + leave * 0.4, pz + Math.sin(a) * far * 0.5, Math.sin(a) < 0 ? 1 : -1);
                }
            }
            default -> {
                if (game == 40) {
                    if (t > 0.2) thing(game, px, -(1 - Math.min(1, (t - 0.2) / 0.25)) * 40, pz - 20, side);
                } else if (game == 46) {
                    double up = t < HIT ? (in > 0.75 ? (in - 0.75) : 0) : Math.max(0, 1 - Math.max(0, after - 0.55) * 2.2);
                    if (up > 0.02) thing(game, px, -130 * (1 - up), pz - 6, side);
                } else { // the rocket comes in low, grabs them and carries them off
                    double x = t < HIT ? px + side * 240 * (1 - in * in) : px;
                    thing(game, x, t < HIT ? 4 : after * after * 300, pz - 8, -side);
                    if (after > 0.7) {
                        double big = (after - 0.7) / 0.3;
                        for (int k = 0; k < 20; k++) {
                            double a = k * TAU / 20;
                            box(px + Math.cos(a) * big * 80, 150 + Math.sin(a) * big * 60, pz, 7, 7, 7, ArenaShade.crowd(k));
                        }
                    }
                }
            }
        }
    }

    /** What happens to the one who was hit. t runs 0 to 1 from the moment of impact. */
    static void struck(Scene3D scene, int game, int i, double px, double pz, double size, double t, int side) {
        s = scene;
        double dir = -side;
        switch (ALL[game - FIRST].kind) {
            case CHARGE -> { // sent flying
                Arena.figure(i, Arena.at(px + dir * t * 190, Math.sin(Math.min(1, t * 1.15) * Math.PI) * 80,
                        pz + t * 20, t * 9, size).turnZ(-dir * t * 7), Math.sin(t * 30), 2.8);
            }
            case FALL -> { // flattened
                double flat = Math.min(1, t * 6);
                Arena.figure(i, Arena.at(px, 0.6, pz + 34, 0, size).scale(1 + flat * 1.2, 1 - flat * 0.88, 1 + flat), 0, 0);
            }
            case GRAB -> { // pulled under, struggling
                double left = Math.max(0.05, 1 - t * 1.15);
                Arena.figure(i, Arena.at(px + Math.sin(t * 40) * 3, 0, pz + 12, t * 3, size).scale(1, left, 1),
                        Math.sin(t * 45), 2.8);
            }
            case FLAME -> { // burned to a crisp and toppling
                Arena.figure(i, Arena.at(px, 0, pz, 0, size * (1 - t * 0.25)).turnZ(Math.max(0, t - 0.35) * 2.4), Math.sin(t * 50) * (1 - t), 2.8 * (1 - t));
                for (int k = 0; k < 10; k++) {
                    double f = (t * 3 + k / 10.0) % 1;
                    s.box(px + Math.sin(k * 2.4) * 12, f * 55, pz + 6 + Math.cos(k * 2.4) * 6, 7 * (1 - f) + 2,
                            9 * (1 - f) + 2, 5, k % 2 == 0 ? 0xFFFF8A18 : 0xFFFFD040);
                }
            }
            case SWARM -> { // thrashing, then down
                double fall = Math.max(0, t - 0.5) * 2;
                Arena.figure(i, Arena.at(px + Math.sin(t * 60) * 4 * (1 - fall), 0, pz, t * 6, size).turnZ(fall * Math.PI / 2),
                        Math.sin(t * 50), 2.6 * (1 - fall));
            }
            default -> {
                if (game == 40) { // stretched up into the black hole
                    Arena.figure(i, Arena.at(px, t * 78, pz - t * 16, t * 22, size * (1 - t * 0.75)).scale(1 - t * 0.4, 1 + t, 1), 0, 2.8);
                } else if (game == 46) {
                    Arena.figure(i, Arena.at(px, Math.sin(Math.min(1, t * 1.05) * Math.PI) * 125, pz + t * 14, t * 8, size).turnX(t * 9), Math.sin(t * 20), 2.8);
                } else {
                    Arena.figure(i, Arena.at(px, t * t * 300 + 8, pz, t * 14, size * (1 - t * 0.3)), Math.sin(t * 30), 2.8);
                }
            }
        }
    }

    /** What is left behind, under the pool of blood. */
    static void remains(Scene3D scene, int game, int i, double px, double pz, double size) {
        s = scene;
        switch (ALL[game - FIRST].kind) {
            case FALL -> slab(px - 18 * size, pz - 10 * size, px + 18 * size, pz + 10 * size, 0.42, 0x70101010);
            case GRAB -> { // one hand still reaching out
                slab(px - 13 * size, pz - 7 * size, px + 13 * size, pz + 7 * size, 0.44, 0xC0181008);
                s.box(px, 6 * size, pz, 4 * size, 12 * size, 4 * size, 0xFFC68C6C);
                s.box(px, 13 * size, pz, 7 * size, 4 * size, 3 * size, 0xFFC68C6C);
            }
            case FLAME -> {
                slab(px - 15 * size, pz - 9 * size, px + 15 * size, pz + 9 * size, 0.44, 0xB0080406);
                s.box(px, 3, pz, 20 * size, 5, 11 * size, 0xFF1A1418);
            }
            case LAUNCH -> slab(px - 12 * size, pz - 8 * size, px + 12 * size, pz + 8 * size, 0.44, 0x90080808);
            default -> {
                s.box(px - 9 * size, 2, pz + 3, 12 * size, 4, 5 * size, 0xFF2C3A8C); // a lost leg
                s.box(px + 7 * size, 2, pz - 4, 10 * size, 4, 5 * size, 0xFFC68C6C); // and an arm
            }
        }
    }
}
