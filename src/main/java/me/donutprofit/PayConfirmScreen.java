package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** PayGuard's pop-up: a big /pay is only sent if you press Confirm. Escape or Cancel drops it. */
final class PayConfirmScreen extends Screen {
    private final String command, who, amount;

    PayConfirmScreen(String command, String who, String amount) {
        super(Component.literal("PayGuard"));
        this.command = command;
        this.who = who;
        this.amount = amount;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
    }

    private int left() { return width / 2 - 110; }
    private int top() { return height / 2 - 55; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int x = left(), y = top();
        g.fill(0, 0, width, height, 0x90000000);
        Ui.round(g, x - 1, y - 1, 222, 112, 0xFFFF5560);
        Ui.round(g, x, y, 220, 110, 0xFF16161C);
        g.drawCenteredString(font, "PayGuard", width / 2, y + 10, 0xFFFF5560);
        g.drawCenteredString(font, "Are you sure you want to pay", width / 2, y + 27, Ui.TEXT);
        g.pose().pushMatrix();
        g.pose().translate(width / 2F, y + 42);
        g.pose().scale(2, 2);
        g.drawCenteredString(font, amount, 0, 0, 0xFF6CF27A);
        g.pose().popMatrix();
        g.drawCenteredString(font, "to " + who + "?", width / 2, y + 64, 0xFFFFE055);
        button(g, x + 10, "Cancel", 0xFF3A3A44, mouseX, mouseY);
        button(g, x + 115, "Confirm", 0xFF1F8A45, mouseX, mouseY);
    }

    private void button(GuiGraphics g, int x, String label, int color, int mouseX, int mouseY) {
        int y = top() + 82;
        boolean hover = over(x, mouseX, mouseY);
        Ui.round(g, x, y, 95, 18, hover ? Ui.PURPLE : color);
        g.drawCenteredString(font, label, x + 47, y + 5, Ui.TEXT);
    }

    private boolean over(int x, double mouseX, double mouseY) {
        int y = top() + 82;
        return mouseX >= x && mouseX < x + 95 && mouseY >= y && mouseY < y + 18;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() != 0) return true;
        if (over(left() + 115, event.x(), event.y())) {
            Minecraft mc = Minecraft.getInstance();
            onClose();
            if (mc.player != null) {
                DonutProfit.confirmed = command;
                mc.player.connection.sendCommand(command);
                DonutProfit.confirmed = null;
            }
        } else if (over(left() + 10, event.x(), event.y())) {
            onClose();
        }
        return true;
    }
}
