package me.donutprofit;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.network.chat.Component;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

final class MenuScreen extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable action) {}

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM HH:mm").withZone(ZoneId.systemDefault());
    private final History history;
    private final List<Hit> hits = new ArrayList<>();
    private int tab, scroll; // tab: 0 Home, 1 Money, 2 Settings, 3 Design
    private PlayerModel wide, slim;
    private EditBox search;
    private String query = "";
    private int sub; // Money pages: 0 Payments, 1 Stats, 2 Pop-ups, 3 Sound
    private int design; // Design pages: 0 Layout, 1 Nature
    private int giveawayPage; // 0 Setup, 1 Box
    private EditBox twitchBox, youtubeBox, commandBox;
    private final int[] mouse = new int[2];

    MenuScreen(History history) {
        super(Component.literal("Donut Profit"));
        this.history = history;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // no blur or darkening, so the world shows through
    }

    @Override
    protected void init() {
        search = new EditBox(font, 0, 0, 100, 10, Component.literal("Search Player"));
        search.setBordered(false);
        search.setMaxLength(17);
        search.setValue(query);
        search.setHint(Component.literal("Search Player..."));
        search.setResponder(text -> {
            query = text;
            scroll = 0;
        });
        search.visible = false;
        addWidget(search); // drawn by hand, on top of the panel
        twitchBox = field(Settings.twitch, "Twitch name", 25, t -> Settings.twitch = t);
        youtubeBox = field(Settings.youtube, "YouTube @name", 100, t -> Settings.youtube = t);
        commandBox = field(Settings.command, "!join", 20, t -> Settings.command = t.replace(" ", ""));
    }

    private EditBox field(String value, String hint, int max, java.util.function.Consumer<String> change) {
        EditBox box = new EditBox(font, 0, 0, 100, 10, Component.literal(hint));
        box.setBordered(false);
        box.setMaxLength(max);
        box.setValue(value);
        box.setHint(Component.literal(hint));
        box.setResponder(change);
        box.visible = false;
        addWidget(box);
        return box;
    }

    private void place(GuiGraphics g, EditBox box, int x, int y, int w, float delta) {
        Ui.round(g, x, y, w, 14, Ui.CARD);
        box.setX(x + 5);
        box.setY(y + 3);
        box.setWidth(w - 10);
        box.render(g, mouse[0], mouse[1], delta);
    }

    @Override
    public void removed() {
        Settings.save();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent raw, boolean doubled) {
        double zoom = Settings.menuScale / 100.0;
        MouseButtonEvent event = new MouseButtonEvent((raw.x() - width * (1 - zoom) / 2) / zoom,
                (raw.y() - height * (1 - zoom) / 2) / zoom, raw.buttonInfo());
        if (event.button() == 0) {
            for (Hit h : hits) {
                if (event.x() >= h.x && event.x() < h.x + h.w && event.y() >= h.y && event.y() < h.y + h.h) {
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                            SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("ui.button.click")), 1F));
                    h.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubled);
    }

    /** The player's own skin, turning slowly, with their name above. */
    private void skin(GuiGraphics g, int x, int y, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        Ui.round(g, x, y, w, h, Ui.CARD);
        g.drawCenteredString(font, mc.getUser().getName(), x + w / 2, y + 7, Ui.TEXT);
        if (mc.player == null) return;
        if (wide == null) {
            wide = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            slim = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        PlayerSkin skin = mc.player.getSkin();
        int top = y + 22, bottom = y + h - 6;
        float scale = 0.97F * Math.min(bottom - top, w * 2) / 2.125F;
        float spin = (System.currentTimeMillis() % 7200) / 20F;
        Ui.skin(g, skin.model() == PlayerModelType.SLIM ? slim : wide,
                skin.body().texturePath(), scale, spin, x, top, x + w, bottom);
    }

    /** One row per player: what they paid you, what you paid them, and the difference. */
    private void money(GuiGraphics g, int x, int y, int w, int h) {
        List<Payments.Person> people = DonutProfit.payments(Minecraft.getInstance()).ranked();
        String wanted = query.trim().toLowerCase(java.util.Locale.ROOT);
        people.removeIf(p -> !p.name.toLowerCase(java.util.Locale.ROOT).contains(wanted));
        int c1 = x + w * 55 / 100, c2 = x + w * 77 / 100, right = x + w - 6;
        g.drawString(font, "Player", x + 6, y + 4, Ui.DIM);
        column(g, "Got", c1, y + 4, Ui.DIM);
        column(g, "Paid", c2, y + 4, Ui.DIM);
        column(g, "Total", right, y + 4, Ui.DIM);
        if (people.isEmpty()) {
            g.drawString(font, wanted.isEmpty() ? "No Payments Yet." : "No Player Found.", x + 6, y + 22, Ui.TEXT);
            return;
        }
        int rows = Math.max(1, Math.min(10, (h - 14) / 14)); // 10 at a time
        scroll = Math.max(0, Math.min(scroll, people.size() - rows));
        for (int i = 0; i < rows && scroll + i < people.size(); i++) {
            Payments.Person p = people.get(scroll + i);
            int ry = y + 14 + i * 14;
            Ui.round(g, x, ry, w, 13, Ui.CARD);
            g.drawString(font, p.name, x + 6, ry + 3, Ui.TEXT);
            column(g, Money.format(p.got), c1, ry + 3, Ui.GREEN);
            column(g, Money.format(p.sent), c2, ry + 3, Ui.RED);
            column(g, Ui.signed(p.net()), right, ry + 3, p.net() < 0 ? Ui.RED : Ui.GREEN);
        }
    }

    private void popups(GuiGraphics g, int x, int y, int w) {
        int half = (w - 4) / 2;
        button(g, x, y, half, "Show Pop-up: " + onOff(Settings.popups), Settings.popups, () -> {
            Settings.popups = !Settings.popups;
            Settings.save();
        });
        button(g, x + half + 4, y, half, "From: " + Money.format(Popups.MINIMUMS[Settings.popupMin]), false, () -> {
            Settings.popupMin = (Settings.popupMin + 1) % Popups.MINIMUMS.length;
            Settings.save();
        });

        Ui.round(g, x, y + 18, w, 52, Ui.CARD); // live preview
        Popups.draw(g, "Lokibanana", 100e6, x + w / 2,
                y + (Settings.popupStyle == 5 ? 22 : 29), 1F, w);

        int third = (w - 8) / 3;
        for (int i = 0; i < Popups.STYLES.length; i++) {
            int style = i;
            button(g, x + (i % 3) * (third + 4), y + 74 + (i / 3) * 17, third, Popups.STYLES[i],
                    Settings.popupStyle == i, () -> {
                        Settings.popupStyle = style;
                        Settings.save();
                    });
        }

        button(g, x, y + 127, half, "Comes In With: " + Popups.ANIMS[Settings.popupAnim], false, () -> {
            Settings.popupAnim = (Settings.popupAnim + 1) % Popups.ANIMS.length;
            Settings.save();
        });
        button(g, x + half + 4, y + 127, half, "Stays For: " + Popups.SECONDS[Settings.popupSecs] + "s", false, () -> {
            Settings.popupSecs = (Settings.popupSecs + 1) % Popups.SECONDS.length;
            Settings.save();
        });
        button(g, x, y + 144, w, "Transparent Box: " + onOff(Settings.popupClear), Settings.popupClear, () -> {
            Settings.popupClear = !Settings.popupClear;
            Settings.save();
        });
    }

    private void sounds(GuiGraphics g, int x, int y, int w) {
        int half = (w - 4) / 2;
        button(g, x, y, half, "Sound: " + onOff(Settings.sound), Settings.sound, () -> {
            Settings.sound = !Settings.sound;
            Settings.save();
        });
        button(g, x + half + 4, y, half, "From: " + Money.format(Sounds.MINIMUMS[Settings.soundMin]), false, () -> {
            Settings.soundMin = (Settings.soundMin + 1) % Sounds.MINIMUMS.length;
            Settings.save();
        });

        button(g, x, y + 18, 30, "-", false, () -> volume(-10));
        button(g, x + w - 30, y + 18, 30, "+", false, () -> volume(10));
        g.drawCenteredString(font, "Volume: " + Settings.volume + "%", x + w / 2, y + 21, Ui.TEXT);

        int col = (w - 12) / 4;
        for (int i = 0; i < Sounds.ALL.length; i++) {
            int choice = i;
            button(g, x + (i % 4) * (col + 4), y + 38 + (i / 4) * 17, col, Sounds.ALL[i][0],
                    Settings.soundChoice == i, () -> {
                        Settings.soundChoice = choice;
                        Settings.save();
                        Sounds.play(); // hear it as you pick
                    });
        }
        button(g, x, y + 126, w, "Test Sound", false, Sounds::play);
    }

    /** Click to turn one on, click it again to go back to normal. */
    private void nature(GuiGraphics g, int x, int y, int w) {
        int col = (w - 12) / 4;
        g.drawString(font, "Sky", x, y + 2, Ui.TEXT);
        g.drawString(font, "Weather", x, y + 54, Ui.TEXT);
        for (int i = 0; i < 8; i++) {
            int choice = i;
            int bx = x + (i % 4) * (col + 4), row = (i / 4) * 17;
            button(g, bx, y + 14 + row, col, Nature.SKIES[i], Settings.sky == i, () -> {
                Settings.sky = Settings.sky == choice ? -1 : choice;
                Settings.save();
            });
            button(g, bx, y + 66 + row, col, Nature.WEATHERS[i], Settings.weather == i, () -> {
                Settings.weather = Settings.weather == choice ? -1 : choice;
                Settings.save();
            });
        }
    }

    private void giveaway(GuiGraphics g, int x, int y, int w, float delta) {
        int half = (w - 4) / 2;
        button(g, x, y + 6, half, "Setup", giveawayPage == 0, () -> giveawayPage = 0);
        button(g, x + half + 4, y + 6, half, "Box Style", giveawayPage == 1, () -> giveawayPage = 1);
        if (giveawayPage == 1) {
            int col = (w - 12) / 4;
            for (int i = 0; i < 4; i++) {
                int style = i;
                button(g, x + i * (col + 4), y + 26, col, Giveaway.STYLES[i], Settings.giveawayStyle == i, () -> {
                    Settings.giveawayStyle = style;
                    Settings.save();
                });
            }
            button(g, x, y + 44, w, "Position: " + Giveaway.CORNERS[Settings.giveawayCorner], false, () -> {
                Settings.giveawayCorner = (Settings.giveawayCorner + 1) % Giveaway.CORNERS.length;
                Settings.save();
            });
            Giveaway.draw(g, x + (w - 150) / 2, y + 70); // live preview
            return;
        }
        EditBox[] boxes = {twitchBox, youtubeBox};
        for (int p = 0; p < 3; p++) {
            int platform = p, ry = y + 24 + p * 16;
            int boxW = w * 45 / 100;
            if (p < 2) place(g, boxes[p], x, ry, boxW, delta);
            else g.drawString(font, "TikTok (TikFinity)", x + 5, ry + 3, Ui.TEXT);
            button(g, x + boxW + 4, ry, 62, Chat.on(p) ? "Disconnect" : "Connect", Chat.on(p), () -> {
                Settings.save();
                Chat.toggle(platform);
            });
            String state = font.plainSubstrByWidth(Chat.status[p], w - boxW - 70);
            g.drawString(font, state, x + boxW + 70, ry + 3,
                    Chat.status[p].equals("Connected") ? Ui.GREEN : Ui.DIM);
        }
        g.drawString(font, "Join word:", x, y + 77, Ui.TEXT);
        place(g, commandBox, x + 64, y + 74, w - 64, delta);
        button(g, x, y + 92, half, "Time: " + Giveaway.MINUTES[Settings.giveawayTime] + " min", false, () -> {
            Settings.giveawayTime = (Settings.giveawayTime + 1) % Giveaway.MINUTES.length;
            Settings.save();
        });
        button(g, x + half + 4, y + 92, half, Giveaway.running ? "Cancel Giveaway" : "Start Giveaway",
                Giveaway.running, () -> {
                    if (Giveaway.running) Giveaway.stop();
                    else if (!Settings.command.isBlank()) Giveaway.start();
                });
        g.drawString(font, "Entries: " + Giveaway.entries.size(), x, y + 112, Ui.TEXT);
        if (Giveaway.running) return;
        if (Giveaway.winner != null) {
            g.drawString(font, "Winner: " + Giveaway.winner, x, y + 126, Ui.GREEN);
            button(g, x, y + 140, half, "Reroll", false, Giveaway::pick);
        }
    }

    private static void volume(int change) {
        Settings.volume = Math.clamp(Settings.volume + change, 10, 100);
        Settings.save();
        Sounds.play();
    }

    private void stats(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        Payments payments = DonutProfit.payments(Minecraft.getInstance());
        ZoneId zone = ZoneId.systemDefault();
        LocalDate now = LocalDate.now();
        double[] days = new double[14];
        double today = 0, week = 0, in = 0, out = 0, biggest = 0;
        for (Payments.Event e : payments.events) {
            double v = e.amount();
            if (v >= 0) in += v;
            else out -= v;
            biggest = Math.max(biggest, Math.abs(v));
            long ago = now.toEpochDay() - Instant.ofEpochMilli(e.time()).atZone(zone).toLocalDate().toEpochDay();
            if (ago == 0) today += v;
            if (ago >= 0 && ago < 7) week += v;
            if (ago >= 0 && ago < 14) days[13 - (int) ago] += v;
        }
        int count = payments.events.size();
        String[] labels = {"Today", "Last 7 Days", "Total In", "Total Out", "Biggest", "Average", "Payments", "Players"};
        String[] values = {Ui.signed(today), Ui.signed(week), "+" + Money.format(in), "-" + Money.format(out),
                Money.format(biggest), Money.format(count == 0 ? 0 : (in + out) / count),
                String.valueOf(count), String.valueOf(payments.ranked().size())};
        int[] colors = {today < 0 ? Ui.RED : Ui.GREEN, week < 0 ? Ui.RED : Ui.GREEN, Ui.GREEN, Ui.RED,
                Ui.TEXT, Ui.TEXT, Ui.TEXT, Ui.TEXT};
        int cw = (w - 9) / 4;
        for (int i = 0; i < 8; i++) {
            Ui.card(g, font, x + (i % 4) * (cw + 3), y + (i / 4) * 31, cw, labels[i], values[i], colors[i]);
        }

        int top = y + 63;
        Ui.round(g, x, top, w, 70, Ui.CARD);
        g.drawString(font, "Last 14 Days", x + 6, top + 4, Ui.TEXT);
        double most = 1;
        for (double d : days) most = Math.max(most, Math.abs(d));
        int zero = top + 36, slot = (w - 8) / 14;
        for (int i = 0; i < 14; i++) {
            int bx = x + 4 + i * slot;
            int size = (int) Math.round(Math.abs(days[i]) / most * 20);
            if (days[i] > 0) g.fill(bx + 3, zero - Math.max(1, size), bx + slot - 3, zero, Ui.GREEN);
            else if (days[i] < 0) g.fill(bx + 3, zero, bx + slot - 3, zero + Math.max(1, size), Ui.RED);
            else g.fill(bx + 3, zero, bx + slot - 3, zero + 1, 0x60FFFFFF);
            g.drawCenteredString(font, String.valueOf(now.minusDays(13 - i).getDayOfMonth()),
                    bx + slot / 2, top + 59, Ui.DIM);
        }

        int hovered = mouseX >= x + 4 && mouseY >= top && mouseY < top + 70 ? (mouseX - x - 4) / slot : -1;
        g.drawString(font, "Best Payers", x + 2, top + 74, Ui.TEXT);
        List<Payments.Person> best = payments.ranked();
        best.sort((a, b) -> Double.compare(b.got, a.got));
        for (int i = 0; i < Math.min(3, best.size()); i++) {
            int ry = top + 85 + i * 11;
            g.drawString(font, (i + 1) + ". " + best.get(i).name, x + 2, ry, Ui.DIM);
            column(g, Money.format(best.get(i).got), x + w - 4, ry, Ui.GREEN);
        }

        if (hovered >= 0 && hovered < 14) { // drawn last so it sits on top
            double v = days[hovered];
            String date = now.minusDays(13 - hovered).format(DateTimeFormatter.ofPattern("d MMM"));
            String result = v > 0 ? "Made " + Money.format(v) : v < 0 ? "Lost " + Money.format(-v) : "No Change";
            int bw = Math.max(font.width(date), font.width(result)) + 8;
            int bx = Math.max(x, Math.min(x + w - bw, x + 4 + hovered * slot + slot / 2 - bw / 2));
            Ui.round(g, bx, top + 4, bw, 22, 0xF0000000);
            g.drawString(font, result, bx + 4, top + 7, v < 0 ? Ui.RED : Ui.GREEN);
            g.drawString(font, date, bx + 4, top + 17, Ui.TEXT);
        }
    }

    /** A black box beside a point: balance in green, then the date. Kept inside the graph. */
    private void label(GuiGraphics g, String money, String date, int px, int py, int gx, int gy, int gw, int gh) {
        int w = Math.max(font.width(money), font.width(date)) + 8;
        int x = px + 6 + w <= gx + gw ? px + 6 : px - 6 - w; // flip sides near the right edge
        int y = Math.max(gy, Math.min(py - 11, gy + gh - 22));
        Ui.round(g, x, y, w, 22, 0xF0000000);
        g.drawString(font, money, x + 4, y + 3, Ui.GREEN);
        g.drawString(font, date, x + 4, y + 13, Ui.TEXT);
    }

    private void column(GuiGraphics g, String text, int right, int y, int color) {
        g.drawString(font, text, right - font.width(text), y, color);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab == 1 && sub == 0) scroll -= (int) Math.signum(scrollY);
        return true;
    }

    private void button(GuiGraphics g, int x, int y, int w, String label, boolean on, Runnable action) {
        boolean hover = mouse[0] >= x && mouse[0] < x + w && mouse[1] >= y && mouse[1] < y + 14;
        Ui.round(g, x, y, w, 14, on ? Ui.PURPLE : hover ? Ui.PURPLE_HOVER : Ui.CARD);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + 3, Ui.TEXT, false);
        hits.add(new Hit(x, y, w, 14, action));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        float zoom = Settings.menuScale / 100F;
        Ui.zoom = zoom;
        Ui.offsetX = width * (1 - zoom) / 2;
        Ui.offsetY = height * (1 - zoom) / 2;
        g.pose().pushMatrix();
        g.pose().translate(Ui.offsetX, Ui.offsetY);
        g.pose().scale(zoom, zoom);
        drawMenu(g, Math.round((mouseX - Ui.offsetX) / zoom), Math.round((mouseY - Ui.offsetY) / zoom), delta);
        g.pose().popMatrix();
        Ui.zoom = 1F;
        Ui.offsetX = Ui.offsetY = 0F;
    }

    private void drawMenu(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear();
        search.visible = tab == 1 && sub == 0;
        if (!search.visible && getFocused() == search) setFocused(null);
        mouse[0] = mouseX;
        mouse[1] = mouseY;
        int w = Math.min(420, (int) (width * 100F / Settings.menuScale) - 8),
                h = Math.min(220, (int) (height * 100F / Settings.menuScale) - 8);
        int x = (width - w) / 2, y = (height - h) / 2;
        Ui.round(g, x, y, w, h, Ui.PANEL);
        g.drawString(font, "Lokibanana's", x + 5, y + 4, Ui.TEXT);
        g.drawString(font, "Profit Mod", x + 5, y + 13, Ui.TEXT);

        button(g, x + 6, y + 24, 52, "Home", tab == 0, () -> tab = 0);
        button(g, x + 6, y + 40, 52, "Money", tab == 1, () -> tab = 1);
        button(g, x + 6, y + 56, 52, "Settings", tab == 2, () -> tab = 2);
        button(g, x + 6, y + 72, 52, "Design", tab == 3, () -> tab = 3);
        button(g, x + 6, y + h - 20, 52, "Close", false, this::onClose);

        button(g, x + 6, y + 88, 52, "Giveaway", tab == 4, () -> tab = 4);
        for (EditBox box : List.of(twitchBox, youtubeBox, commandBox)) {
            box.visible = tab == 4 && giveawayPage == 0;
            if (!box.visible && getFocused() == box) setFocused(null);
        }

        int cx = x + 76, cw = w - 82;
        if (tab == 4) {
            giveaway(g, cx, y, cw, delta);
            return;
        }
        if (tab == 1) {
            String[] pages = {"Payments", "Stats", "Pop-ups", "Sound"};
            int third = (cw - 12) / 4;
            for (int i = 0; i < 4; i++) {
                int page = i;
                button(g, cx + i * (third + 4), y + 6, third, pages[i], sub == i, () -> sub = page);
            }
            if (sub == 1) {
                stats(g, cx, y + 28, cw, mouseX, mouseY);
                return;
            }
            if (sub == 3) {
                sounds(g, cx, y + 24, cw);
                return;
            }
            if (sub == 2) {
                popups(g, cx, y + 24, cw);
                return;
            }
            Ui.round(g, cx, y + 28, cw, 18, Ui.CARD);
            search.setX(cx + 6);
            search.setY(y + 33);
            search.setWidth(cw - 12);
            search.render(g, mouseX, mouseY, delta);
            money(g, cx, y + 48, cw, h - 52);
            return;
        }
        if (tab == 3) {
            String[] pages = {"Layout", "Nature"};
            int pw = (cw - 4) / 2;
            for (int i = 0; i < 2; i++) {
                int page = i;
                button(g, cx + i * (pw + 4), y + 6, pw, pages[i], design == i, () -> design = page);
            }
            if (design == 1) {
                nature(g, cx, y + 26, cw);
                return;
            }
            g.drawString(font, "Menu Size: " + Settings.menuScale + "%", cx, y + 74 + 20, Ui.TEXT);
            int[] menuSizes = {50, 60, 70, 80, 90, 100, 110, 120};
            int mw = (cw - 28) / menuSizes.length;
            for (int i = 0; i < menuSizes.length; i++) {
                int size = menuSizes[i];
                button(g, cx + i * (mw + 4), y + 90 + 20, mw, size + "%", Settings.menuScale == size, () -> {
                    Settings.menuScale = size;
                    Settings.save();
                });
            }
            button(g, cx, y + 48 + 20, cw, "Move Hud", false,
                    () -> Minecraft.getInstance().setScreen(new HudScreen(this)));
            g.drawString(font, "Hud Size: " + Settings.scale + "%", cx, y + 12 + 20, Ui.TEXT);
            int[] sizes = {50, 60, 70, 80, 90, 100};
            int bw = (cw - 20) / sizes.length;
            for (int i = 0; i < sizes.length; i++) {
                int size = sizes[i];
                button(g, cx + i * (bw + 4), y + 28 + 20, bw, size + "%", Settings.scale == size, () -> {
                    Settings.scale = size;
                    Settings.save();
                });
            }
            return;
        }
        if (tab == 2) {
            button(g, cx, y + 26, cw, "Money Hud: " + onOff(Settings.hud), false, () -> {
                Settings.hud = !Settings.hud;
                Settings.save();
            });
            button(g, cx, y + 44, cw, "Move Hud", false,
                    () -> Minecraft.getInstance().setScreen(new HudScreen(this)));
            button(g, cx, y + 62, cw, "Reset Session", false, DonutProfit::resetSession);
            return;
        }

        List<History.Point> p = history.points;
        Double now = DonutProfit.current != null ? DonutProfit.current
                : p.isEmpty() ? null : p.get(p.size() - 1).money();
        double session = DonutProfit.sessionProfit();
        long ms = System.currentTimeMillis() - DonutProfit.sessionTime;
        String perHour = ms < 60_000 ? "-" : Ui.signed(session * 3_600_000 / ms);

        // the box ends just under the skin, with the reset button below it
        int skinH = Math.min(148, h - 34);
        skin(g, cx, y + 6, 84, skinH);
        button(g, cx, y + 10 + skinH, 84, "Reset Session", false, DonutProfit::resetSession);
        cx += 88;
        cw -= 88;
        int half = (cw - 4) / 2;
        Ui.card(g, font, cx, y + 6, half, "This Session", Ui.signed(session), session < 0 ? Ui.RED : Ui.GREEN);
        Ui.card(g, font, cx + half + 4, y + 6, half, "Balance", now == null ? "-" : Money.format(now), Ui.TEXT);
        double today = DonutProfit.payments(Minecraft.getInstance())
                .since(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1);
        Ui.card(g, font, cx, y + 38, half, "Today", Ui.signed(today), today < 0 ? Ui.RED : Ui.GREEN);
        Ui.card(g, font, cx + half + 4, y + 38, half, "Per Hour", perHour,
                perHour.startsWith("-$") ? Ui.RED : Ui.GREEN);

        int top = y + 70, bottom = y + h - 6;
        Ui.round(g, cx, top, cw, bottom - top, Ui.CARD);
        g.drawString(font, "All-Time Money", cx + 6, top + 5, Ui.TEXT);
        if (p.isEmpty()) {
            g.drawString(font, "No Data Yet. Join DonutSMP.", cx + 6, top + 20, Ui.DIM);
            return;
        }
        double min = p.get(0).money(), max = min;
        for (History.Point q : p) {
            min = Math.min(min, q.money());
            max = Math.max(max, q.money());
        }
        String range = Money.format(min) + " to " + Money.format(max);
        g.drawString(font, range, cx + cw - 6 - font.width(range), top + 5, Ui.DIM);
        int gx = cx + 6, gy = top + 18, gw = cw - 12, gh = bottom - gy - 14;
        Ui.graph(g, p, gx, gy, gw, gh);

        String footer = "Since " + DATE.format(Instant.ofEpochMilli(p.get(0).time()));
        if (mouseX >= gx && mouseX < gx + gw && mouseY >= gy && mouseY < gy + gh) {
            int i = Math.max(0, Math.min(p.size() - 1, (mouseX - gx) * p.size() / Math.max(1, gw)));
            double value = p.get(i).money();
            long time = p.get(i).time();
            double range_ = max == min ? 2 : max - min;
            double floor = max == min ? min - 1 : min;
            int dotY = gy + gh - 1 - (int) Math.round((value - floor) / range_ * (gh - 2));
            g.fill(mouseX, gy, mouseX + 1, gy + gh, Ui.PURPLE_HOVER);
            Ui.round(g, mouseX - 2, dotY - 2, 5, 5, Ui.PURPLE);
            label(g, Money.format(value), DATE.format(Instant.ofEpochMilli(time)), mouseX, dotY, gx, gy, gw, gh);
            footer = Money.format(value)
                    + " On " + DATE.format(Instant.ofEpochMilli(time));
        }
        if (!(mouseX >= gx && mouseX < gx + gw && mouseY >= gy && mouseY < gy + gh)) {
            double latest = p.get(p.size() - 1).money();
            double spread = max == min ? 2 : max - min, base = max == min ? min - 1 : min;
            int endY = gy + gh - 1 - (int) Math.round((latest - base) / spread * (gh - 2));
            label(g, Money.format(latest), DATE.format(Instant.ofEpochMilli(p.get(p.size() - 1).time())),
                    gx + gw - 1, endY, gx, gy, gw, gh);
        }
        g.drawString(font, footer, gx, bottom - 11, Ui.DIM);
    }

    private static String onOff(boolean b) {
        return b ? "On" : "Off";
    }
}
