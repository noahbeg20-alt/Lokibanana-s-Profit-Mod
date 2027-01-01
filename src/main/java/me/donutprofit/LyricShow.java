package me.donutprofit;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** The different ways a song's words come onto the screen. */
final class LyricShow {
    private static final int OUT = 170, IN = 260;

    /** Where things are drawn: the part of the screen to use, and the middle of "My Spot". */
    record Area(float x, float y, float w, float h, float spotX, float spotY, float spotW) {}

    private record Placed(String text, float x, float y, int index) {}

    private static String[] words(String text) {
        String t = text.trim();
        return t.isEmpty() ? new String[0] : t.split("\\s+");
    }

    private static long[] times(List<Music.Line> lines, int i, String[] words) {
        long start = lines.get(i).at();
        return LyricWords.times(words, start, i + 1 < lines.size() ? lines.get(i + 1).at() : start + 5000);
    }

    private static float[] middle(Area a, int count, long seed) {
        if (Settings.lyricArea == LyricWords.MY_SPOT) return new float[]{a.spotX, a.spotY};
        float[] f = LyricWords.spot(Settings.lyricArea, count, seed);
        return new float[]{a.x + f[0] * a.w, a.y + f[1] * a.h};
    }

    private static float room(Area a, float cx, float want) {
        float edge = Math.min(cx - a.x, a.x + a.w - cx) * 2 - 8;
        return Math.max(40, Math.min(want, edge));
    }

    static void draw(GuiGraphics g, Font font, List<Music.Line> lines, long time, Area a, float scale) {
        int now = Music.current(lines, time);
        if (now < 0) return;
        switch (Settings.lyricMode) {
            case LyricWords.ONE, LyricWords.SCATTER -> loose(g, font, lines, now, time, a, scale);
            case LyricWords.STACK -> stack(g, font, lines, now, time, a, scale);
            default -> whole(g, font, lines, now, time, a, scale);
        }
    }

    // ---------------------------------------------------------------- one line at a time

    /** Splits a line into rows that fit at this size, instead of shrinking it. */
    private static List<List<Placed>> rows(Font font, String[] words, float room, float scale, boolean each) {
        List<List<Placed>> rows = new ArrayList<>();
        List<Placed> row = new ArrayList<>();
        float used = 0, space = Lyrics.width(font, " ") * scale;
        for (int i = 0; i < words.length; i++) {
            float w = Lyrics.width(font, words[i]) * scale;
            if (!row.isEmpty() && (each || used + space + w > room)) {
                rows.add(row);
                row = new ArrayList<>();
                used = 0;
            }
            used += (row.isEmpty() ? 0 : space) + w;
            row.add(new Placed(words[i], w, 0, i));
        }
        if (!row.isEmpty()) rows.add(row);
        return rows;
    }

    /** The middle of every word of a line. */
    private static List<Placed> place(Font font, String[] words, float cx, float cy, float room, float scale) {
        boolean stairs = Settings.lyricMode == LyricWords.STAIRS;
        List<List<Placed>> rows = rows(font, words, room, scale, stairs);
        float tall = 12 * scale, space = Lyrics.width(font, " ") * scale;
        if (stairs && rows.size() * tall > 150) tall = 150F / rows.size();
        float y = cy - (rows.size() - 1) * tall / 2;
        List<Placed> out = new ArrayList<>();
        int r = 0;
        for (List<Placed> row : rows) {
            float total = -space;
            for (Placed p : row) total += p.x() + space;
            float x = cx - total / 2;
            if (stairs) x += (r - (rows.size() - 1) / 2F) * Math.min(14 * scale, room / 2 / rows.size());
            for (Placed p : row) {
                out.add(new Placed(p.text(), x + p.x() / 2, y, p.index()));
                x += p.x() + space;
            }
            y += tall;
            r++;
        }
        return out;
    }

    private static void whole(GuiGraphics g, Font font, List<Music.Line> lines, int now, long time, Area a,
                              float scale) {
        long age = time - lines.get(now).at();
        int out = Settings.lyricOut == 0 || now == 0 ? 0 : OUT;
        if (age < out) { // the last line is still leaving
            one(g, font, lines, now - 1, time, a, scale, age / (float) out);
            return;
        }
        one(g, font, lines, now, time - out, a, scale, -1);
    }

    /** leaving is -1 while the line is being sung, or 0 to 1 as it goes. */
    private static void one(GuiGraphics g, Font font, List<Music.Line> lines, int i, long time, Area a, float scale,
                            float leaving) {
        String[] words = words(lines.get(i).text());
        if (words.length == 0) return;
        long start = lines.get(i).at();
        long[] at = times(lines, i, words);
        float[] mid = middle(a, i, start);
        float room = room(a, mid[0], Settings.lyricArea == LyricWords.MY_SPOT ? a.spotW : a.w * 0.8F);
        boolean gone = false;
        float p = leaving;
        if (leaving < 0 && Settings.lyricHold > 0) { // it only stays as long as was asked
            long over = time - at[at.length - 1] - Settings.lyricHold * 100L;
            if (over >= OUT) return;
            if (over >= 0) {
                gone = true;
                p = over / (float) OUT;
            }
        }
        boolean going = gone || leaving >= 0;
        int mode = Settings.lyricMode;

        if (mode == LyricWords.LINE) {
            List<List<Placed>> rows = rows(font, words, room, scale, false);
            float y = mid[1] - (rows.size() - 1) * 6 * scale;
            for (List<Placed> row : rows) {
                StringBuilder text = new StringBuilder();
                for (Placed w : row) text.append(text.length() > 0 ? " " : "").append(w.text());
                Lyrics.line(g, font, text.toString(), mid[0], y, (int) room, scale,
                        going ? Settings.lyricOut : Settings.lyricIn, going ? p : (time - start) / (float) IN, going,
                        Lyrics.colour(), Settings.lyricGlow, 0);
                y += 12 * scale;
            }
            return;
        }

        for (Placed w : place(font, words, mid[0], mid[1], room, scale)) {
            int k = w.index();
            float tilt = tilt(start, k);
            long age = time - at[k];
            int anim = going ? Settings.lyricOut : Settings.lyricIn;
            float move = going ? p : age / (float) IN;
            float x = w.x(), y = w.y(), size = scale;
            int colour = Lyrics.colour();
            if (mode == LyricWords.KARAOKE) {
                boolean current = time >= at[k] && (k + 1 == words.length || time < at[k + 1]);
                if (!going) {
                    anim = Settings.lyricIn;
                    move = (time - start) / (float) IN;
                    if (current) size *= 1.22F;
                    if (age < 0) colour = 0x8A8A8A;
                    else if (!current) colour = 0xFFFFFF;
                }
            } else if (mode == LyricWords.FLY) {
                if (!going) { // from all sides, meeting in their places
                    float t = Math.max(0, Math.min(1, (time - start - k * 60) / 420F)), left = (1 - t) * (1 - t);
                    double from = LyricWords.roll(start, k) * Math.PI * 2;
                    x += (float) Math.cos(from) * a.w * 0.5F * left;
                    y += (float) Math.sin(from) * a.h * 0.5F * left;
                    tilt += left * (k % 2 == 0 ? 2.5F : -2.5F);
                    anim = 1;
                    move = t * 2;
                }
            } else if (age < 0) {
                continue; // not sung yet
            }
            Lyrics.line(g, font, w.text(), x, y, (int) room, size, anim, move, going, colour, Settings.lyricGlow, tilt);
        }
    }

    private static float tilt(long seed, int k) {
        return Settings.lyricTilt ? (LyricWords.roll(seed, k + 7) - 0.5F) * 0.5F : 0;
    }

    // ---------------------------------------------------------------- words on their own

    /** One Word and Scatter: every word pops up, stays for the time picked, then goes. */
    private static void loose(GuiGraphics g, Font font, List<Music.Line> lines, int now, long time, Area a,
                              float scale) {
        boolean single = Settings.lyricMode == LyricWords.ONE;
        long hold = Settings.lyricHold > 0 ? Settings.lyricHold * 100L : single ? Long.MAX_VALUE / 4 : 2000;
        long newer = Long.MAX_VALUE / 2;
        int shown = 0;
        // newest first, going back until the words have all gone
        for (int i = now; i >= 0 && shown < (single ? 1 : 12); i--) {
            String[] words = words(lines.get(i).text());
            long[] at = times(lines, i, words);
            if (words.length > 0 && at[at.length - 1] + hold + OUT < time) break;
            for (int k = words.length - 1; k >= 0 && shown < (single ? 1 : 12); k--) {
                long age = time - at[k];
                if (age < 0) continue;
                long end = single ? Math.min(hold, newer - at[k]) : hold;
                newer = at[k];
                boolean going = age >= end;
                if (going && age >= end + OUT) {
                    if (single) return;
                    continue;
                }
                shown++;
                long seed = lines.get(i).at() + k * 977L;
                float[] mid = middle(a, i * 5 + k, seed);
                float size = scale * (single ? 1.7F : 0.8F + LyricWords.roll(seed, 3) * 0.6F);
                if (!single && Settings.lyricArea != LyricWords.ANYWHERE && Settings.lyricArea != 6) {
                    mid[0] += (LyricWords.roll(seed, 4) - 0.5F) * Math.min(a.w * 0.5F, 150 * scale);
                    mid[1] += (LyricWords.roll(seed, 5) - 0.5F) * Math.min(a.h * 0.3F, 60 * scale);
                }
                Lyrics.line(g, font, words[k], mid[0], mid[1], (int) room(a, mid[0], a.w * 0.8F), size,
                        going ? Settings.lyricOut : Settings.lyricIn,
                        going ? (age - end) / (float) OUT : age / (float) IN, going, Lyrics.colour(),
                        Settings.lyricGlow, tilt(seed, k));
            }
        }
    }

    /** The newest word lands big at the bottom and pushes the older ones up. */
    private static void stack(GuiGraphics g, Font font, List<Music.Line> lines, int now, long time, Area a,
                              float scale) {
        int shown = 0;
        float y = 0;
        float[] mid = middle(a, 0, 0);
        for (int i = now; i >= 0 && shown < 4; i--) {
            String[] words = words(lines.get(i).text());
            long[] at = times(lines, i, words);
            for (int k = words.length - 1; k >= 0 && shown < 4; k--) {
                long age = time - at[k];
                if (age < 0) continue;
                if (shown == 0) {
                    if (Settings.lyricHold > 0 && age > Settings.lyricHold * 100L) return;
                    // slide the pile up as the new word arrives
                    y = mid[1] + 14 * scale + (1 - Math.min(1, age / 150F)) * 12 * scale;
                }
                float size = scale * (shown == 0 ? 1.4F : 1 - shown * 0.14F);
                y -= 12 * size;
                Lyrics.line(g, font, words[k], mid[0], y, (int) room(a, mid[0], a.w * 0.8F), size,
                        shown == 0 ? Settings.lyricIn : 0, shown == 0 ? age / (float) IN : 1, false,
                        shown == 0 ? Lyrics.colour() : shown == 1 ? 0xDDDDDD : shown == 2 ? 0xAAAAAA : 0x777777,
                        Settings.lyricGlow && shown == 0, tilt(lines.get(i).at(), k));
                shown++;
            }
        }
    }

    private LyricShow() {}
}
