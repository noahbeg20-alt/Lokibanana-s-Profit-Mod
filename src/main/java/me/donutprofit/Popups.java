package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** The message that appears when someone pays you. */
final class Popups {
    static final String[] STYLES = {"Banner", "Minimal", "Big", "Center", "Face", "3D Skin", "Rainbow", "Bank Note", "Toast"};
    static final String[] ANIMS = {"Drop", "Slide", "Pop"};

    private record Popup(String name, double amount) {}

    private static final Deque<Popup> queue = new ArrayDeque<>();
    private static long started;
    private static PlayerModel wide, slim;
    private static final Map<String, Supplier<PlayerSkinRenderCache.RenderInfo>> skins = new HashMap<>();

    static void show(String name, double amount) {
        if (Settings.popups && amount >= Settings.popupFrom && queue.size() < 10) {
            queue.addLast(new Popup(name, amount));
            skinOf(Minecraft.getInstance(), name);
        }
    }

    static void clear() {
        queue.clear();
        started = 0;
    }

    static void drawOnScreen(GuiGraphics g) {
        if (Minecraft.getInstance().screen instanceof HudScreen) return; // the editor draws a sample
        Popup p = queue.peekFirst();
        if (p == null) {
            started = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (started == 0) started = now;
        if (now - started > Settings.popupSeconds * 1000L) {
            queue.removeFirst();
            started = 0;
            return;
        }
        float in = Math.min(1F, (now - started) / 300F);
        int style = Settings.popupStyle;
        int cx = g.guiWidth() / 2, y = 24;
        if (style == 3) y = g.guiHeight() / 2 - 50; // Center
        if (style == 8) { // Toast: top right, under the profit card
            cx = g.guiWidth() - 80;
            y = 58;
        }
        if (Settings.popX >= 0) { // dragged somewhere in Edit HUD
            int[] b = box(g.guiWidth(), g.guiHeight());
            cx = b[0] + b[2] / 2;
            y = b[1];
        }
        float grow = 1F;
        if (Settings.popupAnim == 0) y -= Math.round((1 - in) * 70);
        else if (Settings.popupAnim == 1) cx += Math.round((1 - in) * (g.guiWidth() - cx + 90));
        else grow = Math.max(0.05F, in);
        draw(g, p.name, p.amount, cx, y, grow, g.guiWidth());
    }

    /** Left, top, width and height of the pop-up's place on screen. */
    static int[] box(int screenWidth, int screenHeight) {
        int style = Settings.popupStyle;
        int w = style == 0 ? screenWidth : 150, h = style == 0 ? 24 : style == 2 || style == 5 ? 45 : 30;
        if (Settings.popX >= 0) {
            return new int[]{Math.round(Settings.popX * (screenWidth - w)),
                    Math.round(Settings.popY * (screenHeight - h)), w, h};
        }
        int cx = style == 8 ? screenWidth - 80 : screenWidth / 2;
        int y = style == 3 ? screenHeight / 2 - 50 : style == 8 ? 58 : 24;
        return new int[]{cx - w / 2, y, w, h};
    }

    /** One pop-up centred on cx; bannerWidth is how wide the Banner style is. */
    static void draw(GuiGraphics g, String name, double amount, int cx, int y, float grow, int bannerWidth) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        String top = name + " paid you", money = "+" + Money.format(amount);
        int style = Settings.popupStyle;
        int textW = Math.max(font.width(top), font.width(money));

        int panel = Settings.popupClear ? 0x50101412 : 0xF0101412; // see-through or solid
        if (style == 5) { // 3D Skin (not scaled: the model is placed directly)
            int w = textW + 44, x = cx - w / 2;
            Ui.round(g, x, y, w, 44, panel);
            PlayerSkin skin = skinOf(mc, name);
            if (wide == null) {
                wide = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
                slim = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
            }
            float spin = (System.currentTimeMillis() % 3600) / 10F;
            Ui.skin(g, skin.model() == PlayerModelType.SLIM ? slim : wide,
                    skin.body().texturePath(), 18F, spin, x + 2, y + 2, x + 34, y + 42);
            g.drawString(font, top, x + 38, y + 11, Ui.TEXT);
            g.drawString(font, money, x + 38, y + 24, Ui.GREEN);
            return;
        }

        float size = grow * (style == 2 ? 1.5F : 1F);
        g.pose().pushMatrix();
        g.pose().translate(cx, y);
        g.pose().scale(size, size);
        if (style == 0) { // Banner
            g.fill(-bannerWidth / 2, 0, bannerWidth / 2, 24, panel);
            g.drawCenteredString(font, top, 0, 3, Ui.TEXT);
            g.drawCenteredString(font, money, 0, 13, Ui.GREEN);
        } else if (style == 1) { // Minimal
            g.drawCenteredString(font, name + " paid you " + money, 0, 4, Ui.GREEN);
        } else {
            int w = textW + 40, x = -w / 2;
            int back = style != 7 ? panel : Settings.popupClear ? 0x701F5C38 : 0xF01F5C38;
            if (style == 6) { // Rainbow border
                float hue = (System.currentTimeMillis() % 2000) / 2000F;
                int colour = 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.8F, 1F);
                g.fill(x, -2, x + w, 0, colour); // edges only, so the middle can be see-through
                g.fill(x, 30, x + w, 32, colour);
                g.fill(x - 2, 0, x, 30, colour);
                g.fill(x + w, 0, x + w + 2, 30, colour);
            }
            Ui.round(g, x, 0, w, 30, back);
            if (style == 7) { // Bank Note frame
                g.fill(x + 3, 2, x + w - 3, 3, 0x80FFFFFF);
                g.fill(x + 3, 27, x + w - 3, 28, 0x80FFFFFF);
            }
            if (style == 8) g.fill(x, 4, x + 2, 26, Ui.GREEN); // Toast stripe
            PlayerFaceRenderer.draw(g, skinOf(mc, name), x + 5, 4, 22);
            g.drawString(font, top, x + 33, 6, Ui.TEXT);
            g.drawString(font, money, x + 33, 18, Ui.GREEN);
        }
        g.pose().popMatrix();
    }

    /**
     * The payer's real skin. Uses the tab list if they are in it, otherwise asks
     * Mojang by name; a default skin shows while that loads or if there is none.
     */
    static PlayerSkin skinOf(Minecraft mc, String name) {
        PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(name);
        if (info != null) return info.getSkin();
        return skins.computeIfAbsent(name,
                n -> mc.playerSkinRenderCache().createLookup(ResolvableProfile.createUnresolved(n))).get().playerSkin();
    }
}
