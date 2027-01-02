package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Each word hangs far out in the world, just above the horizon: turn your head and it stays where it was,
 * drifting a little closer before it fades.
 */
final class LyricFar {
    private static final long LIFE = 2400;

    /** A word and the direction it hangs in, in degrees. */
    private record Word(String text, float yaw, float pitch, long born) {}

    private static final List<Word> WORDS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static long last = Long.MIN_VALUE;

    static void draw(GuiGraphics g, Font font, List<Music.Line> lines, long time) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        long now = System.currentTimeMillis();
        int i = Music.current(lines, time);
        if (i >= 0) {
            String[] words = lines.get(i).text().trim().split("\\s+");
            long start = lines.get(i).at();
            long[] at = LyricWords.times(words, start, i + 1 < lines.size() ? lines.get(i + 1).at() : start + 5000);
            int k = 0;
            while (k + 1 < words.length && at[k + 1] <= time) k++;
            long key = start * 100 + k;
            if (key != last && !words[0].isEmpty()) { // the next word goes up where you're facing
                last = key;
                WORDS.add(new Word(words[k], player.getYRot() + RANDOM.nextFloat() * 36 - 18,
                        -4 - RANDOM.nextFloat() * 10, now));
            }
        }
        WORDS.removeIf(w -> now - w.born >= LIFE);

        int width = g.guiWidth(), height = g.guiHeight();
        double focal = height / 2.0 / Math.tan(Math.toRadians(Minecraft.getInstance().options.fov().get()) / 2);
        double look = Math.toRadians(player.getXRot());
        for (Word w : WORDS) {
            double age = (now - w.born) / (double) LIFE;
            double turn = Math.toRadians(w.yaw - player.getYRot()), tip = Math.toRadians(w.pitch - age * 2);
            double side = Math.cos(tip) * Math.sin(turn), up = -Math.sin(tip), ahead = Math.cos(tip) * Math.cos(turn);
            double depth = ahead * Math.cos(look) - up * Math.sin(look);
            if (depth < 0.25) continue; // behind you
            double rise = up * Math.cos(look) + ahead * Math.sin(look);
            float x = (float) (width / 2.0 + side / depth * focal);
            float y = (float) (height / 2.0 - rise / depth * focal);
            float size = (float) (Settings.lyricSize / 100.0 * (1.7 + age * 0.6));
            int alpha = (int) (215 * Math.min(1, Math.min(age * 9, (1 - age) * 4)));
            if (alpha < 12) continue;
            write(g, font, w.text, x, y, size, alpha);
        }
    }

    private static void write(GuiGraphics g, Font font, String text, float x, float y, float size, int alpha) {
        if (Settings.lyricCaps) text = text.toUpperCase(java.util.Locale.ROOT);
        Component shown = Lyrics.styled(text, Settings.lyricFont);
        int tint = Lyrics.colour(), pale = 0;
        for (int s = 0; s <= 16; s += 8) { // washed towards white, like something seen through the haze
            int c = tint >> s & 255;
            pale |= (c + (255 - c) * 11 / 20) << s;
        }
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size, size);
        int left = -font.width(shown) / 2;
        for (int dx = -1; dx <= 1; dx++) { // a soft glow around it
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) g.drawString(font, shown, left + dx, dy - 4, alpha / 7 << 24 | pale, false);
            }
        }
        g.drawString(font, shown, left, -4, alpha << 24 | pale, false);
        g.pose().popMatrix();
    }

    private LyricFar() {}
}
