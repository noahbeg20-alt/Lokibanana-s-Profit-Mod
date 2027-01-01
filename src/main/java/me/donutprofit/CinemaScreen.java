package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The big show while a game is playing. Closing it doesn't stop the game. */
final class CinemaScreen extends Screen {
    private final Screen back;

    CinemaScreen(Screen back) {
        super(Component.literal("Giveaway Game"));
        this.back = back;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Skip"), b -> Games.skip())
                .bounds(width / 2 - 64, height - 20, 60, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(width / 2 + 4, height - 20, 60, 16).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Games.cinema(g, width, height);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(back);
    }
}
