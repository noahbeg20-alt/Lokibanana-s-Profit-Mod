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
    private final List<Hit> rightHits = new ArrayList<>();
    private double cursor = 1; // where the graph line was last put, 0 to 1
    private int tab, scroll; // tab: 0 Home, 1 Money, 2 Settings, 3 Style
    private PlayerModel wide, slim;
    private EditBox search;
    private String query = "";
    private int sub; // Money pages: 0 Payments, 1 Stats, 2 Pop-ups, 3 Sound
    private int design = 2; // which page under Style
    private int giveawayPage; // 0 Setup, 1 Box, 2 Games
    private EditBox twitchBox, youtubeBox, commandBox, itemBox;
    private final int[] mouse = new int[2];

    MenuScreen(History history) {
        super(Component.literal("Loki's Visual Mod"));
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
        commandBox = field(Settings.command, "!loki", 20, t -> Settings.command = t.replace(" ", ""));
        itemBox = field(AuctionMenu.filter, "Search items", 40, t -> AuctionMenu.filter = t);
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
            clickX = event.x();
            for (Hit h : hits) {
                if (event.x() >= h.x && event.x() < h.x + h.w && event.y() >= h.y && event.y() < h.y + h.h) {
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                            SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("ui.button.click")), 1F));
                    h.action.run();
                    return true;
                }
            }
        }
        if (event.button() == 1) {
            for (Hit h : rightHits) {
                if (event.x() >= h.x && event.x() < h.x + h.w && event.y() >= h.y && event.y() < h.y + h.h) {
                    h.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubled);
    }

    /** The player's own skin, turning slowly and waving, with their name above. */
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
        PlayerModel model = skin.model() == PlayerModelType.SLIM ? slim : wide;
        // waving: the right arm is held up and swung from side to side (the sleeve goes with it)
        model.rightArm.zRot = 2.55F + 0.4F * (float) Math.sin(System.currentTimeMillis() % 100_000 / 130.0);
        Ui.skin(g, model, skin.body().texturePath(), scale, spin, x, top, x + w, bottom);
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
            if (!Settings.popups) Popups.clear();
            Settings.save();
        });
        button(g, x + half + 4, y, half, "From: " + Money.format(Settings.popupFrom), false,
                () -> ask("Show pop-ups from", "e.g. 0, 250k, 5m, 1b", Money.format(Settings.popupFrom).replace("$", ""), t -> {
                    Double v = Values.money(t);
                    if (v != null) Settings.popupFrom = v;
                    return v != null;
                }));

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
        button(g, x + half + 4, y + 127, half, "Stays For: " + Values.time(Settings.popupSeconds), false,
                () -> askTime("Pop-up stays for", Settings.popupSeconds, 1, 86400, v -> Settings.popupSeconds = v));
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
        button(g, x + half + 4, y, half, "From: " + Money.format(Settings.soundFrom), false,
                () -> ask("Play sound from", "e.g. 0, 250k, 5m, 1b", Money.format(Settings.soundFrom).replace("$", ""), t -> {
                    Double v = Values.money(t);
                    if (v != null) Settings.soundFrom = v;
                    return v != null;
                }));

        slider(g, x, y + 18, w, "Payment sound volume", Settings.volume, v -> Settings.volume = v, Sounds::play);

        int col = (w - 12) / 4;
        for (int i = 0; i < Sounds.ALL.length; i++) {
            int choice = i;
            Art.tile(this, g, Art.SOUNDS[i], Sounds.ALL[i][0], x + (i % 4) * (col + 4), y + 38 + (i / 4) * 17, col, 16,
                    Settings.soundChoice == i, () -> {
                        Settings.soundChoice = choice;
                        Settings.save();
                        Sounds.play(); // hear it as you pick
                    });
        }
        int third = (w - 4) / 3;
        button(g, x, y + 126, third, "Test Sound", false, Sounds::play);
        slider(g, x + third + 4, y + 126, w - third - 4, "Emote music", Settings.emoteVolume,
                v -> Settings.emoteVolume = v, null);
    }

    private void chatGames(GuiGraphics g, int x, int y, int w) {
        int half = (w - 4) / 2;
        for (int i = 0; i < ChatGames.NAMES.length; i++) {
            int game = i;
            button(g, x + i % 2 * (half + 4), y + i / 2 * 18, half, ChatGames.NAMES[i], false, () -> {
                ChatGames.start(game);
                Minecraft.getInstance().setScreen(new ChatGameScreen(this));
            });
        }
        button(g, x + half + 4, y + 54, half, "Reset Scores", false, ChatGames.scores::clear);
        g.drawString(font, "In the giveaway: " + Giveaway.entries.size(), x, y + 78, Ui.TEXT);
        g.drawString(font, "They answer with !answer in chat", x, y + 90, Ui.DIM);
        if (Giveaway.entries.isEmpty()) {
            g.drawString(font, "Start a giveaway on Setup first", x, y + 102, 0xFFFF8088);
        }
    }

    private boolean tiktokHelp;
    private long linkCopied;

    private void giveaway(GuiGraphics g, int x, int y, int w, float delta) {
        int half = (w - 4) / 2;
        String[] pages = {"Setup", "Box Style", "Games", "Chat Games"};
        int pw = (w - 12) / 4;
        for (int i = 0; i < 4; i++) {
            int page = i;
            button(g, x + i * (pw + 4), y + 6, pw, pages[i], giveawayPage == i, () -> giveawayPage = page);
        }
        if (giveawayPage == 3) {
            chatGames(g, x, y + 26, w);
            return;
        }
        if (giveawayPage == 2) {
            games(g, x, y, w);
            return;
        }
        if (giveawayPage == 1) {
            int col = (w - 16) / 5;
            for (int i = 0; i < Giveaway.STYLES.length; i++) {
                int style = i;
                button(g, x + i % 5 * (col + 4), y + 24 + i / 5 * 16, col, Giveaway.STYLES[i],
                        Settings.giveawayStyle == i, () -> {
                            Settings.giveawayStyle = style;
                            Settings.save();
                        });
            }
            button(g, x, y + 58, half, Settings.boxX >= 0 ? "Place: Custom" : Giveaway.CORNERS[Settings.giveawayCorner], false, () -> {
                Settings.giveawayCorner = (Settings.giveawayCorner + 1) % Giveaway.CORNERS.length;
                Settings.boxX = Settings.boxY = -1F; // back to the corners
                Settings.save();
            });
            button(g, x + half + 4, y + 58, half, "Prize: " + (Settings.prize.isBlank() ? "-" : Settings.prize), false,
                    () -> ask("Giveaway prize", "e.g. 250M", Settings.prize, t -> {
                        Settings.prize = t.trim();
                        Settings.save();
                        return true;
                    }));
            int count = Giveaway.CARD_COLORS.length, each = (w - 2 * (count - 1)) / count;
            for (int i = 0; i < count; i++) {
                int colour = i, sx = x + i * (each + 2);
                int[] two = Giveaway.colours(i);
                if (Settings.giveawayColor == i) Ui.round(g, sx - 1, y + 75, each + 2, 14, Ui.TEXT);
                g.fillGradient(sx, y + 76, sx + each, y + 88, two[0], two[1]);
                hit(sx, y + 76, each, 12, () -> {
                    Settings.giveawayColor = colour;
                    Settings.save();
                });
            }
            if (Settings.giveawayStyle < 4) g.drawString(font, "Colours are for Card onwards", x, y + 92, Ui.DIM);
            int[] size = Giveaway.size();
            Giveaway.draw(g, x + (w - size[0]) / 2, y + (Settings.giveawayStyle < 4 ? 106 : 96)); // live preview
            return;
        }
        EditBox[] boxes = {twitchBox, youtubeBox};
        for (int p = 0; p < 3; p++) {
            int platform = p, ry = y + 24 + p * 16;
            int boxW = w * 45 / 100;
            if (p < 2) place(g, boxes[p], x, ry, boxW, delta);
            else button(g, x, ry, boxW, tiktokHelp ? "Hide TikTok help" : "TikTok: how to set up", tiktokHelp,
                    () -> tiktokHelp = !tiktokHelp);
            button(g, x + boxW + 4, ry, 62, Chat.on(p) ? "Disconnect" : "Connect", Chat.on(p), () -> {
                Settings.save();
                Chat.toggle(platform);
            });
            String state = font.plainSubstrByWidth(Chat.status[p], w - boxW - 70);
            g.drawString(font, state, x + boxW + 70, ry + 3,
                    Chat.status[p].startsWith("Connected") ? Ui.GREEN : Ui.DIM);
        }
        if (tiktokHelp) {
            String[] steps = {"1. Install the TikFinity app on this PC", "2. Open it and enter your TikTok name",
                    "3. Press Connect here, once", "Go live. It then connects by itself."};
            for (int i = 0; i < steps.length; i++) g.drawString(font, steps[i], x, y + 78 + i * 12, Ui.TEXT);
            boolean copied = System.currentTimeMillis() - linkCopied < 2000;
            button(g, x, y + 130, half, copied ? "Copied! Paste in browser" : "Copy download link", false, () -> {
                Minecraft.getInstance().keyboardHandler.setClipboard("https://tikfinity.zerody.one/");
                linkCopied = System.currentTimeMillis();
            });
        }
        if (commandBox != null) commandBox.visible = !tiktokHelp;
        if (tiktokHelp) return;
        g.drawString(font, "Join word:", x, y + 77, Ui.TEXT);
        place(g, commandBox, x + 64, y + 74, w - 64, delta);
        button(g, x, y + 92, half, "Time: " + Values.time(Settings.giveawaySeconds), false,
                () -> askTime("Giveaway lasts", Settings.giveawaySeconds, 5, 86400, v -> Settings.giveawaySeconds = v));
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
        } else if (!Giveaway.entries.isEmpty() && !Games.playing()) {
            button(g, x, y + 126, half, "Quick Pick", false, Giveaway::pick);
            button(g, x + half + 4, y + 126, half, "Play A Game", false, () -> giveawayPage = 2);
        }
    }

    private int gamesPage; // 24 games to a page


    private void games(GuiGraphics g, int x, int y, int w) {
        int col = (w - 12) / 4;
        int pages = (Games.NAMES.length + 23) / 24;
        gamesPage = Math.floorMod(gamesPage, pages);
        for (int i = gamesPage * 24; i < Math.min(Games.NAMES.length, gamesPage * 24 + 24); i++) {
            int game = i, slot = i % 24;
            int bx = x + (slot % 4) * (col + 4), by = y + 23 + (slot / 4) * 16;
            button(g, bx, by, col, "", Games.game == i, () -> {
                if (Games.play(game)) Minecraft.getInstance().setScreen(new CinemaScreen(this));
            });
            Icons.draw(g, i, bx + 2, by + 1, 24, 12);
            g.drawString(font, Games.NAMES[i], bx + 28, by + 3, Ui.TEXT, false);
        }
        int third = (w - 8) / 3;
        button(g, x + (third + 4) * 2, y + 121, third, "More Games " + (gamesPage + 1) + "/" + pages, false,
                () -> gamesPage++);
        button(g, x, y + 121, third, "Test Mode: " + onOff(Games.test), Games.test, () -> Games.test = !Games.test);
        button(g, x + third + 4, y + 121, third, "Blood: " + onOff(Settings.blood), Settings.blood, () -> {
            Settings.blood = !Settings.blood;
            Settings.save();
        });
        button(g, x + (third + 4) * 2, y + 121, third, "Music: " + onOff(Settings.gameMusic), Settings.gameMusic, () -> {
            Settings.gameMusic = !Settings.gameMusic;
            Settings.save();
            GameMusic.stop();
        });
        if (Games.test) {
            button(g, x, y + 138, 150, "Test players: " + Games.testPlayers, false, Games::nextTestSize);
        } else {
            g.drawString(font, "Entries: " + Giveaway.entries.size(), x, y + 142, Ui.TEXT);
        }
        slider(g, x + 154, y + 138, w - 218, "Game volume", Settings.gameVolume, v -> Settings.gameVolume = v, null);
        if (Games.game >= 0) {
            button(g, x + w - 60, y + 138, 60, "Watch", false,
                    () -> Minecraft.getInstance().setScreen(new CinemaScreen(this)));
        } else if (Giveaway.running && !Games.test) {
            button(g, x + w - 90, y + 138, 90, "Close Entries", false, Giveaway::close);
        }
        g.drawString(font, "Game length", x, y + 159, Ui.TEXT);
        int[] times = {0, 20, 30, 40, 60, 120};
        int left = x + 66, each = (w - 66 - 6 * 3) / 7;
        boolean preset = false;
        for (int i = 0; i < times.length; i++) {
            int seconds = times[i];
            preset |= Settings.gameLength == seconds;
            button(g, left + i * (each + 3), y + 156, each, seconds == 0 ? "Auto" : Values.time(seconds),
                    Settings.gameLength == seconds, () -> {
                        Settings.gameLength = seconds;
                        Settings.save();
                    });
        }
        button(g, left + times.length * (each + 3), y + 156, each, preset ? "Other" : Values.time(Settings.gameLength),
                !preset, () -> askTime("Game length (3s or more)", Math.max(3, Settings.gameLength), 3, 3600,
                        v -> Settings.gameLength = v));
    }

    void ask(String title, String help, String start, java.util.function.Predicate<String> apply) {
        Minecraft.getInstance().setScreen(new ValueScreen(this, title, help, start, apply));
    }

    private void askTime(String title, int now, int min, int max, java.util.function.IntConsumer set) {
        ask(title, "e.g. 30s, 3m, 1m30s", Values.time(now), t -> {
            Integer v = Values.seconds(t);
            if (v != null) set.accept(Math.clamp(v, min, max));
            return v != null;
        });
    }

    void askNumber(String title, int now, int min, int max, java.util.function.IntConsumer set) {
        ask(title, "A number from " + min + " to " + max, String.valueOf(now), t -> {
            Integer v = Values.number(t);
            if (v != null) set.accept(Math.clamp(v, min, max));
            return v != null;
        });
    }

    private static final int[] SWATCHES = {0xFF5555, 0x55FF55, 0xFFFF55, 0xFFAA00, 0x55FFFF,
            0x5599FF, 0xAA55FF, 0xFF55FF, 0xFFFFFF, 0xAAAAAA};

    private void chatColors(GuiGraphics g, int x, int y, int w) {
        String me = Minecraft.getInstance().getUser().getName();
        colorRow(g, x, y, w, "Player Names", new String[]{"", "Steve", ": gg, nice base!"}, 1,
                Settings.nameColorOn, Settings.nameColor,
                on -> Settings.nameColorOn = on, c -> Settings.nameColor = c);
        colorRow(g, x, y + 60, w, "You Pay Someone", new String[]{"You paid Steve ", "$5M", ""}, 1,
                Settings.sentColorOn, Settings.sentColor,
                on -> Settings.sentColorOn = on, c -> Settings.sentColor = c);
        colorRow(g, x, y + 120, w, "Someone Pays You", new String[]{"Steve paid you ", "$5M", ""}, 1,
                Settings.gotColorOn, Settings.gotColor,
                on -> Settings.gotColorOn = on, c -> Settings.gotColor = c);
    }

    /** A title with an on/off switch, a sample chat line, colour dots and a box for any hex colour. */
    private void colorRow(GuiGraphics g, int x, int y, int w, String title, String[] sample, int painted,
                          boolean on, int color, java.util.function.Consumer<Boolean> setOn,
                          java.util.function.IntConsumer setColor) {
        Ui.round(g, x, y, w, 56, Ui.CARD);
        g.drawString(font, title, x + 6, y + 5, Ui.TEXT);
        button(g, x + w - 40, y + 2, 36, onOff(on), on, () -> {
            setOn.accept(!on);
            Settings.save();
        });
        Ui.round(g, x + 4, y + 18, w - 8, 15, 0xC0000000);
        int tx = x + 10;
        for (int i = 0; i < sample.length; i++) {
            int shade = i == painted && on ? 0xFF000000 | color : Ui.TEXT;
            g.drawString(font, sample[i], tx, y + 22, shade);
            tx += font.width(sample[i]);
        }
        int step = (w - 70) / SWATCHES.length, dot = Math.min(16, step - 3);
        for (int i = 0; i < SWATCHES.length; i++) {
            int choice = SWATCHES[i], sx = x + 6 + i * step, sy = y + 37;
            Ui.round(g, sx, sy, dot, 15, 0xFF000000 | choice);
            if (on && color == choice) {
                Ui.outline(g, sx - 2, sy - 2, dot + 4, 19, Ui.TEXT);
            }
            hits.add(new Hit(sx, sy, dot, 15, () -> {
                setColor.accept(choice);
                setOn.accept(true);
                Settings.save();
            }));
        }
        String hex = String.format("#%06X", color);
        button(g, x + w - 56, y + 38, 52, hex, false, () -> ask(title + " colour", "A hex colour, e.g. #3B82F6",
                hex, t -> {
                    String digits = t.replace("#", "");
                    if (!digits.matches("[0-9a-fA-F]{6}")) return false;
                    setColor.accept(Integer.parseInt(digits, 16));
                    setOn.accept(true);
                    return true;
                }));
    }


    private static double[] totals;
    private static int totalsFor = -1;
    private static long totalsDay;

    private void stats(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        Payments payments = DonutProfit.payments(Minecraft.getInstance());
        ZoneId zone = ZoneId.systemDefault();
        LocalDate now = LocalDate.now();
        // adding up every payment each frame lagged the menu: do it again only after a payment or a new day
        if (payments.events.size() != totalsFor || now.toEpochDay() != totalsDay) {
            totalsFor = payments.events.size();
            totalsDay = now.toEpochDay();
            double[] t = totals = new double[19]; // 14 days, then today, week, in, out, biggest
            for (Payments.Event e : payments.events) {
                double v = e.amount();
                if (v >= 0) t[16] += v;
                else t[17] -= v;
                t[18] = Math.max(t[18], Math.abs(v));
                long ago = totalsDay - Instant.ofEpochMilli(e.time()).atZone(zone).toLocalDate().toEpochDay();
                if (ago == 0) t[14] += v;
                if (ago >= 0 && ago < 7) t[15] += v;
                if (ago >= 0 && ago < 14) t[13 - (int) ago] += v;
            }
        }
        double[] days = totals;
        double today = totals[14], week = totals[15], in = totals[16], out = totals[17], biggest = totals[18];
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
        for (int i = 0; i < 14; i++) most = Math.max(most, Math.abs(days[i]));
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
        if (tab == 5) {
            AuctionMenu.scroll(-(int) Math.signum(scrollY));
        }
        return true;
    }

    private java.util.function.IntConsumer sliding; // the slider being dragged
    private Runnable slid; // what to do when it is let go
    private int slideX, slideW;
    private double clickX;

    /** A bar you click or drag along to pick anything from 0 to 100. */
    private void slider(GuiGraphics g, int x, int y, int w, String name, int now,
                        java.util.function.IntConsumer set, Runnable after) {
        Ui.round(g, x, y, w, 14, Ui.CARD);
        String text = name + " " + now + "%";
        float shrink = Math.min(1F, (w * 0.55F - 8) / Math.max(1, font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(x + 5, y + 7 - 4 * shrink);
        g.pose().scale(shrink, shrink);
        g.drawString(font, text, 0, 0, Ui.TEXT, false);
        g.pose().popMatrix();
        int from = x + (int) (w * 0.55F) + 2, long_ = x + w - 8 - from, at = from + Math.round(long_ * now / 100F);
        g.fill(from, y + 6, from + long_, y + 8, 0x66FFFFFF);
        g.fill(from, y + 6, at, y + 8, 0xFF000000 | Ui.PURPLE);
        Ui.round(g, at - 3, y + 3, 6, 8, Ui.TEXT);
        hits.add(new Hit(from - 5, y, long_ + 10, 14, () -> {
            sliding = set;
            slid = after;
            slideX = from;
            slideW = long_;
            slide(clickX);
        }));
    }

    private void slide(double mouseX) {
        sliding.accept(Math.clamp((int) Math.round((mouseX - slideX) * 100.0 / Math.max(1, slideW)), 0, 100));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (sliding == null) return super.mouseDragged(event, dx, dy);
        double zoom = Settings.menuScale / 100.0;
        slide((event.x() - width * (1 - zoom) / 2) / zoom);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (sliding == null) return super.mouseReleased(event);
        sliding = null;
        Settings.save();
        if (slid != null) slid.run(); // hear how loud it is now
        return true;
    }

    void hit(int x, int y, int w, int h, Runnable action) {
        hits.add(new Hit(x, y, w, h, action));
    }

    /** Something a right click does. */
    void rightHit(int x, int y, int w, int h, Runnable action) {
        rightHits.add(new Hit(x, y, w, h, action));
    }

    /** A big card that can be clicked. */
    void tile(GuiGraphics g, int x, int y, int w, int h, boolean on, Runnable action) {
        boolean hover = mouse[0] >= x && mouse[0] < x + w && mouse[1] >= y && mouse[1] < y + h;
        Ui.round(g, x, y, w, h, on ? Ui.PURPLE : hover ? Ui.PURPLE_HOVER : Ui.CARD);
        hits.add(new Hit(x, y, w, h, action));
    }

    void button(GuiGraphics g, int x, int y, int w, String label, boolean on, Runnable action) {
        boolean hover = mouse[0] >= x && mouse[0] < x + w && mouse[1] >= y && mouse[1] < y + 14;
        Ui.round(g, x, y, w, 14, on ? Ui.PURPLE : hover ? Ui.PURPLE_HOVER : Ui.CARD);
        int wide = font.width(label);
        if (wide > w - 4) { // squeeze a long name into its button
            g.pose().pushMatrix();
            g.pose().translate(x + 2, y + 3);
            g.pose().scale((w - 4F) / wide, 1);
            g.drawString(font, label, 0, 0, Ui.TEXT, false);
            g.pose().popMatrix();
        } else {
            g.drawString(font, label, x + (w - wide) / 2, y + 3, Ui.TEXT, false);
        }
        hits.add(new Hit(x, y, w, 14, action));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (tab == 3 && design == 6) AfkScreen.preview(g, width, height); // the screen you're setting up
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

    private static final int IMPACT = 2; // its place in LyricStyle.FONTS

    /** The mod's name, glowing, with the colours running through it and a light sweeping underneath. */
    private void logo(GuiGraphics g, int mid, int y) {
        long time = System.currentTimeMillis();
        word(g, "LOKI'S", mid, y, 1.7F, time, 0);
        word(g, "VISUAL MOD", mid, y + 17, 1F, time, 6);
        for (int i = 0; i < 60; i++) { // the underline, brightest where the light is passing
            double far = Math.abs(i / 60.0 - (time % 2200 / 2200.0 * 1.6 - 0.3));
            int alpha = (int) (60 + 195 * Math.max(0, 1 - far * 4));
            g.fill(mid - 30 + i, y + 28, mid - 29 + i, y + 29, alpha << 24 | LyricStyle.neon(time / 3000.0 + i / 120.0));
        }
    }

    /** One word of the logo, letter by letter so each can have its own colour. */
    private void word(GuiGraphics g, String text, int mid, int y, float scale, long time, int from) {
        var whole = Lyrics.styled(text, IMPACT);
        float wide = font.width(whole);
        scale = Math.min(scale, 66 / Math.max(1, wide)); // never into the page beside it
        g.pose().pushMatrix();
        g.pose().translate(mid - wide * scale / 2, y);
        g.pose().scale(scale, scale);
        int at = 0;
        for (int i = 0; i < text.length(); i++) {
            var letter = Lyrics.styled(text.substring(i, i + 1), IMPACT);
            int color = LyricStyle.neon(time / 3000.0 - (from + i) / 18.0);
            for (int[] off : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) { // glow
                g.drawString(font, letter, at + off[0], off[1], 0x48000000 | color, false);
            }
            g.drawString(font, letter, at + 1, 1, 0xC0000000, false);
            g.drawString(font, letter, at, 0, 0xFF000000 | color, false);
            at += font.width(letter);
        }
        g.pose().popMatrix();
    }

    private void drawMenu(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear();
        rightHits.clear();
        StylePages.theme(); // the rainbow colour keeps moving
        search.visible = tab == 1 && sub == 0;
        if (!search.visible && getFocused() == search) setFocused(null);
        mouse[0] = mouseX;
        mouse[1] = mouseY;
        int w = Math.min(420, (int) (width * 100F / Settings.menuScale) - 8),
                h = Math.min(220, (int) (height * 100F / Settings.menuScale) - 8);
        int x = (width - w) / 2, y = (height - h) / 2;
        Ui.round(g, x, y, w, h, Ui.PANEL);
        logo(g, x + 38, y + 5);
        int gap = Math.max(12, Math.min(15, (h - 72) / 9)); // tabs close up on a short menu

        button(g, x + 6, y + 36, 52, "Home", tab == 0, () -> tab = 0);
        button(g, x + 6, y + 36 + gap * 1, 52, "Money", tab == 1, () -> tab = 1);
        button(g, x + 6, y + 36 + gap * 2, 52, "Giveaway", tab == 4, () -> tab = 4);
        button(g, x + 6, y + h - 20, 52, "Close", false, this::onClose);

        button(g, x + 6, y + 36 + gap * 3, 52, "Auctions", tab == 5, () -> tab = 5);
        button(g, x + 6, y + 36 + gap * 4, 52, "Music", tab == 6, () -> tab = 6);
        button(g, x + 6, y + 36 + gap * 5, 52, "Skins", tab == 7, () -> tab = 7);
        button(g, x + 6, y + 36 + gap * 8, 52, "Cosmetics", tab == 9, () -> tab = 9);
        button(g, x + 6, y + 36 + gap * 7, 52, "Extras", tab == 8, () -> tab = 8);
        button(g, x + 6, y + 36 + gap * 6, 52, "Style", tab == 3, () -> tab = 3);
        button(g, x + 6, y + h - 36, 52, "Settings", tab == 2, () -> tab = 2); // always at the bottom
        for (EditBox box : List.of(twitchBox, youtubeBox, commandBox)) {
            box.visible = tab == 4 && giveawayPage == 0;
            if (!box.visible && getFocused() == box) setFocused(null);
        }

        int cx = x + 76, cw = w - 82;
        itemBox.visible = tab == 5 && AuctionMenu.page == 0;
        if (!itemBox.visible && getFocused() == itemBox) setFocused(null);
        if (tab == 5) {
            AuctionMenu.tabs(this, g, font, cx, y + 6, cw);
            if (itemBox.visible) {
                int[] at = AuctionMenu.search(cx, y + 24, cw);
                place(g, itemBox, at[0], at[1], at[2], delta);
            }
            AuctionMenu.draw(this, g, font, cx, y + 24, cw, y + h - 4, mouseX, mouseY);
            return;
        }
        if (tab == 9) {
            Cosmetics.draw(this, g, cx, y + 6, cw);
            return;
        }
        if (tab == 8) {
            Extras.draw(this, g, cx, y + 6, cw);
            return;
        }
        if (tab == 7) {
            Skins.page(this, g, font, cx, y + 6, cw, y + h - 4);
            return;
        }
        if (tab == 6) {
            Lyrics.page(this, g, font, cx, y + 6, cw, y + h - 4);
            return;
        }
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
            int text = 0;
            for (String name : StylePages.TABS) text += font.width(name);
            int pad = Math.max(2, (cw - text - 16) / StylePages.TABS.length);
            int tx = cx;
            for (int i = 0; i < StylePages.TABS.length; i++) {
                int page = i, bw = font.width(StylePages.TABS[i]) + pad;
                button(g, tx, y + 6, bw, StylePages.TABS[i], design == i, () -> design = page);
                tx += bw + 2;
            }
            if (design == 3) chatColors(g, cx, y + 26, cw);
            else StylePages.draw(this, g, design, cx, y + 26, cw);
            return;
        }
        if (tab == 2) {
            button(g, cx, y + 26, cw, "Money Hud: " + onOff(Settings.hud), false, () -> {
                Settings.hud = !Settings.hud;
                Settings.save();
            });
            button(g, cx, y + 44, cw, "Edit HUD", false,
                    () -> Minecraft.getInstance().setScreen(new HudScreen(this)));
            button(g, cx, y + 62, cw, "Reset Session", false, DonutProfit::resetSession);
            button(g, cx, y + 80, cw, "Win Streak: " + Settings.streak, false,
                    () -> askNumber("Win streak", Settings.streak, 0, 9_999_999, v -> Settings.streak = v));
            button(g, cx, y + 98, cw, "Menu Size: " + Settings.menuScale + "%", false,
                    () -> askNumber("Menu size %", Settings.menuScale, 40, 150, v -> Settings.menuScale = v));
            button(g, cx, y + 116, cw, Settings.payGuard == 0 ? "PayGuard: Off"
                    : "PayGuard: ask before paying " + Money.format(Settings.payGuard) + " or more", false,
                    () -> ask("PayGuard: ask before paying this much (0 = off)", "Any amount, e.g. 500K, 250M or 2B",
                            Money.format(Settings.payGuard).replace("$", ""), t -> {
                                Double v = Values.money(t);
                                if (v == null) return false;
                                Settings.payGuard = v;
                                Settings.save();
                                return true;
                            }));
            return;
        }

        List<History.Point> p = DonutProfit.graphPoints(Minecraft.getInstance());
        Double now = DonutProfit.current != null ? DonutProfit.current
                : history.points.isEmpty() ? null : history.points.get(history.points.size() - 1).money();
        double session = DonutProfit.shownProfit();
        long ms = System.currentTimeMillis() - DonutProfit.sessionTime;
        String perHour = ms < 60_000 ? "-" : Ui.signed(session * 3_600_000 / ms);

        // the box ends just under the skin, with the reset button below it
        int skinH = Math.max(40, Math.min(112, h - 70)); // leaves room for the tax box
        skin(g, cx, y + 6, 84, skinH);
        button(g, cx, y + 10 + skinH, 84, "Reset Session", false, DonutProfit::resetSession);
        Payments paid = DonutProfit.payments(Minecraft.getInstance());
        int ty = y + 28 + skinH;
        Ui.round(g, cx, ty, 84, 36, Ui.CARD);
        g.drawString(font, "TAX PAID", cx + 5, ty + 3, Ui.DIM);
        String[] names = {"Now", "Ever"};
        double[] taxes = {paid.taxSince(DonutProfit.sessionTime), paid.taxTotal};
        for (int i = 0; i < 2; i++) {
            String v = taxes[i] > 0 ? "-" + Money.format(taxes[i]) : "$0";
            g.drawString(font, names[i], cx + 5, ty + 14 + i * 10, Ui.TEXT);
            g.drawString(font, v, cx + 79 - font.width(v), ty + 14 + i * 10, 0xFFFFFF55);
        }
        cx += 88;
        cw -= 88;
        int half = (cw - 4) / 2;
        Ui.card(g, font, cx, y + 6, half, "THIS SESSION", Ui.signed(session), session < 0 ? Ui.RED : Ui.GREEN);
        Ui.card(g, font, cx + half + 4, y + 6, half, "BALANCE", now == null ? "-" : Money.format(now), Ui.TEXT);
        if (!p.isEmpty()) Ui.graph(g, p, cx + half + 4 + half - 50, y + 10, 44, 20); // little trend line
        double today = DonutProfit.payments(Minecraft.getInstance())
                .since(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1);
        Ui.card(g, font, cx, y + 38, half, "TODAY", Ui.signed(today), today < 0 ? Ui.RED : Ui.GREEN);
        Ui.card(g, font, cx + half + 4, y + 38, half, "PER HOUR", perHour,
                perHour.startsWith("-$") ? Ui.RED : Ui.GREEN);

        int top = y + 70, bottom = y + h - 6;
        Ui.round(g, cx, top, cw, bottom - top, Ui.CARD);
        g.drawString(font, "ALL-TIME MONEY", cx + 6, top + 5, Ui.TEXT);
        if (p.isEmpty()) {
            g.drawString(font, "No Data Yet. Join DonutSMP.", cx + 6, top + 20, Ui.DIM);
            return;
        }
        double[] shape = Ui.shape(p);
        int highest = 0, lowest = 0; // the real money at the top and the bottom of the line
        for (int i = 1; i < shape.length; i++) {
            if (shape[i] > shape[highest]) highest = i;
            if (shape[i] < shape[lowest]) lowest = i;
        }
        double min = p.get(lowest).money(), max = p.get(highest).money();
        String latest = Ui.plus(p.get(p.size() - 1).money());
        g.drawString(font, latest, cx + cw - 6 - font.width(latest), top + 5, Ui.GREEN);
        // amounts down the left side, the line to the right of them
        int axis = Math.max(font.width(Ui.plus(max)), font.width(Ui.plus(min))) + 4;
        int gx = cx + 6 + axis, gy = top + 18, gw = cw - 12 - axis, gh = bottom - gy - 14;
        g.drawString(font, Ui.plus(max), cx + 6, gy + 1, Ui.DIM);
        if (max > min) g.drawString(font, Ui.plus(min), cx + 6, gy + gh - 10, Ui.DIM);
        Ui.graph(g, p, gx, gy, gw, gh);

        // the line goes wherever the mouse is put, and stays there
        if (mouseX >= gx - 3 && mouseX < gx + gw + 3 && mouseY >= gy && mouseY < gy + gh) {
            cursor = Math.max(0, Math.min(1, (mouseX - gx) / (double) Math.max(1, gw - 1)));
        }
        double at = cursor * (p.size() - 1);
        History.Point near = p.get((int) Math.round(at));
        double value = near.money();
        long time = near.time();
        int dotX = gx + (int) Math.round(cursor * (gw - 1)), dotY = Ui.graphY(shape, Ui.along(shape, at), gy, gh);
        g.fill(dotX, gy, dotX + 1, gy + gh, 0x90FFFFFF);
        g.fill(dotX - 3, dotY - 3, dotX + 4, dotY + 4, Ui.TEXT);
        g.fill(dotX - 2, dotY - 2, dotX + 3, dotY + 3, Ui.GREEN);
        String date = DATE.format(Instant.ofEpochMilli(time));
        label(g, "Bal " + Ui.plus(value), date, dotX, dotY, gx, gy, gw, gh);
        g.drawString(font, "Since " + DATE.format(Instant.ofEpochMilli(p.get(0).time())), gx, bottom - 11, Ui.DIM);
    }

    private static String onOff(boolean b) {
        return b ? "On" : "Off";
    }
}
