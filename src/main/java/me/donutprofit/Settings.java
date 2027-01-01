package me.donutprofit;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

final class Settings {
    static boolean hud = true, hudGraph = true;
    static int corner = 0;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("donutprofit.properties");
    }

    static void load() {
        try (var in = Files.newInputStream(file())) {
            Properties p = new Properties();
            p.load(in);
            hud = Boolean.parseBoolean(p.getProperty("hud", "true"));
            hudGraph = Boolean.parseBoolean(p.getProperty("hudGraph", "true"));
            corner = Math.floorMod(Integer.parseInt(p.getProperty("corner", "0")), 4);
        } catch (IOException | NumberFormatException ignored) {
            // first run: keep the defaults
        }
    }

    static void save() {
        try (var out = Files.newOutputStream(file())) {
            Properties p = new Properties();
            p.setProperty("hud", String.valueOf(hud));
            p.setProperty("hudGraph", String.valueOf(hudGraph));
            p.setProperty("corner", String.valueOf(corner));
            p.store(out, "Donut Profit");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
