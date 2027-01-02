package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DonutSMP's payment messages are rounded ($1.07B can read as $1B). With your API key the mod knows your
 * exact balance, so after a rounded payment it looks again and adds whatever the message left out.
 */
final class Exact {
    private static final Pattern MONEY = Pattern.compile("\"money\"\\s*:\\s*\"?([0-9]+(?:\\.[0-9]+)?(?:[eE]\\+?[0-9]+)?)");
    private static HttpClient client;

    private static String status = "waiting";

    /** For /profit debug. */
    static String status() {
        return Settings.apiKey.isBlank() ? "OFF - no API key (paste it on the Auctions page)" : status;
    }

    private static double known = -1; // exact balance, and when it was true
    private static long knownAt;

    private static double room; // how much the messages since then may have left out
    private static String payer = "";
    private static long askAt;
    private static int tries;
    private static boolean asking;
    private static volatile double answer = -1;
    private static volatile boolean answered;
    private static long sentAt;

    /** A payment came in whose message only gave a rounded figure; step is the most it can be short. */
    static void rounded(String name, double step) {
        room += step;
        payer = name;
        tries = 0;
        askAt = System.currentTimeMillis() + 4000;
    }

    /**
     * The part of a change in balance that the counted messages don't explain, if rounding can explain it;
     * otherwise 0, because something else moved your money.
     */
    static double missing(double change, double counted, double room) {
        double gap = change - counted;
        return Math.abs(gap) >= 1 && gap < room && gap > -room / 2 ? gap : 0;
    }

    static void tick(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        if (Settings.apiKey.isBlank() || mc.level == null || server == null
                || !server.ip.toLowerCase(Locale.ROOT).contains("donutsmp")) {
            known = -1; // money can move while you're away
            room = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (answered) {
            answered = false;
            asking = false;
            take(mc, answer);
        }
        if (asking && now - sentAt > 20_000) asking = false;
        if (!asking && now >= askAt) ask(mc.getUser().getName());
    }

    private static void take(Minecraft mc, double money) {
        long now = System.currentTimeMillis();
        status = money < 0 ? "couldn't read your balance, check the API key" : "working";
        if (money < 0) { // couldn't be read
            askAt = now + 30_000;
            return;
        }
        if (room > 0 && known >= 0) {
            double counted = DonutProfit.payments(mc).since(knownAt);
            if (money == known && tries++ < 5) { // their figure hasn't caught up yet
                askAt = now + 10_000;
                return;
            }
            double gap = missing(money - known, counted, room);
            if (gap != 0) DonutProfit.payments(mc).adjust(payer, gap);
        }
        room = 0;
        known = money;
        knownAt = System.currentTimeMillis();
        askAt = now + 60_000; // keep the figure fresh for the next payment
    }

    private static void ask(String name) {
        asking = true;
        sentAt = System.currentTimeMillis();
        try {
            if (client == null) client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.donutsmp.net/v1/stats/" + name))
                    .header("Authorization", "Bearer " + Settings.apiKey)
                    .timeout(Duration.ofSeconds(10)).GET().build();
            client.sendAsync(request, HttpResponse.BodyHandlers.ofString()).whenComplete((reply, error) -> {
                double money = -1;
                if (reply != null && reply.statusCode() == 200) {
                    Matcher m = MONEY.matcher(reply.body());
                    if (m.find()) money = Double.parseDouble(m.group(1));
                }
                answer = money;
                answered = true;
            });
        } catch (RuntimeException e) {
            answer = -1;
            answered = true;
        }
    }
}
