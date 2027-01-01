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
    // Whole-line matches only, so a player typing a fake line in chat is ignored.
    private static final Pattern GOT = Pattern.compile("^" + NAME + " paid you " + AMOUNT + "\\.?$");
    private static final Pattern GOT_BY = Pattern.compile("^You were paid " + AMOUNT + " by " + NAME + "\\.?$");
    private static final Pattern SENT = Pattern.compile("^You paid " + NAME + " " + AMOUNT
            + "(?: \\(\\+\\$\\s?(?<tax>[\\d.,]+)\\s?(?<taxunit>[KMBTkmbt]?) tax\\))?\\.?$");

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

    void read(String message) {
        String text = message.replaceAll("§.", "").trim();
        Matcher m = GOT.matcher(text);
        if (!m.matches()) m = GOT_BY.matcher(text);
        if (m.matches()) {
            record(m.group("name"), value(m.group("amount"), m.group("unit")));
            return;
        }
        m = SENT.matcher(text);
        if (m.matches()) {
            double total = value(m.group("amount"), m.group("unit"));
            if (m.group("tax") != null) total += value(m.group("tax"), m.group("taxunit"));
            record(m.group("name"), -total);
        }
    }

    /** Everyone, biggest gain first. */
    List<Person> ranked() {
        List<Person> list = new ArrayList<>(people.values());
        list.sort(Comparator.comparingDouble(Person::net).reversed());
        return list;
    }

    private void record(String name, double amount) {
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
