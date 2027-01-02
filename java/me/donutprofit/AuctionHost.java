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
    static final String[] BOXES = {"Dark", "Gold", "Neon", "Ring"};

    /** One finished auction. others: what losing payers sent, to give back. */
    record Sale(long time, String item, String name, int amount, String winner, double price, String others) {}

    static final List<Sale> history = new ArrayList<>();

    // what's being sold
    static String item = "";
    private static ItemStack held = ItemStack.EMPTY; // keeps a renamed or enchanted item as it is
    static int amount = 1, seconds = 60;
    static double minimum = 100_000;

    // rules
    static boolean fromChat = true, fromPay = false, fromStream = false, test = false;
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
        nextTest = System.currentTimeMillis() + 2000;
        if (startSound) sound("block.note_block.bell", 1F);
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
        if (endSound) sound("ui.toast.challenge_complete", 1F);
    }

    /** Called off: no winner, and anyone who paid is listed to be given their money back. */
    static void cancel() {
        if (!core.live) return;
        core.live = false; // so others() lists everyone who paid
        String everyone = others();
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
            sound("block.note_block.hat", 1.2F + (5 - left) * 0.15F);
        }
        if (core.left(now) <= 0) end();
    }

    private static void accepted(boolean yes) {
        if (!yes) return;
        bidAt = System.currentTimeMillis();
        lastTick = -1;
        if (bidSound) sound("entity.experience_orb.pickup", 1F);
    }

    /** Every chat line on the server. */
    static void chat(String line) {
        if (!core.live || !fromChat || test) return;
        String[] bid = AuctionCore.chatBid(line, word);
        if (bid == null || bid[0].equalsIgnoreCase(Minecraft.getInstance().getUser().getName())) return;
        accepted(core.bid(System.currentTimeMillis(), bid[0], Double.parseDouble(bid[1])));
    }

    /** Someone paid you. */
    static void paid(String name, double sent) {
        if (!core.live || !fromPay || test) return;
        accepted(core.payment(System.currentTimeMillis(), name, sent));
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
        String type = "Type: " + (word.isBlank() ? "" : word.trim() + " ");
        // with no set raise any higher amount will do, and a rounded example could be too low
        if (core.live && core.bids > 0 && increment <= 0) return type + "more than " + Money.format(core.top) + ".";
        return type + Money.format(core.live ? core.next() : minimum).replace("$", "").toLowerCase(Locale.ROOT);
    }

    static int sold() {
        int n = 0;
        for (Sale s : history) if (!s.winner.isEmpty()) n++;
        return n;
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
        boolean ring = boxStyle == 3;
        int w = Math.round((ring ? 196 : 176) * boxSize / 100F), h = Math.round((ring ? 60 : 58) * boxSize / 100F);
        return new int[]{Math.round(boxX * (screenWidth - w)), Math.round(boxY * (screenHeight - h)), w, h};
    }

    static int[] itemBox(int screenWidth, int screenHeight) {
        int s = Math.round(56 * itemSize / 100F);
        return new int[]{Math.round(itemX * (screenWidth - s)), Math.round(itemY * (screenHeight - s)), s, s};
    }

    static void hud(GuiGraphics g, boolean sample) {
        if (!sample && !showing()) return;
        long now = System.currentTimeMillis();
        boolean over = !core.live && endedAt > 0;
        ItemStack stack = over ? soldStack : stack();
        if (sample && stack.isEmpty()) stack = new ItemStack(BuiltInRegistries.ITEM.getValue(
                Identifier.withDefaultNamespace("diamond_block")));
        if (box && boxStyle == 3) drawRing(g, stack, now, over, sample);
        else if (box) drawBox(g, stack, now, over, sample);
        if (bigItem) drawItem(g, stack, now);
        if (over && confetti && !soldTo.isEmpty()) confetti(g, now - endedAt);
    }

    private static void drawBox(GuiGraphics g, ItemStack stack, long now, boolean over, boolean sample) {
        Font font = Minecraft.getInstance().font;
        int[] b = box(g.guiWidth(), g.guiHeight());
        g.pose().pushMatrix();
        g.pose().translate(b[0], b[1]);
        g.pose().scale(boxSize / 100F, boxSize / 100F);
        int edge = boxStyle == 1 ? 0xFFFFD23F : boxStyle == 2 ? 0xFF000000 | LyricStyle.neon(now / 2000.0) : Ui.PURPLE;
        if (flash && now - bidAt < 300) edge = 0xFFFFFFFF;
        long left = core.left(now);
        if (pulse && core.live && left < 10_000 && now / 250 % 2 == 0) edge = 0xFFFF4040;
        Ui.round(g, 0, 0, 176, 58, 0xD0101012);
        Ui.outline(g, 0, 0, 176, 58, edge);
        g.renderItem(stack, 7, 7);
        String name = over ? soldItem : core.live ? amount + "x " + itemName() : "Auction box";
        g.drawString(font, font.plainSubstrByWidth(name, 120), 28, 6, Ui.TEXT);
        if (over) {
            g.drawString(font, soldTo.isEmpty() ? "No bids" : "SOLD to " + soldTo, 28, 18, 0xFFFFD23F);
            if (!soldTo.isEmpty()) g.drawString(font, Money.format(soldFor), 28, 30, Ui.GREEN);
        } else if (sample && !core.live) {
            g.drawString(font, "Top bid shows here", 28, 18, Ui.DIM);
        } else {
            String time = left / 60000 + ":" + String.format("%02d", left / 1000 % 60);
            g.drawString(font, time, 170 - font.width(time), 6, left < 10_000 ? 0xFFFF6060 : Ui.TEXT);
            g.drawString(font, core.bids == 0 ? "Start " + Money.format(core.minimum) : Money.format(core.top), 28, 18,
                    Ui.GREEN);
            g.drawString(font, core.bids == 0 ? "No bids yet" : font.plainSubstrByWidth("by " + core.leader, 140), 28,
                    30, Ui.DIM);
            g.drawString(font, core.bids > 0 && core.increment <= 0 ? "Next bid: over " + Money.format(core.top)
                    : "Next bid " + Money.format(core.next()), 7, 42, Ui.DIM);
            int bar = (int) (162 * Math.min(1, left / (double) Math.max(1, core.length)));
            g.fill(7, 53, 169, 55, 0x60FFFFFF);
            g.fill(7, 53, 7 + bar, 55, edge);
        }
        g.pose().popMatrix();
    }

    /** The round-ended box: the countdown drains as a ring around the item. */
    private static void drawRing(GuiGraphics g, ItemStack stack, long now, boolean over, boolean sample) {
        Font font = Minecraft.getInstance().font;
        int[] b = box(g.guiWidth(), g.guiHeight());
        g.pose().pushMatrix();
        g.pose().translate(b[0], b[1]);
        g.pose().scale(boxSize / 100F, boxSize / 100F);
        long left = core.live ? core.left(now) : 0;
        int red = 0xFFFF5A5A;
        if (flash && now - bidAt < 300) red = 0xFFFFFFFF;
        if (pulse && core.live && left < 10_000 && now / 250 % 2 == 0) red = 0xFFFFFFFF;
        Ui.round(g, 0, 0, 196, 60, 30, 0xE00E0E10);

        double part = core.live ? Math.min(1, left / (double) Math.max(1, core.length)) : 1;
        g.pose().pushMatrix();
        g.pose().translate(30, 30);
        g.pose().scale(0.25F, 0.25F); // quarter units, so the ring's edge stays smooth
        int steps = (int) Math.ceil(150 * part);
        for (int i = 0; i <= steps; i++) {
            double a = -Math.PI / 2 + Math.PI * 2 * part * i / Math.max(1, steps);
            int px = (int) Math.round(Math.cos(a) * 86), py = (int) Math.round(Math.sin(a) * 86);
            g.fill(px - 8, py - 4, px + 8, py + 4, red);
            g.fill(px - 4, py - 8, px + 4, py + 8, red);
        }
        g.pose().popMatrix();
        g.renderItem(stack, 22, 22);

        String name = over ? soldItem : core.live ? amount + "x " + itemName() : "Auction box";
        String price, line;
        if (over) {
            price = soldTo.isEmpty() ? "No bids" : Money.format(soldFor);
            line = soldTo.isEmpty() ? "" : soldTo + " won!";
        } else if (core.live) {
            price = Money.format(core.bids == 0 ? core.minimum : core.top);
            line = core.bids == 0 ? "Starting price" : core.leader + " is winning";
        } else {
            price = sample ? "$2.5M" : "";
            line = "Top bidder shows here";
        }
        String time = over ? "SOLD" : core.live ? (left + 999) / 1000 + "s" : "42s";
        g.drawString(font, font.plainSubstrByWidth(name, 124), 62, 8, Ui.DIM);
        big(g, font, price, 62, 20, 2F, 90, Ui.TEXT);
        g.drawString(font, font.plainSubstrByWidth(line, 124), 62, 42, 0xFFFFD23F);
        float scale = over ? 1F : 1.5F;
        big(g, font, time, 186 - font.width(time) * scale, 23, scale, 34, over ? Ui.GREEN : red);
        g.pose().popMatrix();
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

    /** The item itself, large, turning and floating in front of you. */
    private static void drawItem(GuiGraphics g, ItemStack stack, long now) {
        if (stack.isEmpty()) return;
        int[] b = itemBox(g.guiWidth(), g.guiHeight());
        float mid = b[0] + b[2] / 2F, high = b[1] + b[3] / 2F + (float) Math.sin(now / 450.0) * 4;
        Model model = MODELS.computeIfAbsent(BuiltInRegistries.ITEM.getKey(stack.getItem()), AuctionHost::load);
        if (model.sides() != null) {
            solid(g, model, mid, high, b[2] / 16F, spin ? now / 900.0 % (Math.PI * 2) : 0.65);
            return;
        }
        // chests, heads and the like have no plain picture to build from, so they stay as the icon
        float size = b[2] / 16F * 0.85F;
        float turn = spin ? (float) Math.cos(now / 700.0) : 1;
        if (Math.abs(turn) < 0.08F) turn = turn < 0 ? -0.08F : 0.08F;
        g.pose().pushMatrix();
        g.pose().translate(mid, high);
        g.pose().scale(size * Math.abs(turn), size);
        g.renderItem(stack, -8, -8);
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

    private static void confetti(GuiGraphics g, long age) {
        if (age > 4000) return;
        int w = g.guiWidth(), h = g.guiHeight();
        int[] colors = {0xFFFF4D6D, 0xFFFFD23F, 0xFF4DFF88, 0xFF4DC8FF, 0xFFC77DFF};
        for (int i = 0; i < 120; i++) {
            float roll = LyricWords.roll(i, 1), fall = LyricWords.roll(i, 2);
            int px = (int) (roll * w + Math.sin(age / 300.0 + i) * 8);
            int py = (int) (-20 - fall * h * 0.6 + age * (0.08 + LyricWords.roll(i, 3) * 0.12));
            if (py > -4 && py < h) g.fill(px, py, px + 3, py + 3 + i % 3, colors[i % colors.length]);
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
                {"itemY", "" + itemY}, {"presets", String.join(";", presets)}, {"favs", String.join(",", favs)}};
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

    private static void load() {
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
            fromPay = false; // payment bids needed the History page to pay losers back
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
