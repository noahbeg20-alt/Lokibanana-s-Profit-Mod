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
    private int boardX() { return width / 2 - boardW() / 2; }
    private int boardY() { return 56; }
    private int boardW() { return Math.min(320, width - 20); }
    private int boardH() { return Math.max(60, height - 100); }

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

    // one colour and one line of instruction each, in the order of ChatGames.NAMES
    private static final int[] THEME = {0xFF8A5CF6, 0xFF2FBF6A, 0xFFFF9A2E, 0xFF2E9BFF, 0xFFE0485A, 0xFF18C1B4,
            0xFFE85CC0};
    private static final String[] HOW = {"Guess the item being drawn", "First right answer wins",
            "Put the letters back in order", "Find the secret number", "Guess letters, or the whole word",
            "Work it out faster than everyone", "Type the sentence first, exactly"};

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        buttons.clear();
        int game = ChatGames.game;
        if (game < 0) return;
        boolean over = ChatGames.over();
        int accent = THEME[game], mid = width / 2;
        long now = System.currentTimeMillis();
        g.fillGradient(0, 0, width, height, 0xFA000000 | mix(accent, 0x0C0A14, 0.78), 0xFA0A0910);
        for (int i = 0; i < 22; i++) { // soft squares drifting up behind everything
            int size = 3 + i % 4 * 2, px = (int) ((i * 97L) % Math.max(1, width));
            int py = height - (int) ((now / (38 + i % 5 * 9) + i * 53L) % (height + 20));
            g.fill(px, py, px + size, py + size, 0x18000000 | accent & 0xFFFFFF);
        }
        big(g, ChatGames.NAMES[game], mid, 6, 2F, 0xFFFFFFFF);
        g.fill(mid - 40, 25, mid + 40, 27, accent);
        if (game != 0) g.drawCenteredString(font, HOW[game], mid, 31, 0xFFC9C4DA);

        // the prize, and the time left
        String prize = Settings.prize.isBlank() ? "Giveaway" : Settings.prize.trim();
        pill(g, 8, 7, "PRIZE  " + prize, 0xFF1D1A2A, 0xFFFFD23F);
        int left = ChatGames.secondsLeft();
        int urgent = !over && left <= 10 && now / 350 % 2 == 0 ? 0xFFFF5560 : Ui.TEXT;
        String clock = over ? (ChatGames.winner.isEmpty() ? "TIME!" : "SOLVED!") : left + "s";
        pill(g, width - font.width(clock) - 20, 7, clock, 0xFF1D1A2A, urgent);
        double full = game == 0 || game == 3 ? 120 : 60;
        g.fill(0, 0, width, 3, 0x40FFFFFF);
        g.fill(0, 0, (int) (width * Math.min(1, left / full)), 3, left <= 10 ? 0xFFFF5560 : accent);

        if (game == 0) drawing(g, mouseX, mouseY, over);
        else card(g, game, accent, over);

        // how to answer
        boolean live = false;
        for (int p = 0; p < 3; p++) live |= Chat.on(p);
        String warn = !live ? "Connect your chat on the Giveaway tab first"
                : Giveaway.entries.isEmpty() ? "Nobody is in the giveaway yet, so nobody can answer" : "";
        int footer = height - 36;
        if (game != 0) {
            String say = !warn.isEmpty() ? warn : "Type in chat:  !your answer";
            pill(g, mid - (font.width(say) + 12) / 2, footer, say, 0xFF1D1A2A, warn.isEmpty() ? Ui.TEXT : 0xFFFF8088);
        } else if (!warn.isEmpty()) g.drawCenteredString(font, warn, mid, 44, 0xFFFF8088);
        if (over && ChatGames.winner.isEmpty()) { // nobody got it, so ask something else
            button(g, mid - 102, height - 20, 100, game == 0 ? "New Drawing" : "New Question", mouseX, mouseY,
                    () -> ChatGames.start(ChatGames.game));
            button(g, mid + 2, height - 20, 100, "Back", mouseX, mouseY, this::onClose);
        } else {
            button(g, mid - 50, height - 20, 100, "Back", mouseX, mouseY, this::onClose);
        }
        if (over) result(g, mid, now);
    }

    /** The drawing game: a sheet of paper to draw on, with the item hidden above it. */
    private void drawing(GuiGraphics g, int mouseX, int mouseY, boolean over) {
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
        if (!over) button(g, x + w - 66, 30, 66, "New Item", mouseX, mouseY, () -> ChatGames.start(0));
        paper(g, x, y, w, h);
        for (int[] s : ChatGames.strokes) line(g, x + s[0] * w / 1000F, y + s[1] * h / 1000F,
                x + s[2] * w / 1000F, y + s[3] * h / 1000F, s[4]);
        if (ChatGames.waiting) ink(g, "Draw here. Viewers type  !item name", x + w / 2, y + 10, 1F, w - 30, 0xFF8A8478);
        for (int i = 0; i < INKS.length; i++) {
            int choice = i, bx = x + i * 18;
            Ui.round(g, bx, y + h + 4, 16, 16, ink == i ? Ui.TEXT : 0xFF404048);
            g.fill(bx + 2, y + h + 6, bx + 14, y + h + 18, INKS[i]);
            buttons.add(new Button(bx, y + h + 4, 16, 16, () -> ink = choice));
        }
        button(g, x + INKS.length * 18 + 4, y + h + 4, 44, "Clear", mouseX, mouseY, ChatGames.strokes::clear);
    }

    /** Every other game: a sheet of paper with the puzzle laid out on it. */
    private void card(GuiGraphics g, int game, int accent, boolean over) {
        int w = Math.min(360, width - 20), x = width / 2 - w / 2, y = 45, h = height - 87;
        paper(g, x, y, w, h);
        g.fill(x, y, x + w, y + 4, accent);
        int left = x + 26, room = w - 34, mid = left + room / 2, centre = y + h / 2;
        String asked = ChatGames.prompt.replaceAll(" +", " ");
        switch (game) {
            case 1 -> question(g, asked, left, y + 10, room, h - 34);
            case 2 -> { // the jumbled letters on tiles
                String letters = asked.substring(asked.indexOf(':') + 1).trim();
                tiles(g, letters, mid, centre - 14, room, accent);
                ink(g, letters.length() + " letters", mid, centre + 24, 1F, room, 0xFF6A645A);
            }
            case 3 -> { // the number line closing in
                ink(g, "?", mid, y + 12, 4F, room, accent);
                int bx = left + 10, bw = room - 20, by = centre + 12;
                g.fill(bx, by, bx + bw, by + 8, 0xFFD8D0BC);
                g.fill(bx + bw * (ChatGames.low - 1) / 1000, by, bx + Math.max(2, bw * ChatGames.high / 1000), by + 8, accent);
                ink(g, ChatGames.low + "  to  " + ChatGames.high, mid, by - 18, 1.6F, room, INK);
                if (!over) ink(g, ChatGames.note.isEmpty() ? "Somewhere from 1 to 1000" : ChatGames.note, mid, by + 14, 1F,
                        room, BLUE_INK);
            }
            case 4 -> { // tiles for the word, hearts for the lives
                tiles(g, ChatGames.blanks().replace(" ", "").length() == ChatGames.answer.length()
                        ? ChatGames.blanks().replace(" ", "") : spaced(), mid, centre - 24, room, accent);
                for (int i = 0; i < 7; i++) heart(g, mid - 55 + i * 16, centre + 15, i < 7 - ChatGames.wrong ? 0xFFE0354A : 0xFFD0C8B8);
                StringBuilder used = new StringBuilder();
                for (char c : new java.util.TreeSet<>(ChatGames.tried)) used.append(Character.toUpperCase(c)).append(' ');
                if (used.length() > 0) ink(g, "Tried:  " + used.toString().trim(), mid, centre + 30, 1F, room, 0xFF6A645A);
                if (!over && !ChatGames.note.isEmpty()) ink(g, ChatGames.note, mid, y + h - 14, 1F, room, BLUE_INK);
            }
            case 5 -> {
                String sum = asked.replace("What is ", "").replace("?", "").replace(" x ", " \u00D7 ");
                ink(g, "What is", mid, centre - 40, 1.4F, room, 0xFF6A645A);
                ink(g, sum, mid, centre - 18, 4F, room, INK);
                ink(g, "= ?", mid, centre + 22, 2.4F, room, accent);
            }
            default -> {
                String phrase = asked.substring(asked.indexOf(':') + 1).trim();
                ink(g, "TYPE THIS", mid, y + 14, 1.4F, room, accent);
                g.fill(left, centre - 24, left + room, centre + 24, 0x30E85CC0);
                question(g, phrase, left + 6, centre - 22, room - 12, 44);
            }
        }
    }

    /** The hangman word with a gap for each space, one character for each tile. */
    private static String spaced() {
        StringBuilder out = new StringBuilder();
        for (char c : ChatGames.answer.toCharArray()) {
            out.append(c == ' ' ? ' ' : ChatGames.over() || ChatGames.tried.contains(c) ? Character.toUpperCase(c) : '_');
        }
        return out.toString();
    }

    /** Wooden letter tiles, one per character; '_' is a tile still face down and ' ' is a gap. */
    private void tiles(GuiGraphics g, String letters, int mid, int y, int room, int accent) {
        int step = Math.min(30, room / Math.max(1, letters.length())), size = step - 3;
        int x = mid - step * letters.length() / 2;
        for (int i = 0; i < letters.length(); i++, x += step) {
            char c = letters.charAt(i);
            if (c == ' ') continue;
            g.fill(x + 2, y + 3, x + size + 2, y + size + 5, 0x50000000);
            g.fill(x, y, x + size, y + size + 2, 0xFF9A6A34);
            g.fill(x, y, x + size, y + size, c == '_' ? mix(accent, 0x2A2030, 0.35) | 0xFF000000 : 0xFFF2D9A0);
            if (c != '_') ink(g, String.valueOf(c), x + size / 2, y + Math.max(1, size / 2 - 7), size / 13F + 0.2F, size, INK);
        }
    }

    private void heart(GuiGraphics g, int x, int y, int color) {
        g.fill(x + 1, y, x + 5, y + 2, color);
        g.fill(x + 7, y, x + 11, y + 2, color);
        g.fill(x, y + 2, x + 12, y + 5, color);
        for (int r = 0; r < 5; r++) g.fill(x + 1 + r, y + 5 + r, x + 11 - r, y + 6 + r, color);
    }

    /** Who got it, across the middle of the screen. */
    private void result(GuiGraphics g, int mid, long now) {
        boolean won = !ChatGames.winner.isEmpty();
        int y = height / 2 - 34;
        g.fill(0, y, width, y + 68, 0xFF100D1A);
        int edge = won ? 0xFFFFD23F : 0xFFE0485A;
        g.fill(0, y, width, y + 2, edge);
        g.fill(0, y + 66, width, y + 68, edge);
        big(g, won ? "WINNER" : "TIME'S UP", mid, y + 8, 1.6F, edge);
        big(g, won ? ChatGames.winner : "Nobody got it", mid, y + 26, 2.2F, 0xFFFFFFFF);
        String under = won && !Settings.prize.isBlank() ? "wins " + Settings.prize.trim() + "   -   " : "";
        g.drawCenteredString(font, under + "answer: " + ChatGames.answer, mid, y + 52, won ? 0xFF6CF27A : 0xFFC9C4DA);
        if (!won) return;
        for (int i = 0; i < 70; i++) { // confetti
            int px = (int) ((i * 131L) % Math.max(1, width) + Math.sin(now / 300.0 + i) * 6);
            int py = (int) ((now / (9 + i % 7) + i * 67L) % height);
            g.fill(px, py, px + 3, py + 4, THEME[i % THEME.length]);
        }
    }

    private void pill(GuiGraphics g, int x, int y, String text, int back, int color) {
        Ui.round(g, x, y, font.width(text) + 12, 14, back);
        g.drawString(font, text, x + 6, y + 3, color);
    }

    private static int mix(int a, int b, double f) {
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= (int) (((a >> s) & 255) * (1 - f) + ((b >> s) & 255) * f) << s;
        return out;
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
