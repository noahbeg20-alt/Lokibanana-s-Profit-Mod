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
    // allows a rank such as [VIP] or [+] in front of the name
    private static final String START = "^[^A-Za-z0-9_<:]*?(?:\\[[^\\]\\[<>:]{1,16}\\][^A-Za-z0-9_<:]*?)?";
    private static final String END = "(?![A-Za-z0-9,]).*$";
    // Whole-line matches only, so a player typing a fake line in chat is ignored.
    private static final Pattern GOT = Pattern.compile(START + NAME + " paid you " + AMOUNT + END);
    private static final Pattern GOT_BY = Pattern.compile(START + "You were paid " + AMOUNT + " by " + NAME + END);
    private static final Pattern SENT = Pattern.compile(START + "You paid " + NAME + " " + AMOUNT
            + "(?: \\(\\+\\$\\s?(?<tax>[\\d.,]+)\\s?(?<taxunit>[KMBTkmbt]?) tax\\))?" + END);

    // auction house (and shop) buys, and someone buying your listing
    private static final Pattern BOUGHT = Pattern.compile(START + "You bought .+? for " + AMOUNT + END);
    private static final Pattern SOLD = Pattern.compile(START + NAME + " bought your .+? for " + AMOUNT + END);

    record Event(double amount, long time) {}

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
                    apply(p[0], Double.parseDouble(p[1]), p.length > 2 ? Long.parseLong(p[2]) : 0);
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

    void read(String message) {
        String text = message.replaceAll("§.", "").replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
        if (text.contains("$")) {
            recent.addLast(text);
            if (recent.size() > 5) recent.removeFirst();
        }
        Matcher m = GOT.matcher(text);
        if (!m.find()) m = GOT_BY.matcher(text);
        if (m.find()) {
            record(m.group("name"), value(m.group("amount"), m.group("unit")));
            return;
        }
        m = BOUGHT.matcher(text);
        if (m.find()) {
            record("", -value(m.group("amount"), m.group("unit")));
            return;
        }
        m = SOLD.matcher(text);
        if (m.find()) {
            record("", value(m.group("amount"), m.group("unit")));
            return;
        }
        m = SENT.matcher(text);
        if (m.find()) {
            double total = value(m.group("amount"), m.group("unit"));
            if (m.group("tax") != null) total += value(m.group("tax"), m.group("taxunit"));
            record(m.group("name"), -total);
        }
    }

    /** A change seen on the sidebar that no chat message explained. Counts to profit, no pop-up. */
    void adjust(double amount) {
        save("", amount);
    }

    /** Everyone, biggest gain first. */
    List<Person> ranked() {
        List<Person> list = new ArrayList<>(people.values());
        list.sort(Comparator.comparingDouble(Person::net).reversed());
        return list;
    }

    private void record(String name, double amount) {
        save(name, amount);
        DonutProfit.paymentMoved(amount);
        if (amount > 0) {
            if (!name.isEmpty()) AuctionHost.paid(name, amount);
            if (!name.isEmpty()) Popups.show(name, amount); // no "paid you" pop-up for a sale
            Sounds.payment(amount);
        }
    }

    private void save(String name, double amount) {
        long time = System.currentTimeMillis();
        apply(name, amount, time);
        try {
            Files.writeString(file, name + "," + amount + "," + time + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void apply(String name, double amount, long time) {
        events.add(new Event(amount, time));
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
