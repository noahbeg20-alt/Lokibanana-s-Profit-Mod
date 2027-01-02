package me.donutprofit;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DonutProfit implements ClientModInitializer {
    static History history;
    private static Payments payments;
    static Double current;
    private static List<History.Point> line = List.of();
    private static int lineEvents = -1;

    /**
     * What the graph shows: one step for each payment, exactly as big as the payment, so it only moves
     * when you pay or get paid. With no payments yet it is flat.
     */
    static List<History.Point> graphPoints(Minecraft mc) {
        History h = history(mc);
        if (h.points.isEmpty()) return h.points;
        List<Payments.Event> events = payments(mc).events;
        if (events.size() == lineEvents) return line;
        List<History.Point> out = new ArrayList<>();
        if (events.isEmpty()) {
            out.add(h.points.get(h.points.size() - 1));
        } else {
            // the height comes from your balance at the latest payment; the steps come from the payments
            Payments.Event latest = events.get(events.size() - 1);
            double then = h.points.get(h.points.size() - 1).money();
            for (History.Point p : h.points) {
                if (p.time() >= latest.time()) {
                    then = p.money();
                    break;
                }
            }
            double total = 0;
            for (Payments.Event e : events) total += e.amount();
            double level = then - total;
            out.add(new History.Point(events.get(0).time() - 1, level));
            for (Payments.Event e : events) {
                level += e.amount();
                out.add(new History.Point(e.time(), level));
            }
        }
        lineEvents = events.size();
        line = out;
        return out;
    }
    static long sessionTime = System.currentTimeMillis();

    static void resetSession() {
        sessionTime = System.currentTimeMillis();
    }

    static double sessionProfit() {
        return payments(Minecraft.getInstance()).since(sessionTime);
    }
    private static double countFrom, countTo, countTime;
    private static long countStart, countSession = -1;

    /** The profit as the card shows it: after a payment it ticks up (or down) over one to three seconds. */
    static double shownProfit() {
        double real = sessionProfit();
        long now = System.currentTimeMillis();
        if (countSession != sessionTime) { // first look, or just reset: no counting
            countSession = sessionTime;
            countFrom = countTo = real;
            countTime = 0;
        }
        double u = countTime <= 0 ? 1 : Math.min(1, (now - countStart) / countTime);
        double shown = countFrom + (countTo - countFrom) * (1 - (1 - u) * (1 - u));
        if (real != countTo) {
            double size = Math.abs(real - shown);
            countFrom = shown;
            countTo = real;
            countStart = now;
            // 1M takes about a second, 100M two, a billion or more three
            countTime = 1000 * Math.max(1, Math.min(3, 1 + (Math.log10(Math.max(1, size)) - 6) * 0.6));
            return shown;
        }
        return shown;
    }

    private static Double candidate;
    private static int stableTicks;
    private static boolean openGraph;

    @Override
    public void onInitializeClient() {
        Settings.load();
        StylePages.theme();
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donutprofit", "main"));
        KeyMapping plus = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.streak_add", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_EQUAL, category));
        KeyMapping minus = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.streak_reset", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_MINUS, category));
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.graph", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K,
                category));

        KeyMapping emote = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.emotes", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_ALT, category));
        KeyMapping skip = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.song_next", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT, category));
        KeyMapping back = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.song_previous", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT, category));
        KeyMapping pause = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.song_pause", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UP, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (skip.consumeClick()) Music.send("next");
            while (back.consumeClick()) Music.send("prev");
            while (pause.consumeClick()) Music.send("toggle");
            while (key.consumeClick()) openGraph = true;
            while (emote.consumeClick()) {
                if (mc.screen == null && mc.player != null) mc.setScreen(new EmoteScreen(emote));
            }
            Emotes.tick(mc);
            while (plus.consumeClick()) {
                Settings.streak++;
                Settings.save();
            }
            while (minus.consumeClick()) {
                Settings.streak = 0;
                Settings.save();
            }
            if (openGraph) {
                openGraph = false;
                mc.setScreen(new MenuScreen(history(mc)));
            }
            track(mc);
            Exact.tick(mc);
            Nature.tick(mc);
            EndSky.load();
            Giveaway.tick();
            Chat.tick();
            if (asking != null) {
                Screen ask = asking;
                asking = null;
                Minecraft.getInstance().setScreen(ask);
            }
            Music.tick();
            Lyrics.update();
            Auctions.tick();
            AuctionHost.tick();
        });

        ClientSendMessageEvents.ALLOW_COMMAND.register(DonutProfit::payGuard);
        ClientSendMessageEvents.COMMAND.register(command -> { // so the money from a sale is recognised
            if (command.toLowerCase(Locale.ROOT).startsWith("sell") && onDonut(Minecraft.getInstance())) {
                payments(Minecraft.getInstance()).selling();
            }
        });

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            receive(message, overlay);
            return true;
        });
        // another mod may hide a payment message from chat; it still happened
        ClientReceiveMessageEvents.GAME_CANCELED.register(DonutProfit::receive);
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) ->
                onMessage(message.getString()));

        // your own crosshair takes the place of the game's
        HudElementRegistry.replaceElement(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CROSSHAIR,
                original -> (graphics, delta) -> {
                    var options = Minecraft.getInstance().options;
                    if (Settings.crosshair == 0) original.render(graphics, delta);
                    else if (options.getCameraType().isFirstPerson()) {
                        Extras.shape(graphics, graphics.guiWidth() / 2, graphics.guiHeight() / 2);
                    }
                });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("donutprofit", "hud"),
                (graphics, delta) -> {
                    if (!Minecraft.getInstance().options.hideGui) {
                        Nature.overlay(graphics);
                        Overlay.draw(graphics);
                    }
                    drawHud(graphics);
                    if (!Minecraft.getInstance().options.hideGui) {
                        Popups.drawOnScreen(graphics);
                        Giveaway.drawOnScreen(graphics);
                        if (!(Minecraft.getInstance().screen instanceof HudScreen)) Auctions.hud(graphics, false);
                        if (!(Minecraft.getInstance().screen instanceof HudScreen)) AuctionHost.hud(graphics, false);
                        if (!(Minecraft.getInstance().screen instanceof HudScreen)) Lyrics.hud(graphics, false);
                    }
                });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("profit")
                        .executes(c -> { openGraph = true; return 1; })
                        .then(ClientCommandManager.literal("popup").executes(c -> {
                            Popups.show(c.getSource().getClient().getUser().getName(), 100e6); // test only
                            Sounds.payment(100e6);
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("reset").executes(c -> {
                            resetSession();
                            c.getSource().sendFeedback(Component.literal("Session Profit Reset."));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("debug").executes(c -> {
                            List<String> lines = sidebar(c.getSource().getClient());
                            c.getSource().sendFeedback(Component.literal(
                                    "On DonutSMP: " + (onDonut(c.getSource().getClient()) ? "yes" : "NO")));
                            c.getSource().sendFeedback(Component.literal("Sidebar Lines: " + lines.size()));
                            lines.forEach(l -> c.getSource().sendFeedback(Component.literal("[" + l + "]")));
                            c.getSource().sendFeedback(Component.literal("Exact Balance Check: " + Exact.status()));
                            c.getSource().sendFeedback(Component.literal("Recent Money Messages:"));
                            payments(c.getSource().getClient()).recent.forEach(
                                    l -> c.getSource().sendFeedback(Component.literal("{" + l + "}")));
                            return 1;
                        }))));
    }

    private static final java.util.regex.Pattern PAY = java.util.regex.Pattern.compile(
            "\\s*pay\\s+(\\S+)\\s+\\$?(\\d[\\d,]*(?:\\.\\d+)?|\\.\\d+)\\s*([kmbt]?)\\s*",
            java.util.regex.Pattern.CASE_INSENSITIVE);
    static String confirmed; // the command the pop-up is sending right now
    private static Screen asking; // opened on the next tick, after chat has closed itself

    /** PayGuard: a big /pay is held back until you press Confirm on the pop-up. */
    static boolean payGuard(String command) {
        java.util.regex.Matcher m = PAY.matcher(command);
        if (Settings.payGuard <= 0 || !m.matches() || command.equals(confirmed)) return true;
        double amount = Double.parseDouble(m.group(2).replace(",", ""));
        int unit = "kmbt".indexOf(m.group(3).toLowerCase(java.util.Locale.ROOT));
        if (!m.group(3).isEmpty()) amount *= Math.pow(1000, unit + 1);
        if (amount < Settings.payGuard) return true;
        asking = new PayConfirmScreen(command, m.group(1), "$" + m.group(2) + m.group(3).toUpperCase(java.util.Locale.ROOT));
        return false;
    }

    private static History history(Minecraft mc) {
        if (history == null) history = new History(mc.getUser().getProfileId());
        return history;
    }

    private static Component lastReceived;

    private static void receive(Component message, boolean overlay) {
        if (message == lastReceived) return; // the very same message, reported twice
        lastReceived = message;
        if (!overlay) onMessage(message.getString());
        else if (onDonut(Minecraft.getInstance())) payments(Minecraft.getInstance()).read(message.getString(), true);
    }

    private static void onMessage(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (onDonut(mc)) payments(mc).read(text, false);
        AuctionHost.chat(text);
    }

    /** A payment moves the graph straight away, without waiting for the sidebar. */
    static void paymentMoved(double amount) {
        if (current == null) return;
        current = Math.max(0, current + amount);
        history(Minecraft.getInstance()).add(current);
    }

    static Payments payments(Minecraft mc) {
        if (payments == null) payments = new Payments(mc.getUser().getProfileId());
        return payments;
    }

    private static boolean onDonut(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        return server != null && server.ip.toLowerCase(Locale.ROOT).contains("donutsmp");
    }

    private static void track(Minecraft mc) {
        if (mc.level == null || !onDonut(mc)) {
            candidate = null;
            stableTicks = 0;
            return;
        }
        Double money = Money.find(sidebar(mc));
        if (money == null) return;
        if (!money.equals(candidate)) {
            candidate = money;
            stableTicks = 0;
            return;
        }
        // Wait 2 seconds so a half-loaded scoreboard isn't recorded.
        if (++stableTicks != 40) return;
        current = money;
        History h = history(mc);
        if (h.points.isEmpty() || h.points.get(h.points.size() - 1).money() != money) h.add(money);
    }

    private static List<String> sidebar(Minecraft mc) {
        List<String> lines = new ArrayList<>();
        if (mc.level == null) return lines;
        Scoreboard board = mc.level.getScoreboard();
        Objective objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return lines;
        for (PlayerScoreEntry entry : board.listPlayerScores(objective)) {
            PlayerTeam team = board.getPlayersTeam(entry.owner());
            String text = PlayerTeam.formatNameForTeam(team, entry.ownerName()).getString();
            lines.add(text.replaceAll("§.", ""));
        }
        return lines;
    }

    private static int baseWidth(Minecraft mc) {
        String profit = Ui.signed(sessionProfit());
        int widest = Math.max(mc.font.width("PROFIT THIS SESSION"),
                Math.max(mc.font.width(profit) * 2, mc.font.width("Profit: " + profit)));
        return Math.max(156, widest + 20);
    }

    static int cardWidth(Minecraft mc) {
        return Math.round(baseWidth(mc) * Settings.scale / 100F);
    }

    static int cardHeight() {
        return Math.round(54 * Settings.scale / 100F);
    }

    static int cardLeft(int screenWidth, int cardWidth) {
        return Math.round(Settings.posX * (screenWidth - cardWidth));
    }

    static int cardTop(int screenHeight, int cardHeight) {
        return Math.round(Settings.posY * (screenHeight - cardHeight));
    }

    private static void drawHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Settings.hud || mc.options.hideGui || mc.player == null || !onDonut(mc)) return;
        if (!(mc.screen instanceof HudScreen)) drawCard(g, mc); // the move screen draws its own
    }

    private static final Identifier GLOW_SHEET =
            Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/glow.png");

    /** A soft round light, kept in a spare corner of the skins sheet, stretched round the card's edge. */
    private static void glow(GuiGraphics g, int w, int h, int r, int color) {
        int[] xs = {4 - r, 4, w - 4, w - 4 + r}, ys = {4 - r, 4, h - 4, h - 4 + r};
        int[] us = {0, 64, 65}, sizes = {64, 1, 63};
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                g.blit(RenderPipelines.GUI_TEXTURED, GLOW_SHEET, xs[i], ys[j], us[i], us[j],
                        xs[i + 1] - xs[i], ys[j + 1] - ys[j], sizes[i], sizes[j], 128, 128, color);
            }
        }
    }

    /** A card whose words swap every 2 seconds between win streak and session profit. The card stays still. */
    static void drawCard(GuiGraphics g, Minecraft mc) {
        int w = baseWidth(mc), h = 54;
        float scale = Settings.scale / 100F;
        int shownW = cardWidth(mc);
        int left = cardLeft(g.guiWidth(), shownW);
        int top = cardTop(g.guiHeight(), cardHeight());

        long time = System.currentTimeMillis();
        shownProfit(); // keep counting even while the other side is up
        boolean won = StreakCard.justWon();
        boolean streakSide = won || (time / 2000) % 2 == 0;
        long part = time % 2000;
        // the words slide up and fade out before the change; the new ones come up from underneath
        float slide = 0F, fade = 1F;
        if (!won && part >= 1700) {
            float u = (part - 1700) / 300F;
            slide = -18F * u * u;
            fade = 1F - u;
        } else if (!won && part < 300) {
            float u = part / 300F;
            slide = 18F * (1F - u) * (1F - u);
            fade = u;
        }

        g.pose().pushMatrix();
        g.pose().translate(left + shownW / 2F, top);
        g.pose().scale(scale, scale);
        g.pose().translate(-w / 2F, 0F);

        // a soft light behind the card that breathes: green while you're up, red while you're down
        int light = streakSide ? StreakCard.color() : (sessionProfit() < 0 ? Ui.RED : Ui.GREEN) & 0xFFFFFF;
        double breathe = 0.8 + 0.2 * Math.sin(time / 450.0);
        glow(g, w, h, 30, (int) (150 * breathe) << 24 | light); // wide and soft
        glow(g, w, h, 13, (int) (215 * breathe) << 24 | light); // tight and bright
        Ui.round(g, 0, 0, w, h, 0xB0101214);
        Ui.outline(g, 0, 0, w, h, 0xC0000000 | light);
        for (int i = 0; i < 17; i++) { // falling lines: near ones long and bright, far ones short and faint
            int near = (i * 7 + 3) % 5; // 0 furthest, 4 closest
            int length = 3 + near * 3 + i % 2;
            int shade = 0x22 + near * 0x24;
            int rx = 3 + (i * 47 + 5) % (w - 6);
            int ry = (int) ((time / (13 - near * 2) + i * 29L) % (h + length + 6)) - length;
            int from = Math.max(2, ry), to = Math.min(h - 2, ry + length);
            if (to > from) g.fillGradient(rx, from, rx + 1, to, (shade / 5) << 24 | 0xFFFFFF, shade << 24 | 0xFFFFFF);
        }
        g.enableScissor(1, 1, w - 1, h - 1); // the words leave inside the box, not over the top of it
        g.pose().pushMatrix();
        g.pose().translate(0F, slide);
        StreakCard.fade = fade;
        if (streakSide) {
            StreakCard.draw(g, mc, w, shownProfit());
        } else {
            double profit = shownProfit();
            int profitColor = profit < 0 ? Ui.RED : Ui.GREEN;
            String streak = String.valueOf(Settings.streak);
            g.drawString(mc.font, "PROFIT THIS SESSION", 10, 7, StreakCard.solid(0xFFDDDDDD));
            g.pose().pushMatrix();
            g.pose().translate(10, 20);
            g.pose().scale(2F, 2F);
            g.drawString(mc.font, Ui.signed(profit), 0, 0, StreakCard.solid(profitColor));
            g.pose().popMatrix();
            String label = "Win streak: ";
            g.drawString(mc.font, label, 10, 40, StreakCard.solid(Ui.DIM));
            g.drawString(mc.font, streak, 10 + mc.font.width(label), 40,
                    StreakCard.solid(streakSide ? profitColor : 0xFFFFD23F));
        }
        StreakCard.fade = 1F;
        g.pose().popMatrix();
        g.disableScissor();
        g.pose().popMatrix();
    }
}
