package me.donutprofit;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads and writes the values people type in. Each reader returns null if it can't understand. */
final class Values {
    private static final Pattern TIME = Pattern.compile("(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+)s?)?");

    /** "45", "45s", "3m", "1m30s", "2h" or "3:00", as seconds. */
    static Integer seconds(String text) {
        String t = text.toLowerCase(Locale.ROOT).replace(" ", "").replace("min", "m").replace("sec", "s");
        if (t.matches("\\d{1,4}:\\d\\d")) {
            String[] parts = t.split(":");
            return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
        }
        Matcher m = TIME.matcher(t);
        if (t.isEmpty() || t.length() > 10 || !m.matches()) return null;
        long total = part(m.group(1)) * 3600 + part(m.group(2)) * 60 + part(m.group(3));
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    private static long part(String digits) {
        return digits == null ? 0 : Long.parseLong(digits);
    }

    static String time(int seconds) {
        int h = seconds / 3600, m = seconds / 60 % 60, s = seconds % 60;
        String out = (h > 0 ? h + "h " : "") + (m > 0 ? m + "m " : "") + (s > 0 || seconds == 0 ? s + "s" : "");
        return out.trim();
    }

    /** "0", "5000", "250k", "5m", "1.5b" or "2t". Here m means million. */
    static Double money(String text) {
        String t = text.toLowerCase(Locale.ROOT).replaceAll("[$, ]", "");
        if (!t.matches("\\d{1,15}(\\.\\d+)?[kmbt]?")) return null;
        double times = 1;
        char last = t.charAt(t.length() - 1);
        int unit = "kmbt".indexOf(last);
        if (unit >= 0) {
            times = Math.pow(1000, unit + 1);
            t = t.substring(0, t.length() - 1);
        }
        return Double.parseDouble(t) * times;
    }

    static Integer number(String text) {
        String t = text.replaceAll("[% ,]", "");
        return t.matches("\\d{1,7}") ? Integer.valueOf(t) : null;
    }
}
