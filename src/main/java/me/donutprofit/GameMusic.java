package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The music under a game, and the fanfare for the winner. All of it was made for this mod. */
final class GameMusic {
    private static SimpleSoundInstance playing;
    private static String now = "";
    private static long ends;

    /** Which tune suits a game. */
    static String of(int game) {
        if (game >= ArenaTricks.BOSS) return "danger";
        return switch (game) {
            case 7, 10, 11, 13, 14, 21 -> "danger";
            case 0, 1, 2, 3, 5, 8, 9, 15, 23 -> "arcade";
            case 12, 16, 17, 19, 20, 32, 38, 45 -> "drift";
            default -> "battle";
        };
    }

    /** Called every tick while a game is on: starts the tune, and starts it again when it runs out. */
    static void keep(int game) {
        String want = of(game);
        if (want.equals(now) && System.currentTimeMillis() < ends) return;
        stop();
        now = want;
        // how long each loop lasts: sixteen bars at its speed
        ends = System.currentTimeMillis() + switch (want) {
            case "battle" -> 30_476;
            case "danger" -> 36_923;
            case "arcade" -> 27_826;
            default -> 34_286;
        };
        if (Settings.gameMusic) start(want, 0.5F);
    }

    static void victory() {
        stop();
        if (Settings.gameMusic) start("victory", 0.8F);
        playing = null; // let it finish by itself
    }

    static void stop() {
        now = "";
        if (playing == null) return;
        Minecraft.getInstance().getSoundManager().stop(playing);
        playing = null;
    }

    private static void start(String name, float loud) {
        if (!Settings.sound || Settings.gameVolume <= 0) return;
        playing = SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath("donutprofit", "game." + name)), 1F, loud * Settings.gameVolume / 100F);
        Minecraft.getInstance().getSoundManager().play(playing);
    }
}
