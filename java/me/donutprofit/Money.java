package me.donutprofit;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Money {
    private static final Pattern NUMBER = Pattern.compile("(\\d[\\d,]*(?:\\.\\d+)?)\\s*([KMBTkmbt])?(?![A-Za-z])");

    /** Finds the balance in the sidebar lines, or null if there is none. */
    static Double find(List<String> lines) {
        for (String line : lines) {
            String l = line.toLowerCase(Locale.ROOT);
            if (l.contains("money") || l.contains("ᴍᴏɴᴇʏ")) {
                Double v = parse(line);
                if (v != null) return v;
            }
        }
        for (String line : lines) {
            if (line.trim().startsWith("$")) {
                Double v = parse(line);
                if (v != null) return v;
            }
        }
        return null;
    }

    private static Double parse(String s) {
        Matcher m = NUMBER.matcher(s);
        if (!m.find()) return null;
        double v = Double.parseDouble(m.group(1).replace(",", ""));
        if (m.group(2) != null) {
            v *= switch (m.group(2).toUpperCase(Locale.ROOT)) {
                case "K" -> 1e3;
                case "M" -> 1e6;
                case "B" -> 1e9;
                default -> 1e12;
            };
        }
        return v;
    }

    static String format(double v) {
        double a = Math.abs(v);
        String sign = v < 0 ? "-" : "";
        String[] units = {"", "K", "M", "B", "T"};
        int i = 0;
        while (a >= 1000 && i < units.length - 1) { a /= 1000; i++; }
        String n = String.format(Locale.ROOT, "%.2f", a).replaceAll("\\.?0+$", "");
        return sign + "$" + n + units[i];
    }
}
