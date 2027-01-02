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
    private long copiedAt;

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
    private int boardY() { return 56; }
    private int boardW() { return Math.min(320, width - 120); }
    private int boardH() { return Math.max(60, height - 118); }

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

    private static final int INK = 0xFF1C1A24, RED_INK = 0xFFC01828, GREEN_INK = 0xFF137A34, BLUE_INK = 0xFF1B4FA8;

    /** A sheet of lined paper, taped at the top. */
    private void paper(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 4, y + 5, x + w + 4, y + h + 5, 0x60000000);
        g.fill(x, y, x + w, y + h, 0xFFF7F1DF);
        for (int ly = y + 22; ly < y + h - 4; ly += 14) g.fill(x, ly, x + w, ly + 1, 0xFFC4D6EA);
        g.fill(x + 20, y, x + 21, y + h, 0xFFE8A0A0);
        for (int tx : new int[]{x + 28, x + w - 58}) g.fill(tx, y - 4, tx + 30, y + 6, 0xB0E8D9A0);
    }

    /** Dark writing centred on x, with no shadow so it stays sharp on the paper. */
    private void ink(GuiGraphics g, String text, int x, int y, float scale, int room, int color) {
        float fit = Math.min(scale, room / (float) Math.max(1, font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(x - font.width(text) * fit / 2, y);
        g.pose().scale(fit, fit);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popMatrix();
    }

    private List<String> wrap(String text, int room) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.trim().split(" +")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && font.width(longer) > room) {
                lines.add(line);
                line = word;
            } else line = longer;
        }
        lines.add(line);
        return lines;
    }

    /** The question, as big as fits in the space given. Returns nothing; it is centred in that space. */
    private void question(GuiGraphics g, String text, int x, int y, int w, int h) {
        float scale = 3F;
        List<String> lines = wrap(text, (int) (w / scale));
        while (scale > 1F && lines.size() * 12 * scale > h) {
            scale -= 0.5F;
            lines = wrap(text, (int) (w / scale));
        }
        int top = y + Math.max(0, (int) (h - lines.size() * 12 * scale) / 2);
        for (int i = 0; i < lines.size(); i++) {
            ink(g, lines.get(i), x + w / 2, top + (int) (i * 12 * scale), scale, w, INK);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        buttons.clear();
        g.fill(0, 0, width, height, 0xF0141018);
        int game = ChatGames.game;
        if (game < 0) return;
        boolean over = ChatGames.over();
        int mid = width / 2 - 45;
        big(g, ChatGames.NAMES[game], mid, 8, 1.6F, 0xFF000000 | Ui.PURPLE);
        big(g, over ? (ChatGames.winner.isEmpty() ? "Time!" : "Solved!") : ChatGames.secondsLeft() + "s",
                width - 40, 8, 1.4F, ChatGames.secondsLeft() <= 10 ? 0xFFFF5560 : Ui.TEXT);
        String says = ChatGames.winner.isEmpty() ? "Nobody got it: " + ChatGames.answer
                : ChatGames.winner + " wins! (" + ChatGames.answer + ")";
        if (game == 0) {
            // the item stays hidden on screen: copy it and read it somewhere your viewers can't see
            int x = boardX(), y = boardY(), w = boardW(), h = boardH();
            g.drawString(font, "Item:", x, 34, Ui.DIM);
            String shown = over ? ChatGames.answer : "\u25CF \u25CF \u25CF \u25CF \u25CF \u25CF \u25CF \u25CF";
            g.drawString(font, font.plainSubstrByWidth(shown, w - 158), x + 30, 34, 0xFFFFE055);
            boolean copied = System.currentTimeMillis() - copiedAt < 1500;
            button(g, x + w - 124, 30, 54, copied ? "Copied!" : "Copy", mouseX, mouseY, () -> {
                Minecraft.getInstance().keyboardHandler.setClipboard(ChatGames.answer);
                copiedAt = System.currentTimeMillis();
            });
            button(g, x + w - 66, 30, 66, "New Item", mouseX, mouseY, () -> ChatGames.start(0));
            paper(g, x, y, w, h);
            for (int[] s : ChatGames.strokes) line(g, x + s[0] * w / 1000F, y + s[1] * h / 1000F,
                    x + s[2] * w / 1000F, y + s[3] * h / 1000F, s[4]);
            if (ChatGames.waiting) ink(g, "Draw here. The clock starts with your first line.", x + w / 2, y + 10, 1F,
                    w - 30, 0xFF8A8478);
            if (over) {
                g.fill(x, y + h / 2 - 14, x + w, y + h / 2 + 14, 0xF0F7F1DF);
                ink(g, says, x + w / 2, y + h / 2 - 8, 2F, w - 16, ChatGames.winner.isEmpty() ? RED_INK : GREEN_INK);
            }
            for (int i = 0; i < INKS.length; i++) {
                int choice = i, bx = x + i * 18;
                Ui.round(g, bx, y + h + 4, 16, 16, ink == i ? Ui.TEXT : 0xFF404048);
                g.fill(bx + 2, y + h + 6, bx + 14, y + h + 18, INKS[i]);
                buttons.add(new Button(bx, y + h + 4, 16, 16, () -> ink = choice));
            }
            button(g, x + INKS.length * 18 + 4, y + h + 4, 44, "Clear", mouseX, mouseY, ChatGames.strokes::clear);
        } else {
            int w = Math.min(360, width - 112), x = mid - w / 2, y = 30, h = height - 70;
            paper(g, x, y, w, h);
            int left = x + 28, room = w - 40;
            String asked = ChatGames.prompt.replaceAll(" +", " ");
            if (game == 4) {
                ink(g, asked, left + room / 2, y + 12, 1.2F, room, BLUE_INK);
                ink(g, ChatGames.blanks(), left + room / 2, y + h / 2 - 26, 3F, room, INK);
                ink(g, "Lives: " + Math.max(0, 7 - ChatGames.wrong), left + room / 2, y + h / 2 + 14, 1.3F, room, RED_INK);
            } else {
                question(g, asked, left, y + 10, room, h - 66);
            }
            if (over) {
                ink(g, says, left + room / 2, y + h - 44, 2F, room, ChatGames.winner.isEmpty() ? RED_INK : GREEN_INK);
            } else if (!ChatGames.note.isEmpty()) {
                ink(g, ChatGames.note, left + room / 2, y + h - 40, 1.2F, room, BLUE_INK);
            }
            ink(g, "Answer with  !your answer", left + room / 2, y + h - 16, 1F, room, 0xFF6A645A);
        }

        // who is winning
        int sx = width - 84;
        g.drawString(font, "Top players", sx, 34, 0xFFFFD060);
        var top = ChatGames.top();
        for (int i = 0; i < top.size(); i++) {
            String name = font.plainSubstrByWidth(top.get(i).getKey(), 60);
            g.drawString(font, name, sx, 48 + i * 12, Ui.TEXT);
            g.drawString(font, String.valueOf(top.get(i).getValue()), width - 16, 48 + i * 12, 0xFF6CF27A);
        }
        boolean live = false;
        for (int p = 0; p < 3; p++) live |= Chat.on(p);
        String warn = !live ? "Connect your chat on the Giveaway tab first"
                : Giveaway.entries.isEmpty() ? "Nobody is in the giveaway yet, so nobody can answer" : "";
        if (!warn.isEmpty()) big(g, warn, mid, height - 34, 1F, 0xFFFF8088);
        button(g, width / 2 - 104, height - 20, 100, game == 0 ? "Next Drawing" : "Next Round", mouseX, mouseY,
                () -> ChatGames.start(ChatGames.game));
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
        ChatGames.drawing();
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
