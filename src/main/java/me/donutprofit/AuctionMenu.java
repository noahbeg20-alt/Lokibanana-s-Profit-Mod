package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The pages of the Auctions tab. */
final class AuctionMenu {
    static final String[] PAGES = {"Start", "Box", "3D Item", "Effects", "Sounds"};
    static int page, scroll;
    static String filter = "";
    private static boolean showPresets;
    private static String said = "";

    private record Choice(String id, String name, ItemStack icon) {}

    private static List<Choice> every, matches;
    private static String matched;

    static void scroll(int by) {
        scroll = Math.max(0, scroll + by);
    }

    private static List<Choice> matches() {
        if (every == null) {
            every = new ArrayList<>();
            for (var item : BuiltInRegistries.ITEM) {
                ItemStack icon = new ItemStack(item);
                if (icon.isEmpty()) continue;
                every.add(new Choice(BuiltInRegistries.ITEM.getKey(item).toString(), icon.getHoverName().getString(),
                        icon));
            }
        }
        String wanted = filter.trim().toLowerCase(Locale.ROOT);
        if (!wanted.equals(matched)) {
            matched = wanted;
            scroll = 0;
            matches = every.stream().filter(c -> c.name.toLowerCase(Locale.ROOT).contains(wanted)).toList();
        }
        return matches;
    }

    /** The row of page names along the top. */
    static void tabs(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        int text = 0;
        for (String name : PAGES) text += font.width(name);
        int pad = Math.max(2, (w - text - 14) / PAGES.length);
        for (int i = 0; i < PAGES.length; i++) {
            int which = i, bw = font.width(PAGES[i]) + pad;
            m.button(g, x, y, bw, PAGES[i], page == i, () -> {
                page = which;
                scroll = 0;
                said = "";
            });
            x += bw + 2;
        }
    }

    /** Everything under the page names. */
    static void draw(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom, int mouseX, int mouseY) {
        AuctionHost.load();
        switch (page) {
            case 0 -> start(m, g, font, x, y, w, bottom, mouseX, mouseY);
            case 1 -> boxPage(m, g, font, x, y, w);
            case 2 -> itemPage(m, g, font, x, y, w);
            case 3 -> effects(m, g, font, x, y, w);
            default -> sounds(m, g, font, x, y, w);
        }
    }

    /** Where the item search box goes on the Start page: {x, y, width}. */
    static int[] search(int x, int y, int w) {
        return new int[]{x, y + 27, w - 104 - 60};
    }

    private static void toggle(MenuScreen m, GuiGraphics g, int x, int y, int w, String label, boolean on,
                               Runnable flip) {
        m.button(g, x, y, w, label + ": " + (on ? "On" : "Off"), on, () -> {
            flip.run();
            AuctionHost.save();
        });
    }

    private static void start(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom, int mouseX,
                              int mouseY) {
        int lw = w - 104;
        ItemStack stack = AuctionHost.stack();
        Ui.round(g, x, y, lw, 24, Ui.CARD);
        if (stack.isEmpty()) {
            g.drawString(font, "No item picked", x + 26, y + 3, Ui.TEXT);
            g.drawString(font, "click one below", x + 26, y + 13, Ui.DIM);
            g.drawString(font, "?", x + 10, y + 8, Ui.DIM);
        } else {
            g.renderItem(stack, x + 5, y + 4);
            g.drawString(font, font.plainSubstrByWidth(AuctionHost.itemName(), lw - 92), x + 26, y + 8, Ui.TEXT);
        }
        m.button(g, x + lw - 56, y + 27, 56, "Held item", false, AuctionHost::pickHeld);
        boolean starred = AuctionHost.favs.contains(AuctionHost.item);
        m.button(g, x + lw - 56, y + 4, 52, starred ? "\u2605 Faved" : "\u2606 Fav", starred,
                () -> AuctionHost.favourite(AuctionHost.item));

        // the four numbers
        int field = (lw - 9) / 4;
        var id = AuctionHost.item;
        double each = id.isEmpty() ? 0 : Auctions.worthOf(id);
        String[] labels = {"AMOUNT", "TIME", "MIN BID", "WORTH"};
        String[] values = {String.valueOf(AuctionHost.amount), Values.time(AuctionHost.seconds),
                Money.format(AuctionHost.minimum), each > 0 ? Money.format(each * AuctionHost.amount) : "-"};
        Runnable[] edit = {
                () -> m.askNumber("Amount", AuctionHost.amount, 1, 100_000, v -> {
                    AuctionHost.amount = v;
                    AuctionHost.save();
                }),
                () -> m.ask("Auction time", "e.g. 30s, 3m, 1m30s", Values.time(AuctionHost.seconds), t -> {
                    Integer v = Values.seconds(t);
                    if (v != null) {
                        AuctionHost.seconds = Math.clamp(v, 5, 86400);
                        AuctionHost.save();
                    }
                    return v != null;
                }),
                () -> askMoney(m, "Minimum bid", AuctionHost.minimum, v -> AuctionHost.minimum = v),
                () -> {
                    if (AuctionHost.item.isEmpty()) return;
                    askMoney(m, "What " + AuctionHost.amount + " of it is worth", each * AuctionHost.amount,
                            v -> Auctions.setWorth(id, v / AuctionHost.amount));
                }};
        for (int i = 0; i < 4; i++) {
            int fx = x + i * (field + 3);
            g.drawString(font, labels[i], fx, y + 45, Ui.DIM);
            if (i == 0) { // one less, the number, one more: what it's worth follows along
                m.button(g, fx, y + 55, 13, "-", false, () -> amount(AuctionHost.amount - 1));
                m.button(g, fx + 14, y + 55, field - 28, values[i], false, edit[i]);
                m.button(g, fx + field - 13, y + 55, 13, "+", false, () -> amount(AuctionHost.amount + 1));
            } else {
                m.button(g, fx, y + 55, field, values[i], false, edit[i]);
            }
        }

        int[] times = {30, 60, 120, 180, 300, 600, 900};
        String[] names = {"30s", "1m", "2m", "3m", "5m", "10m", "15m"};
        int tw = (lw - 58 - 7 * 2) / 7;
        for (int i = 0; i < times.length; i++) {
            int t = times[i];
            m.button(g, x + i * (tw + 2), y + 72, tw, names[i], AuctionHost.seconds == t, () -> {
                AuctionHost.seconds = t;
                AuctionHost.save();
            });
        }
        m.button(g, x + lw - 56, y + 72, 56, showPresets ? "< Items" : "Presets", showPresets, () -> {
            showPresets = !showPresets;
            scroll = 0;
        });

        int top = y + 89;
        if (showPresets) presets(m, g, font, x, top, lw, bottom);
        else grid(m, g, font, x, top, lw, bottom, mouseX, mouseY);
        side(m, g, font, x + lw + 4, y, 100);
    }

    private static void amount(int v) {
        AuctionHost.amount = Math.clamp(v, 1, 100_000);
        AuctionHost.save();
    }

    private static void grid(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom, int mouseX,
                             int mouseY) {
        List<Choice> list = matches();
        int cols = w / 19, left = x + (w - cols * 19) / 2;
        // favourites get a row of their own on top, which stays put while the rest scroll
        List<Choice> top = new ArrayList<>();
        for (String id : AuctionHost.favs) {
            for (Choice c : every) {
                if (c.id.equals(id) && top.size() < cols) top.add(c);
            }
        }
        String over = null;
        for (int i = 0; i < cols; i++) {
            int sx = left + i * 19;
            if (i < top.size()) {
                String name = cell(m, g, top.get(i), sx, y, mouseX, mouseY, 0xB0A87410);
                if (name != null) over = name;
            } else {
                g.fill(sx, y, sx + 18, y + 18, 0x30FFD23F);
            }
        }
        if (top.isEmpty()) g.drawString(font, "\u2605 right-click an item to favourite it", left + 4, y + 5, 0xFFFFD23F);
        y += 21;
        int rows = Math.max(1, (bottom - y) / 19);
        scroll = Math.max(0, Math.min(scroll, (list.size() + cols - 1) / cols - rows));
        for (int i = 0; i < cols * rows; i++) {
            int sx = left + i % cols * 19, sy = y + i / cols * 19, at = scroll * cols + i;
            if (at >= list.size()) {
                g.fill(sx, sy, sx + 18, sy + 18, Ui.CARD);
                continue;
            }
            String name = cell(m, g, list.get(at), sx, sy, mouseX, mouseY, Ui.CARD);
            if (name != null) over = name;
        }
        if (over != null) {
            int tw = font.width(over) + 8;
            int tx = Math.max(x, Math.min(mouseX + 8, x + w - tw)), ty = Math.max(y - 21, mouseY - 14);
            g.nextStratum(); // above the item pictures
            Ui.round(g, tx, ty, tw, 13, 0xF2100018);
            g.drawString(font, over, tx + 4, ty + 3, Ui.TEXT);
        }
    }

    /** One item square. Returns its name while the mouse is on it. */
    private static String cell(MenuScreen m, GuiGraphics g, Choice c, int x, int y, int mouseX, int mouseY, int back) {
        boolean here = mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
        g.fill(x, y, x + 18, y + 18, c.id.equals(AuctionHost.item) ? Ui.PURPLE : here ? Ui.PURPLE_HOVER : back);
        g.renderItem(c.icon, x + 1, y + 1);
        m.hit(x, y, 18, 18, () -> AuctionHost.pick(c.id));
        m.rightHit(x, y, 18, 18, () -> AuctionHost.favourite(c.id));
        return here ? c.name : null;
    }

    private static void presets(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom) {
        m.button(g, x, y, w, "+ Save as preset (item, amount, time and min bid)", false, () -> {
            if (AuctionHost.item.isEmpty() || AuctionHost.presets.size() >= 40) return;
            AuctionHost.presets.add(0, AuctionHost.item + "," + AuctionHost.amount + "," + AuctionHost.seconds + ","
                    + AuctionHost.minimum);
            AuctionHost.save();
        });
        int rows = Math.max(1, (bottom - y - 17) / 17);
        scroll = Math.max(0, Math.min(scroll, AuctionHost.presets.size() - rows));
        for (int i = 0; i < rows && scroll + i < AuctionHost.presets.size(); i++) {
            int at = scroll + i, ry = y + 17 + i * 17;
            String[] f = AuctionHost.presets.get(at).split(",");
            if (f.length != 4) continue;
            Identifier id = Identifier.tryParse(f[0]);
            if (id == null) continue;
            ItemStack icon = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
            Ui.round(g, x, ry, w - 17, 16, Ui.CARD);
            g.renderItem(icon, x + 2, ry);
            String text = f[1] + "x " + icon.getHoverName().getString();
            String more;
            try {
                more = Values.time(Integer.parseInt(f[2])) + "  " + Money.format(Double.parseDouble(f[3]));
            } catch (NumberFormatException e) {
                continue;
            }
            g.drawString(font, font.plainSubstrByWidth(text, w - 40 - font.width(more)), x + 22, ry + 4, Ui.TEXT);
            g.drawString(font, more, x + w - 21 - font.width(more), ry + 4, Ui.DIM);
            m.hit(x, ry, w - 17, 16, () -> {
                AuctionHost.pick(f[0]);
                AuctionHost.amount = Integer.parseInt(f[1]);
                AuctionHost.seconds = Integer.parseInt(f[2]);
                AuctionHost.minimum = Double.parseDouble(f[3]);
                AuctionHost.save();
                showPresets = false;
            });
            m.button(g, x + w - 14, ry + 1, 14, "x", false, () -> {
                AuctionHost.presets.remove(at);
                AuctionHost.save();
            });
        }
    }

    /** What's happening now, and the big buttons. */
    private static void side(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        AuctionCore core = AuctionHost.core;
        Ui.round(g, x, y, w, 69, Ui.CARD);
        if (core.live) {
            long left = core.left(System.currentTimeMillis()) / 1000;
            g.drawString(font, "LIVE  " + left / 60 + ":" + String.format("%02d", left % 60), x + 5, y + 4, 0xFFFF6060);
            g.drawString(font, core.bids == 0 ? "No bids yet" : Money.format(core.top), x + 5, y + 18, Ui.GREEN);
            g.drawString(font, font.plainSubstrByWidth(core.leader, w - 10), x + 5, y + 29, Ui.TEXT);
            g.drawString(font, core.bids + " bids", x + 5, y + 42, Ui.DIM);
        } else {
            g.drawString(font, "NO AUCTION", x + 5, y + 4, Ui.DIM);
            g.drawString(font, "Pick an item", x + 5, y + 18, Ui.TEXT);
            g.drawString(font, "and press START", x + 5, y + 29, Ui.TEXT);
        }
        g.drawString(font, AuctionHost.sold() + " sold so far", x + 5, y + 56, Ui.DIM);

        m.button(g, x, y + 72, w, core.live ? "END NOW" : "START", !core.live, () -> {
            if (core.live) AuctionHost.end();
            else if (!AuctionHost.start()) said = "Pick an item first";
            else said = "";
        });
        m.button(g, x, y + 89, w, said.equals("Copied!") ? said : "Copy message", false, () -> {
            Minecraft.getInstance().keyboardHandler.setClipboard(AuctionHost.announcement());
            said = "Copied!";
        });
        m.button(g, x, y + 106, w, core.live ? "Cancel auction" : "Clear box", false, () -> {
            if (core.live) AuctionHost.cancel();
            else AuctionHost.clear();
        });
        toggle(m, g, x, y + 123, w, "Box", AuctionHost.box, () -> AuctionHost.box = !AuctionHost.box);
        toggle(m, g, x, y + 140, w, "3D item", AuctionHost.bigItem, () -> AuctionHost.bigItem = !AuctionHost.bigItem);
        toggle(m, g, x, y + 157, w, "Test bids", AuctionHost.test, () -> {
            if (!core.live) AuctionHost.test = !AuctionHost.test;
        });
        if (said.equals("Pick an item first")) g.drawString(font, said, x, y + 175, 0xFFFFD23F);
    }

    private static void stepper(MenuScreen m, GuiGraphics g, int x, int y, int w, String label, int value, int min,
                                int max, java.util.function.IntConsumer set) {
        m.button(g, x, y, 30, "-", false, () -> {
            set.accept(Math.max(min, value - 10));
            AuctionHost.save();
        });
        m.button(g, x + 34, y, w - 68, label + ": " + value + "%", false, () -> m.askNumber(label, value, min, max, v -> {
            set.accept(v);
            AuctionHost.save();
        }));
        m.button(g, x + w - 30, y, 30, "+", false, () -> {
            set.accept(Math.min(max, value + 10));
            AuctionHost.save();
        });
    }

    private static void edit(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        m.button(g, x, y, w, "Move it (Edit HUD)", false,
                () -> Minecraft.getInstance().setScreen(new HudScreen(m)));
    }

    /** A row of buttons, one of them lit. */
    private static void row(MenuScreen m, GuiGraphics g, int x, int y, int w, String[] names, int now,
                            java.util.function.IntConsumer set) {
        int each = (w - 3 * (names.length - 1)) / names.length;
        for (int i = 0; i < names.length; i++) {
            int choice = i;
            m.button(g, x + i * (each + 3), y, each, names[i], now == i, () -> {
                set.accept(choice);
                AuctionHost.save();
            });
        }
    }

    /** A row of colour squares; the first one, marked A, leaves the colour to the style. */
    private static void swatches(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, String label, int now,
                                 java.util.function.IntConsumer set) {
        g.drawString(font, label, x, y + 3, Ui.DIM);
        int from = x + 62, count = AuctionHost.COLORS.length, each = (w - 62 - 2 * (count - 1)) / count;
        for (int i = 0; i < count; i++) {
            int choice = i, sx = from + i * (each + 2);
            if (now == i) Ui.round(g, sx - 1, y - 1, each + 2, 16, Ui.TEXT);
            Ui.round(g, sx, y, each, 14, i == 0 ? 0xFF3A3A44 : AuctionHost.COLORS[i]);
            if (i == 0) g.drawString(font, "A", sx + each / 2 - 2, y + 3, Ui.TEXT);
            m.hit(sx, y, each, 14, () -> {
                set.accept(choice);
                AuctionHost.save();
            });
        }
    }

    private static void percent(MenuScreen m, GuiGraphics g, int x, int y, int w, String label, int value, int min,
                                int max, java.util.function.IntConsumer set) {
        stepper(m, g, x, y, w, label, value, min, max, set);
    }

    private static void boxPage(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        int half = (w - 4) / 2;
        toggle(m, g, x, y, half, "Box", AuctionHost.box, () -> AuctionHost.box = !AuctionHost.box);
        toggle(m, g, x + half + 4, y, half, "Next bid line", AuctionHost.showNext,
                () -> AuctionHost.showNext = !AuctionHost.showNext);
        String[] names = AuctionHost.BOXES;
        row(m, g, x, y + 17, w, java.util.Arrays.copyOfRange(names, 0, 5), AuctionHost.boxStyle,
                v -> AuctionHost.boxStyle = v);
        row(m, g, x, y + 33, w, java.util.Arrays.copyOfRange(names, 5, 10), AuctionHost.boxStyle - 5,
                v -> AuctionHost.boxStyle = v + 5);
        swatches(m, g, font, x, y + 50, w, "Colour", AuctionHost.accent, v -> AuctionHost.accent = v);
        percent(m, g, x, y + 67, half, "Size", AuctionHost.boxSize, 50, 250, v -> AuctionHost.boxSize = v);
        percent(m, g, x + half + 4, y + 67, half, "Solid", AuctionHost.boxSolid, 20, 100, v -> AuctionHost.boxSolid = v);
        String title = AuctionHost.boxTitle.isBlank() ? "Own title: none" : "Title: " + AuctionHost.boxTitle;
        m.button(g, x, y + 83, half, font.plainSubstrByWidth(title, half - 6), false,
                () -> m.ask("Box title", "e.g. LOKI'S AUCTION", AuctionHost.boxTitle, t -> {
                    AuctionHost.boxTitle = t.trim();
                    AuctionHost.save();
                    return true;
                }));
        edit(m, g, x + half + 4, y + 83, half);
        int[] shape = AuctionHost.boxShape();
        float fit = Math.min(1F, Math.min(88F / shape[1], w / (float) shape[0])); // tall ones are shown smaller
        AuctionHost.drawBox(g, AuctionHost.sampleStack(), System.currentTimeMillis(), false, true,
                x + (int) ((w - shape[0] * fit) / 2), y + 101, fit);
    }

    private static void itemPage(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        int half = (w - 4) / 2;
        toggle(m, g, x, y, half, "3D item", AuctionHost.bigItem, () -> AuctionHost.bigItem = !AuctionHost.bigItem);
        toggle(m, g, x + half + 4, y, half, "Name under it", AuctionHost.nameTag,
                () -> AuctionHost.nameTag = !AuctionHost.nameTag);
        row(m, g, x, y + 17, w, AuctionHost.MOTIONS, AuctionHost.motion, v -> AuctionHost.motion = v);
        row(m, g, x, y + 33, w, AuctionHost.SPEEDS, AuctionHost.speed, v -> AuctionHost.speed = v);
        row(m, g, x, y + 49, w, AuctionHost.AURAS, AuctionHost.aura, v -> AuctionHost.aura = v);
        swatches(m, g, font, x, y + 66, w, "Aura colour", AuctionHost.auraColor, v -> AuctionHost.auraColor = v);
        percent(m, g, x, y + 83, half, "Size", AuctionHost.itemSize, 50, 300, v -> AuctionHost.itemSize = v);
        edit(m, g, x + half + 4, y + 83, half);
        AuctionHost.drawItem(g, AuctionHost.sampleStack(), System.currentTimeMillis(), x + w / 2F, y + 137, 46,
                AuctionHost.sampleStack().getHoverName().getString());
    }

    private static void effects(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        int half = (w - 4) / 2;
        toggle(m, g, x, y, w, "Celebrate when sold", AuctionHost.confetti,
                () -> AuctionHost.confetti = !AuctionHost.confetti);
        row(m, g, x, y + 17, w, AuctionHost.CONFETTI, AuctionHost.confettiStyle, v -> AuctionHost.confettiStyle = v);
        row(m, g, x, y + 33, w, AuctionHost.AMOUNTS, AuctionHost.confettiAmount, v -> AuctionHost.confettiAmount = v);
        toggle(m, g, x, y + 52, half, "Big SOLD stamp", AuctionHost.soldStamp,
                () -> AuctionHost.soldStamp = !AuctionHost.soldStamp);
        toggle(m, g, x + half + 4, y + 52, half, "Box flash on bid", AuctionHost.flash,
                () -> AuctionHost.flash = !AuctionHost.flash);
        toggle(m, g, x, y + 68, half, "Screen glow on bid", AuctionHost.edgeGlow,
                () -> AuctionHost.edgeGlow = !AuctionHost.edgeGlow);
        toggle(m, g, x + half + 4, y + 68, half, "Red last 10s", AuctionHost.pulse,
                () -> AuctionHost.pulse = !AuctionHost.pulse);
        swatches(m, g, font, x, y + 86, w, "Flash colour", AuctionHost.flashColor, v -> AuctionHost.flashColor = v);
        m.button(g, x, y + 106, w, "SHOW ME THE EFFECTS", true, () -> AuctionHost.demoAt = System.currentTimeMillis());
        g.nextStratum();
        AuctionHost.demo(g);
    }

    private static void sounds(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        boolean[] on = {AuctionHost.startSound, AuctionHost.bidSound, AuctionHost.tickSound, AuctionHost.endSound};
        for (int i = 0; i < 4; i++) {
            int which = i, ry = y + i * 40;
            g.drawString(font, AuctionHost.SOUND_NAMES[i], x, ry + 2, Ui.TEXT);
            m.button(g, x + w - 44, ry - 2, 44, on[i] ? "On" : "Off", on[i], () -> {
                if (which == 0) AuctionHost.startSound = !AuctionHost.startSound;
                if (which == 1) AuctionHost.bidSound = !AuctionHost.bidSound;
                if (which == 2) AuctionHost.tickSound = !AuctionHost.tickSound;
                if (which == 3) AuctionHost.endSound = !AuctionHost.endSound;
                AuctionHost.save();
            });
            int pick = AuctionHost.picks[i];
            m.button(g, x, ry + 15, 22, "<", false, () -> choose(which, -1));
            Art.tile(m, g, Art.SOUNDS[pick], Sounds.ALL[pick][0], x + 26, ry + 14, w - 52, 17, false,
                    () -> AuctionHost.play(which, 1F));
            m.button(g, x + w - 22, ry + 15, 22, ">", false, () -> choose(which, 1));
        }
        g.drawString(font, "< > to change, click the sound to hear it", x, y + 164, Ui.DIM);
    }

    private static void choose(int which, int by) {
        AuctionHost.picks[which] = Math.floorMod(AuctionHost.picks[which] + by, Sounds.ALL.length);
        AuctionHost.save();
        AuctionHost.play(which, 1F); // hear it as you pick
    }

    private static void askMoney(MenuScreen m, String title, double now, java.util.function.DoubleConsumer set) {
        m.ask(title, "e.g. 5000, 250k or 1.5m", now > 0 ? String.valueOf((long) now) : "", t -> {
            Double v = Values.money(t);
            if (v != null) {
                set.accept(v);
                AuctionHost.save();
            }
            return v != null;
        });
    }
}
