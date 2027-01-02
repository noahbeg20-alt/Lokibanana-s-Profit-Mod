package me.donutprofit;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads DonutSMP payment messages and keeps totals per player. */
final class Payments {
    static final class Person {
        String name;
        double got, sent;

        double net() {
            return got - sent;
        }
    }

    private static final String NAME = "(?<name>\\.?[A-Za-z0-9_]{1,16})";
    private static final String AMOUNT = "\\$\\s?(?<amount>\\d[\\d,]*(?:\\.\\d+)?)\\s?(?<unit>[KMBTkmbt]?)";
    // Anything short, such as a rank, may come first. A ':' or '»' or '<' means a player is talking,
    // so a fake line typed in chat is ignored.
    private static final String START = "^(?:[^:»›<>]{0,24}?(?<![A-Za-z0-9_.]))?";
    private static final String END = "(?![A-Za-z0-9,]).*$";

    private static Pattern line(String middle) {
        return Pattern.compile(START + middle + END, Pattern.CASE_INSENSITIVE);
    }

    // the different ways a server can say you were paid, or that you paid
    private static final Pattern[] GOT = {
            line(NAME + " (?:has )?(?:paid|sent) you " + AMOUNT),
            line("You (?:were|have been) paid " + AMOUNT + " (?:by|from) " + NAME),
            line("You(?: have|'ve)? received " + AMOUNT + " from " + NAME),
            line("Payment received:? " + AMOUNT + " from " + NAME)};
    // the summary when you log back in, which names nobody
    private static final Pattern AWAY = line("You were paid " + AMOUNT + " while you were (?:away|offline|gone)");
    private static final String TAX = "(?: \\(\\+\\$\\s?(?<tax>[\\d.,]+)\\s?(?<taxunit>[KMBTkmbt]?) tax\\))?";
    private static final Pattern[] SENT = {
            line("You (?:have )?(?:paid|sent) " + NAME + " " + AMOUNT + TAX),
            line("You (?:have )?(?:paid|sent) " + AMOUNT + " to " + NAME + TAX)};

    // auction house (and shop) buys, and someone buying your listing
    private static final Pattern BOUGHT = line("You bought .+? for " + AMOUNT);
    private static final Pattern SOLD = line(NAME + " bought your .+? for " + AMOUNT);

    // /sell: either a sentence about it, or (just after using /sell) a line that is only the money
    private static final Pattern SOLD_ITEMS = line("(?:You (?:have )?sold|Sold) [^$]+? for \\+?" + AMOUNT);
    private static final Pattern EARNED = Pattern.compile(
            "^(?:SELL\\s*[»:|-]?\\s*)?\\+?\\s?" + AMOUNT + "!?(?: \\([^)]*\\))?$", Pattern.CASE_INSENSITIVE);
    private long sellAt, saleAt;
    private double saleAmount;
    private boolean saleSentence;

    void selling() {
        sellAt = System.currentTimeMillis();
    }

    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ", PLAIN = "abcdefghijklmnopqrstuvwyz";

    /** Colour codes, icons and small capital letters taken out, so the words can be read. */
    static String plain(String message) {
        String text = message.replaceAll("§.", "").replace('\u00a0', ' ').replace('\uff04', '$');
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int small = SMALL.indexOf(c);
            if (small >= 0) out.append(PLAIN.charAt(small));
            else if (c >= '\ue000' && c <= '\uf8ff' || c >= '\u200b' && c <= '\u200f') out.append(' ');
            else out.append(c);
        }
        return out.toString().replaceAll("\\s+", " ").trim();
    }

    record Event(double amount, long time, double tax) {}

    double taxTotal;

    /** Tax paid on /pay after the given time. */
    double taxSince(long time) {
        double total = 0;
        for (int i = events.size() - 1; i >= 0 && events.get(i).time() > time; i--) total += events.get(i).tax();
        return total;
    }

    final List<Event> events = new ArrayList<>();
    private final Map<String, Person> people = new HashMap<>();
    private final Path file;

    Payments(UUID account) {
        file = FabricLoader.getInstance().getConfigDir().resolve("donutprofit-payments-" + account + ".csv");
        try {
            if (!Files.exists(file)) return;
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                try {
                    String[] p = line.split(",");
                    apply(p[0], Double.parseDouble(p[1]), p.length > 2 ? Long.parseLong(p[2]) : 0,
                            p.length > 3 ? Double.parseDouble(p[3]) : 0);
                } catch (RuntimeException ignored) {
                    // skip a damaged line
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Money received minus money paid after the given time. */
    double since(long time) {
        double total = 0;
        // newest are last, so stop at the first one that is too old (this runs every frame)
        for (int i = events.size() - 1; i >= 0 && events.get(i).time() > time; i--) total += events.get(i).amount();
        return total;
    }

    /** The latest messages with a $ in them, for /profit debug. */
    final Deque<String> recent = new ArrayDeque<>();

    private String lastSeen = "";
    private long lastAt;
    private boolean lastBar;

    /** actionBar: the message was shown above the hotbar. The same payment can show there and in chat. */
    void read(String message, boolean actionBar) {
        String text = plain(message);
        long now = System.currentTimeMillis();
        if (text.equals(lastSeen) && actionBar != lastBar && now - lastAt < 2000) return;
        if (actionBar && text.equals(lastSeen) && now - lastAt < 5000) return; // the bar is resent while it shows

        double amount, tax = 0;
        String name;
        double step = 0; // how much a rounded figure such as $1B can be short
        Matcher m = first(GOT, text);
        if (m != null) {
            step = step(m.group("amount"), m.group("unit"));
            name = m.group("name");
            amount = value(m.group("amount"), m.group("unit"));
        } else if ((m = AWAY.matcher(text)).find()) {
            name = "";
            amount = value(m.group("amount"), m.group("unit"));
        } else if ((m = SOLD_ITEMS.matcher(text)).find()
                || now - sellAt < 600_000 && (m = EARNED.matcher(text)).find()) {
            name = "";
            amount = value(m.group("amount"), m.group("unit"));
            boolean sentence = m.pattern() == SOLD_ITEMS;
            // one sale can be announced twice, in words and as a bare amount: count it once
            if (sentence != saleSentence && amount == saleAmount && now - saleAt < 3000) return;
            saleSentence = sentence;
            saleAmount = amount;
            saleAt = now;
        } else if ((m = BOUGHT.matcher(text)).find()) {
            name = "";
            amount = -value(m.group("amount"), m.group("unit"));
        } else if ((m = SOLD.matcher(text)).find()) {
            name = "";
            amount = value(m.group("amount"), m.group("unit"));
        } else if ((m = first(SENT, text)) != null) {
            name = m.group("name");
            amount = value(m.group("amount"), m.group("unit"));
            if (m.group("tax") != null) tax = value(m.group("tax"), m.group("taxunit"));
            amount += tax;
            amount = -amount;
        } else {
            note("NOT counted: " + text);
            return;
        }
        note("counted " + Ui.signed(amount) + ": " + text);
        lastSeen = text;
        lastAt = now;
        lastBar = actionBar;
        record(name, amount, tax);
        if (step > 0) Exact.rounded(name, step);
    }

    /** "1B" may stand for anything up to 2B, "1.1B" up to 1.2B; a figure written out in full is exact. */
    private static double step(String number, String unit) {
        if (unit.isEmpty()) return 0;
        int dot = number.indexOf('.');
        return value("1", unit) / Math.pow(10, dot < 0 ? 0 : number.length() - dot - 1);
    }

    /** Money a rounded message left out, found from your exact balance. */
    void adjust(String name, double amount) {
        recent.addLast("added " + Ui.signed(amount) + " that a $ message rounded off");
        if (recent.size() > 8) recent.removeFirst();
        save(name, amount, 0);
        DonutProfit.paymentMoved(amount);
    }

    /** For /profit debug: what came in with a $ in it, and what was made of it. */
    private void note(String line) {
        if (!line.contains("$")) return;
        recent.addLast(line);
        if (recent.size() > 8) recent.removeFirst();
    }

    private static Matcher first(Pattern[] patterns, String text) {
        for (Pattern p : patterns) {
            Matcher m = p.matcher(text);
            if (m.find()) return m;
        }
        return null;
    }

    private List<Person> sorted;

    /** Everyone, biggest gain first. */
    List<Person> ranked() {
        if (sorted == null) { // the menu asks every frame, so sort only after a payment
            sorted = new ArrayList<>(people.values());
            sorted.sort(Comparator.comparingDouble(Person::net).reversed());
        }
        return new ArrayList<>(sorted);
    }

    private void record(String name, double amount, double tax) {
        save(name, amount, tax);
        DonutProfit.paymentMoved(amount);
        if (amount > 0) {
            if (!name.isEmpty()) AuctionHost.paid(name, amount);
            if (!name.isEmpty()) Popups.show(name, amount); // no "paid you" pop-up for a sale
            Sounds.payment(amount);
        }
    }

    private void save(String name, double amount, double tax) {
        long time = System.currentTimeMillis();
        apply(name, amount, time, tax);
        try {
            Files.writeString(file, name + "," + amount + "," + time + "," + tax + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void apply(String name, double amount, long time, double tax) {
        events.add(new Event(amount, time, tax));
        taxTotal += tax;
        sorted = null;
        if (name.isEmpty()) return; // trades count towards profit but aren't a player in the list
        Person p = people.computeIfAbsent(name.toLowerCase(Locale.ROOT), k -> new Person());
        p.name = name;
        if (amount >= 0) p.got += amount;
        else p.sent -= amount;
    }

    private static double value(String number, String unit) {
        double v = Double.parseDouble(number.replace(",", ""));
        return switch (unit.toUpperCase(Locale.ROOT)) {
            case "K" -> v * 1e3;
            case "M" -> v * 1e6;
            case "B" -> v * 1e9;
            case "T" -> v * 1e12;
            default -> v;
        };
    }
}
