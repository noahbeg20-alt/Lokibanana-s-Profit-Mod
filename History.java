package me.donutprofit;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One "time,balance" line per balance change, saved per account. */
final class History {
    record Point(long time, double money) {}

    final List<Point> points = new ArrayList<>();
    private final Path file;

    History(UUID account) {
        file = FabricLoader.getInstance().getConfigDir().resolve("donutprofit-" + account + ".csv");
        try {
            if (!Files.exists(file)) return;
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                try {
                    String[] p = line.split(",");
                    points.add(new Point(Long.parseLong(p[0]), Double.parseDouble(p[1])));
                } catch (RuntimeException ignored) {
                    // skip a damaged line
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    void add(double money) {
        Point p = new Point(System.currentTimeMillis(), money);
        points.add(p);
        try {
            Files.writeString(file, p.time() + "," + p.money() + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
