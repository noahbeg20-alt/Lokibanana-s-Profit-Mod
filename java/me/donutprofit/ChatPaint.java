package me.donutprofit;

import java.util.Arrays;
import java.util.Collection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Decides which characters of a chat line get a new colour. -1 leaves a character alone. */
final class ChatPaint {
    private static final String NAME = "(?<name>\\.?[A-Za-z0-9_]{1,16})";
    private static final String MONEY = "(?<money>\\$\\s?\\d[\\d,]*(?:\\.\\d+)?\\s?[KMBTkmbt]?)(?![A-Za-z0-9,])";
    private static final String LEAD = "^[^A-Za-z0-9_<:]*?";
    private static final Pattern SENT = Pattern.compile(LEAD + "You paid " + NAME + " " + MONEY);
    private static final Pattern GOT = Pattern.compile(LEAD + NAME + " paid you " + MONEY);
    private static final Pattern WERE = Pattern.compile(LEAD + "You were paid " + MONEY + " by " + NAME);
    private static final Pattern BRACKETS = Pattern.compile("^<" + NAME + ">");

    private static final Pattern TAX = Pattern.compile("\\+?\\$\\s?\\d[\\d,.]*\\s?[KMBTkmbt]?\\s+tax\\b");
    private static final int YELLOW = 0xFFFF55;

    /** name, sent and got are colours as 0xRRGGBB, or -1 when switched off. */
    static int[] colors(String line, Collection<String> online, int name, int sent, int got) {
        int[] out = new int[line.length()];
        Arrays.fill(out, -1);
        if (name >= 0) {
            for (String player : online) {
                if (player.length() < 3) continue;
                for (int at = line.indexOf(player); at >= 0; at = line.indexOf(player, at + 1)) {
                    int end = at + player.length();
                    if (!part(line, at - 1) && !part(line, end)) Arrays.fill(out, at, end, name);
                }
            }
            Matcher m = BRACKETS.matcher(line);
            if (m.find()) fill(out, m, "name", name);
        }
        for (Pattern pattern : new Pattern[]{SENT, GOT, WERE}) {
            Matcher m = pattern.matcher(line);
            if (!m.find()) continue;
            if (name >= 0) fill(out, m, "name", name);
            int money = pattern == SENT ? sent : got;
            if (money >= 0) fill(out, m, "money", money);
            break;
        }
        Matcher tax = TAX.matcher(line); // tax you paid is always yellow
        while (tax.find()) Arrays.fill(out, tax.start(), tax.end(), YELLOW);
        return out;
    }

    private static void fill(int[] out, Matcher m, String group, int color) {
        Arrays.fill(out, m.start(group), m.end(group), color);
    }

    private static boolean part(String line, int i) {
        return i >= 0 && i < line.length() && (Character.isLetterOrDigit(line.charAt(i)) || line.charAt(i) == '_');
    }
}
