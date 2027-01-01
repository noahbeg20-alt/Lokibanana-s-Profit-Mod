package me.donutprofit;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

final class Settings {
    static boolean hud = true, hudGraph = true, popups = true, popupClear = false;
    static boolean sound = true;
    static int soundChoice = 0, volume = 80;
    static int menuScale = 100; // percent
    static int popupStyle = 4, popupAnim = 0, popupSeconds = 3;
    static double popupFrom = 0, soundFrom = 0;
    static int giveawaySeconds = 300, gameLength = 0; // 0: each game has its own
    static int sky = -1, weather = -1; // -1: leave the game as it is
    static String twitch = "", youtube = "", command = "!join";
    static int giveawayStyle = 0, giveawayCorner = 1;
    static boolean blood = true;
    static int endSky = -1;
    static boolean nameColorOn, sentColorOn, gotColorOn;
    static int nameColor = 0x5599FF, sentColor = 0xFF5555, gotColor = 0x55FF55;
    static int theme = 0, skySpeed = 1, tint = -1, glow = -1;
    static boolean bars = false, stars = false, fpsHud = false, coordsHud = false, pingHud = false, clockHud = false;
    static String friends = "";
    static int friendColor = 0xFFD23F;

    static java.util.List<String> friendList() {
        return new java.util.ArrayList<>(friends.isEmpty() ? java.util.List.of() : java.util.List.of(friends.split(",")));
    }

    static float[] smallX = {0F, 0F, 0F, 0F}, smallY = {0.02F, 0.09F, 0.16F, 0.23F};

    static void resetHudPlaces() {
        posX = 1F;
        posY = 0F;
        for (int i = 0; i < 4; i++) {
            smallX[i] = 0F;
            smallY[i] = 0.02F + i * 0.07F;
        }
    }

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
            scale = Math.clamp(Integer.parseInt(p.getProperty("scale", "100")), 25, 300);
            posX = Math.clamp(Float.parseFloat(p.getProperty("posX", "1")), 0F, 1F);
            posY = Math.clamp(Float.parseFloat(p.getProperty("posY", "0")), 0F, 1F);
            streak = Math.max(0, Integer.parseInt(p.getProperty("streak", "0")));
            popups = Boolean.parseBoolean(p.getProperty("popups", "true"));
            sound = Boolean.parseBoolean(p.getProperty("sound", "true"));
            soundChoice = Math.floorMod(Integer.parseInt(p.getProperty("soundChoice", "0")), 20);
            soundFrom = Math.max(0, Double.parseDouble(p.getProperty("soundFrom", "0")));
            volume = Math.clamp(Integer.parseInt(p.getProperty("volume", "80")), 0, 100);
            menuScale = Math.clamp(Integer.parseInt(p.getProperty("menuScale", "100")), 40, 150);
            popupClear = Boolean.parseBoolean(p.getProperty("popupClear", "false"));
            popupFrom = Math.max(0, Double.parseDouble(p.getProperty("popupFrom", "0")));
            popupStyle = Math.floorMod(Integer.parseInt(p.getProperty("popupStyle", "4")), 9);
            popupAnim = Math.floorMod(Integer.parseInt(p.getProperty("popupAnim", "0")), 3);
            popupSeconds = Math.clamp(Integer.parseInt(p.getProperty("popupSeconds", "3")), 1, 86400);
            sky = Math.clamp(Integer.parseInt(p.getProperty("sky", "-1")), -1, 27);
            weather = Math.clamp(Integer.parseInt(p.getProperty("weather", "-1")), -1, 7);
            twitch = p.getProperty("twitch", "");
            youtube = p.getProperty("youtube", "");
            command = p.getProperty("command", "!join");
            giveawaySeconds = Math.clamp(Integer.parseInt(p.getProperty("giveawaySeconds", "300")), 5, 86400);
            gameLength = Math.clamp(Integer.parseInt(p.getProperty("gameLength", "0")), 0, 3600);
            giveawayStyle = Math.floorMod(Integer.parseInt(p.getProperty("giveawayStyle", "0")), 4);
            giveawayCorner = Math.floorMod(Integer.parseInt(p.getProperty("giveawayCorner", "1")), 5);
            blood = Boolean.parseBoolean(p.getProperty("blood", "true"));
            endSky = Math.clamp(Integer.parseInt(p.getProperty("endSky", "-1")), -1, 7);
            nameColorOn = Boolean.parseBoolean(p.getProperty("nameColorOn", "false"));
            nameColor = Integer.parseInt(p.getProperty("nameColor", String.valueOf(0x5599FF))) & 0xFFFFFF;
            sentColorOn = Boolean.parseBoolean(p.getProperty("sentColorOn", "false"));
            sentColor = Integer.parseInt(p.getProperty("sentColor", String.valueOf(0xFF5555))) & 0xFFFFFF;
            gotColorOn = Boolean.parseBoolean(p.getProperty("gotColorOn", "false"));
            gotColor = Integer.parseInt(p.getProperty("gotColor", String.valueOf(0x55FF55))) & 0xFFFFFF;
            theme = Math.clamp(Integer.parseInt(p.getProperty("theme", "0")), 0, 7);
            skySpeed = Math.clamp(Integer.parseInt(p.getProperty("skySpeed", "1")), 0, 3);
            tint = Math.clamp(Integer.parseInt(p.getProperty("tint", "-1")), -1, 7);
            glow = Math.clamp(Integer.parseInt(p.getProperty("glow", "-1")), -1, 7);
            bars = Boolean.parseBoolean(p.getProperty("bars", "false"));
            stars = Boolean.parseBoolean(p.getProperty("stars", "false"));
            fpsHud = Boolean.parseBoolean(p.getProperty("fpsHud", "false"));
            coordsHud = Boolean.parseBoolean(p.getProperty("coordsHud", "false"));
            pingHud = Boolean.parseBoolean(p.getProperty("pingHud", "false"));
            clockHud = Boolean.parseBoolean(p.getProperty("clockHud", "false"));
            friends = p.getProperty("friends", "");
            friendColor = Integer.parseInt(p.getProperty("friendColor", "16765503")) & 0xFFFFFF;
            for (int i = 0; i < 4; i++) {
                smallX[i] = Math.clamp(Float.parseFloat(p.getProperty("smallX" + i, "" + smallX[i])), 0F, 1F);
                smallY[i] = Math.clamp(Float.parseFloat(p.getProperty("smallY" + i, "" + smallY[i])), 0F, 1F);
            }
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
            p.setProperty("popupFrom", String.valueOf(popupFrom));
            p.setProperty("popupStyle", String.valueOf(popupStyle));
            p.setProperty("popupAnim", String.valueOf(popupAnim));
            p.setProperty("popupSeconds", String.valueOf(popupSeconds));
            p.setProperty("popupClear", String.valueOf(popupClear));
            p.setProperty("posX", String.valueOf(posX));
            p.setProperty("posY", String.valueOf(posY));
            p.setProperty("sound", String.valueOf(sound));
            p.setProperty("soundChoice", String.valueOf(soundChoice));
            p.setProperty("soundFrom", String.valueOf(soundFrom));
            p.setProperty("volume", String.valueOf(volume));
            p.setProperty("menuScale", String.valueOf(menuScale));
            p.setProperty("sky", String.valueOf(sky));
            p.setProperty("weather", String.valueOf(weather));
            p.setProperty("twitch", twitch);
            p.setProperty("youtube", youtube);
            p.setProperty("command", command);
            p.setProperty("giveawaySeconds", String.valueOf(giveawaySeconds));
            p.setProperty("gameLength", String.valueOf(gameLength));
            p.setProperty("giveawayStyle", String.valueOf(giveawayStyle));
            p.setProperty("giveawayCorner", String.valueOf(giveawayCorner));
            p.setProperty("blood", String.valueOf(blood));
            p.setProperty("endSky", String.valueOf(endSky));
            p.setProperty("nameColorOn", String.valueOf(nameColorOn));
            p.setProperty("nameColor", String.valueOf(nameColor));
            p.setProperty("sentColorOn", String.valueOf(sentColorOn));
            p.setProperty("sentColor", String.valueOf(sentColor));
            p.setProperty("gotColorOn", String.valueOf(gotColorOn));
            p.setProperty("gotColor", String.valueOf(gotColor));
            p.setProperty("theme", String.valueOf(theme));
            p.setProperty("skySpeed", String.valueOf(skySpeed));
            p.setProperty("tint", String.valueOf(tint));
            p.setProperty("glow", String.valueOf(glow));
            p.setProperty("bars", String.valueOf(bars));
            p.setProperty("stars", String.valueOf(stars));
            p.setProperty("fpsHud", String.valueOf(fpsHud));
            p.setProperty("coordsHud", String.valueOf(coordsHud));
            p.setProperty("pingHud", String.valueOf(pingHud));
            p.setProperty("clockHud", String.valueOf(clockHud));
            p.setProperty("friends", friends);
            p.setProperty("friendColor", String.valueOf(friendColor));
            for (int i = 0; i < 4; i++) {
                p.setProperty("smallX" + i, String.valueOf(smallX[i]));
                p.setProperty("smallY" + i, String.valueOf(smallY[i]));
            }
            p.store(out, "Donut Profit");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
