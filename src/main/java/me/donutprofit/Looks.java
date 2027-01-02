package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.HashMap;
import java.util.Map;

/**
 * Which skin somebody wears in a game. A real player wears their own. Made-up test names, and anyone whose
 * skin can't be fetched, are given one of the mod's 48 so that no two look alike and nobody is a default.
 */
final class Looks {
    /** u, v: where the skin starts in its picture, which is only not 0 on the sheet of stand-ins. */
    record Look(Identifier texture, boolean slim, int u, int v) {}

    /** The 48 stand-in skins, eight across and six down. */
    static final Identifier SHEET = Identifier.fromNamespaceAndPath("donutprofit", "textures/entity/cast.png");

    private static final Look[] CAST = new Look[48];
    private static final Map<String, Integer> GIVEN = new HashMap<>();

    static Look of(String name, boolean game) {
        Minecraft mc = Minecraft.getInstance();
        boolean invented = game && Games.testing && !name.equals(mc.getUser().getName());
        if (!invented) { // test names are never looked up, they would find strangers' accounts
            PlayerSkin skin = Popups.skinOf(mc, name);
            Identifier texture = skin.body().texturePath();
            boolean fallback = texture.getPath().startsWith("textures/entity/player/");
            if (!game || !fallback) return new Look(texture, skin.model() == PlayerModelType.SLIM, 0, 0);
        }
        return cast(GIVEN.computeIfAbsent(name, k -> GIVEN.size()) * 29 % CAST.length);
    }

    private static Look cast(int i) {
        if (CAST[i] == null) CAST[i] = new Look(SHEET, i >= 24, i % 8 * 64, i / 8 * 64);
        return CAST[i];
    }
}
