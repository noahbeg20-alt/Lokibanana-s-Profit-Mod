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
import net.minecraft.client.gui.components.PlayerFaceRenderer;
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
    static long sessionTime = System.currentTimeMillis();

    static void resetSession() {
        sessionTime = System.currentTimeMillis();
    }

    static double sessionProfit() {
        return payments(Minecraft.getInstance()).since(sessionTime);
    }
    private static Double candidate;
    private static int stableTicks;
    private static boolean openGraph;

    @Override
    public void onInitializeClient() {
        Settings.load();
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donutprofit", "main"));
        KeyMapping plus = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.streak_add", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_EQUAL, category));
        KeyMapping minus = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.streak_reset", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_MINUS, category));
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.graph", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K,
                category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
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
            Giveaway.tick();
        });

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (!overlay) onMessage(message.getString());
            return true;
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) ->
                onMessage(message.getString()));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("donutprofit", "hud"),
                (graphics, delta) -> {
                    drawHud(graphics);
                    if (!Minecraft.getInstance().options.hideGui) {
                        Popups.drawOnScreen(graphics);
                        Giveaway.drawOnScreen(graphics);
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

    static int cardWidth(Minecraft mc) {
        return Math.round(Math.max(132, mc.font.width(mc.getUser().getName()) + 52) * Settings.scale / 100F);
    }

    static int cardHeight() {
        return Math.round(46 * Settings.scale / 100F);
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

    /** A card that flips every 5 seconds between profit and win streak. */
    static void drawCard(GuiGraphics g, Minecraft mc) {
        String name = mc.getUser().getName();
        int w = Math.max(132, mc.font.width(name) + 52), h = 46;
        float scale = Settings.scale / 100F;
        int shownW = cardWidth(mc);
        int left = cardLeft(g.guiWidth(), shownW);
        int top = cardTop(g.guiHeight(), cardHeight());

        long time = System.currentTimeMillis();
        boolean streakSide = (time / 5000) % 2 == 1;
        long part = time % 5000;
        // squash to nothing just before the change, then grow back after it
        float flip = Math.max(0.02F, Math.min(1F, Math.min(part, 5000 - part) / 200F));

        g.pose().pushMatrix();
        g.pose().translate(left + shownW / 2F, top);
        g.pose().scale(scale * flip, scale);
        g.pose().translate(-w / 2F, 0F);

        Ui.round(g, 0, 0, w, h, Ui.PANEL);
        for (int i = 0; i < 15; i++) { // rain
            int rx = 3 + (i * 47 + 5) % (w - 6);
            int ry = (int) ((time / (14 + i % 4 * 5) + i * 29L) % (h + 8)) - 6;
            int from = Math.max(2, ry), to = Math.min(h - 2, ry + 5);
            if (to > from) g.fill(rx, from, rx + 1, to, 0x70FFFFFF);
        }
        if (streakSide) {
            g.drawCenteredString(mc.font, "Win Streak:", w / 2, 11, Ui.TEXT);
            g.drawCenteredString(mc.font, String.valueOf(Settings.streak), w / 2, 26, Ui.GREEN);
        } else {
            PlayerFaceRenderer.draw(g, mc.player.getSkin(), 7, 7, 32);
            double profit = sessionProfit();
            g.drawString(mc.font, name, 46, 7, Ui.DIM);
            g.drawString(mc.font, Ui.signed(profit), 46, 19, profit < 0 ? Ui.RED : Ui.GREEN);
            g.drawString(mc.font, "Bal " + (current == null ? "..." : Money.format(current)), 46, 31, Ui.TEXT);
        }
        g.pose().popMatrix();
    }
}
