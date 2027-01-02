package me.donutprofit;

/** The choices for how lyrics look and move. No Minecraft code in here. */
final class LyricStyle {
    /** Name shown on the button, and the font it loads. */
    static final String[][] FONTS = {
            {"Razor", "donutprofit:razor"},
            {"Rage", "donutprofit:rage"},
            {"Impact", "donutprofit:anton"},
            {"Heavy", "donutprofit:archivo"},
            {"Dots", "donutprofit:dots"},
            {"Cloud", "donutprofit:cloud"},
            {"Distorted", "donutprofit:distorted"},
            {"Fire", "donutprofit:fire"},
            {"Fluid", "donutprofit:fluid"},
            {"Goop", "donutprofit:goop"},
            {"Pixel", "donutprofit:pixel"},
            {"Pix Outline", "donutprofit:pixout"},
            {"Simplified", "donutprofit:simplified"},
            {"Sketch", "donutprofit:sketch"},
            {"Rough", "donutprofit:rough"},
            {"Trippy", "donutprofit:trippy"},
            {"Structured", "donutprofit:structured"},
            {"Minecraft", "minecraft:default"}, {"Runes", "minecraft:illageralt"},
            {"Enchanting", "minecraft:alt"}, {"Unicode", "minecraft:uniform"},
            {"Scratch", "donutprofit:scratch"}, {"Claw", "donutprofit:claw"}, {"Bolt", "donutprofit:bolt"},
            {"Blade", "donutprofit:blade"},
            {"Clean", "donutprofit:clean"}, {"Classic", "donutprofit:classic"}, {"Smooth", "donutprofit:smooth"},
            {"Soft", "donutprofit:soft"}};

    static final String[] ANIMS = {"None", "Fade", "Slide Up", "Slide Down", "Slide Left", "Slide Right",
            "Zoom", "Pop", "Typewriter", "Wave", "Flip", "Drop", "Slam", "Shake", "Glitch",
            "Bounce", "Stretch", "Swing", "Spin"};

    static final int RAINBOW = -1, NEON = -2;

    /** Cyan, white and pink flowing into each other. "at" goes round once from 0 to 1. */
    static int neon(double at) {
        int[] stops = {0x00F0FF, 0xFFFFFF, 0xFF2FD0, 0xFFFFFF};
        double t = (at - Math.floor(at)) * stops.length;
        int i = (int) t % stops.length, a = stops[i], b = stops[(i + 1) % stops.length];
        double f = t - (int) t;
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int from = a >> shift & 255, to = b >> shift & 255;
            out |= (int) Math.round(from + (to - from) * f) << shift;
        }
        return out;
    }
    static final int[] COLORS = {0xFFFFFF, 0x1DB954, 0x55FFFF, 0x3B82F6, 0xA855F7, 0xFF4FD8, 0xFF4444,
            0xFF9F1C, 0xFFE045, 0x7CFF4F, RAINBOW, NEON};

    record Preset(String name, int font, int color, boolean glow, int in, int out, int size, boolean box,
                  boolean around) {}

    static final Preset[] PRESETS = {
            new Preset("Word Flow", 28, 0xFFFFFF, false, 1, 1, 175, false, false), // one soft word at a time
            new Preset("White Razor", 0, 0xFFFFFF, true, 12, 6, 170, false, false),
            new Preset("Neon", 1, NEON, true, 12, 6, 170, false, false),
            new Preset("Neon Razor", 0, NEON, true, 13, 4, 170, false, false),
            new Preset("Inferno", 7, 0xFF9F1C, true, 13, 10, 180, false, false),
            new Preset("Acid Goop", 9, 0x7CFF4F, true, 11, 11, 170, false, false),
            new Preset("Ice Fluid", 8, 0x55FFFF, true, 9, 1, 170, false, false),
            new Preset("Cloud Nine", 5, 0xFFFFFF, true, 1, 1, 160, false, false),
            new Preset("Gold Pixel", 10, 0xFFE045, true, 7, 6, 170, false, false),
            new Preset("Trip Out", 15, NEON, true, 6, 6, 190, false, false),
            new Preset("Demon", 6, 0xFF2D2D, true, 13, 10, 180, false, false),
            new Preset("Bass Drop", 2, RAINBOW, true, 12, 6, 190, false, false),
            new Preset("Glitched", 16, 0x55FFFF, true, 14, 14, 170, false, false),
            new Preset("Scratched", 21, 0xFFFFFF, true, 14, 13, 190, false, false),
            new Preset("Clawed", 22, 0xFF3030, true, 12, 10, 190, false, false),
            new Preset("Lightning", 23, 0x55FFFF, true, 13, 14, 190, false, false),
            new Preset("Neon Blade", 24, NEON, true, 13, 4, 190, false, false)};

    /** Where and how to draw a line: offsets, scale, see-through-ness and how much of the text shows. */
    record Move(float dx, float dy, float sx, float sy, float alpha, float shown) {}

    /** p runs 0 to 1: while coming on, or while leaving. */
    static Move move(int anim, float p, boolean leaving) {
        p = Math.max(0F, Math.min(1F, p));
        float eased = 1 - (1 - p) * (1 - p) * (1 - p);
        float there = leaving ? 1 - p : eased; // how much of the line is "on screen"
        float away = 1 - there, way = leaving ? -1 : 1;
        float dx = 0, dy = 0, sx = 1, sy = 1, alpha = there, shown = 1;
        switch (anim) {
            case 0 -> alpha = leaving ? 0 : 1;
            case 2 -> dy = way * away * 14;
            case 3 -> dy = -way * away * 14;
            case 4 -> dx = way * away * 60;
            case 5 -> dx = -way * away * 60;
            case 6 -> sx = sy = leaving ? 1 + p * 0.7F : 0.3F + 0.7F * eased;
            case 7 -> { // overshoots, then settles
                float q = p - 1;
                sx = sy = leaving ? there : 1 + 2.7F * q * q * q + 1.7F * q * q;
                alpha = leaving ? there : Math.min(1, p * 3);
            }
            case 8 -> {
                alpha = 1;
                shown = leaving ? 1 - p : p;
            }
            case 10 -> sy = there;
            case 11 -> { // falls in and bounces; falls away
                if (leaving) {
                    dy = p * p * 24;
                } else {
                    float b = p < 0.6F ? 1 - (p / 0.6F) * (p / 0.6F) : 0.18F * (float) Math.sin((p - 0.6F) / 0.4F * Math.PI);
                    dy = -b * 22;
                    alpha = Math.min(1, p * 3);
                }
            }
            case 12 -> { // slams down from huge
                sx = sy = leaving ? 1 + p : 1 + (1 - eased) * 2.6F;
                alpha = leaving ? there : Math.min(1, p * 4);
            }
            case 15 -> { // bounces up and down into place
                dy = leaving ? -p * 20 : -(float) Math.abs(Math.cos(p * Math.PI * 2.5)) * (1 - p) * 22;
                alpha = leaving ? there : Math.min(1, p * 3);
            }
            case 16 -> { // stretched wide and thin, then snaps back
                sx = 1 + away * 1.6F;
                sy = 1 - away * 0.7F;
            }
            case 17 -> { // swings in from one side and rocks
                dx = leaving ? p * 40 : (float) Math.sin(p * Math.PI * 3) * (1 - p) * 30;
                alpha = leaving ? there : Math.min(1, p * 3);
            }
            case 18 -> { // turns over and over on the spot
                sx = (float) Math.cos(away * Math.PI * 3);
                if (Math.abs(sx) < 0.08F) sx = 0.08F;
                sy = 0.6F + 0.4F * there;
            }
            default -> { // fade, shake, glitch and wave which lifts each letter on its own
            }
        }
        return new Move(dx, dy, sx, sy, alpha, shown);
    }
}
