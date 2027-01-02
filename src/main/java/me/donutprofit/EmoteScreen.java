package me.donutprofit;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.resources.Identifier;

/**
 * The emote wheel: eight cards round a circle, each with you doing that emote. The one under the mouse dances,
 * and dances big in the middle.
 */
final class EmoteScreen extends Screen {
    private static final Identifier DOT = art("dot");
    private static final int PAGES = (Emotes.NAMES.length + Emotes.PER_PAGE - 1) / Emotes.PER_PAGE;
    private static final int MUTED = 0xFFB8B8C8, WHITE = 0xFFFFFFFF;
    private static int page;
    private final KeyMapping key;
    private final long opened = System.currentTimeMillis();
    EmoteScreen(KeyMapping key) {
        super(Component.literal("Emotes"));
        this.key = key;
    }

    private static Identifier art(String name) {
        return Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/" + name + ".png");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // the world stays clear behind the wheel
    }

    /** From the middle of the screen to the middle of a card. */
    private int radius() {
        return Math.max(72, Math.min(132, (int) (Math.min(width * 0.9, height - 34) / 2.58)));
    }

    private int card() {
        return (int) (radius() * 0.56);
    }

    private int middleY() {
        return height / 2 - 7;
    }

    private int cardX(int slot) {
        return width / 2 + (int) Math.round(Math.sin(slot * Math.PI / 4) * radius()) - card() / 2;
    }

    private int cardY(int slot) {
        return middleY() - (int) Math.round(Math.cos(slot * Math.PI / 4) * radius()) - card() / 2;
    }

    /** The card under the mouse: 0 to 7, or -1. */
    private int hovered(double mx, double my) {
        for (int slot = 0; slot < Emotes.PER_PAGE; slot++) {
            if (page * Emotes.PER_PAGE + slot < Emotes.NAMES.length && mx >= cardX(slot) && mx < cardX(slot) + card()
                    && my >= cardY(slot) && my < cardY(slot) + card()) return slot;
        }
        return -1;
    }

    /** A square picture centred on a point, stretched to the size asked for and tinted. */
    private static void picture(GuiGraphics g, Identifier art, float cx, float cy, float size, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(size / 512F, size / 512F);
        g.blit(RenderPipelines.GUI_TEXTURED, art, -256, -256, 0F, 0F, 512, 512, 512, 512, color);
        g.pose().popMatrix();
    }

    private void words(GuiGraphics g, String text, float x, float y, float size, float widest, int color) {
        float fit = Math.min(size, widest / Math.max(1, font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(fit, fit);
        g.drawCenteredString(font, text, 0, -4, color);
        g.pose().popMatrix();
    }

    private static int fade(int color, float by) {
        return Math.round((color >>> 24) * Math.max(0F, Math.min(1F, by))) << 24 | color & 0xFFFFFF;
    }

    private static boolean starred(int id) {
        return Settings.emoteStars.contains("," + id + ",");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float in = Math.min(1F, (now - opened) / 140F);
        in = 1 - (1 - in) * (1 - in) * (1 - in);
        int cx = width / 2, cy = middleY(), r = radius(), s = card();
        int over = hovered(mouseX, mouseY);
        int accent = 0xFF000000 | Ui.PURPLE;
        double time = now % 1_000_000 / 1000.0;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var skin = player.getSkin();
        Identifier texture = skin.body().texturePath();
        boolean slim = skin.model() == PlayerModelType.SLIM;

        // the circle in the middle, with you in it
        picture(g, DOT, cx, cy, r * 1.34F, fade(0x40000000 | accent & 0xFFFFFF, in));
        picture(g, DOT, cx, cy, r * 1.31F, fade(0xE00C0C14, in));
        int shown = over >= 0 ? page * Emotes.PER_PAGE + over : Emotes.playing;
        double[] stance = Emotes.stance(shown >= 0 ? shown : 0, shown >= 0 ? time : 0.35);
        EmoteFigure.draw(g, texture, slim, stance, cx, cy + r * 0.24, r * 0.72 / 34, 0.35, in);
        words(g, shown >= 0 ? Emotes.NAMES[shown] : "Emotes", cx, cy + r * 0.38F, 1.15F, r * 1.0F, fade(WHITE, in));
        for (int i = 0; i < PAGES; i++) {
            picture(g, DOT, cx + (i - (PAGES - 1) / 2F) * 8, cy + r * 0.52F, i == page ? 5F : 3.5F,
                    fade(i == page ? WHITE : 0x70FFFFFF, in));
        }

        for (int i = 0; i < Emotes.PER_PAGE; i++) {
            int id = page * Emotes.PER_PAGE + i;
            if (id >= Emotes.NAMES.length) break;
            boolean lit = i == over, on = id == Emotes.playing;
            int x = cardX(i), y = cardY(i);
            if (lit) { // a soft glow round the one you're on
                for (int ring = 3; ring >= 1; ring--) {
                    Ui.round(g, x - ring, y - ring, s + ring * 2, s + ring * 2, 8 + ring,
                            fade((70 - ring * 15) << 24 | accent & 0xFFFFFF, in));
                }
            }
            Ui.round(g, x, y, s, s, 8, fade(lit ? 0xE0262270 : 0xC8101426, in));
            Ui.outline(g, x, y, s, s, 8, fade(lit ? accent : on ? 0xFF55FF88 : 0x60A0A8D0, in));
            EmoteFigure.draw(g, texture, slim, Emotes.stance(id, lit || on ? time : 0.35), x + s / 2.0,
                    y + s * 0.88, s * 0.76 / 34, 0.35, in);
            g.drawString(font, String.valueOf(i + 1), x + 5, y + 4, fade(WHITE, in), false);
            if (on) picture(g, DOT, x + s - 8, y + 8, 6F, fade(0xFF55FF88, in));
            if (starred(id)) g.drawString(font, "\u2606", x + s - 12, y + s - 12, fade(0xFFFFD84A, in), true);
        }
        words(g, "Scroll for more emotes  \u00b7  right click stops  \u00b7  middle click stars", cx,
                cy + r + s / 2F + 10, 0.9F, width - 8, fade(MUTED, in));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int slot = hovered(event.x(), event.y());
        if (event.button() == 1) {
            Emotes.stop();
            onClose();
        } else if (event.button() == 2) {
            if (slot >= 0) {
                int id = page * Emotes.PER_PAGE + slot;
                String stars = Settings.emoteStars.isEmpty() ? "," : Settings.emoteStars;
                Settings.emoteStars = starred(id) ? stars.replace("," + id + ",", ",") : stars + id + ",";
                Settings.save();
            }
        } else if (slot >= 0) {
            pick(slot);
        }
        return true;
    }

    private void pick(int slot) {
        int id = page * Emotes.PER_PAGE + slot;
        if (id < Emotes.NAMES.length) {
            Emotes.play(id);
            onClose();
        }
    }

    private void turn(int by) {
        page = Math.floorMod(page + by, PAGES);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        turn(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (key.matches(event)) {
            onClose();
            return true;
        }
        int code = event.key();
        if (code >= 49 && code <= 56) { // 1 to 8
            pick(code - 49);
            return true;
        }
        if (code == 263 || code == 262) { // left and right arrow keys
            turn(code == 262 ? 1 : -1);
            return true;
        }
        return super.keyPressed(event);
    }
}
