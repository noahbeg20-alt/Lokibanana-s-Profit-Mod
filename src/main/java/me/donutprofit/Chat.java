package me.donutprofit;

import com.google.gson.*;
import net.minecraft.client.Minecraft;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.CompletionStage;
import java.util.regex.*;

/** Reads livestream chat. Read only: nothing is ever posted. */
final class Chat {
    static final int TWITCH = 0, YOUTUBE = 1, TIKTOK = 2;
    static final String[] NAMES = {"Twitch", "YouTube", "TikTok"};
    static final String[] status = {"Off", "Off", "Off"};

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();
    private static final WebSocket[] sockets = new WebSocket[3];
    private static final int[] run = new int[3]; // goes up on every connect or disconnect
    private static long retryAt; // TikTok: when to look for TikFinity again, 0 for not waiting
    private static int heard; // TikTok messages since connecting

    static boolean on(int p) {
        return !status[p].equals("Off") && !status[p].startsWith("Failed");
    }

    static synchronized void toggle(int p) {
        boolean wasOn = on(p);
        int id = ++run[p];
        if (sockets[p] != null) sockets[p].abort();
        sockets[p] = null;
        status[p] = "Off";
        if (p == TIKTOK) { // remembered, so it connects by itself next time
            retryAt = 0;
            heard = 0;
            Settings.tiktok = !wasOn;
            Settings.save();
        }
        if (wasOn) return;
        status[p] = "Connecting";
        if (p == TWITCH) {
            String channel = Settings.twitch.trim().toLowerCase(java.util.Locale.ROOT).replace("@", "");
            if (!channel.matches("[a-z0-9_]{1,25}")) status[p] = "Failed: type your name";
            else socket(p, id, "wss://irc-ws.chat.twitch.tv:443", channel);
        } else if (p == TIKTOK) {
            socket(p, id, "ws://localhost:21213/", null);
        } else {
            String name = Settings.youtube.trim();
            if (name.isEmpty()) {
                status[p] = "Failed: type your @name";
                return;
            }
            Thread t = new Thread(() -> youtube(name, id), "donutprofit-youtube");
            t.setDaemon(true);
            t.start();
        }
    }

    private static void set(int p, int id, String text) {
        if (run[p] == id) status[p] = text;
    }

    /** The connection didn't open or has dropped. TikTok keeps trying; the others say so. */
    private static synchronized void lost(int p, int id, String why) {
        if (run[p] != id) return;
        sockets[p] = null;
        if (p == TIKTOK) {
            status[p] = "Open TikFinity";
            retryAt = System.currentTimeMillis() + 4000;
        } else status[p] = why;
    }

    /** Every client tick: connect TikTok if it was on before, and try again until TikFinity is there. */
    static synchronized void tick() {
        if (!Settings.tiktok) return;
        if (status[TIKTOK].equals("Off")) { // the game has only just started
            status[TIKTOK] = "Connecting";
            socket(TIKTOK, ++run[TIKTOK], "ws://localhost:21213/", null);
        } else if (retryAt > 0 && System.currentTimeMillis() >= retryAt) {
            retryAt = 0;
            socket(TIKTOK, ++run[TIKTOK], "ws://localhost:21213/", null);
        }
    }

    private static void message(int p, int id, String user, String text) {
        Minecraft.getInstance().execute(() -> {
            if (run[p] != id) return;
            Giveaway.chat(p, user, text);
            AuctionHost.stream(user, text);
        });
    }

    private static void socket(int p, int id, String url, String channel) {
        StringBuilder buffer = new StringBuilder();
        HTTP.newWebSocketBuilder().buildAsync(URI.create(url), new WebSocket.Listener() {
            @Override
            public void onOpen(WebSocket ws) {
                if (channel != null) { // anonymous, read-only Twitch login
                    ws.sendText("NICK justinfan" + (10000 + (int) (Math.random() * 80000))
                            + "\r\nJOIN #" + channel + "\r\n", true);
                }
                set(p, id, "Connected");
                ws.request(1);
            }

            @Override
            public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                buffer.append(data);
                if (last) {
                    String all = buffer.toString();
                    buffer.setLength(0);
                    if (p == TWITCH) twitch(ws, id, all);
                    else tiktok(id, all);
                }
                ws.request(1);
                return null;
            }

            @Override
            public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
                lost(p, id, "Failed: disconnected");
                return null;
            }

            @Override
            public void onError(WebSocket ws, Throwable error) {
                lost(p, id, "Failed: disconnected");
            }
        }).whenComplete((ws, error) -> {
            synchronized (Chat.class) {
                if (error != null) lost(p, id, "Failed: no connection");
                else if (run[p] == id) sockets[p] = ws;
                else ws.abort();
            }
        });
    }

    private static final Pattern IRC = Pattern.compile("^(?:@\\S+ )?:([^!]+)!\\S+ PRIVMSG #\\S+ :(.*)$");

    private static void twitch(WebSocket ws, int id, String all) {
        for (String line : all.split("\r\n")) {
            if (line.startsWith("PING")) ws.sendText("PONG :tmi.twitch.tv\r\n", true);
            Matcher m = IRC.matcher(line);
            if (m.matches()) message(TWITCH, id, m.group(1), m.group(2));
        }
    }

    private static void tiktok(int id, String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            if (!o.get("event").getAsString().equals("chat")) return;
            JsonObject d = o.getAsJsonObject("data");
            if (run[TIKTOK] == id) status[TIKTOK] = "Connected (" + ++heard + ")"; // proof chat is arriving
            message(TIKTOK, id, d.get("uniqueId").getAsString(), d.get("comment").getAsString());
        } catch (RuntimeException ignored) {
            // some other kind of event
        }
    }

    private static String fetch(HttpRequest.Builder request) throws Exception {
        return HTTP.send(request.timeout(Duration.ofSeconds(15))
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0 Safari/537.36")
                .header("Cookie", "SOCS=CAI") // skips the UK/EU cookie page
                .build(), HttpResponse.BodyHandlers.ofString()).body();
    }

    private static String find(String page, String regex) {
        Matcher m = Pattern.compile(regex).matcher(page);
        if (!m.find()) throw new IllegalStateException("not live");
        return m.group(1);
    }

    private static void youtube(String name, int id) {
        try {
            String url = name.startsWith("https://") ? name
                    : "https://www.youtube.com/@" + name.replace("@", "").replace(" ", "") + "/live";
            String page = fetch(HttpRequest.newBuilder(URI.create(url)));
            String key = find(page, "\"INNERTUBE_API_KEY\":\"([^\"]+)\"");
            String version = find(page, "\"clientVersion\":\"([^\"]+)\"");
            String next = find(page, "\"liveChatRenderer\":\\{\"continuations\":\\[\\{\"reloadContinuationData\":\\{\"continuation\":\"([^\"]+)\"");
            int replies = 0;
            while (run[YOUTUBE] == id) {
                String body = "{\"context\":{\"client\":{\"clientName\":\"WEB\",\"clientVersion\":\"" + version
                        + "\"}},\"continuation\":\"" + next + "\"}";
                JsonObject chat = JsonParser.parseString(fetch(HttpRequest.newBuilder(URI.create(
                                "https://www.youtube.com/youtubei/v1/live_chat/get_live_chat?key=" + key))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(body))))
                        .getAsJsonObject().getAsJsonObject("continuationContents")
                        .getAsJsonObject("liveChatContinuation");
                set(YOUTUBE, id, "Connected");
                JsonObject c = chat.getAsJsonArray("continuations").get(0).getAsJsonObject()
                        .entrySet().iterator().next().getValue().getAsJsonObject();
                next = c.get("continuation").getAsString();
                if (replies == 0 && chat.has("header")) {
                    try { // switch from "Top chat" to every message
                        next = chat.getAsJsonObject("header").getAsJsonObject("liveChatHeaderRenderer")
                                .getAsJsonObject("viewSelector").getAsJsonObject("sortFilterSubMenuRenderer")
                                .getAsJsonArray("subMenuItems").get(1).getAsJsonObject()
                                .getAsJsonObject("continuation").getAsJsonObject("reloadContinuationData")
                                .get("continuation").getAsString();
                    } catch (RuntimeException ignored) {
                    }
                }
                if (replies++ >= 2 && chat.has("actions")) { // the first replies are old messages
                    for (JsonElement a : chat.getAsJsonArray("actions")) youtubeMessage(id, a.getAsJsonObject());
                }
                Thread.sleep(3000);
            }
        } catch (Exception e) {
            set(YOUTUBE, id, "Failed: are you live?");
        }
    }

    private static void youtubeMessage(int id, JsonObject action) {
        try {
            JsonObject m = action.getAsJsonObject("addChatItemAction").getAsJsonObject("item")
                    .getAsJsonObject("liveChatTextMessageRenderer");
            StringBuilder text = new StringBuilder();
            for (JsonElement part : m.getAsJsonObject("message").getAsJsonArray("runs")) {
                if (part.getAsJsonObject().has("text")) text.append(part.getAsJsonObject().get("text").getAsString());
            }
            message(YOUTUBE, id, m.get("authorExternalChannelId").getAsString(), text.toString());
        } catch (RuntimeException ignored) {
            // not an ordinary chat message
        }
    }
}
