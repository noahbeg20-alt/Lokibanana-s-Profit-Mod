package me.donutprofit;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.Style;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Finds the lyrics on lrclib.net and draws them, on the menu page and on screen. */
final class Lyrics {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static volatile List<Music.Line> lines = List.of();
    private static volatile String song = "", status = "";

    /** Starts a search when the song changes. Only the song's name, artist, album and length are sent. */
    static void update() {
        String title = Music.title, artist = Music.artist, album = Music.album;
        String wanted = title.isEmpty() ? "" : artist + "\n" + title;
        if (wanted.equals(song) || (!title.isEmpty() && Music.duration <= 0)) return;
        song = wanted;
        lines = List.of();
        if (wanted.isEmpty()) return;
        status = "Finding lyrics...";
        String names = "track_name=" + enc(title) + "&artist_name=" + enc(artist);
        long seconds = Math.round(Music.duration / 1000.0);
        get("get?" + names + "&album_name=" + enc(album) + "&duration=" + seconds).thenAccept(body -> {
            if (use(wanted, body == null ? null : body.getAsJsonObject())) return;
            // no exact match: take the closest by length from a search
            get("search?" + names).thenAccept(found -> {
                JsonObject best = null;
                double gap = 6; // further off than this and the timing would be wrong
                if (found != null) {
                    for (JsonElement e : found.getAsJsonArray()) {
                        JsonObject o = e.getAsJsonObject();
                        if (text(o, "syncedLyrics").isEmpty() || !o.has("duration")) continue;
                        double off = Math.abs(o.get("duration").getAsDouble() - seconds);
                        if (off < gap) {
                            gap = off;
                            best = o;
                        }
                    }
                }
                if (!use(wanted, best) && wanted.equals(song)) status = "No synced lyrics for this song";
            });
        });
    }

    private static boolean use(String wanted, JsonObject o) {
        if (!wanted.equals(song)) return true; // the song moved on
        if (o == null) return false;
        if (o.has("instrumental") && o.get("instrumental").getAsBoolean()) {
            status = "Instrumental";
            return true;
        }
        List<Music.Line> parsed = Music.parse(text(o, "syncedLyrics"));
        if (parsed.isEmpty()) return false;
        lines = parsed;
        status = "";
        return true;
    }

    private static String text(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }

    private static String enc(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static java.util.concurrent.CompletableFuture<JsonElement> get(String path) {
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://lrclib.net/api/" + path))
                .header("User-Agent", "DonutProfit Minecraft mod")
                .timeout(Duration.ofSeconds(15)).build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).handle((response, error) -> {
            if (error != null || response.statusCode() != 200) return null;
            try {
                return JsonParser.parseString(response.body());
            } catch (RuntimeException e) {
                return null;
            }
        });
    }

    private static long at() {
        return Music.now(System.currentTimeMillis()) + Settings.lyricOffset;
    }

    private static void centred(GuiGraphics g, Font font, String text, int cx, int y, int width, int color) {
        if (font.width(text) > width) text = font.plainSubstrByWidth(text, width - font.width("...")) + "...";
        g.drawString(font, text, cx - font.width(text) / 2, y, color);
    }

    // ---------------------------------------------------------------- styled, moving lines

    private static final Map<Integer, Style> STYLES = new HashMap<>();

    /** The text in one of the fonts. Built from its JSON form, the same way a resource pack would name it. */
    static Component styled(String text, int which) {
        Style style = STYLES.computeIfAbsent(which, i -> {
            JsonObject json = new JsonObject();
            json.addProperty("text", "");
            json.addProperty("font", LyricStyle.FONTS[i][1]);
            return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, json).result()
                    .map(Component::getStyle).orElse(Style.EMPTY);
        });
        return Component.literal(text).withStyle(style);
    }

    private static int colour() {
        if (Settings.lyricColor == LyricStyle.NEON) return LyricStyle.neon(System.currentTimeMillis() / 1600.0);
        if (Settings.lyricColor != LyricStyle.RAINBOW) return Settings.lyricColor;
        return java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 3000 / 3000F, 0.7F, 1F) & 0xFFFFFF;
    }

    private static int see(float alpha, int rgb) {
        return (int) (Math.max(0, Math.min(1, alpha)) * 255) << 24 | rgb;
    }

    /** One lyric line centred on (cx, cy), in the chosen font, moving as asked. */
    private static void line(GuiGraphics g, Font font, String words, float cx, float cy, int room, float scale,
                             int anim, float p, boolean leaving, int rgb, boolean glow) {
        LyricStyle.Move m = LyricStyle.move(anim, p, leaving);
        if (Settings.lyricCaps) words = words.toUpperCase(java.util.Locale.ROOT);
        long time = System.currentTimeMillis();
        float jx = 0, jy = 0, pulse = 1;
        if (!leaving && anim == 12 && p < 2) { // the screen jolts as it lands
            float left = Math.max(0, 2 - p) / 2;
            jx = (float) Math.sin(time / 17.0) * 4 * left;
            jy = (float) Math.cos(time / 13.0) * 4 * left;
        }
        if (anim == 13) { // never sits still, and thumps
            jx = (float) (Math.sin(time / 23.0) + Math.sin(time / 11.0)) * 1.1F;
            jy = (float) (Math.cos(time / 19.0) + Math.sin(time / 7.0)) * 0.9F;
            pulse = 1 + 0.09F * (float) Math.pow(Math.abs(Math.sin(time / 240.0)), 6);
        }
        // glitch: now and then it tears sideways
        boolean torn = anim == 14 && (p < 1 || time / 90 % 11 < 2);
        if (torn) jx = (float) Math.sin(time / 31.0) * 5;
        if (m.alpha() * 255 < 8) return;
        int width = font.width(styled(words, Settings.lyricFont));
        if (width == 0) return;
        float fit = Math.min(scale, room / (float) width); // long lines shrink to fit
        int letters = Math.round(words.length() * m.shown());
        if (letters <= 0) return;
        g.pose().pushMatrix();
        g.pose().translate(cx + m.dx() + jx, cy + m.dy() + jy);
        fit *= pulse;
        g.pose().scale(fit * Math.max(0.01F, m.sx()), fit * Math.max(0.01F, m.sy()));
        if (anim == 9 && p < 1) { // wave: letter by letter
            int x = -width / 2;
            for (int i = 0; i < words.length(); i++) {
                Component letter = styled(String.valueOf(words.charAt(i)), Settings.lyricFont);
                float rest = leaving ? p : 1 - p;
                int lift = Math.round((float) Math.sin(i * 0.7 + p * 9) * 7 * rest);
                int shade = Settings.lyricColor == LyricStyle.NEON ? LyricStyle.neon(x / 90.0 - time / 900.0) : rgb;
                text(g, font, letter, x, -4 + lift, shade, m.alpha(), glow);
                x += font.width(letter);
            }
        } else {
            Component shown = styled(words.substring(0, Math.min(letters, words.length())), Settings.lyricFont);
            if (anim == 14) { // red and blue ghosts either side
                int apart = torn ? 4 : 1;
                g.drawString(font, shown, -width / 2 - apart, -4, see(m.alpha() * 0.7F, 0xFF0040), false);
                g.drawString(font, shown, -width / 2 + apart, -3, see(m.alpha() * 0.7F, 0x00E5FF), false);
            }
            if (Settings.lyricColor == LyricStyle.NEON && rgb != 0xBBBBBB) {
                neon(g, font, shown, -width / 2, -4, font.width(shown), m.alpha(), glow, time);
            } else {
                text(g, font, shown, -width / 2, -4, rgb, m.alpha(), glow);
            }
        }
        g.pose().popMatrix();
    }

    private static void text(GuiGraphics g, Font font, Component words, int x, int y, int rgb, float alpha,
                             boolean glow) {
        if (glow) {
            for (int ring = 3; ring >= 1; ring--) {
                float strength = alpha * (ring == 3 ? 0.06F : ring == 2 ? 0.12F : 0.24F);
                if (strength * 255 < 8) continue;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (dx != 0 || dy != 0) {
                            g.drawString(font, words, x + dx * ring, y + dy * ring, see(strength, rgb), false);
                        }
                    }
                }
            }
            // a paler middle, so it looks lit
            rgb = ((rgb >> 16 & 255) + 255) / 2 << 16 | ((rgb >> 8 & 255) + 255) / 2 << 8 | ((rgb & 255) + 255) / 2;
        }
        g.drawString(font, words, x, y, see(alpha, rgb), !glow);
    }

    private static void neon(GuiGraphics g, Font font, Component words, int x, int y, int width, float alpha,
                             boolean glow, long time) {
        if (glow) { // a pink halo one side, a cyan one the other
            for (int d = 1; d <= 2; d++) {
                float strength = alpha * (d == 1 ? 0.28F : 0.12F);
                if (strength * 255 < 8) continue;
                for (int dy = -d; dy <= d; dy += d) {
                    g.drawString(font, words, x - d, y + dy, see(strength, 0x00F0FF), false);
                    g.drawString(font, words, x + d, y + dy, see(strength, 0xFF2FD0), false);
                }
            }
        }
        for (int left = -2; left < width + 4; left += 3) {
            g.enableScissor(x + left, y - 6, x + left + 3, y + 16);
            g.drawString(font, words, x, y, see(alpha, LyricStyle.neon(left / 90.0 - time / 900.0)), false);
            g.disableScissor();
        }
    }

    /** The old line leaves, then the new one arrives. "age" is how long ago the new one started. */
    private static void swap(GuiGraphics g, Font font, String old, String sung, long age, float cx, float cy,
                             int room, float scale) {
        int out = Settings.lyricOut == 0 || old.isEmpty() ? 0 : 170;
        if (age < out) {
            line(g, font, old, cx, cy, room, scale, Settings.lyricOut, age / (float) out, true, colour(),
                    Settings.lyricGlow);
        } else {
            line(g, font, sung, cx, cy, room, scale, Settings.lyricIn, (age - out) / 260F, false, colour(),
                    Settings.lyricGlow);
        }
    }

    // ---------------------------------------------------------------- the menu pages

    private static int sub; // 0 Player, 1 Presets, 2 Font, 3 Look
    private static final String[] PAGES = {"Player", "Presets", "Fonts", "Look"};

    static void page(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom) {
        int quarter = (w - 12) / 4;
        for (int i = 0; i < 4; i++) {
            int page = i;
            m.button(g, x + i * (quarter + 4), y, quarter, PAGES[i], sub == i, () -> sub = page);
        }
        if (sub == 0) {
            player(m, g, font, x, y + 18, w, bottom);
            return;
        }
        if (sub == 2) {
            fonts(m, g, font, x, y + 20, w);
            return;
        }
        preview(g, font, x, y + 18, w);
        if (sub == 1) presets(m, g, x, y + 62, w);
        else look(m, g, font, x, y + 62, w);
    }

    /** Sample lines going round, so every choice can be seen without a song. */
    private static void preview(GuiGraphics g, Font font, int x, int y, int w) {
        Ui.round(g, x, y, w, 40, 0xE0000000);
        String[] samples = {"Feel the rush right now", "Hold on tighter"};
        long time = System.currentTimeMillis();
        int i = (int) (time / 2200 % 2);
        swap(g, font, samples[1 - i], samples[i], time % 2200, x + w / 2F, y + 20, w - 16,
                Settings.lyricSize / 100F);
    }

    private static void presets(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        int col = (w - 8) / 3;
        for (int i = 0; i < LyricStyle.PRESETS.length; i++) {
            LyricStyle.Preset p = LyricStyle.PRESETS[i];
            boolean on = Settings.lyricFont == p.font() && Settings.lyricColor == p.color()
                    && Settings.lyricIn == p.in() && Settings.lyricOut == p.out();
            m.button(g, x + i % 3 * (col + 4), y + i / 3 * 18, col, p.name(), on, () -> {
                Settings.lyricFont = p.font();
                Settings.lyricColor = p.color();
                Settings.lyricGlow = p.glow();
                Settings.lyricIn = p.in();
                Settings.lyricOut = p.out();
                Settings.lyricSize = p.size();
                Settings.lyricBox = p.box();
                Settings.lyricAround = p.around();
                Settings.save();
            });
        }
    }

    private static void fonts(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        int col = (w - 16) / 5;
        for (int i = 0; i < LyricStyle.FONTS.length; i++) {
            int which = i, bx = x + i % 5 * (col + 4), by = y + i / 5 * 17;
            m.button(g, bx, by, col, "", Settings.lyricFont == i, () -> {
                Settings.lyricFont = which;
                Settings.save();
            });
            Component name = styled(LyricStyle.FONTS[i][0], i); // each name in its own font
            g.drawString(font, name, bx + (col - font.width(name)) / 2, by + 3, Ui.TEXT, false);
        }
    }

    private static void look(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        int half = (w - 4) / 2;
        m.button(g, x, y, half, "Comes On: " + LyricStyle.ANIMS[Settings.lyricIn], false, () -> {
            Settings.lyricIn = (Settings.lyricIn + 1) % LyricStyle.ANIMS.length;
            Settings.save();
        });
        m.button(g, x + half + 4, y, half, "Goes Off: " + LyricStyle.ANIMS[Settings.lyricOut], false, () -> {
            Settings.lyricOut = (Settings.lyricOut + 1) % LyricStyle.ANIMS.length;
            Settings.save();
        });
        m.button(g, x, y + 18, half, "Glow: " + (Settings.lyricGlow ? "On" : "Off"), Settings.lyricGlow, () -> {
            Settings.lyricGlow = !Settings.lyricGlow;
            Settings.save();
        });
        m.button(g, x + half + 4, y + 18, half, "Background: " + (Settings.lyricBox ? "On" : "Off"),
                Settings.lyricBox, () -> {
                    Settings.lyricBox = !Settings.lyricBox;
                    Settings.save();
                });
        m.button(g, x + half / 2 + 2, y + 36, half - half / 2 - 2, "CAPS " + (Settings.lyricCaps ? "On" : "Off"),
                Settings.lyricCaps, () -> {
                    Settings.lyricCaps = !Settings.lyricCaps;
                    Settings.save();
                });
        m.button(g, x, y + 36, half / 2 - 2, "Lines: " + (Settings.lyricAround ? "3" : "1"), false, () -> {
            Settings.lyricAround = !Settings.lyricAround;
            Settings.save();
        });
        m.button(g, x + half + 4, y + 36, 24, "-", false, () -> resize(-10));
        g.drawCenteredString(font, "Size " + Settings.lyricSize + "%", x + half + 4 + half / 2, y + 39, Ui.TEXT);
        m.button(g, x + w - 24, y + 36, 24, "+", false, () -> resize(10));

        int step = w / (LyricStyle.COLORS.length + 2);
        for (int i = 0; i < LyricStyle.COLORS.length; i++) {
            int choice = LyricStyle.COLORS[i], sx = x + i * step, sy = y + 56;
            if (choice == LyricStyle.NEON) {
                for (int s = 0; s < 15; s++) {
                    g.fill(sx + s, sy, sx + s + 1, sy + 14, 0xFF000000 | LyricStyle.neon(s / 15.0));
                }
            } else if (choice == LyricStyle.RAINBOW) {
                for (int s = 0; s < 15; s++) {
                    g.fill(sx + s, sy, sx + s + 1, sy + 14,
                            0xFF000000 | java.awt.Color.HSBtoRGB(s / 15F, 0.7F, 1F));
                }
            } else {
                Ui.round(g, sx, sy, 15, 14, 0xFF000000 | choice);
            }
            if (Settings.lyricColor == choice) Ui.outline(g, sx - 2, sy - 2, 19, 18, Ui.TEXT);
            m.hit(sx, sy, 15, 14, () -> {
                Settings.lyricColor = choice;
                Settings.save();
            });
        }
        int hexX = x + LyricStyle.COLORS.length * step;
        m.button(g, hexX, y + 56, x + w - hexX, "Hex", false, () -> m.ask("Lyrics colour", "A hex colour, e.g. #3B82F6",
                String.format("#%06X", Settings.lyricColor & 0xFFFFFF), t -> {
                    String digits = t.replace("#", "");
                    if (!digits.matches("[0-9a-fA-F]{6}")) return false;
                    Settings.lyricColor = Integer.parseInt(digits, 16);
                    Settings.save();
                    return true;
                }));
    }

    private static void resize(int by) {
        Settings.lyricSize = Math.clamp(Settings.lyricSize + by, 75, 250);
        Settings.save();
    }

    private static void player(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom) {
        m.button(g, x, y, 90, "Music: " + (Settings.music ? "On" : "Off"), Settings.music, () -> {
            Settings.music = !Settings.music;
            Settings.save();
        });
        m.button(g, x + 94, y, 100, "On Screen: " + (Settings.lyricsHud ? "On" : "Off"), Settings.lyricsHud, () -> {
            Settings.lyricsHud = !Settings.lyricsHud;
            Settings.save();
        });
        // nudge the timing if the words run ahead or behind
        m.button(g, x + w - 88, y, 18, "-", false, () -> nudge(-500));
        g.drawCenteredString(font, String.format("%+.1fs", Settings.lyricOffset / 1000.0), x + w - 44, y + 3, Ui.DIM);
        m.button(g, x + w - 18, y, 18, "+", false, () -> nudge(500));

        int third = (w - 8) / 3;
        m.button(g, x, bottom - 14, third, "<< Previous", false, () -> Music.send("prev"));
        m.button(g, x + third + 4, bottom - 14, third, Music.playing ? "Pause" : "Play", false,
                () -> Music.send("toggle"));
        m.button(g, x + (third + 4) * 2, bottom - 14, third, "Skip >>", false, () -> Music.send("next"));

        int top = y + 18, end = bottom - 18;
        Ui.round(g, x, top, w, end - top, Ui.CARD);
        int cx = x + w / 2;
        if (!Settings.music) {
            centred(g, font, "Turn Music on, then play a song in the Spotify app", cx, top + 24, w - 12, Ui.DIM);
            return;
        }
        if (Music.title.isEmpty()) {
            String say = Music.problem.isEmpty() ? "Play a song in the Spotify app" : Music.problem;
            centred(g, font, say, cx, top + 24, w - 12, Ui.DIM);
            return;
        }
        centred(g, font, Music.title, cx, top + 5, w - 12, Ui.TEXT);
        centred(g, font, Music.artist + (Music.playing ? "" : "  (paused)"), cx, top + 16, w - 12, Ui.DIM);
        long duration = Math.max(1, Music.duration);
        Ui.round(g, x + 10, top + 27, w - 20, 3, 0x60FFFFFF);
        int done = (int) ((w - 20) * Music.now(System.currentTimeMillis()) / duration);
        if (done > 0) Ui.round(g, x + 10, top + 27, done, 3, 0xFF1DB954);

        List<Music.Line> now = lines;
        if (now.isEmpty()) {
            centred(g, font, status, cx, top + 45, w - 12, Ui.DIM);
            return;
        }
        int sung = Music.current(now, at()), first = top + 34;
        int rows = Math.max(1, (end - first - 2) / 11);
        for (int row = 0; row < rows; row++) {
            int i = sung - rows / 2 + row;
            if (i < 0 || i >= now.size()) continue;
            String words = now.get(i).text().isEmpty() ? "..." : now.get(i).text();
            centred(g, font, words, cx, first + row * 11, w - 12, i == sung ? 0xFF000000 | colour() : Ui.DIM);
        }
    }

    private static void nudge(int by) {
        Settings.lyricOffset = Math.clamp(Settings.lyricOffset + by, -10000, 10000);
        Settings.save();
    }

    // ---------------------------------------------------------------- on screen

    /** Left, top, width and height of the on-screen lyrics. */
    static int[] box(int screenWidth, int screenHeight) {
        int w = Math.min(280, screenWidth - 8);
        int h = Math.round(16 * Settings.lyricSize / 100F) + (Settings.lyricAround ? 24 : 4);
        if (Settings.lyricX >= 0) {
            return new int[]{Math.round(Settings.lyricX * (screenWidth - w)),
                    Math.round(Settings.lyricY * (screenHeight - h)), w, h};
        }
        return new int[]{(screenWidth - w) / 2, screenHeight - 66 - h, w, h}; // above the hotbar
    }

    /** The line being sung, optionally with its neighbours. A sample is shown while editing the HUD. */
    static void hud(GuiGraphics g, boolean sample) {
        String before = "Line before", old = "", sung = "Your lyrics show here", after = "Line after";
        long age = 10_000;
        if (!sample) {
            List<Music.Line> now = lines;
            if (!Settings.music || !Settings.lyricsHud || now.isEmpty() || Music.title.isEmpty()) return;
            long time = at();
            int i = Music.current(now, time);
            old = i > 0 ? now.get(i - 1).text() : "";
            before = old;
            sung = i >= 0 ? now.get(i).text() : "";
            after = i + 1 < now.size() ? now.get(i + 1).text() : "";
            age = i >= 0 ? time - now.get(i).at() : 10_000;
        }
        Font font = Minecraft.getInstance().font;
        int[] b = box(g.guiWidth(), g.guiHeight());
        float cx = b[0] + b[2] / 2F, cy = b[1] + b[3] / 2F, scale = Settings.lyricSize / 100F;
        if (Settings.lyricBox) Ui.round(g, b[0], b[1], b[2], b[3], 0x70000000);
        if (Settings.lyricAround) {
            line(g, font, before, cx, b[1] + 7, b[2] - 8, 0.85F, 0, 1, false, 0xBBBBBB, false);
            line(g, font, after, cx, b[1] + b[3] - 7, b[2] - 8, 0.85F, 0, 1, false, 0xBBBBBB, false);
        }
        swap(g, font, old, sung, age, cx, cy, b[2] - 8, scale);
    }

    private Lyrics() {}
}
