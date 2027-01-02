package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Who has the media rank on DonutSMP, asked from the server's own API with your key. Names are looked up one
 * at a time, at most once a second, and remembered for ten minutes.
 */
public final class Ranks {
    private static final int PINK = 0xFC00A4; // the colour of the media icon
    private static final String ICON = "\uF6D1"; // our own picture, added to the font
    private static final Pattern MEDIA = Pattern.compile("\"rank\"\\s*:\\s*\"[^\"]*media[^\"]*\"", Pattern.CASE_INSENSITIVE);

    private record Known(boolean media, long until) {}

    private static final Map<String, Known> KNOWN = new ConcurrentHashMap<>();
    private static HttpClient client;
    private static long asked;

    /** The name with the icon in front, all in the icon's pink, or null if they aren't media. */
    public static Component styled(String name) {
        if (!media(name)) return null;
        return Component.literal(ICON + " " + name).withColor(PINK);
    }

    private static boolean media(String name) {
        Minecraft mc = Minecraft.getInstance();
        ServerData server = mc.getCurrentServer();
        if (server == null || !server.ip.toLowerCase(Locale.ROOT).contains("donutsmp") || Settings.apiKey.isEmpty()
                || name == null || !name.matches("\\.?[A-Za-z0-9_]{1,16}")) return false;
        String key = name.toLowerCase(Locale.ROOT);
        Known known = KNOWN.get(key);
        long now = System.currentTimeMillis();
        if ((known == null || now > known.until) && now - asked > 1000) {
            asked = now;
            boolean before = known != null && known.media;
            KNOWN.put(key, new Known(before, now + 60_000)); // if it fails, try again in a minute
            ask(key, before);
        }
        return known != null && known.media;
    }

    private static void ask(String name, boolean before) {
        try {
            if (client == null) client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
            HttpRequest ask = HttpRequest.newBuilder(URI.create("https://api.donutsmp.net/v1/lookup/" + name))
                    .header("Authorization", "Bearer " + Settings.apiKey)
                    .timeout(Duration.ofSeconds(10)).GET().build();
            client.sendAsync(ask, HttpResponse.BodyHandlers.ofString()).thenAccept(reply -> {
                if (reply.statusCode() != 200) return; // offline, or asked too often
                KNOWN.put(name, new Known(MEDIA.matcher(reply.body()).find(), System.currentTimeMillis() + 600_000));
            });
        } catch (RuntimeException e) {
            KNOWN.put(name, new Known(before, System.currentTimeMillis() + 60_000));
        }
    }
}
