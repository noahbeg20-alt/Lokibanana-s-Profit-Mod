package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** The big screen for a chat game, made to be seen on stream. */
final class ChatGameScreen extends Screen {
    private static final int[] INKS = {0xFF101014, 0xFFE02A3C, 0xFF2E86FF, 0xFF2FB45A, 0xFFFFC62E, 0xFF8A5A2E,
            0xFF9A50E8, 0xFFFFFFFF};
    private final Screen back;
    private final List<Button> buttons = new ArrayList<>();
    private int ink, lastX = -1, lastY;
    private boolean peek;

    private record Button(int x, int y, int w, int h, Runnable action) {}

    ChatGameScreen(Screen back) {
        super(Component.literal("Chat Games"));
        this.back = back;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(back);
    }

    // the drawing board
    private int boardX() { return width / 2 - boardW() / 2 - 45; }
    private int boardY() { return 48; }
    private int boardW() { return Math.min(320, width - 120); }
    private int boardH() { return Math.max(60, height - 110); }

    private void button(GuiGraphics g, int x, int y, int w, String label, int mouseX, int mouseY, Runnable action) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 16;
        Ui.round(g, x, y, w, 16, hover ? Ui.PURPLE : 0xE0202228);
        g.drawCenteredString(font, label, x + w / 2, y + 4, Ui.TEXT);
        buttons.add(new Button(x, y, w, 16, action));
    }

    private void big(GuiGraphics g, String text, int x, int y, float scale, int color) {
        float fit = Math.min(scale, (width - 20F) / Math.max(1, font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(fit, fit);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popMatrix();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        buttons.clear();
        g.fill(0, 0, width, height, 0xE8101016);
        int game = ChatGames.game;
        if (game < 0) return;
        boolean over = ChatGames.over();
        big(g, ChatGames.NAMES[game], width / 2, 8, 1.8F, 0xFF000000 | Ui.PURPLE);
        big(g, over ? "Time!" : ChatGames.secondsLeft() + "s", width - 30, 8, 1.4F,
                ChatGames.secondsLeft() <= 10 ? 0xFFFF5560 : Ui.TEXT);
        big(g, ChatGames.prompt, width / 2, 30, 1.25F, Ui.TEXT);
        int mid = width / 2 - 45;
        if (game == 0) {
            int x = boardX(), y = boardY(), w = boardW(), h = boardH();
            Ui.round(g, x, y, w, h, 0xFFF4F4F0);
            for (int[] s : ChatGames.strokes) line(g, x + s[0] * w / 1000F, y + s[1] * h / 1000F,
                    x + s[2] * w / 1000F, y + s[3] * h / 1000F, s[4]);
            for (int i = 0; i < INKS.length; i++) {
                int choice = i, bx = x + i * 18;
                Ui.round(g, bx, y + h + 4, 16, 16, ink == i ? Ui.TEXT : 0xFF404048);
                g.fill(bx + 2, y + h + 6, bx + 14, y + h + 18, INKS[i]);
                buttons.add(new Button(bx, y + h + 4, 16, 16, () -> ink = choice));
            }
            button(g, x + INKS.length * 18 + 4, y + h + 4, 44, "Clear", mouseX, mouseY, ChatGames.strokes::clear);
            button(g, x + INKS.length * 18 + 52, y + h + 4, 90,
                    peek || over ? ChatGames.answer.toUpperCase(java.util.Locale.ROOT) : "Show my word",
                    mouseX, mouseY, () -> peek = !peek);
        } else if (game == 4) {
            big(g, ChatGames.blanks(), mid, height / 2 - 20, 3F, Ui.TEXT);
            big(g, "Lives: " + Math.max(0, 7 - ChatGames.wrong), mid, height / 2 + 16, 1.3F, 0xFFFF8088);
        }
        if (game != 0 && !ChatGames.note.isEmpty()) big(g, ChatGames.note, mid, height - 62, 1.1F, 0xFFFFE055);
        if (over) {
            String says = ChatGames.winner.isEmpty() ? "Nobody got it: " + ChatGames.answer
                    : ChatGames.winner + " wins! (" + ChatGames.answer + ")";
            int y = game == 0 ? boardY() + boardH() / 2 - 10 : height - 48;
            g.fill(0, y - 5, width, y + 22, 0xE0000000);
            big(g, says, width / 2, y, 2F, 0xFF6CF27A);
        }

        // who is winning
        int sx = width - 90;
        g.drawString(font, "Top players", sx, 48, 0xFFFFD060);
        var top = ChatGames.top();
        for (int i = 0; i < top.size(); i++) {
            String name = font.plainSubstrByWidth(top.get(i).getKey(), 62);
            g.drawString(font, name, sx, 62 + i * 12, Ui.TEXT);
            g.drawString(font, String.valueOf(top.get(i).getValue()), width - 18, 62 + i * 12, 0xFF6CF27A);
        }
        boolean live = false;
        for (int p = 0; p < 3; p++) live |= Chat.on(p);
        if (!live) g.drawString(font, "Connect your chat on the Giveaway tab first", 6, height - 34, 0xFFFF8088);
        button(g, width / 2 - 104, height - 20, 100, "Next Round", mouseX, mouseY, () -> {
            peek = false;
            ChatGames.start(ChatGames.game);
        });
        button(g, width / 2 + 4, height - 20, 100, "Back", mouseX, mouseY, this::onClose);
    }

    private void line(GuiGraphics g, float x0, float y0, float x1, float y1, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x0, y0);
        g.pose().rotate((float) Math.atan2(y1 - y0, x1 - x0));
        g.fill(-1, -1, Math.round((float) Math.hypot(x1 - x0, y1 - y0)) + 2, 2, color);
        g.pose().popMatrix();
    }

    private boolean onBoard(double x, double y) {
        return ChatGames.game == 0 && x >= boardX() && x < boardX() + boardW() && y >= boardY()
                && y < boardY() + boardH();
    }

    private int[] at(double x, double y) {
        return new int[]{(int) Math.clamp((x - boardX()) * 1000 / boardW(), 0, 1000),
                (int) Math.clamp((y - boardY()) * 1000 / boardH(), 0, 1000)};
    }

    private void draw(int[] to) {
        if (ChatGames.strokes.size() < 1500) ChatGames.strokes.add(new int[]{lastX, lastY, to[0], to[1], INKS[ink]});
        lastX = to[0];
        lastY = to[1];
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        for (Button b : buttons) {
            if (event.x() >= b.x && event.x() < b.x + b.w && event.y() >= b.y && event.y() < b.y + b.h) {
                b.action.run();
                return true;
            }
        }
        if (onBoard(event.x(), event.y())) {
            int[] p = at(event.x(), event.y());
            lastX = p[0];
            lastY = p[1];
            draw(p);
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (lastX < 0) return super.mouseDragged(event, dx, dy);
        draw(at(event.x(), event.y()));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        lastX = -1;
        return super.mouseReleased(event);
    }
}
