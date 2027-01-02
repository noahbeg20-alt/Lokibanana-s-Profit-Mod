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
    static final String[] STYLES = {"Banner", "Minimal", "Big", "Center", "Face", "3D Skin", "Rainbow", "Bank Note", "Toast", "Stack"};
    private static final int STACK = 9, MOST = 5; // the style like a list, and how many show at once
    static final String[] ANIMS = {"Drop", "Slide", "Pop"};

    private static final class Popup {
        final String name;
        final double amount;
        long born; // when it first appeared; 0 while it waits for room

        Popup(String name, double amount) {
            this.name = name;
            this.amount = amount;
        }
    }

    private static final Deque<Popup> queue = new ArrayDeque<>();
    private static PlayerModel wide, slim;
    private static final Map<String, Supplier<PlayerSkinRenderCache.RenderInfo>> skins = new HashMap<>();

    static void show(String name, double amount) {
        if (Settings.popups && amount >= Settings.popupFrom && queue.size() < 40) {
            queue.addLast(new Popup(name, amount));
            skinOf(Minecraft.getInstance(), name);
        }
    }

    static void clear() {
        queue.clear();
    }

    static void drawOnScreen(GuiGraphics g) {
        if (Minecraft.getInstance().screen instanceof HudScreen) return; // the editor draws a sample
        long now = System.currentTimeMillis();
        queue.removeIf(p -> p.born != 0 && now - p.born > Settings.popupSeconds * 1000L);
        if (queue.isEmpty()) return;
        int style = Settings.popupStyle;
        int cx = g.guiWidth() / 2, y = 24;
        if (style == 3) y = g.guiHeight() / 2 - 50; // Center
        if (style == 8) { // Toast: top right, under the profit card
            cx = g.guiWidth() - 80;
            y = 58;
        }
        int[] place = box(g.guiWidth(), g.guiHeight());
        if (Settings.popX >= 0) { // dragged somewhere in Edit HUD
            cx = place[0] + place[2] / 2;
            y = place[1];
        }
        // one under another, or upwards if they've been put near the bottom
        int step = (int) ((place[3] + (style == STACK ? 2 : 4)) * (style == 2 ? 1.5F : 1F));
        int most = Math.max(1, Math.min(MOST, (g.guiHeight() - 40) / step));
        int way = y + step * most > g.guiHeight() ? -1 : 1;

        int row = 0;
        double total = 0;
        for (Popup p : queue) {
            if (row == most) break;
            if (p.born == 0) p.born = now;
            float in = Math.min(1F, (now - p.born) / 300F);
            int px = cx, py = y + way * row * step;
            float grow = 1F;
            if (Settings.popupAnim == 0) py -= Math.round((1 - in) * (row == 0 ? 70 : step));
            else if (Settings.popupAnim == 1) px += Math.round((1 - in) * (g.guiWidth() - cx + 110));
            else grow = Math.max(0.05F, in);
            draw(g, p.name, p.amount, px, py, grow, g.guiWidth());
            total += p.amount;
            row++;
        }
        if (style == STACK) total(g, total, cx, way > 0 ? y + row * step + 3 : y - (row - 1) * step - 14);
    }

    /** The green "up by this much" under the stack. */
    static void total(GuiGraphics g, double amount, int cx, int y) {
        Font font = Minecraft.getInstance().font;
        String text = "+" + Money.format(amount);
        int left = cx - (font.width(text) + 10) / 2;
        for (int i = 0; i < 4; i++) g.fill(left + 3 - i, y + 2 + i, left + 4 + i, y + 3 + i, Ui.GREEN);
        g.drawString(font, text, left + 10, y, Ui.GREEN);
    }

    /** Left, top, width and height of the pop-up's place on screen. */
    static int[] box(int screenWidth, int screenHeight) {
        int style = Settings.popupStyle;
        int w = style == 0 ? screenWidth : style == STACK ? 190 : 150;
        int h = style == 0 ? 24 : style == 2 || style == 5 ? 45 : style == STACK ? 18 : 30;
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
        if (style == STACK) { // a slim bar: head, who paid, and the amount at the far end
            int x = -95;
            Ui.round(g, x, 0, 190, 18, Settings.popupClear ? 0x60101418 : 0xC8101418);
            g.fill(x + 1, 1, x + 189, 2, 0x30FFFFFF);
            PlayerFaceRenderer.draw(g, skinOf(mc, name), x + 4, 3, 12);
            int room = 190 - 20 - font.width(money) - 10;
            float small = Math.min(0.8F, room / (float) Math.max(1, font.width(top)));
            g.pose().pushMatrix();
            g.pose().translate(x + 20, 9 - 4 * small);
            g.pose().scale(small, small);
            g.drawString(font, name, 0, 0, Ui.TEXT);
            g.drawString(font, " paid you", font.width(name), 0, Ui.DIM);
            g.pose().popMatrix();
            g.drawString(font, money, x + 190 - 5 - font.width(money), 5, 0xFF5CC8FF);
        } else if (style == 0) { // Banner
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
