package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Predicate;

/** A small box for typing any value. */
final class ValueScreen extends Screen {
    private final Screen back;
    private final String help, start;
    private final Predicate<String> apply; // false: not understood
    private EditBox box;
    private boolean wrong;

    ValueScreen(Screen back, String title, String help, String start, Predicate<String> apply) {
        super(Component.literal(title));
        this.back = back;
        this.help = help;
        this.start = start;
        this.apply = apply;
    }

    @Override
    protected void init() {
        String value = box == null ? start : box.getValue();
        box = new EditBox(font, width / 2 - 70, height / 2 - 10, 140, 18, getTitle());
        box.setMaxLength(48);
        box.setValue(value);
        addRenderableWidget(box);
        setInitialFocus(box);
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> save())
                .bounds(width / 2 - 70, height / 2 + 28, 68, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                .bounds(width / 2 + 2, height / 2 + 28, 68, 18).build());
    }

    private void save() {
        if (apply.test(box.getValue().trim())) {
            Settings.save();
            onClose();
        } else {
            wrong = true;
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 257 || event.key() == 335) { // Enter
            save();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Ui.round(g, width / 2 - 100, height / 2 - 40, 200, 96, 0xE0101412);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, getTitle(), width / 2, height / 2 - 32, Ui.TEXT);
        g.drawCenteredString(font, wrong ? "Try again: " + help : help, width / 2, height / 2 + 14,
                wrong ? Ui.RED : Ui.DIM);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(back);
    }
}
