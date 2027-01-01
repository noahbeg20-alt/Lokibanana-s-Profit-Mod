package me.donutprofit;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

final class Settings {
    static boolean hud = true, hudGraph = true, popups = true, popupClear = false;
    static boolean sound = true;
    static int soundChoice = 0, soundMin = 0, volume = 80;
    static int menuScale = 100; // percent
    static int popupMin = 0, popupStyle = 4, popupAnim = 0, popupSecs = 1;
    static int sky = -1, weather = -1; // -1: leave the game as it is
    static String twitch = "", youtube = "", command = "!join";
    static int giveawayTime = 3, giveawayStyle = 0, giveawayCorner = 1;
    static float posX = 1F, posY = 0F; // 0 to 1 across the screen; top right
    static int streak = 0, scale = 100; // scale: HUD size in percent

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("donutprofit.properties");
    }

    static void load() {
        try (var in = Files.newInputStream(file())) {
            Properties p = new Properties();
            p.load(in);
            hud = Boolean.parseBoolean(p.getProperty("hud", "true"));
            hudGraph = Boolean.parseBoolean(p.getProperty("hudGraph", "true"));
            scale = Math.clamp(Integer.parseInt(p.getProperty("scale", "100")), 50, 100);
            posX = Math.clamp(Float.parseFloat(p.getProperty("posX", "1")), 0F, 1F);
            posY = Math.clamp(Float.parseFloat(p.getProperty("posY", "0")), 0F, 1F);
            streak = Math.max(0, Integer.parseInt(p.getProperty("streak", "0")));
            popups = Boolean.parseBoolean(p.getProperty("popups", "true"));
            sound = Boolean.parseBoolean(p.getProperty("sound", "true"));
            soundChoice = Math.floorMod(Integer.parseInt(p.getProperty("soundChoice", "0")), 20);
            soundMin = Math.floorMod(Integer.parseInt(p.getProperty("soundMin", "0")), 8);
            volume = Math.clamp(Integer.parseInt(p.getProperty("volume", "80")), 10, 100);
            menuScale = Math.clamp(Integer.parseInt(p.getProperty("menuScale", "100")), 50, 120);
            popupClear = Boolean.parseBoolean(p.getProperty("popupClear", "false"));
            popupMin = Math.floorMod(Integer.parseInt(p.getProperty("popupMin", "0")), 6);
            popupStyle = Math.floorMod(Integer.parseInt(p.getProperty("popupStyle", "4")), 9);
            popupAnim = Math.floorMod(Integer.parseInt(p.getProperty("popupAnim", "0")), 3);
            popupSecs = Math.floorMod(Integer.parseInt(p.getProperty("popupSecs", "1")), 4);
            sky = Math.clamp(Integer.parseInt(p.getProperty("sky", "-1")), -1, 7);
            weather = Math.clamp(Integer.parseInt(p.getProperty("weather", "-1")), -1, 7);
            twitch = p.getProperty("twitch", "");
            youtube = p.getProperty("youtube", "");
            command = p.getProperty("command", "!join");
            giveawayTime = Math.floorMod(Integer.parseInt(p.getProperty("giveawayTime", "3")), 7);
            giveawayStyle = Math.floorMod(Integer.parseInt(p.getProperty("giveawayStyle", "0")), 4);
            giveawayCorner = Math.floorMod(Integer.parseInt(p.getProperty("giveawayCorner", "1")), 5);
        } catch (IOException | NumberFormatException ignored) {
            // first run: keep the defaults
        }
    }

    static void save() {
        try (var out = Files.newOutputStream(file())) {
            Properties p = new Properties();
            p.setProperty("hud", String.valueOf(hud));
            p.setProperty("hudGraph", String.valueOf(hudGraph));
            p.setProperty("scale", String.valueOf(scale));
            p.setProperty("streak", String.valueOf(streak));
            p.setProperty("popups", String.valueOf(popups));
            p.setProperty("popupMin", String.valueOf(popupMin));
            p.setProperty("popupStyle", String.valueOf(popupStyle));
            p.setProperty("popupAnim", String.valueOf(popupAnim));
            p.setProperty("popupSecs", String.valueOf(popupSecs));
            p.setProperty("popupClear", String.valueOf(popupClear));
            p.setProperty("posX", String.valueOf(posX));
            p.setProperty("posY", String.valueOf(posY));
            p.setProperty("sound", String.valueOf(sound));
            p.setProperty("soundChoice", String.valueOf(soundChoice));
            p.setProperty("soundMin", String.valueOf(soundMin));
            p.setProperty("volume", String.valueOf(volume));
            p.setProperty("menuScale", String.valueOf(menuScale));
            p.setProperty("sky", String.valueOf(sky));
            p.setProperty("weather", String.valueOf(weather));
            p.setProperty("twitch", twitch);
            p.setProperty("youtube", youtube);
            p.setProperty("command", command);
            p.setProperty("giveawayTime", String.valueOf(giveawayTime));
            p.setProperty("giveawayStyle", String.valueOf(giveawayStyle));
            p.setProperty("giveawayCorner", String.valueOf(giveawayCorner));
            p.store(out, "Donut Profit");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
