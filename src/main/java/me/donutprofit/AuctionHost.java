package me.donutprofit;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3x2f;
import net.minecraft.client.renderer.RenderPipelines;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Runs the live auction you host: what's being sold, the bids coming in, the box on screen and the history. */
final class AuctionHost {
    static final AuctionCore core = new AuctionCore();
    static final String[] BOXES = {"Classic", "Card", "News Bar", "Ring", "Podium", "Price Tag", "Scoreboard",
            "Live", "Slots", "Scroll"};
    // width and height of each shape
    private static final int[][] SIZES = {{176, 58}, {100, 140}, {260, 34}, {196, 60}, {130, 112}, {178, 60},
            {200, 72}, {164, 94}, {156, 104}, {170, 100}};

    static int[] boxShape() {
        return SIZES[boxStyle];
    }
    static final String[] MOTIONS = {"Spin", "Swing", "Bounce", "Pulse", "Still"};
    static final String[] SPEEDS = {"Slow", "Normal", "Fast"};
    static final String[] AURAS = {"None", "Glow", "Sparkle", "Orbit", "Rays"};
    static final String[] CONFETTI = {"Confetti", "Money", "Stars", "Fireworks"};
    static final String[] AMOUNTS = {"A little", "Lots", "Insane"};
    static final String[] SOUND_NAMES = {"Start", "New bid", "Last 5 seconds", "Sold"};
    // colour 0 means "the style's own"
    static final int[] COLORS = {0, 0xFFFFFFFF, 0xFFFFD23F, 0xFF3CE8FF, 0xFF6CFF5A, 0xFFFF5AB4, 0xFFFF4040,
            0xFFB06CFF, 0xFF4A7CFF, 0xFFFF9A2E};

    static int accent, auraColor = 2, flashColor = 1, boxSolid = 80;
    static int motion, speed = 1, aura = 1, confettiStyle, confettiAmount = 1;
    static boolean showNext = true, nameTag = true, edgeGlow = true, soldStamp = true;
    static String boxTitle = "";
    static final int[] picks = {3, 0, 5, 16}; // places in Sounds.ALL: bell, xp orb, bit, challenge
    static long demoAt; // when "show me the effects" was pressed

    /** One finished auction. others: what losing payers sent, to give back. */
    record Sale(long time, String item, String name, int amount, String winner, double price, String others) {}

    static final List<Sale> history = new ArrayList<>();

    // what's being sold
    static String item = "";
    private static ItemStack held = ItemStack.EMPTY; // keeps a renamed or enchanted item as it is
    static int amount = 1, seconds = 60;
    static double minimum = 100_000;

    // rules
    static boolean fromChat = true, fromPay = true, fromStream = false, test = false;
    static final List<String> favs = new ArrayList<>(); // items kept on the top row

    static void favourite(String id) {
        load();
        if (id.isEmpty()) return;
        if (!favs.remove(id)) favs.add(id);
        while (favs.size() > 12) favs.remove(0); // one row's worth
        save();
    }
    static String word = "bid";
    static double increment = 0;
    static int antiSnipe = 10;

    // looks and sounds
    static boolean box = true, bigItem = true, spin = true, confetti = true, flash = true, pulse = true;
    static boolean endSound = true, bidSound = true, tickSound = true, startSound = true;
    static int boxStyle = 0, boxSize = 100, itemSize = 100;
    static float boxX = 0.5F, boxY = 0.02F, itemX = 0.5F, itemY = 0.24F;
    static final List<String> presets = new ArrayList<>(); // id,amount,seconds,minimum

    private static long bidAt, endedAt, nextTest;
    private static int lastTick = -1;
    private static String soldTo = "", soldItem = "";
    private static double soldFor;
    private static ItemStack soldStack = ItemStack.EMPTY;
    private static boolean loaded;

    // ---------------------------------------------------------------- the item

    static ItemStack stack() {
        if (!held.isEmpty()) return held;
        Identifier id = item.isEmpty() ? null : Identifier.tryParse(item);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return ItemStack.EMPTY;
        return new ItemStack(BuiltInRegistries.ITEM.getValue(id));
    }

    static String itemName() {
        ItemStack s = stack();
        return s.isEmpty() ? "" : s.getHoverName().getString();
    }

    static void pick(String id) {
        item = id;
        held = ItemStack.EMPTY;
        save();
    }

    static void pickHeld() {
        var player = Minecraft.getInstance().player;
        if (player == null || player.getMainHandItem().isEmpty()) return;
        held = player.getMainHandItem().copy();
        item = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        amount = held.getCount();
        save();
    }

    static void clear() {
        if (core.live) return;
        item = "";
        held = ItemStack.EMPTY;
        endedAt = 0;
        save();
    }

    // ---------------------------------------------------------------- running it

    static boolean start() {
        if (core.live || stack().isEmpty()) return false;
        core.start(System.currentTimeMillis(), seconds, minimum, increment, antiSnipe);
        endedAt = 0;
        bidAt = 0;
        lastTick = -1;
        noteAt = 0;
        nextTest = System.currentTimeMillis() + 2000;
        if (startSound) play(0, 1F);
        return true;
    }

    private static String others() {
        StringBuilder out = new StringBuilder();
        core.paid.forEach((name, sent) -> {
            if (!core.live || !name.equals(core.leader)) out.append(name).append(':').append(sent).append(' ');
        });
        return out.toString().trim();
    }

    /** The auction is over: remember it, show the winner and play the challenge sound. */
    static void end() {
        if (!core.live) return;
        String losers = others(); // everyone who paid, apart from the winner
        core.live = false;
        noteAt = 0;
        payBack(losers);
        endedAt = System.currentTimeMillis();
        soldTo = core.leader;
        soldFor = core.top;
        soldStack = stack().copy();
        soldItem = amount + "x " + itemName();
        if (!test) {
            history.add(0, new Sale(endedAt, item, itemName(), amount, soldTo, soldFor, losers));
            while (history.size() > 200) history.remove(history.size() - 1);
            save();
        }
        if (endSound) play(3, 1F);
    }

    /** Called off: no winner, and anyone who paid is listed to be given their money back. */
    static void cancel() {
        if (!core.live) return;
        core.live = false; // so others() lists everyone who paid
        String everyone = others();
        noteAt = 0;
        payBack(everyone);
        if (!test && !everyone.isEmpty()) {
            history.add(0, new Sale(System.currentTimeMillis(), item, itemName(), amount, "", 0, everyone));
            save();
        }
        core.leader = "";
    }

    static void tick() {
        load();
        if (!core.live) return;
        long now = System.currentTimeMillis();
        if (test && now >= nextTest && core.left(now) > 1500) {
            nextTest = now + 2500 + (long) (Math.random() * 4000);
            String[] names = {"Steve", "Alex", "Bananaman123", "xXSniperXx", "DonutKing"};
            accepted(core.bid(now, names[(int) (Math.random() * names.length)],
                    Math.round(core.next() * (1 + Math.random() * 0.25))));
        }
        int left = (int) Math.ceil(core.left(now) / 1000.0);
        if (tickSound && left <= 5 && left > 0 && left != lastTick) {
            lastTick = left;
            play(2, 1.2F + (5 - left) * 0.15F);
        }
        if (core.left(now) <= 0) end();
    }

    private static void accepted(boolean yes) {
        if (!yes) return;
        bidAt = System.currentTimeMillis();
        lastTick = -1;
        if (bidSound) play(1, 1F);
    }

    /** Every chat line on the server. */
    static void chat(String line) {
        if (!core.live || !fromChat || test) return;
        String[] bid = AuctionCore.chatBid(line, word);
        if (bid == null || bid[0].equalsIgnoreCase(Minecraft.getInstance().getUser().getName())) return;
        accepted(core.bid(System.currentTimeMillis(), bid[0], Double.parseDouble(bid[1])));
    }

    // a payment too small to take the lead still shows on the box for a few seconds
    private static String note = "";
    private static long noteAt;

    /** Someone paid you: the box changes straight away. */
    static void paid(String name, double sent) {
        load();
        if (!core.live || !fromPay || test) return;
        long now = System.currentTimeMillis();
        boolean leads = core.payment(now, name, sent);
        accepted(leads);
        if (leads) {
            noteAt = 0;
        } else if (core.left(now) > 0) {
            note = name + " paid " + Money.format(sent) + ", needs " + Money.format(core.next());
            noteAt = now;
            bidAt = now;
            if (bidSound) play(1, 0.8F);
        }
    }

    /** Payment bids that didn't win have to be given back: say who and how much, to you only. */
    private static void payBack(String others) {
        var player = Minecraft.getInstance().player;
        if (test || others.isEmpty() || player == null) return;
        StringBuilder list = new StringBuilder();
        for (String one : others.split(" ")) {
            String[] part = one.split(":");
            list.append(list.length() == 0 ? "" : ", ").append(part[0]).append(' ')
                    .append(Money.format(Double.parseDouble(part[1])));
        }
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "§6Auction: pay these back: §f" + list), false);
    }

    /** A message in the livestream chat. */
    static void stream(String user, String text) {
        if (!core.live || !fromStream || test) return;
        Double v = AuctionCore.said(text, word);
        if (v != null) accepted(core.bid(System.currentTimeMillis(), user, v));
    }

    static String announcement() {
        if (!core.live) {
            String what = stack().isEmpty() ? "an item" : amount + "x " + itemName();
            return "AUCTION: " + what + "! Starting at " + Money.format(minimum) + ". " + how();
        }
        String top = core.bids == 0 ? "Starting at " + Money.format(core.minimum)
                : "Top bid " + Money.format(core.top) + " by " + core.leader;
        return "AUCTION: " + amount + "x " + itemName() + "! " + top + ". " + core.left(System.currentTimeMillis()) / 1000
                + "s left. " + how();
    }

    private static String how() {
        if (fromPay && !fromChat) return "/pay " + Minecraft.getInstance().getUser().getName() + " to bid.";
        String pay = fromPay ? "/pay " + Minecraft.getInstance().getUser().getName() + " or type: " : "Type: ";
        String type = pay + (word.isBlank() ? "" : word.trim() + " ");
        // with no set raise any higher amount will do, and a rounded example could be too low
        if (core.live && core.bids > 0 && increment <= 0) return type + "more than " + Money.format(core.top) + ".";
        return type + Money.format(core.live ? core.next() : minimum).replace("$", "").toLowerCase(Locale.ROOT);
    }

    static int sold() {
        int n = 0;
        for (Sale s : history) if (!s.winner.isEmpty()) n++;
        return n;
    }

    /** Plays the sound chosen for one moment of the auction. */
    static void play(int which, float pitch) {
        sound(Sounds.ALL[picks[which]][1], pitch);
    }

    static void sound(String name, float pitch) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(name));
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(event, pitch, Settings.volume / 100F));
    }

    // ---------------------------------------------------------------- on screen

    static boolean showing() {
        return core.live || endedAt > 0 && System.currentTimeMillis() - endedAt < 8000;
    }

    static int[] box(int screenWidth, int screenHeight) {
        int w = Math.round(SIZES[boxStyle][0] * boxSize / 100F), h = Math.round(SIZES[boxStyle][1] * boxSize / 100F);
        return new int[]{Math.round(boxX * (screenWidth - w)), Math.round(boxY * (screenHeight - h)), w, h};
    }

    static int[] itemBox(int screenWidth, int screenHeight) {
        int s = Math.round(56 * itemSize / 100F);
        return new int[]{Math.round(itemX * (screenWidth - s)), Math.round(itemY * (screenHeight - s)), s, s};
    }

    static void hud(GuiGraphics g, boolean sample) {
        load();
        if (!sample && !showing()) return;
        long now = System.currentTimeMillis();
        boolean over = !core.live && endedAt > 0;
        ItemStack stack = over ? soldStack : stack();
        if (sample && stack.isEmpty()) stack = sampleStack();
        if (box) {
            int[] b = box(g.guiWidth(), g.guiHeight());
            drawBox(g, stack, now, over, sample, b[0], b[1], boxSize / 100F);
        }
        if (bigItem) {
            int[] b = itemBox(g.guiWidth(), g.guiHeight());
            drawItem(g, stack, now, b[0] + b[2] / 2F, b[1] + b[3] / 2F, b[2], over ? soldItem : itemName());
        }
        if (edgeGlow && !over && now - bidAt < 600) edges(g, (int) (110 * (1 - (now - bidAt) / 600.0)));
        if (over && !soldTo.isEmpty()) {
            if (confetti) celebrate(g, now - endedAt);
            if (soldStamp) stamp(g, now - endedAt);
        }
    }

    static ItemStack sampleStack() {
        ItemStack s = stack();
        return s.isEmpty() ? new ItemStack(BuiltInRegistries.ITEM.getValue(
                Identifier.withDefaultNamespace("diamond_block"))) : s;
    }

    /** A made-up run of the effects, for the Effects page. */
    static void demo(GuiGraphics g) {
        long age = System.currentTimeMillis() - demoAt;
        if (age > 4000) return;
        if (edgeGlow && age < 600) edges(g, (int) (110 * (1 - age / 600.0)));
        if (confetti) celebrate(g, age);
        if (soldStamp) stamp(g, age);
    }

    private static int flashNow() {
        return COLORS[flashColor] == 0 ? 0xFFFFFFFF : COLORS[flashColor];
    }

    private static void edges(GuiGraphics g, int alpha) {
        int w = g.guiWidth(), h = g.guiHeight(), rgb = flashNow() & 0xFFFFFF, c = Math.max(0, alpha) << 24 | rgb;
        g.fillGradient(0, 0, w, h / 6, c, rgb);
        g.fillGradient(0, h - h / 6, w, h, rgb, c);
        for (int i = 0; i < 16; i++) {
            int side = (alpha * (16 - i) / 16) << 24 | rgb;
            g.fill(i * 2, 0, i * 2 + 2, h, side);
            g.fill(w - i * 2 - 2, 0, w - i * 2, h, side);
        }
    }

    /** A big SOLD that slams down in the middle. */
    private static void stamp(GuiGraphics g, long age) {
        if (age > 2600) return;
        Font font = Minecraft.getInstance().font;
        float scale = age < 220 ? 9F - age / 220F * 5F : 4F;
        g.pose().pushMatrix();
        g.pose().translate(g.guiWidth() / 2F, g.guiHeight() * 0.42F);
        g.pose().rotate(-0.16F);
        g.pose().scale(scale, scale);
        Ui.round(g, -24, -8, 48, 16, 0xC0200000);
        Ui.outline(g, -24, -8, 48, 16, 0xFFFF4040);
        g.drawCenteredString(font, "SOLD!", 0, -4, 0xFFFFE040);
        g.pose().popMatrix();
    }

    /** What every shape of box has to show. */
    private record Info(ItemStack stack, String name, String price, String who, String time, String next,
                        double part, boolean over, int accent, long now) {}

    static void drawBox(GuiGraphics g, ItemStack stack, long now, boolean over, boolean sample, int bx, int by,
                        float scale) {
        long left = core.live ? core.left(now) : 0;
        String title = boxTitle.isBlank() ? "Auction box" : boxTitle;
        String name = over ? soldItem : core.live ? amount + "x " + itemName() : title;
        if (core.live && !boxTitle.isBlank()) name = boxTitle + ": " + name;
        String price, who, time, next = "";
        double part = 1;
        if (over) {
            price = soldTo.isEmpty() ? "No bids" : Money.format(soldFor);
            who = soldTo.isEmpty() ? "Nobody bid" : soldTo + " won!";
            time = "SOLD";
        } else if (core.live) {
            price = Money.format(core.bids == 0 ? core.minimum : core.top);
            who = core.bids == 0 ? "Starting price" : core.leader + " is winning";
            time = left / 60000 + ":" + String.format("%02d", left / 1000 % 60);
            next = core.bids > 0 && core.increment <= 0 ? "Next: over " + Money.format(core.top)
                    : "Next bid " + Money.format(core.next());
            part = Math.min(1, left / (double) Math.max(1, core.length));
            if (now - noteAt < 5000) who = note;
        } else {
            price = "$2.5M";
            who = "Top bidder here";
            time = "0:42";
            next = "Next bid $2.6M";
            part = 1 - now % 6000 / 6000.0;
        }
        if (!showNext) next = "";
        int own = switch (boxStyle) {
            case 1 -> 0xFFE8B83C;
            case 2 -> 0xFFE02838;
            case 3 -> 0xFFFF5A5A;
            case 4 -> 0xFF6AD8FF;
            case 5 -> 0xFFFFD23F;
            case 6 -> 0xFFFF9A2E;
            case 7 -> 0xFFFF3B55;
            case 8 -> 0xFFFF4FD8;
            case 9 -> 0xFF8A2A14;
            default -> Ui.PURPLE;
        };
        if (accent != 0) own = COLORS[accent];
        if (flash && now - bidAt < 300) own = flashNow();
        if (pulse && core.live && left < 10_000 && now / 250 % 2 == 0) own = boxStyle == 3 ? 0xFFFFFFFF : 0xFFFF2020;
        Info i = new Info(stack, name, price, who, time, next, part, over, own, now);
        Font font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate(bx, by);
        g.pose().scale(scale, scale);
        switch (boxStyle) {
            case 1 -> tradingCard(g, font, i);
            case 2 -> newsBar(g, font, i);
            case 3 -> ring(g, font, i);
            case 4 -> podium(g, font, i);
            case 5 -> priceTag(g, font, i);
            case 6 -> scoreboard(g, font, i);
            case 7 -> liveStream(g, font, i);
            case 8 -> slots(g, font, i);
            case 9 -> scroll(g, font, i);
            default -> classic(g, font, i);
        }
        g.pose().popMatrix();
    }

    private static int see(int rgb) {
        return (boxSolid * 255 / 100) << 24 | rgb;
    }

    private static void icon(GuiGraphics g, ItemStack stack, float cx, float cy, float size) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(size / 16F, size / 16F);
        g.renderItem(stack, -8, -8);
        g.pose().popMatrix();
    }

    private static void mid(GuiGraphics g, Font font, String text, float cx, float y, float scale, int room,
                            int color) {
        float fit = Math.min(scale, room / (float) Math.max(1, font.width(text)));
        big(g, font, text, cx - font.width(text) * fit / 2F, y, fit, room, color);
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, Info i) {
        g.fill(x, y, x + w, y + h, 0x60FFFFFF);
        g.fill(x, y, x + (int) (w * i.part()), y + h, i.accent());
    }

    private static void classic(GuiGraphics g, Font font, Info i) {
        Ui.round(g, 0, 0, 176, 58, see(0x101012));
        Ui.outline(g, 0, 0, 176, 58, i.accent());
        g.renderItem(i.stack(), 7, 7);
        g.drawString(font, font.plainSubstrByWidth(i.name(), 112), 28, 6, Ui.TEXT);
        g.drawString(font, i.time(), 170 - font.width(i.time()), 6, Ui.TEXT);
        g.drawString(font, i.price(), 28, 18, Ui.GREEN);
        g.drawString(font, font.plainSubstrByWidth(i.who(), 140), 28, 30, Ui.DIM);
        g.drawString(font, i.next(), 7, 42, Ui.DIM);
        bar(g, 7, 53, 162, 2, i);
    }

    /** A tall collectable card: gold frame, the item in a picture window, price plate underneath. */
    private static void tradingCard(GuiGraphics g, Font font, Info i) {
        Ui.round(g, 0, 0, 100, 140, i.accent());
        Ui.round(g, 4, 4, 92, 132, see(0x1A1420));
        mid(g, font, i.name(), 50, 9, 1F, 84, 0xFFFFFFFF);
        g.fill(9, 21, 91, 79, i.accent());
        g.fillGradient(10, 22, 90, 78, 0xFF3A2C66, 0xFF0C0A18);
        for (int k = 0; k < 14; k++) { // holo glints
            int gx = 13 + k * 29 % 74, gy = 25 + (int) ((k * 17 + i.now() / 60) % 50);
            g.fill(gx, gy, gx + 1, gy + 1, 0xB0FFFFFF);
        }
        icon(g, i.stack(), 50, 50, 40);
        Ui.round(g, 22, 73, 56, 13, 0xFF000000);
        mid(g, font, i.time(), 50, 76, 1F, 50, i.accent());
        mid(g, font, i.price(), 50, 92, 1.8F, 84, 0xFF55FF77);
        mid(g, font, i.who(), 50, 111, 1F, 84, 0xFFFFD23F);
        mid(g, font, i.next(), 50, 123, 0.8F, 84, 0xFFB8BCC8);
        bar(g, 9, 131, 82, 2, i);
    }

    /** A wide, thin strip like the bottom of a TV news channel. */
    private static void newsBar(GuiGraphics g, Font font, Info i) {
        g.fill(0, 0, 260, 34, see(0xF2F2F4));
        g.fill(0, 0, 54, 34, i.accent());
        for (int k = 0; k < 10; k++) g.fill(54 + k, k * 3, 55 + k, 34, i.accent()); // slanted end
        mid(g, font, i.over() ? "SOLD" : "AUCTION", 27, 7, 1.1F, 48, 0xFFFFFFFF);
        mid(g, font, i.time(), 27, 20, 1F, 48, 0xFFFFFFFF);
        icon(g, i.stack(), 76, 17, 22);
        g.drawString(font, font.plainSubstrByWidth(i.name(), 98), 92, 5, 0xFF101014, false);
        g.drawString(font, font.plainSubstrByWidth(i.who(), 98), 92, 19, 0xFF585C68, false);
        g.fill(194, 0, 260, 34, see(0x101018));
        mid(g, font, i.price(), 227, 5, 1.6F, 60, 0xFF55FF77);
        mid(g, font, i.next(), 227, 23, 0.7F, 60, 0xFFB8BCC8);
        g.fill(0, 34, (int) (260 * i.part()), 36, i.accent());
    }

    private static void ring(GuiGraphics g, Font font, Info i) {
        Ui.round(g, 0, 0, 196, 60, 30, see(0x0E0E10));
        g.pose().pushMatrix();
        g.pose().translate(30, 30);
        g.pose().scale(0.25F, 0.25F); // quarter units, so the ring's edge stays smooth
        int steps = (int) Math.ceil(150 * i.part());
        for (int k = 0; k <= steps; k++) {
            double a = -Math.PI / 2 + Math.PI * 2 * i.part() * k / Math.max(1, steps);
            int px = (int) Math.round(Math.cos(a) * 86), py = (int) Math.round(Math.sin(a) * 86);
            g.fill(px - 8, py - 4, px + 8, py + 4, i.accent());
            g.fill(px - 4, py - 8, px + 4, py + 8, i.accent());
        }
        g.pose().popMatrix();
        g.renderItem(i.stack(), 22, 22);
        g.drawString(font, font.plainSubstrByWidth(i.name(), 124), 62, 8, Ui.DIM);
        big(g, font, i.price(), 62, 20, 2F, 90, Ui.TEXT);
        g.drawString(font, font.plainSubstrByWidth(i.who(), 124), 62, 42, 0xFFFFD23F);
        mid(g, font, i.time(), 172, 24, 1.4F, 34, i.accent());
    }

    /** No box at all: the item on a lit plinth under a spotlight, with a brass plate. */
    private static void podium(GuiGraphics g, Font font, Info i) {
        int rgb = i.accent() & 0xFFFFFF;
        for (int y = 0; y < 60; y += 2) { // the spotlight, widening downwards
            int half = 8 + y * 34 / 60;
            g.fill(65 - half, y, 65 + half, y + 2, (46 - y / 2) << 24 | rgb);
        }
        icon(g, i.stack(), 65, 36 + (float) Math.sin(i.now() / 400.0) * 3, 34);
        Ui.round(g, 30, 58, 70, 8, 4, 0xFFE8EAF0);
        g.fill(36, 64, 94, 72, see(0x9098A8));
        g.fill(36, 64, 94, 66, i.accent());
        Ui.round(g, 4, 72, 122, 34, see(0x14141C));
        Ui.outline(g, 4, 72, 122, 34, i.accent());
        mid(g, font, i.price(), 65, 77, 1.7F, 112, 0xFFFFE890);
        mid(g, font, i.who(), 65, 94, 0.9F, 112, 0xFFFFFFFF);
        mid(g, font, i.time() + "  " + i.name(), 65, 108, 0.9F, 128, 0xFFFFFFFF);
    }

    /** A shop's price tag on a string. */
    private static void priceTag(GuiGraphics g, Font font, Info i) {
        for (int y = 0; y < 60; y += 2) { // the pointed end
            int in = Math.abs(30 - y - 1) * 30 / 30;
            g.fill(in, y, 34, y + 2, i.accent());
        }
        g.fill(34, 0, 178, 60, i.accent());
        g.fill(34, 4, 174, 56, see(0xFFF6DC));
        Ui.round(g, 14, 24, 12, 12, 6, 0xFF2A2A30);
        for (int k = 0; k < 10; k++) g.fill(18 - k * 2, 29 - k, 20 - k * 2, 31 - k, 0xFFB89060); // the string
        icon(g, i.stack(), 50, 22, 24);
        mid(g, font, i.time(), 50, 41, 1F, 28, 0xFFC02020);
        g.drawString(font, font.plainSubstrByWidth(i.name(), 102), 68, 8, 0xFF5A4630, false);
        big(g, font, i.price(), 68, 20, 2.1F, 102, 0xFF181008);
        g.drawString(font, font.plainSubstrByWidth(i.who(), 102), 68, 40, 0xFF9A3A10, false);
        g.fill(38, 52, 38 + (int) (132 * i.part()), 54, i.accent());
    }

    /** A sports scoreboard: black panels and glowing digits. */
    private static void scoreboard(GuiGraphics g, Font font, Info i) {
        g.fill(0, 0, 200, 72, 0xFF50545E);
        g.fill(3, 3, 197, 69, see(0x08080A));
        g.fill(5, 5, 195, 18, 0xFF22242C);
        icon(g, i.stack(), 13, 11, 11);
        mid(g, font, i.name(), 105, 8, 1F, 166, 0xFFFFFFFF);
        g.fill(6, 22, 70, 55, 0xFF141418);
        g.fill(74, 22, 194, 55, 0xFF141418);
        mid(g, font, "TIME", 38, 24, 0.7F, 60, 0xFF808490);
        mid(g, font, "TOP BID", 134, 24, 0.7F, 110, 0xFF808490);
        mid(g, font, i.time(), 38, 34, 2.2F, 60, i.accent());
        mid(g, font, i.price(), 134, 34, 2.2F, 114, 0xFF55FF77);
        for (int y = 32; y < 54; y += 2) g.fill(6, y, 194, y + 1, 0x50000000); // lamp rows
        mid(g, font, i.who(), 100, 58, 1F, 184, 0xFFFFD23F);
        for (int k = 0; k < 2; k++) {
            g.fill(k * 197, 24, k * 197 + 3, 30, i.now() / 300 % 2 == k ? 0xFFFF3030 : 0xFF501010);
        }
    }

    /** Like a livestream: a LIVE badge, the item on screen and messages stacked like chat. */
    private static void liveStream(GuiGraphics g, Font font, Info i) {
        g.fillGradient(0, 0, 164, 50, see(0x281438), see(0x0C1830));
        icon(g, i.stack(), 82, 28, 34);
        Ui.round(g, 4, 4, 38, 13, i.accent());
        if (i.now() / 600 % 2 == 0 && !i.over()) Ui.round(g, 8, 8, 5, 5, 3, 0xFFFFFFFF);
        g.drawString(font, i.over() ? "END" : "LIVE", 16, 7, 0xFFFFFFFF);
        Ui.round(g, 160 - font.width(i.time()) - 8, 4, font.width(i.time()) + 8, 13, 0xC0000000);
        g.drawString(font, i.time(), 156 - font.width(i.time()), 7, 0xFFFFFFFF);
        bar(g, 0, 50, 164, 2, i);
        String[] lines = {i.name(), i.who(), i.price()};
        int[] colours = {0xFFFFFFFF, 0xFFFFD23F, 0xFF55FF77};
        for (int k = 0; k < 3; k++) {
            int y = 54 + k * 13, wide = Math.min(156, font.width(lines[k]) + 20);
            Ui.round(g, 2, y, wide, 12, 6, see(0x18181E));
            Ui.round(g, 5, y + 3, 6, 6, 3, colours[k]);
            g.drawString(font, font.plainSubstrByWidth(lines[k], 138), 15, y + 2, colours[k]);
        }
    }

    /** A fruit machine: lights on top, the item in three windows, a lever on the side. */
    private static void slots(GuiGraphics g, Font font, Info i) {
        Ui.round(g, 0, 8, 142, 96, i.accent());
        Ui.round(g, 22, 0, 98, 20, 10, i.accent());
        mid(g, font, i.over() ? "WINNER" : "JACKPOT", 71, 6, 1.2F, 90, 0xFFFFFFFF);
        for (int k = 0; k < 9; k++) {
            int x = 10 + k * 15;
            g.fill(x, 20, x + 3, 23, (k + i.now() / 200) % 2 == 0 ? 0xFFFFF0A0 : 0xFF705020);
        }
        for (int k = 0; k < 3; k++) {
            int x = 9 + k * 42;
            g.fillGradient(x, 26, x + 40, 58, 0xFFFFFFFF, 0xFFB8BCC8);
            float roll = i.over() ? 0 : Math.max(0, 1 - (i.now() - bidAt - k * 180) / 500F); // spins on a new bid
            icon(g, i.stack(), x + 20, 42 + (roll > 0 && roll <= 1 ? (i.now() / 3 % 24) - 12 : 0), 24);
        }
        Ui.round(g, 9, 62, 124, 22, see(0x100810));
        mid(g, font, i.price(), 71, 66, 1.8F, 116, 0xFF55FF77);
        mid(g, font, i.time() + "  " + i.who(), 71, 88, 0.9F, 128, 0xFFFFFFFF);
        mid(g, font, i.name(), 71, 97, 0.7F, 128, 0xFFFFF0C0);
        g.fill(146, 34, 150, 70, 0xFFB8BCC8);
        int pull = i.now() - bidAt < 400 ? 18 : 0;
        Ui.round(g, 143, 26 + pull, 11, 11, 6, 0xFFFF3030);
        g.fill(142, 66, 152, 76, 0xFF606470);
    }

    /** An old parchment scroll with rollers, and a wax seal for the time. */
    private static void scroll(GuiGraphics g, Font font, Info i) {
        g.fill(10, 8, 160, 92, see(0xE8D2A0));
        for (int k = 0; k < 40; k++) g.fill(14 + k * 53 % 140, 12 + k * 31 % 76, 16 + k * 53 % 140, 13 + k * 31 % 76,
                0x30805020);
        for (int y = 2; y <= 88; y += 86) {
            Ui.round(g, 2, y, 166, 11, 5, 0xFFC8A868);
            g.fill(6, y + 2, 164, y + 4, 0x70FFFFFF);
            Ui.round(g, 0, y + 1, 9, 9, 4, 0xFF6A3A1A);
            Ui.round(g, 161, y + 1, 9, 9, 4, 0xFF6A3A1A);
        }
        mid(g, font, "~ " + i.name() + " ~", 85, 18, 1F, 140, 0xFF4A2A10);
        icon(g, i.stack(), 36, 44, 26);
        big(g, font, i.price(), 58, 36, 2F, 96, 0xFF281404);
        g.drawString(font, font.plainSubstrByWidth(i.who(), 96), 58, 56, i.accent(), false);
        g.drawString(font, i.next(), 20, 72, 0xFF6A4A20, false);
        Ui.round(g, 126, 66, 28, 28, 14, i.accent());
        mid(g, font, i.time(), 140, 76, 0.9F, 24, 0xFFFFF0D0);
    }

    /** Large text, shrunk if it would be wider than the room it has. */
    private static void big(GuiGraphics g, Font font, String text, float x, float y, float scale, int room, int color) {
        float fit = Math.min(scale, room / (float) Math.max(1, font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(fit, fit);
        g.drawString(font, text, 0, 0, color);
        g.pose().popMatrix();
    }

    /** The item itself, large, moving the way it was asked to, with its aura round it and its name under. */
    static void drawItem(GuiGraphics g, ItemStack stack, long now, float mid, float middle, float across,
                         String label) {
        if (stack.isEmpty()) return;
        double pace = new double[]{0.5, 1, 2.2}[speed];
        double t = now % 3_600_000 * pace;
        float high = middle + (float) Math.sin(t / 450.0) * across / 14, grow = 1;
        double turn = 0.65;
        if (motion == 0) turn = t / 900.0 % (Math.PI * 2);
        if (motion == 1) turn = Math.sin(t / 500.0) * 0.9 + 0.2;
        if (motion == 2) high = middle - (float) Math.abs(Math.sin(t / 260.0)) * across / 3;
        if (motion == 3) grow = 1 + (float) Math.sin(t / 220.0) * 0.14F;
        if (motion == 4) high = middle;
        aura(g, mid, high, across, t, true);
        Model model = MODELS.computeIfAbsent(BuiltInRegistries.ITEM.getKey(stack.getItem()), AuctionHost::load);
        if (model.sides() != null) {
            solid(g, model, mid, high, across / 16F * grow, turn);
        } else {
            // chests, heads and the like have no plain picture to build from, so they stay as the icon
            float size = across / 16F * 0.85F * grow;
            float flat = motion == 0 || motion == 1 ? (float) Math.cos(turn) : 1;
            if (Math.abs(flat) < 0.08F) flat = flat < 0 ? -0.08F : 0.08F;
            g.pose().pushMatrix();
            g.pose().translate(mid, high);
            g.pose().scale(size * Math.abs(flat), size);
            g.renderItem(stack, -8, -8);
            g.pose().popMatrix();
        }
        aura(g, mid, high, across, t, false);
        if (nameTag && !label.isEmpty()) {
            Font font = Minecraft.getInstance().font;
            int w = font.width(label) + 10, y = (int) (middle + across / 2 + 6);
            Ui.round(g, (int) mid - w / 2, y, w, 13, 0xC0101012);
            g.drawCenteredString(font, label, (int) mid, y + 3, COLORS[auraColor] == 0 ? Ui.TEXT : COLORS[auraColor]);
        }
    }

    /** The light and sparks round the big item; behind is drawn before it, the rest after. */
    private static void aura(GuiGraphics g, float mid, float high, float across, double t, boolean behind) {
        int rgb = (COLORS[auraColor] == 0 ? 0xFFFFD23F : COLORS[auraColor]) & 0xFFFFFF;
        float r = across * 0.62F;
        g.pose().pushMatrix();
        g.pose().translate(mid, high);
        if (aura == 1 && behind) {
            for (int ring = 5; ring >= 1; ring--) { // soft rounds of light
                int reach = (int) (r * (0.4 + ring * 0.17) * (1 + 0.05 * Math.sin(t / 300.0)));
                for (int dy = -reach; dy < reach; dy += 2) {
                    int half = (int) Math.sqrt(reach * reach - dy * dy);
                    g.fill(-half, dy, half, dy + 2, 0x12000000 | rgb);
                }
            }
        } else if (aura == 2 && !behind) {
            for (int i = 0; i < 14; i++) {
                double life = (t / 900.0 + i * 0.137) % 1, a = i * 2.39996;
                int px = (int) (Math.cos(a) * r * (0.5 + life * 0.6)), py = (int) (Math.sin(a) * r * 0.8 - life * r * 0.4);
                int arm = (int) (1 + Math.sin(life * Math.PI) * 3), c = (int) (255 * Math.sin(life * Math.PI)) << 24 | rgb;
                g.fill(px - arm, py, px + arm + 1, py + 1, c);
                g.fill(px, py - arm, px + 1, py + arm + 1, c);
            }
        } else if (aura == 3) {
            for (int i = 0; i < 10; i++) { // beads going round, behind then in front
                double a = t / 600.0 + i * Math.PI / 5;
                if (Math.sin(a) < 0 != behind) continue;
                int px = (int) (Math.cos(a) * r), py = (int) (Math.sin(a) * r * 0.32), size = Math.sin(a) < 0 ? 2 : 4;
                g.fill(px - size / 2, py - size / 2, px + size / 2 + 1, py + size / 2 + 1, 0xFF000000 | rgb);
                g.fill(px - size, py, px - size / 2, py + 1, 0x60000000 | rgb);
            }
        } else if (aura == 4 && behind) {
            for (int i = 0; i < 12; i++) {
                g.pose().pushMatrix();
                g.pose().rotate((float) (t / 2200.0 + i * Math.PI / 6));
                for (int k = 0; k < 6; k++) {
                    int from = (int) (r * 0.2 + k * r * 0.18), wide = 1 + k;
                    g.fill(-wide, from, wide, from + (int) (r * 0.18) + 1, (70 - k * 10) << 24 | rgb);
                }
                g.pose().popMatrix();
            }
        }
        g.pose().popMatrix();
    }

    /**
     * What an item is built from. A cube has a side and a top picture; anything else is its own picture
     * made thick, using the pixels (wide across) to colour the edges. sides is null if there is no picture.
     */
    private record Model(Identifier sides, Identifier top, int wide, int sidesTall, int topTall, boolean cube,
                         int tint, int[] pixels) {}

    private static final Map<Identifier, Model> MODELS = new HashMap<>();
    private static final Model NONE = new Model(null, null, 0, 0, 0, false, 0, null);

    private static Model load(Identifier item) {
        String name = switch (item.getPath()) {
            case "enchanted_golden_apple" -> "golden_apple";
            case "compass" -> "compass_16";
            case "recovery_compass" -> "recovery_compass_16";
            case "clock" -> "clock_00";
            case "crossbow" -> "crossbow_standby";
            default -> item.getPath();
        };
        Model flat = picture(item.getNamespace(), "item/" + name);
        if (flat != null) return flat;
        String block = name.endsWith("_wood") ? name.substring(0, name.length() - 5) + "_log" : name;
        Model side = picture(item.getNamespace(), "block/" + block + "_side");
        if (side == null) side = picture(item.getNamespace(), "block/" + block);
        if (side == null) side = picture(item.getNamespace(), "block/" + block + "_front");
        if (side == null) return NONE;
        int solid = 0;
        for (int pixel : side.pixels()) if (pixel >>> 24 >= 128) solid++;
        // saplings, torches and other see-through things look right as a thick picture, not a box
        if (solid < side.pixels().length * 0.7 && !name.endsWith("glass")) return side;
        Model top = picture(item.getNamespace(), "block/" + block + "_top");
        if (top == null || name.endsWith("_wood")) top = side;
        // these are grey in the game files and coloured as they're drawn
        int tint = name.endsWith("_leaves") ? 0x59AE30 : name.equals("grass_block") ? 0x7CBD6B : 0xFFFFFF;
        return new Model(side.sides(), top.sides(), side.wide(), side.sidesTall(), top.sidesTall(), true, tint,
                side.pixels());
    }

    private static Model picture(String space, String path) {
        Identifier id = Identifier.fromNamespaceAndPath(space, "textures/" + path + ".png");
        var found = Minecraft.getInstance().getResourceManager().getResource(id);
        if (found.isEmpty()) return null;
        try (var in = found.get().open(); NativeImage image = NativeImage.read(in)) {
            int wide = image.getWidth(), tall = image.getHeight();
            int[] pixels = new int[wide * wide];
            for (int y = 0; y < wide && y < tall; y++) { // animated pictures: just the first frame
                for (int x = 0; x < wide; x++) pixels[y * wide + x] = image.getPixel(x, y);
            }
            return new Model(id, id, wide, tall, tall, false, 0xFFFFFF, pixels);
        } catch (IOException e) {
            return null;
        }
    }

    /** One flat side: three corners as seen from outside (top left, top right, bottom left) and its facing. */
    private record Face(double[] a, double[] b, double[] c, double[] facing, int color, Identifier texture,
                        int tall, boolean mirrored) {}

    private static final double TILT = 0.42; // looking down on it a little

    private static void solid(GuiGraphics g, Model m, float mid, float high, float scale, double turn) {
        List<Face> faces = new ArrayList<>(), caps = new ArrayList<>();
        if (m.cube()) {
            double h = 5.4;
            int w = m.wide();
            int topColor = m.tint();
            int sideColor = m.tint() == 0x7CBD6B ? 0xFFFFFF : m.tint(); // grass is only green on top
            caps.add(new Face(at(-h, h, h), at(h, h, h), at(-h, -h, h), at(0, 0, 1), sideColor, m.sides(), m.sidesTall(), false));
            caps.add(new Face(at(h, h, h), at(h, h, -h), at(h, -h, h), at(1, 0, 0), sideColor, m.sides(), m.sidesTall(), false));
            caps.add(new Face(at(h, h, -h), at(-h, h, -h), at(h, -h, -h), at(0, 0, -1), sideColor, m.sides(), m.sidesTall(), false));
            caps.add(new Face(at(-h, h, -h), at(-h, h, h), at(-h, -h, -h), at(-1, 0, 0), sideColor, m.sides(), m.sidesTall(), false));
            caps.add(new Face(at(-h, h, -h), at(h, h, -h), at(-h, h, h), at(0, 1, 0), topColor, m.top(), m.topTall(), false));
        } else {
            double half = 7, thick = 0.85;
            int w = m.wide(), step = Math.max(1, w / 32);
            for (int py = 0; py < w; py += step) {
                for (int px = 0; px < w; px += step) {
                    if (!solidAt(m, px, py)) continue;
                    double x0 = -half + px * 2 * half / w, x1 = -half + (px + step) * 2 * half / w;
                    double y1 = half - py * 2 * half / w, y0 = half - (py + step) * 2 * half / w;
                    int c = m.pixels()[py * w + px] & 0xFFFFFF;
                    if (!solidAt(m, px - step, py)) faces.add(new Face(at(x0, y1, -thick), at(x0, y1, thick), at(x0, y0, -thick), at(-1, 0, 0), c, null, 0, false));
                    if (!solidAt(m, px + step, py)) faces.add(new Face(at(x1, y1, thick), at(x1, y1, -thick), at(x1, y0, thick), at(1, 0, 0), c, null, 0, false));
                    if (!solidAt(m, px, py - step)) faces.add(new Face(at(x0, y1, -thick), at(x1, y1, -thick), at(x0, y1, thick), at(0, 1, 0), c, null, 0, false));
                    if (!solidAt(m, px, py + step)) faces.add(new Face(at(x0, y0, thick), at(x1, y0, thick), at(x0, y0, -thick), at(0, -1, 0), c, null, 0, false));
                }
            }
            caps.add(new Face(at(-half, half, thick), at(half, half, thick), at(-half, -half, thick), at(0, 0, 1), 0xFFFFFF, m.sides(), m.sidesTall(), false));
            caps.add(new Face(at(half, half, -thick), at(-half, half, -thick), at(half, -half, -thick), at(0, 0, -1), 0xFFFFFF, m.sides(), m.sidesTall(), true));
        }
        // the edges go far ones first; the big front or back goes over them
        faces.sort(Comparator.comparingDouble(f -> turned(f.a(), turn)[2] + turned(f.b(), turn)[2] + turned(f.c(), turn)[2]));
        faces.addAll(caps);
        for (Face f : faces) face(g, m, f, mid, high, scale, turn);
    }

    private static boolean solidAt(Model m, int x, int y) {
        return x >= 0 && y >= 0 && x < m.wide() && y < m.wide() && m.pixels()[y * m.wide() + x] >>> 24 >= 128;
    }

    private static double[] at(double x, double y, double z) {
        return new double[]{x, y, z};
    }

    /** A point spun round and tipped towards you: {across, up, nearness}. */
    private static double[] turned(double[] p, double turn) {
        double x = p[0] * Math.cos(turn) - p[2] * Math.sin(turn), z = p[0] * Math.sin(turn) + p[2] * Math.cos(turn);
        return new double[]{x, p[1] * Math.cos(TILT) - z * Math.sin(TILT), p[1] * Math.sin(TILT) + z * Math.cos(TILT)};
    }

    private static void face(GuiGraphics g, Model m, Face f, float mid, float high, float scale, double turn) {
        double[] a = turned(f.a(), turn), b = turned(f.b(), turn), c = turned(f.c(), turn);
        double ux = (b[0] - a[0]) * scale, uy = (a[1] - b[1]) * scale;
        double vx = (c[0] - a[0]) * scale, vy = (a[1] - c[1]) * scale;
        if (ux * vy - uy * vx <= 0.01) return; // facing away
        double[] n = turned(f.facing(), turn);
        double light = Math.max(0.5, Math.min(1, 0.62 + 0.38 * (-0.35 * n[0] + 0.5 * n[1] + 0.8 * n[2])));
        int color = 0xFF000000 | (int) ((f.color() >> 16 & 255) * light) << 16
                | (int) ((f.color() >> 8 & 255) * light) << 8 | (int) ((f.color() & 255) * light);
        int w = f.texture() == null ? 16 : m.wide();
        g.pose().pushMatrix();
        g.pose().mul(new Matrix3x2f((float) (ux / w), (float) (uy / w), (float) (vx / w), (float) (vy / w),
                (float) (mid + a[0] * scale), (float) (high - a[1] * scale)));
        if (f.texture() == null) {
            g.fill(0, 0, w, w, color);
        } else {
            g.blit(RenderPipelines.GUI_TEXTURED, f.texture(), 0, 0, f.mirrored() ? w : 0, 0, w, w,
                    f.mirrored() ? -w : w, w, w, f.tall(), color);
        }
        g.pose().popMatrix();
    }

    private static void celebrate(GuiGraphics g, long age) {
        if (age > 4000) return;
        int w = g.guiWidth(), h = g.guiHeight();
        int[] colors = {0xFFFF4D6D, 0xFFFFD23F, 0xFF4DFF88, 0xFF4DC8FF, 0xFFC77DFF};
        int count = new int[]{60, 120, 260}[confettiAmount];
        if (confettiStyle == 3) {
            for (int b = 0; b < count / 20; b++) { // rockets bursting one after another
                double since = (age - b * 230) / 900.0;
                if (since < 0 || since > 1) continue;
                int cx = (int) (LyricWords.roll(b, 5) * w), cy = (int) (h * (0.15 + LyricWords.roll(b, 6) * 0.45));
                int color = colors[b % colors.length] & 0xFFFFFF;
                for (int i = 0; i < 36; i++) {
                    double a = i * Math.PI / 18, far = (1 - Math.pow(1 - since, 2)) * (30 + i % 3 * 16);
                    int px = cx + (int) (Math.cos(a) * far), py = cy + (int) (Math.sin(a) * far + since * since * 30);
                    g.fill(px, py, px + 2, py + 2, (int) (255 * (1 - since)) << 24 | color);
                }
            }
            return;
        }
        Font font = Minecraft.getInstance().font;
        for (int i = 0; i < count; i++) {
            float roll = LyricWords.roll(i, 1), fall = LyricWords.roll(i, 2);
            int px = (int) (roll * w + Math.sin(age / 300.0 + i) * 8);
            int py = (int) (-20 - fall * h * 0.6 + age * (0.08 + LyricWords.roll(i, 3) * 0.12));
            if (py <= -8 || py >= h) continue;
            if (confettiStyle == 1) { // notes and coins
                if (i % 3 == 0) {
                    g.fill(px, py, px + 10, py + 5, 0xFF2E9A48);
                    g.fill(px + 3, py + 1, px + 7, py + 4, 0xFF9CF0A8);
                } else {
                    g.drawString(font, "$", px, py, i % 2 == 0 ? 0xFF55FF77 : 0xFFFFD23F);
                }
            } else if (confettiStyle == 2) {
                g.drawString(font, "\u2605", px, py, colors[i % colors.length]);
            } else {
                int flip = 1 + (int) (Math.abs(Math.sin(age / 120.0 + i)) * 4);
                g.fill(px, py, px + flip, py + 3 + i % 3, colors[i % colors.length]);
            }
        }
    }

    // ---------------------------------------------------------------- saving

    private static Path file(String name) {
        return FabricLoader.getInstance().getConfigDir().resolve(name);
    }

    static void save() {
        if (!loaded) return;
        Properties p = new Properties();
        String[][] all = {{"item", item}, {"amount", "" + amount}, {"seconds", "" + seconds}, {"minimum", "" + minimum},
                {"fromChat", "" + fromChat}, {"fromPay", "" + fromPay}, {"fromStream", "" + fromStream}, {"word", word},
                {"increment", "" + increment}, {"antiSnipe", "" + antiSnipe}, {"box", "" + box}, {"bigItem", "" + bigItem},
                {"spin", "" + spin}, {"confetti", "" + confetti}, {"flash", "" + flash}, {"pulse", "" + pulse},
                {"endSound", "" + endSound}, {"bidSound", "" + bidSound}, {"tickSound", "" + tickSound},
                {"startSound", "" + startSound}, {"boxStyle", "" + boxStyle}, {"boxSize", "" + boxSize},
                {"itemSize", "" + itemSize}, {"boxX", "" + boxX}, {"boxY", "" + boxY}, {"itemX", "" + itemX},
                {"itemY", "" + itemY}, {"presets", String.join(";", presets)}, {"favs", String.join(",", favs)},
                {"accent", "" + accent}, {"auraColor", "" + auraColor}, {"flashColor", "" + flashColor},
                {"boxSolid", "" + boxSolid}, {"motion", "" + motion}, {"speed", "" + speed}, {"aura", "" + aura},
                {"confettiStyle", "" + confettiStyle}, {"confettiAmount", "" + confettiAmount},
                {"showNext", "" + showNext}, {"nameTag", "" + nameTag}, {"edgeGlow", "" + edgeGlow},
                {"soldStamp", "" + soldStamp}, {"boxTitle", boxTitle}, {"pick0", "" + picks[0]},
                {"pick1", "" + picks[1]}, {"pick2", "" + picks[2]}, {"pick3", "" + picks[3]}};
        for (String[] pair : all) p.setProperty(pair[0], pair[1]);
        StringBuilder sales = new StringBuilder();
        for (Sale s : history) {
            sales.append(s.time).append('\t').append(s.item).append('\t').append(s.name.replace('\t', ' ')).append('\t')
                    .append(s.amount).append('\t').append(s.winner).append('\t').append(s.price).append('\t')
                    .append(s.others).append('\n');
        }
        try (var out = Files.newOutputStream(file("donutprofit-auction.properties"))) {
            p.store(out, "Donut Profit auctions");
            Files.writeString(file("donutprofit-auctions.tsv"), sales, StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static int number(Properties p, String key, int usual, int count) {
        return Math.floorMod(Integer.parseInt(p.getProperty(key, String.valueOf(usual))), count);
    }

    static void load() {
        if (loaded) return;
        loaded = true;
        Properties p = new Properties();
        try (var in = Files.newInputStream(file("donutprofit-auction.properties"))) {
            p.load(in);
        } catch (IOException ignored) {
            return; // first run
        }
        try {
            item = p.getProperty("item", "");
            amount = Math.clamp(Integer.parseInt(p.getProperty("amount", "1")), 1, 100_000);
            seconds = Math.clamp(Integer.parseInt(p.getProperty("seconds", "60")), 5, 86400);
            minimum = Double.parseDouble(p.getProperty("minimum", "100000"));
            fromChat = true; // the page that changed these has gone, so bids always come from chat
            favs.clear();
            for (String id : p.getProperty("favs", "").split(",")) if (!id.isEmpty()) favs.add(id);
            fromPay = true; // being paid is a bid; who to pay back is listed in chat when it ends
            fromStream = Boolean.parseBoolean(p.getProperty("fromStream", "false"));
            word = p.getProperty("word", "bid");
            increment = Double.parseDouble(p.getProperty("increment", "0"));
            antiSnipe = Math.clamp(Integer.parseInt(p.getProperty("antiSnipe", "10")), 0, 120);
            box = Boolean.parseBoolean(p.getProperty("box", "true"));
            bigItem = Boolean.parseBoolean(p.getProperty("bigItem", "true"));
            spin = Boolean.parseBoolean(p.getProperty("spin", "true"));
            confetti = Boolean.parseBoolean(p.getProperty("confetti", "true"));
            flash = Boolean.parseBoolean(p.getProperty("flash", "true"));
            pulse = Boolean.parseBoolean(p.getProperty("pulse", "true"));
            endSound = Boolean.parseBoolean(p.getProperty("endSound", "true"));
            bidSound = Boolean.parseBoolean(p.getProperty("bidSound", "true"));
            tickSound = Boolean.parseBoolean(p.getProperty("tickSound", "true"));
            startSound = Boolean.parseBoolean(p.getProperty("startSound", "true"));
            boxStyle = Math.floorMod(Integer.parseInt(p.getProperty("boxStyle", "0")), BOXES.length);
            boxSize = Math.clamp(Integer.parseInt(p.getProperty("boxSize", "100")), 50, 250);
            itemSize = Math.clamp(Integer.parseInt(p.getProperty("itemSize", "100")), 50, 300);
            boxX = Math.clamp(Float.parseFloat(p.getProperty("boxX", "0.5")), 0F, 1F);
            boxY = Math.clamp(Float.parseFloat(p.getProperty("boxY", "0.02")), 0F, 1F);
            itemX = Math.clamp(Float.parseFloat(p.getProperty("itemX", "0.5")), 0F, 1F);
            itemY = Math.clamp(Float.parseFloat(p.getProperty("itemY", "0.24")), 0F, 1F);
            accent = number(p, "accent", 0, COLORS.length);
            auraColor = number(p, "auraColor", 2, COLORS.length);
            flashColor = number(p, "flashColor", 1, COLORS.length);
            boxSolid = Math.clamp(Integer.parseInt(p.getProperty("boxSolid", "80")), 20, 100);
            motion = number(p, "motion", spin ? 0 : 4, MOTIONS.length);
            speed = number(p, "speed", 1, SPEEDS.length);
            aura = number(p, "aura", 1, AURAS.length);
            confettiStyle = number(p, "confettiStyle", 0, CONFETTI.length);
            confettiAmount = number(p, "confettiAmount", 1, AMOUNTS.length);
            showNext = Boolean.parseBoolean(p.getProperty("showNext", "true"));
            nameTag = Boolean.parseBoolean(p.getProperty("nameTag", "true"));
            edgeGlow = Boolean.parseBoolean(p.getProperty("edgeGlow", "true"));
            soldStamp = Boolean.parseBoolean(p.getProperty("soldStamp", "true"));
            boxTitle = p.getProperty("boxTitle", "");
            int[] usual = {3, 0, 5, 16};
            for (int i = 0; i < 4; i++) picks[i] = number(p, "pick" + i, usual[i], Sounds.ALL.length);
            for (String preset : p.getProperty("presets", "").split(";")) {
                if (!preset.isEmpty()) presets.add(preset);
            }
        } catch (NumberFormatException ignored) {
            // a damaged file: keep what was read
        }
        try {
            if (!Files.exists(file("donutprofit-auctions.tsv"))) return;
            for (String line : Files.readAllLines(file("donutprofit-auctions.tsv"), StandardCharsets.UTF_8)) {
                String[] f = line.split("\t", -1);
                if (f.length < 7) continue;
                try {
                    history.add(new Sale(Long.parseLong(f[0]), f[1], f[2], Integer.parseInt(f[3]), f[4],
                            Double.parseDouble(f[5]), f[6]));
                } catch (NumberFormatException ignored) {
                    // skip a damaged line
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
