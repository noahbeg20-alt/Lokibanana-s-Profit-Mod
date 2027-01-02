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
    static int gameVolume = 80; // just the games, 0 is silent
    static boolean gameMusic = true;
    static int crosshair = 0, crosshairColor = 0, crosshairSize = 2; // 0: the game's own
    static final boolean[] extraHud = new boolean[11];
    static int crystalLook, pvpLook, cape, headwear; // 0 for none
    static boolean catTail;
    static String boostBefore = ""; // your video settings from before the FPS boost
    static int emoteVolume = 70; // the songs your emotes play
    static double payGuard = 10_000_000; // ask again before paying this much or more, 0 is off
    static int giveawaySeconds = 300, gameLength = 0; // 0: each game has its own
    static int sky = -1, weather = -1; // -1: leave the game as it is
    static boolean aurora; // the aurora overhead
    static int clouds = -1; // a painted cloud sky overhead, as its number in EndSky
    static boolean lyricFar; // lyrics hanging out in the distance
    static String emoteStars = ""; // favourite emotes, as ",3,17,"
    static boolean weatherSky = true; // each weather brings its own clouds
    static String twitch = "", youtube = "", command = "!loki";
    static boolean tiktok; // connect to TikFinity by itself
    static int giveawayStyle = 0, giveawayCorner = 1, giveawayColor = 0;
    static String prize = "";
    static int afkSeconds = 300;
    // the stream screens: what they say, the scene, your pose, title colour, and your own words
    static int screenSays = 0, screenScene = 0, screenPose = 0, screenColor = 0;
    static boolean screenDance = true; // Orange Justice
    static String screenTitle = "", screenLine = "";
    static boolean blood = true;
    static int character = 0; // the goofy character picked on the Skins tab
    static boolean wearing = false;
    static int endSky = -1;
    static boolean nameColorOn, sentColorOn, gotColorOn;
    static int nameColor = 0x5599FF, sentColor = 0xFF5555, gotColor = 0x55FF55;
    static int theme = 0, skySpeed = 1, tint = -1, glow = -1;
    static boolean bars = false, stars = false, fpsHud = false, coordsHud = false, pingHud = false, clockHud = false;
    static String friends = "";
    static String apiKey = "", savedSearches = "", prices = ""; // the key is only ever sent to api.donutsmp.net
    static int friendColor = 0xFFD23F;
    static boolean music = false, lyricsHud = true;
    static int lyricOffset = 0; // milliseconds
    static float lyricX = -1F, lyricY = -1F;
    static int lyricFont = 0, lyricColor = 0xFFFFFF, lyricIn = 12, lyricOut = 6, lyricSize = 150;
    static int lyricMode = 0, lyricArea = 0, lyricHold = 0; // hold: tenths of a second, 0 is automatic
    static boolean lyricTilt = false;
    static boolean lyricGlow = true, lyricBox = false, lyricAround = false, lyricCaps = true, auctionGrid = true;
    static String pinned = ""; // the auction search kept on screen
    static float pinX = 0F, pinY = 0.4F;

    static java.util.List<String> friendList() {
        return new java.util.ArrayList<>(friends.isEmpty() ? java.util.List.of() : java.util.List.of(friends.split(",")));
    }

    static float[] smallX = new float[15], smallY = {0.02F, 0.08F, 0.14F, 0.2F, 0.26F, 0.32F, 0.38F, 0.44F, 0.5F,
            0.56F, 0.62F, 0.68F, 0.74F, 0.8F, 0.86F};

    // -1 until dragged: the giveaway box uses its corner, the pay pop-up its style's usual spot
    static float boxX = -1F, boxY = -1F, popX = -1F, popY = -1F;

    static void resetHudPlaces() {
        boxX = boxY = popX = popY = lyricX = lyricY = -1F;
        posX = 1F;
        posY = 0F;
        pinX = 0F;
        pinY = 0.4F;
        for (int i = 0; i < 15; i++) {
            smallX[i] = 0F;
            smallY[i] = 0.02F + i * 0.06F;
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
            popupStyle = Math.floorMod(Integer.parseInt(p.getProperty("popupStyle", "4")), 10);
            popupAnim = Math.floorMod(Integer.parseInt(p.getProperty("popupAnim", "0")), 3);
            popupSeconds = Math.clamp(Integer.parseInt(p.getProperty("popupSeconds", "3")), 1, 86400);
            sky = Math.clamp(Integer.parseInt(p.getProperty("sky", "-1")), -1, 27);
            weather = Integer.parseInt(p.getProperty("weather", "-1"));
            if (!Nature.shown(weather)) weather = -1; // one that has since been taken out
            aurora = Boolean.parseBoolean(p.getProperty("aurora", "false"));
            clouds = Math.clamp(Integer.parseInt(p.getProperty("clouds", "-1")), -1, 10);
            lyricFar = Boolean.parseBoolean(p.getProperty("lyricFar", "false"));
            weatherSky = Boolean.parseBoolean(p.getProperty("weatherSky", "true"));
            emoteStars = p.getProperty("emoteStars", "");
            twitch = p.getProperty("twitch", "");
            youtube = p.getProperty("youtube", "");
            tiktok = Boolean.parseBoolean(p.getProperty("tiktok", "false"));
            command = p.getProperty("command", "!loki");
            // the old usual word becomes the new one, once; anything typed in since is left alone
            if (command.equals("!join") && p.getProperty("lokiWord") == null) command = "!loki";
            giveawaySeconds = Math.clamp(Integer.parseInt(p.getProperty("giveawaySeconds", "300")), 5, 86400);
            gameMusic = Boolean.parseBoolean(p.getProperty("gameMusic", "true"));
            gameVolume = Math.clamp(Integer.parseInt(p.getProperty("gameVolume", "80")), 0, 100);
            emoteVolume = Math.clamp(Integer.parseInt(p.getProperty("emoteVolume", "70")), 0, 100);
            // older versions saved it in millions under "payGuard"
            String guard = p.getProperty("payGuardAmount");
            payGuard = Math.max(0, guard != null ? Double.parseDouble(guard)
                    : Double.parseDouble(p.getProperty("payGuard", "10")) * 1e6);
            gameLength = Math.clamp(Integer.parseInt(p.getProperty("gameLength", "0")), 0, 3600);
            giveawayStyle = Math.floorMod(Integer.parseInt(p.getProperty("giveawayStyle", "0")), Giveaway.STYLES.length);
            giveawayColor = Math.floorMod(Integer.parseInt(p.getProperty("giveawayColor", "0")), Giveaway.CARD_COLORS.length);
            prize = p.getProperty("prize", "");
            screenSays = Math.floorMod(Integer.parseInt(p.getProperty("screenSays", "0")), 4);
            screenScene = Math.floorMod(Integer.parseInt(p.getProperty("screenScene", "0")), 5);
            screenPose = Math.floorMod(Integer.parseInt(p.getProperty("screenPose", "0")), 3);
            screenColor = Math.floorMod(Integer.parseInt(p.getProperty("screenColor", "0")), 6);
            screenDance = Boolean.parseBoolean(p.getProperty("screenDance", "true"));
            screenTitle = p.getProperty("screenTitle", "");
            screenLine = p.getProperty("screenLine", "");
            afkSeconds = Math.clamp(Integer.parseInt(p.getProperty("afkSeconds", "300")), 10, 86400);
            giveawayCorner = Math.floorMod(Integer.parseInt(p.getProperty("giveawayCorner", "1")), 5);
            blood = Boolean.parseBoolean(p.getProperty("blood", "true"));
            character = Math.floorMod(Integer.parseInt(p.getProperty("character", "0")), Skins.NAMES.length);
            wearing = Boolean.parseBoolean(p.getProperty("wearing", "false"));
            endSky = Math.clamp(Integer.parseInt(p.getProperty("endSky", "-1")), -1, 10);
            nameColorOn = Boolean.parseBoolean(p.getProperty("nameColorOn", "false"));
            nameColor = Integer.parseInt(p.getProperty("nameColor", String.valueOf(0x5599FF))) & 0xFFFFFF;
            sentColorOn = Boolean.parseBoolean(p.getProperty("sentColorOn", "false"));
            sentColor = Integer.parseInt(p.getProperty("sentColor", String.valueOf(0xFF5555))) & 0xFFFFFF;
            gotColorOn = Boolean.parseBoolean(p.getProperty("gotColorOn", "false"));
            gotColor = Integer.parseInt(p.getProperty("gotColor", String.valueOf(0x55FF55))) & 0xFFFFFF;
            theme = Math.clamp(Integer.parseInt(p.getProperty("theme", "0")), 0, 23);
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
            apiKey = p.getProperty("apiKey", "");
            savedSearches = p.getProperty("savedSearches", "");
            prices = p.getProperty("prices", "");
            music = Boolean.parseBoolean(p.getProperty("music", "false"));
            lyricsHud = Boolean.parseBoolean(p.getProperty("lyricsHud", "true"));
            lyricOffset = Math.clamp(Integer.parseInt(p.getProperty("lyricOffset", "0")), -10000, 10000);
            lyricX = Math.clamp(Float.parseFloat(p.getProperty("lyricX", "-1")), -1F, 1F);
            lyricY = Math.clamp(Float.parseFloat(p.getProperty("lyricY", "-1")), -1F, 1F);
            lyricFont = Math.floorMod(Integer.parseInt(p.getProperty("lyricFont", "0")), LyricStyle.FONTS.length);
            lyricColor = Math.max(-2, Integer.parseInt(p.getProperty("lyricColor", "" + 0xFFFFFF)));
            lyricIn = Math.floorMod(Integer.parseInt(p.getProperty("lyricIn", "12")), LyricStyle.ANIMS.length);
            lyricOut = Math.floorMod(Integer.parseInt(p.getProperty("lyricOut", "6")), LyricStyle.ANIMS.length);
            lyricSize = Math.clamp(Integer.parseInt(p.getProperty("lyricSize", "150")), 50, 600);
            lyricMode = Math.floorMod(Integer.parseInt(p.getProperty("lyricMode", "0")), LyricWords.MODES.length);
            lyricArea = Math.floorMod(Integer.parseInt(p.getProperty("lyricArea", "0")), LyricWords.AREAS.length);
            lyricHold = Math.clamp(Integer.parseInt(p.getProperty("lyricHold", "0")), 0, 300);
            lyricTilt = Boolean.parseBoolean(p.getProperty("lyricTilt", "false"));
            lyricGlow = Boolean.parseBoolean(p.getProperty("lyricGlow", "true"));
            lyricBox = Boolean.parseBoolean(p.getProperty("lyricBox", "false"));
            lyricAround = Boolean.parseBoolean(p.getProperty("lyricAround", "false"));
            lyricCaps = Boolean.parseBoolean(p.getProperty("lyricCaps", "true"));
            auctionGrid = Boolean.parseBoolean(p.getProperty("auctionGrid", "true"));
            pinned = ""; // the page that pinned and unpinned searches has gone
            pinX = Math.clamp(Float.parseFloat(p.getProperty("pinX", "0")), 0F, 1F);
            pinY = Math.clamp(Float.parseFloat(p.getProperty("pinY", "0.4")), 0F, 1F);
            friendColor = Integer.parseInt(p.getProperty("friendColor", "16765503")) & 0xFFFFFF;
            boxX = Math.clamp(Float.parseFloat(p.getProperty("boxX", "-1")), -1F, 1F);
            boxY = Math.clamp(Float.parseFloat(p.getProperty("boxY", "-1")), -1F, 1F);
            popX = Math.clamp(Float.parseFloat(p.getProperty("popX", "-1")), -1F, 1F);
            popY = Math.clamp(Float.parseFloat(p.getProperty("popY", "-1")), -1F, 1F);
            crosshair = Math.clamp(Integer.parseInt(p.getProperty("crosshair", "0")), 0, 7);
            crosshairColor = Math.clamp(Integer.parseInt(p.getProperty("crosshairColor", "0")), 0, 7);
            crosshairSize = Math.clamp(Integer.parseInt(p.getProperty("crosshairSize", "2")), 1, 5);
            boostBefore = p.getProperty("boostBefore", "");
            crystalLook = Math.clamp(Integer.parseInt(p.getProperty("crystalLook", "0")), 0, 24);
            pvpLook = Math.clamp(Integer.parseInt(p.getProperty("pvpLook", "0")), 0, 16);
            cape = Math.clamp(Integer.parseInt(p.getProperty("cape", "0")), 0, 16);
            headwear = Math.clamp(Integer.parseInt(p.getProperty("headwear", "0")), 0, 12);
            catTail = Boolean.parseBoolean(p.getProperty("catTail", "false"));
            String more = p.getProperty("extraHud", "");
            for (int i = 0; i < extraHud.length; i++) extraHud[i] = i < more.length() && more.charAt(i) == '1';
            for (int i = 0; i < 15; i++) {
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
            p.setProperty("aurora", String.valueOf(aurora));
            p.setProperty("clouds", String.valueOf(clouds));
            p.setProperty("lyricFar", String.valueOf(lyricFar));
            p.setProperty("weatherSky", String.valueOf(weatherSky));
            p.setProperty("emoteStars", emoteStars);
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
            p.setProperty("tiktok", String.valueOf(tiktok));
            p.setProperty("command", command);
            p.setProperty("giveawaySeconds", String.valueOf(giveawaySeconds));
            p.setProperty("gameVolume", String.valueOf(gameVolume));
            p.setProperty("gameMusic", String.valueOf(gameMusic));
            p.setProperty("crosshair", String.valueOf(crosshair));
            p.setProperty("crosshairColor", String.valueOf(crosshairColor));
            p.setProperty("crosshairSize", String.valueOf(crosshairSize));
            p.setProperty("boostBefore", boostBefore);
            p.setProperty("crystalLook", String.valueOf(crystalLook));
            p.setProperty("pvpLook", String.valueOf(pvpLook));
            p.setProperty("cape", String.valueOf(cape));
            p.setProperty("headwear", String.valueOf(headwear));
            p.setProperty("catTail", String.valueOf(catTail));
            StringBuilder more = new StringBuilder();
            for (boolean on : extraHud) more.append(on ? '1' : '0');
            p.setProperty("extraHud", more.toString());
            p.setProperty("emoteVolume", String.valueOf(emoteVolume));
            p.setProperty("payGuardAmount", String.valueOf(payGuard));
            p.setProperty("gameLength", String.valueOf(gameLength));
            p.setProperty("giveawayStyle", String.valueOf(giveawayStyle));
            p.setProperty("lokiWord", "done");
            p.setProperty("giveawayColor", String.valueOf(giveawayColor));
            p.setProperty("prize", prize);
            p.setProperty("screenSays", String.valueOf(screenSays));
            p.setProperty("screenScene", String.valueOf(screenScene));
            p.setProperty("screenPose", String.valueOf(screenPose));
            p.setProperty("screenColor", String.valueOf(screenColor));
            p.setProperty("screenDance", String.valueOf(screenDance));
            p.setProperty("screenTitle", screenTitle);
            p.setProperty("screenLine", screenLine);
            p.setProperty("afkSeconds", String.valueOf(afkSeconds));
            p.setProperty("giveawayCorner", String.valueOf(giveawayCorner));
            p.setProperty("character", String.valueOf(character));
            p.setProperty("wearing", String.valueOf(wearing));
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
            p.setProperty("apiKey", apiKey);
            p.setProperty("savedSearches", savedSearches);
            p.setProperty("prices", prices);
            p.setProperty("music", String.valueOf(music));
            p.setProperty("lyricsHud", String.valueOf(lyricsHud));
            p.setProperty("lyricOffset", String.valueOf(lyricOffset));
            p.setProperty("lyricX", String.valueOf(lyricX));
            p.setProperty("lyricY", String.valueOf(lyricY));
            p.setProperty("lyricFont", String.valueOf(lyricFont));
            p.setProperty("lyricColor", String.valueOf(lyricColor));
            p.setProperty("lyricIn", String.valueOf(lyricIn));
            p.setProperty("lyricOut", String.valueOf(lyricOut));
            p.setProperty("lyricSize", String.valueOf(lyricSize));
            p.setProperty("lyricMode", String.valueOf(lyricMode));
            p.setProperty("lyricArea", String.valueOf(lyricArea));
            p.setProperty("lyricHold", String.valueOf(lyricHold));
            p.setProperty("lyricTilt", String.valueOf(lyricTilt));
            p.setProperty("lyricGlow", String.valueOf(lyricGlow));
            p.setProperty("lyricBox", String.valueOf(lyricBox));
            p.setProperty("lyricCaps", String.valueOf(lyricCaps));
            p.setProperty("lyricAround", String.valueOf(lyricAround));
            p.setProperty("auctionGrid", String.valueOf(auctionGrid));
            p.setProperty("pinned", String.valueOf(pinned));
            p.setProperty("pinX", String.valueOf(pinX));
            p.setProperty("pinY", String.valueOf(pinY));
            p.setProperty("friendColor", String.valueOf(friendColor));
            p.setProperty("boxX", String.valueOf(boxX));
            p.setProperty("boxY", String.valueOf(boxY));
            p.setProperty("popX", String.valueOf(popX));
            p.setProperty("popY", String.valueOf(popY));
            for (int i = 0; i < 15; i++) {
                p.setProperty("smallX" + i, String.valueOf(smallX[i]));
                p.setProperty("smallY" + i, String.valueOf(smallY[i]));
            }
            p.store(out, "Donut Profit");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
