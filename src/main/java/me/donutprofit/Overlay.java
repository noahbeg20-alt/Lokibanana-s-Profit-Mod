package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Screen effects and the small extra HUDs. */
public final class Overlay {
    static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        if (Settings.tint >= 0) g.fill(0, 0, w, h, 0x28000000 | StylePages.TINT_COLORS[Settings.tint]);
        if (Settings.glow >= 0) {
            int rgb = StylePages.TINT_COLORS[Settings.glow];
            g.fillGradient(0, 0, w, h / 4, 0x90000000 | rgb, rgb);
            g.fillGradient(0, h - h / 4, w, h, rgb, 0x90000000 | rgb);
        }
        if (Settings.stars) {
            long time = System.currentTimeMillis();
            for (int i = 0; i < 40; i++) {
                int sx = (i * 131 + 17) % w;
                int sy = (int) ((time / (6 + i % 5) + i * 53L) % (h + 12)) - 12;
                g.fill(sx, sy, sx + 1, sy + 7, 0x70FFFFFF);
            }
        }
        if (Settings.bars) {
            g.fill(0, 0, w, h / 14, 0xFF000000);
            g.fill(0, h - h / 14, w, h, 0xFF000000);
        }
        clicks(mc);
        if (mc.screen instanceof HudScreen) return; // the editor draws its own
        for (int i = 0; i < NAMES.length; i++) hud(g, i);
    }

    static final String[] NAMES = {"FPS", "Coordinates", "Ping", "Clock", "Direction", "Speed", "CPS", "Keys",
            "Armour", "Totems", "Crystals", "Gapples", "Pearls", "Day", "Memory"};
    private static final java.util.ArrayDeque<Long> CLICKS = new java.util.ArrayDeque<>();
    private static boolean held;

    static boolean on(int which) {
        return switch (which) {
            case 0 -> Settings.fpsHud;
            case 1 -> Settings.coordsHud;
            case 2 -> Settings.pingHud;
            case 3 -> Settings.clockHud;
            default -> Settings.extraHud[which - 4];
        };
    }

    static void toggle(int which) {
        switch (which) {
            case 0 -> Settings.fpsHud = !Settings.fpsHud;
            case 1 -> Settings.coordsHud = !Settings.coordsHud;
            case 2 -> Settings.pingHud = !Settings.pingHud;
            case 3 -> Settings.clockHud = !Settings.clockHud;
            default -> Settings.extraHud[which - 4] = !Settings.extraHud[which - 4];
        }
    }

    /** Notes each press of the attack button, for clicks per second. */
    private static void clicks(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean down = mc.options.keyAttack.isDown();
        if (down && !held) CLICKS.add(now);
        held = down;
        while (!CLICKS.isEmpty() && now - CLICKS.peek() > 1000) CLICKS.poll();
    }

    private static int count(Minecraft mc, net.minecraft.world.item.Item item) {
        var bag = mc.player.getInventory();
        int total = 0;
        for (int i = 0; i < bag.getContainerSize(); i++) {
            if (bag.getItem(i).is(item)) total += bag.getItem(i).getCount();
        }
        return total;
    }

    private static String extra(Minecraft mc, int which) {
        var p = mc.player;
        return switch (which) {
            case 4 -> "Facing " + new String[]{"South", "West", "North", "East"}[
                    Math.floorMod(Math.round(p.getYRot() / 90F), 4)];
            case 5 -> String.format(java.util.Locale.ROOT, "%.1f blocks/s",
                    Math.hypot(p.getDeltaMovement().x, p.getDeltaMovement().z) * 20);
            case 6 -> CLICKS.size() + " CPS";
            case 7 -> (mc.options.keyUp.isDown() ? "W " : "- ") + (mc.options.keyLeft.isDown() ? "A " : "- ")
                    + (mc.options.keyDown.isDown() ? "S " : "- ") + (mc.options.keyRight.isDown() ? "D " : "- ")
                    + (mc.options.keyJump.isDown() ? "JUMP" : "----");
            case 8 -> {
                int worst = 100;
                for (var slot : new net.minecraft.world.entity.EquipmentSlot[]{
                        net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                        net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
                    var piece = p.getItemBySlot(slot);
                    if (piece.getMaxDamage() > 0) {
                        worst = Math.min(worst, 100 * (piece.getMaxDamage() - piece.getDamageValue()) / piece.getMaxDamage());
                    }
                }
                yield "Armour " + worst + "%";
            }
            case 9 -> "Totems " + count(mc, net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
            case 10 -> "Crystals " + count(mc, net.minecraft.world.item.Items.END_CRYSTAL);
            case 11 -> "Gapples " + count(mc, net.minecraft.world.item.Items.GOLDEN_APPLE);
            case 12 -> "Pearls " + count(mc, net.minecraft.world.item.Items.ENDER_PEARL);
            case 13 -> "Day " + (mc.level.getDayTime() / 24000 + 1);
            default -> "RAM " + (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1_048_576 + " MB";
        };
    }

    private static long pingMs = -1, asked;
    private static Object askedOn;

    /** The server answered a ping request that was stamped with the time it was sent. */
    public static void pong(long sentAt) {
        long took = System.currentTimeMillis() - sentAt;
        if (took >= 0 && took < 60_000) pingMs = took;
    }

    /** Servers often put a made-up number in the player list, so time our own round trip. */
    private static String ping(Minecraft mc) {
        var connection = mc.getConnection();
        long now = System.currentTimeMillis();
        if (connection != askedOn) {
            askedOn = connection;
            pingMs = -1;
            asked = 0;
        }
        if (now - asked > 2000) {
            asked = now;
            connection.send(new ServerboundPingRequestPacket(now));
        }
        if (pingMs >= 0) return pingMs + " MS";
        var info = connection.getPlayerInfo(mc.player.getUUID());
        return info != null && info.getLatency() > 0 ? info.getLatency() + " MS" : "-- MS";
    }

    /** What a small HUD says, or null when it is off. 0 FPS, 1 coordinates, 2 ping, 3 clock. */
    private static String text(int which) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        if (which == 0 && Settings.fpsHud) return mc.getFps() + " FPS";
        if (which == 1 && Settings.coordsHud) {
            var at = mc.player.blockPosition();
            return "XYZ: " + at.getX() + " " + at.getY() + " " + at.getZ();
        }
        if (which == 2 && Settings.pingHud && mc.getConnection() != null) {
            return ping(mc);
        }
        if (which == 3 && Settings.clockHud) {
            return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        }
        if (which >= 4 && on(which) && mc.level != null) return extra(mc, which);
        return null;
    }

    /** FPS and ping are drawn small and tight; the other two stay full size. */
    private static float size(int which) {
        return which == 0 || which == 2 ? 0.75F : 1F;
    }

    /** Left, top, width and height of a small HUD, or null when it is off. */
    static int[] box(int which, int screenWidth, int screenHeight) {
        String text = text(which);
        if (text == null) return null;
        float s = size(which);
        int w = Math.round((Minecraft.getInstance().font.width(text) + (s < 1 ? 6 : 10)) * s);
        int h = Math.round((s < 1 ? 12 : 13) * s);
        return new int[]{Math.round(Settings.smallX[which] * (screenWidth - w)),
                Math.round(Settings.smallY[which] * (screenHeight - h)), w, h};
    }

    static void hud(GuiGraphics g, int which) {
        int[] b = box(which, g.guiWidth(), g.guiHeight());
        if (b == null) return;
        var font = Minecraft.getInstance().font;
        String text = text(which);
        if (size(which) == 1F) {
            Ui.round(g, b[0], b[1], b[2], b[3], Ui.PANEL);
            g.drawString(font, text, b[0] + 5, b[1] + 3, Ui.TEXT);
            return;
        }
        // bright number, grey unit; the ping number goes green, yellow or red
        int split = text.indexOf(' ');
        String number = text.substring(0, split);
        int color = Ui.TEXT;
        if (which == 2 && !number.equals("--")) {
            int ms = Integer.parseInt(number);
            color = ms < 80 ? 0xFF55FF55 : ms < 150 ? 0xFFFFE055 : 0xFFFF5555;
        }
        Ui.round(g, b[0], b[1], b[2], b[3], 0x60000000);
        g.pose().pushMatrix();
        g.pose().translate(b[0], b[1]);
        g.pose().scale(size(which), size(which));
        g.drawString(font, number, 3, 2, color);
        g.drawString(font, text.substring(split), 3 + font.width(number), 2, 0xFFAAAAAA);
        g.pose().popMatrix();
    }
}
