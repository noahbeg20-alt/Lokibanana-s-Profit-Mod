package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** The inside of the win streak card. */
final class StreakCard {
    private static final int[] FROM = {0, 4, 10, 20};
    private static final String[] NAMES = {"", "RAMPAGE", "UNSTOPPABLE", "GODLIKE"};
    // dark, bright, pale: grey at zero, yellow from the first win (a title starts at 4)
    private static final int[] COLD = {0x666A75, 0x8A8F9C, 0xB9BECA}, YELLOW = {0xC98A00, 0xFFD400, 0xFFF08A};
    // above 5 each win moves on to the next of these
    private static final int[][] CYCLE = {
            {0xB80030, 0xFF2D55, 0xFF9AAE}, {0x0077CC, 0x00CFFF, 0xB0F0FF}, {0x6A12C8, 0xC038FF, 0xE8B4FF},
            {0x128A2E, 0x3CFF6A, 0xC0FFD0}, {0xC41A8A, 0xFF4FD8, 0xFFC0F0}, {0xC85000, 0xFF8A1E, 0xFFD8A0},
            {0x1A3CC8, 0x4A7CFF, 0xBCD0FF}, {0x008A7A, 0x1EFFD8, 0xC0FFF4}};

    private static int[] heat() {
        int streak = Settings.streak;
        return streak > 5 ? CYCLE[(streak - 6) % CYCLE.length] : streak > 0 ? YELLOW : COLD;
    }

    /** How solid the words are, 0 to 1, while they slide in and out of the card. */
    static float fade = 1F;

    static int solid(int color) {
        return Math.round((color >>> 24) * fade) << 24 | color & 0xFFFFFF;
    }

    private static int last = -1;
    private static long wonAt;

    private static int tier() {
        int t = 0;
        while (t + 1 < FROM.length && Settings.streak >= FROM[t + 1]) t++;
        return t;
    }

    /** 1 to 3 is a calm card: no outline, slam, shake or falling lines. */
    static boolean plain() {
        return tier() == 0;
    }

    /** The colour of the card's rim and glow. */
    static int color() {
        return heat()[1];
    }

    /** True for two seconds after the streak goes up, so the card stays on this side. */
    static boolean justWon() {
        if (last >= 0 && Settings.streak > last) wonAt = System.currentTimeMillis();
        last = Settings.streak;
        return System.currentTimeMillis() - wonAt < 2000;
    }

    static void draw(GuiGraphics g, Minecraft mc, int w, double profit) {
        long time = System.currentTimeMillis();
        int t = tier();
        int[] heat = heat();
        double won = Math.max(0, 1 - (time - wonAt) / 500.0); // 1 the moment of a win, fading out
        if (t == 0) won = 0;

        g.drawString(mc.font, "WIN STREAK", 8, 6, solid(0xFFFFFFFF));
        if (t > 0) {
            String name = NAMES[t];
            g.drawString(mc.font, name, w - 7 - mc.font.width(name), 5, solid(0xFF000000 | heat[1]));
        }

        // the number: huge, outlined, thumping, and it slams in on a new win
        float scale = (float) (2.0 * (1 + won * 0.6 + (t > 0 ? 0.05 * Math.pow(Math.abs(Math.sin(time / 260.0)), 8) : 0)));
        String number = String.valueOf(Settings.streak);
        g.pose().pushMatrix();
        g.pose().translate(11 + (float) (Math.sin(time / 17.0) * 3 * won), 36 + (float) (Math.cos(time / 13.0) * 2 * won));
        g.pose().scale(scale, scale);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (t > 0 && (dx != 0 || dy != 0)) g.drawString(mc.font, number, dx, -4 + dy, solid(0xFF000000 | heat[0]), false);
            }
        }
        g.drawString(mc.font, number, 0, -4, solid(Settings.streak > 0 ? 0xFF000000 | heat[1] : 0xFFFFFFFF), false);
        g.pose().popMatrix();

        String money = Ui.signed(profit);
        int right = w - 7;
        g.drawString(mc.font, money, right - mc.font.width(money), 39, solid(profit < 0 ? Ui.RED : Ui.GREEN));
        g.drawString(mc.font, "Profit", right - mc.font.width("Profit"), 29, solid(Ui.TEXT));

        // how far to the next level
        float full = t == FROM.length - 1 ? 1 : (Settings.streak - FROM[t]) / (float) (FROM[t + 1] - FROM[t]);
        g.fill(6, 50, w - 6, 52, solid(0x60FFFFFF));
        g.fill(6, 50, 6 + Math.round((w - 12) * full), 52, solid(0xFF000000 | heat[1]));
    }
}
