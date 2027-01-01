package me.donutprofit;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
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
     * What the graph shows: the balance straight after each payment, so it only moves when you pay or get
     * paid. With no payments yet it is flat.
     */
    static List<History.Point> graphPoints(Minecraft mc) {
        History h = history(mc);
        if (h.points.isEmpty()) return h.points;
        List<Payments.Event> events = payments(mc).events;
        if (events.size() == lineEvents) return line;
        List<History.Point> out = new java.util.ArrayList<>();
        int at = 0;
        for (Payments.Event e : events) {
            while (at < h.points.size() && h.points.get(at).time() < e.time()) at++;
            if (at < h.points.size() && h.points.get(at).time() - e.time() < 2000) {
                // start from the balance before the first payment, so that one shows as a step too
                if (out.isEmpty() && at > 0) out.add(h.points.get(at - 1));
                out.add(h.points.get(at));
            }
        }
        if (out.isEmpty()) out.add(h.points.get(h.points.size() - 1));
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
    private static Double candidate;
    private static final Balance balance = new Balance();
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
            Nature.tick(mc);
            EndSky.load();
            Giveaway.tick();
            Music.tick();
            Lyrics.update();
            Auctions.tick();
            AuctionHost.tick();
        });

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (!overlay) onMessage(message.getString());
            return true;
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) ->
                onMessage(message.getString()));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("donutprofit", "hud"),
                (graphics, delta) -> {
                    if (!Minecraft.getInstance().options.hideGui) Overlay.draw(graphics);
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
                            c.getSource().sendFeedback(Component.literal("Sidebar Lines: " + lines.size()));
                            lines.forEach(l -> c.getSource().sendFeedback(Component.literal("[" + l + "]")));
                            c.getSource().sendFeedback(Component.literal("Recent Money Messages:"));
                            payments(c.getSource().getClient()).recent.forEach(
                                    l -> c.getSource().sendFeedback(Component.literal("{" + l + "}")));
                            return 1;
                        }))));
    }

    private static History history(Minecraft mc) {
        if (history == null) history = new History(mc.getUser().getProfileId());
        return history;
    }

    private static void onMessage(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (onDonut(mc)) payments(mc).read(text);
        AuctionHost.chat(text);
    }

    /** A payment moves the graph straight away, without waiting for the sidebar. */
    static void paymentMoved(double amount) {
        balance.counted(amount);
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
            balance.forget();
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
        double missed = balance.seen(money);
        if (missed != 0) payments(mc).adjust(missed);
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

    /** A card that flips every 2 seconds between win streak and session profit. */
    static void drawCard(GuiGraphics g, Minecraft mc) {
        int w = baseWidth(mc), h = 54;
        float scale = Settings.scale / 100F;
        int shownW = cardWidth(mc);
        int left = cardLeft(g.guiWidth(), shownW);
        int top = cardTop(g.guiHeight(), cardHeight());

        long time = System.currentTimeMillis();
        boolean won = StreakCard.justWon();
        boolean streakSide = won || (time / 2000) % 2 == 0;
        long part = time % 2000;
        // squash to nothing just before the change, then grow back after it
        float flip = won ? 1F : Math.max(0.02F, Math.min(1F, Math.min(part, 2000 - part) / 150F));

        g.pose().pushMatrix();
        g.pose().translate(left + shownW / 2F, top);
        g.pose().scale(scale * flip, scale);
        g.pose().translate(-w / 2F, 0F);

        // a soft light behind the card that breathes: green while you're up, red while you're down
        int light = streakSide ? StreakCard.color() : (sessionProfit() < 0 ? Ui.RED : Ui.GREEN) & 0xFFFFFF;
        double breathe = 0.8 + 0.2 * Math.sin(time / 450.0);
        for (int i = 0; i < 5; i++) { // five plain rings: this is drawn every frame, so it must be cheap
            double fade = (5 - i) / 5.0;
            int alpha = (int) (130 * fade * fade * breathe);
            Ui.ring(g, -i * 2 - 2, -i * 2 - 2, w + i * 4 + 4, h + i * 4 + 4, 5 + i * 2, alpha << 24 | light);
        }
        Ui.round(g, 0, 0, w, h, 0xB0101214);
        Ui.outline(g, 0, 0, w, h, 0xC0000000 | light);
        for (int i = 0; i < (streakSide && StreakCard.plain() ? 0 : 15); i++) { // falling lines
            int rx = 3 + (i * 47 + 5) % (w - 6);
            int ry = (int) ((time / (5 + i % 4 * 2) + i * 29L) % (h + 8)) - 6;
            int from = Math.max(2, ry), to = Math.min(h - 2, ry + 5);
            if (to > from) g.fill(rx, from, rx + 1, to, 0x60FFFFFF);
        }
        if (streakSide) {
            StreakCard.draw(g, mc, w, sessionProfit());
        } else {
            double profit = sessionProfit();
            int profitColor = profit < 0 ? Ui.RED : Ui.GREEN;
            String streak = String.valueOf(Settings.streak);
            g.drawString(mc.font, "PROFIT THIS SESSION", 10, 7, 0xFFDDDDDD);
            g.pose().pushMatrix();
            g.pose().translate(10, 20);
            g.pose().scale(2F, 2F);
            g.drawString(mc.font, Ui.signed(profit), 0, 0, profitColor);
            g.pose().popMatrix();
            String label = "Win streak: ";
            g.drawString(mc.font, label, 10, 40, Ui.DIM);
            g.drawString(mc.font, streak, 10 + mc.font.width(label), 40,
                    streakSide ? profitColor : 0xFFFFD23F);
        }
        g.pose().popMatrix();
    }
}
