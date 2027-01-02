package me.donutprofit;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The rules of one live auction: bids, the clock and who is winning. No Minecraft code in here. */
final class AuctionCore {
    boolean live;
    double minimum, increment, top;
    int antiSnipe; // seconds
    long endAt, length;
    String leader = "";
    int bids;
    /** What each player has sent, when bids are payments. */
    final Map<String, Double> paid = new LinkedHashMap<>();

    void start(long now, int seconds, double minimum, double increment, int antiSnipe) {
        live = true;
        length = seconds * 1000L;
        endAt = now + length;
        this.minimum = minimum;
        this.increment = increment;
        this.antiSnipe = antiSnipe;
        top = 0;
        leader = "";
        bids = 0;
        paid.clear();
    }

    /** The least the next bid can be. */
    double next() {
        return bids == 0 ? Math.max(1, minimum) : top + Math.max(1, increment);
    }

    boolean bid(long now, String name, double amount) {
        if (!live || now >= endAt || amount < next()) return false;
        top = amount;
        leader = name;
        bids++;
        // a late bid pushes the end back, so nobody can snipe it
        if (antiSnipe > 0 && endAt - now < antiSnipe * 1000L) endAt = now + antiSnipe * 1000L;
        return true;
    }

    /** A payment adds to what that player has already sent, and the total is their bid. */
    boolean payment(long now, String name, double amount) {
        if (!live || now >= endAt) return false;
        String key = name;
        for (String k : paid.keySet()) if (k.equalsIgnoreCase(name)) key = k;
        double total = paid.merge(key, amount, Double::sum);
        return bid(now, key, total);
    }

    long left(long now) {
        return Math.max(0, endAt - now);
    }

    // ---------------------------------------------------------------- reading chat

    private static final String NAME = "(?<name>\\.?[A-Za-z0-9_]{1,16})";
    private static final String RANK = "(?:\\[[^\\]\\[<>]{1,16}\\]\\s*|[^A-Za-z0-9_<\\[\\s.]{1,4}\\s*){0,3}";

    /**
     * Reads "Name: bid 500k" and the like. The whole line has to fit, so nobody can bid in another
     * player's name by typing it. Returns {name, amount} or null.
     */
    static String[] chatBid(String line, String word) {
        String text = line.replaceAll("§.", "").replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
        Pattern p = Pattern.compile("^" + RANK + "<?" + NAME + ">?(?: -> (?i:you|me))?\\s?(?:[:»›>]| )\\s?(?<said>.+)$");
        Matcher m = p.matcher(text);
        if (!m.matches()) return null;
        // without a separator it only counts in the <Name> form
        String between = text.substring(m.end("name"), m.start("said"));
        if (between.isBlank() && !text.substring(0, m.start("name")).endsWith("<")) return null;
        Double amount = said(m.group("said"), word);
        return amount == null ? null : new String[]{m.group("name"), String.valueOf(amount.doubleValue())};
    }

    /** The amount in a message such as "bid 2.5m", or null if it isn't a bid. */
    static Double said(String message, String word) {
        String t = message.trim();
        String w = word.trim();
        if (!w.isEmpty()) {
            if (t.length() <= w.length() || !t.regionMatches(true, 0, w, 0, w.length()) || t.charAt(w.length()) != ' ') {
                return null;
            }
            t = t.substring(w.length()).trim();
        }
        if (t.contains(" ") || t.contains(",") && !t.matches("\\$?\\d{1,3}(,\\d{3})+")) return null;
        Double v = Values.money(t);
        return v == null || v <= 0 ? null : v;
    }
}
