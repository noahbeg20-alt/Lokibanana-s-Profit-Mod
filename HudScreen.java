package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the tracker anywhere. The position is saved when you let go. */
final class HudScreen extends Screen {
    private final Screen back;
    private boolean dragging;
    private double grabX, grabY;

    HudScreen(Screen back) {
        super(Component.literal("Move Hud"));
        this.back = back;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 - 30, height / 2 + 6, 60, 16).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // keep the game clear while placing the tracker
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Drag The Tracker Where You Want It", width / 2, height / 2 - 10, Ui.TEXT);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) DonutProfit.drawCard(g, mc);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        Minecraft mc = Minecraft.getInstance();
        int w = DonutProfit.cardWidth(mc), h = DonutProfit.cardHeight();
        int left = DonutProfit.cardLeft(width, w), top = DonutProfit.cardTop(height, h);
        if (event.button() == 0 && event.x() >= left && event.x() < left + w
                && event.y() >= top && event.y() < top + h) {
            dragging = true;
            grabX = event.x() - left;
            grabY = event.y() - top;
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        Minecraft mc = Minecraft.getInstance();
        int freeW = Math.max(1, width - DonutProfit.cardWidth(mc));
        int freeH = Math.max(1, height - DonutProfit.cardHeight());
        Settings.posX = (float) Math.clamp((event.x() - grabX) / freeW, 0.0, 1.0);
        Settings.posY = (float) Math.clamp((event.y() - grabY) / freeH, 0.0, 1.0);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging) {
            dragging = false;
            Settings.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        Settings.save();
        Minecraft.getInstance().setScreen(back);
    }
}
