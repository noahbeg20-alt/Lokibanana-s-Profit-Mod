package me.donutprofit;

import net.minecraft.client.gui.GuiGraphics;

/** Little 7x7 pictures for the games, in the same order as Games.NAMES. */
final class Icons {
    // . empty, # main colour, o white, x red
    private static final String[] ART = {
            "..###...#o#o#.##o#o###ooooo###o#o##.#o#o#...###..", // wheel
            "..ooo..########o########o#################.......", // case
            "ooooooooxo#oxooxo#oxoooooooo.#####..#####........", // slots
            "..oxox#..xoxo#..oxox#..#......#......#.....###...", // race
            "x.....x.x...x...x.x.....x.....x.x...x...x.x.....x", // knockout
            "..###....###.....o.....ooo...ooooo.ooooooo.......", // spotlight
            "...o.....###....#o#....###...#####..#.x.#....x...", // rockets
            "...x.....xx.....xxx...xx#xx..x###x.xx###xx.xxxxx.", // lava
            "...o......o....ooooo.o..o..oo.....o..###....###..", // claw
            "..###...#ooo#.##o#o####ooo#########.#####...###..", // lottery
            ".....x.....o....###...#####..##o##..#####...###..", // bomb
            "......x....xx....xx...###x..#####..##o##...###...", // meteors
            "..###...#o###..#####..#####...###.....o.....o....", // balloons
            "...###...###...###....#####....##....##....##....", // lightning
            "..ooo...o...o.o.###.oo.###.oo.###.o.o...o...ooo..", // sumo
            "...x............o.o..........o.o.o........#.#.#.#", // plinko
            "..........#.....##....###...####...o#####o.ooooo.", // shark
            ".........ooo...ooooo.#######.#####...o.o...o...o.", // ufo
            "ooooooo.#####....##.....##....####.#######.......", // anvils
            "#######.ooooo..#####...ooo.....##.....o.......#..", // tornado
            "...o....o.o.o...ooo..ooooooo..ooo...o.o.o....o...", // freeze
            "x.......x.......x.......x.......x.......x#....###", // laser
            "...oxx....o.....ooo....###...#####..#####.#######", // climb
            "oooooooo##x##oo#xxx#ooxxxxxoo#xxx#oo##x##oooooooo", // cards
    };

    static void draw(GuiGraphics g, int game, int x, int y, int scale, int color) {
        String art = ART[game];
        for (int i = 0; i < 49 && i < art.length(); i++) {
            char c = art.charAt(i);
            if (c == '.') continue;
            int px = x + i % 7 * scale, py = y + i / 7 * scale;
            g.fill(px, py, px + scale, py + scale, c == 'o' ? 0xFFFFFFFF : c == 'x' ? 0xFFFF4040 : color);
        }
    }
}
