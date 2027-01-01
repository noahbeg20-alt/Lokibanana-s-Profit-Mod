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
    static Double sessionStart;
    static long sessionTime;

    static void resetSession() {
        sessionStart = current;
        sessionTime = System.currentTimeMillis();
    }

    static double sessionProfit() {
        return sessionStart == null ? 0 : current - sessionStart;
    }
    private static Double candidate;
    private static int stableTicks;
    private static boolean openGraph;

    @Override
    public void onInitializeClient() {
        Settings.load();
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.graph", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donutprofit", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) openGraph = true;
            if (openGraph) {
                openGraph = false;
                mc.setScreen(new MenuScreen(history(mc)));
            }
            track(mc);
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!overlay && onDonut(mc)) payments(mc).read(message.getString());
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("donutprofit", "hud"),
                (graphics, delta) -> drawHud(graphics));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("profit")
                        .executes(c -> { openGraph = true; return 1; })
                        .then(ClientCommandManager.literal("reset").executes(c -> {
                            resetSession();
                            c.getSource().sendFeedback(Component.literal("Session Profit Reset."));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("debug").executes(c -> {
                            List<String> lines = sidebar(c.getSource().getClient());
                            c.getSource().sendFeedback(Component.literal("Sidebar Lines: " + lines.size()));
                            lines.forEach(l -> c.getSource().sendFeedback(Component.literal("[" + l + "]")));
                            return 1;
                        }))));
    }

    private static History history(Minecraft mc) {
        if (history == null) history = new History(mc.getUser().getProfileId());
        return history;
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
        if (sessionStart == null) resetSession();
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

    private static void drawHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Settings.hud || mc.options.hideGui || !onDonut(mc)) return;
        History h = history(mc);
        boolean graph = Settings.hudGraph && !h.points.isEmpty();
        int w = 120, height = graph ? 62 : 34;
        int x = Settings.corner % 2 == 0 ? 4 : g.guiWidth() - w - 4;
        int y = Settings.corner < 2 ? 4 : g.guiHeight() - height - 4;
        double profit = sessionProfit();
        Ui.round(g, x, y, w, height, Ui.PANEL);
        g.drawString(mc.font, "Profit", x + 5, y + 4, Ui.DIM);
        g.drawString(mc.font, current == null ? "Waiting..." : Ui.signed(profit), x + 5, y + 14,
                profit < 0 ? Ui.RED : Ui.GREEN);
        if (current != null) g.drawString(mc.font, "Balance " + Money.format(current), x + 5, y + 24, Ui.TEXT);
        if (graph) Ui.graph(g, h.points, x + 5, y + 36, w - 10, 22);
    }
}
