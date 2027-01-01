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
    static final String[] PAGES = {"Start", "Box", "3D Item", "Effects", "Sounds", "Rules", "History", "AH"};
    static int page, scroll;
    static String filter = "";
    private static boolean showPresets;
    private static int refunds = -1; // which sale's refunds are open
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
                refunds = -1;
                said = "";
            });
            x += bw + 2;
        }
    }

    /** Everything under the page names, except the AH search which has its own class. */
    static void draw(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom, int mouseX, int mouseY) {
        switch (page) {
            case 0 -> start(m, g, font, x, y, w, bottom, mouseX, mouseY);
            case 1 -> boxPage(m, g, font, x, y, w);
            case 2 -> itemPage(m, g, font, x, y, w);
            case 3 -> effects(m, g, x, y, w);
            case 4 -> sounds(m, g, x, y, w);
            case 5 -> rules(m, g, font, x, y, w);
            default -> history(m, g, font, x, y, w, bottom);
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
            g.drawString(font, font.plainSubstrByWidth(AuctionHost.itemName(), lw - 34), x + 26, y + 8, Ui.TEXT);
        }
        m.button(g, x + lw - 56, y + 27, 56, "Held item", false, AuctionHost::pickHeld);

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
            m.button(g, fx, y + 55, field, values[i], false, edit[i]);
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

    private static void grid(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom, int mouseX,
                             int mouseY) {
        List<Choice> list = matches();
        int cols = w / 19, rows = Math.max(1, (bottom - y) / 19), left = x + (w - cols * 19) / 2;
        scroll = Math.max(0, Math.min(scroll, (list.size() + cols - 1) / cols - rows));
        String over = null;
        for (int i = 0; i < cols * rows; i++) {
            int sx = left + i % cols * 19, sy = y + i / cols * 19, at = scroll * cols + i;
            boolean here = mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18;
            boolean picked = at < list.size() && list.get(at).id.equals(AuctionHost.item);
            g.fill(sx, sy, sx + 18, sy + 18, picked ? Ui.PURPLE : here ? Ui.PURPLE_HOVER : Ui.CARD);
            if (at >= list.size()) continue;
            Choice c = list.get(at);
            g.renderItem(c.icon, sx + 1, sy + 1);
            if (here) over = c.name;
            m.hit(sx, sy, 18, 18, () -> AuctionHost.pick(c.id));
        }
        if (over != null) {
            int tw = font.width(over) + 8;
            int tx = Math.max(x, Math.min(mouseX + 8, x + w - tw)), ty = Math.max(y, mouseY - 14);
            g.nextStratum(); // above the item pictures
            Ui.round(g, tx, ty, tw, 13, 0xF2100018);
            g.drawString(font, over, tx + 4, ty + 3, Ui.TEXT);
        }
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

    private static void boxPage(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        toggle(m, g, x, y, w, "Box", AuctionHost.box, () -> AuctionHost.box = !AuctionHost.box);
        int each = (w - 12) / 4;
        for (int i = 0; i < AuctionHost.BOXES.length; i++) {
            int style = i;
            m.button(g, x + i * (each + 4), y + 18, each, AuctionHost.BOXES[i], AuctionHost.boxStyle == i, () -> {
                AuctionHost.boxStyle = style;
                AuctionHost.save();
            });
        }
        stepper(m, g, x, y + 36, w, "Size", AuctionHost.boxSize, 50, 250, v -> AuctionHost.boxSize = v);
        edit(m, g, x, y + 54, w);
        g.drawString(font, "It shows while an auction is live, then the winner.", x, y + 76, Ui.DIM);
    }

    private static void itemPage(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        toggle(m, g, x, y, w, "3D item", AuctionHost.bigItem, () -> AuctionHost.bigItem = !AuctionHost.bigItem);
        toggle(m, g, x, y + 18, w, "Spin", AuctionHost.spin, () -> AuctionHost.spin = !AuctionHost.spin);
        stepper(m, g, x, y + 36, w, "Size", AuctionHost.itemSize, 50, 300, v -> AuctionHost.itemSize = v);
        edit(m, g, x, y + 54, w);
        g.drawString(font, "The item floats big on your screen while it's being sold.", x, y + 76, Ui.DIM);
    }

    private static void effects(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        toggle(m, g, x, y, w, "Confetti when sold", AuctionHost.confetti,
                () -> AuctionHost.confetti = !AuctionHost.confetti);
        toggle(m, g, x, y + 18, w, "Flash on a new bid", AuctionHost.flash, () -> AuctionHost.flash = !AuctionHost.flash);
        toggle(m, g, x, y + 36, w, "Red pulse in the last 10 seconds", AuctionHost.pulse,
                () -> AuctionHost.pulse = !AuctionHost.pulse);
    }

    private static void sounds(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        toggle(m, g, x, y, w, "Challenge sound when it ends", AuctionHost.endSound,
                () -> AuctionHost.endSound = !AuctionHost.endSound);
        toggle(m, g, x, y + 18, w, "Start bell", AuctionHost.startSound,
                () -> AuctionHost.startSound = !AuctionHost.startSound);
        toggle(m, g, x, y + 36, w, "Ding on a new bid", AuctionHost.bidSound,
                () -> AuctionHost.bidSound = !AuctionHost.bidSound);
        toggle(m, g, x, y + 54, w, "Last 5 seconds tick", AuctionHost.tickSound,
                () -> AuctionHost.tickSound = !AuctionHost.tickSound);
        m.button(g, x, y + 76, w, "Hear the end sound", false,
                () -> AuctionHost.sound("ui.toast.challenge_complete", 1F));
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

    private static void rules(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w) {
        g.drawString(font, "Where bids come from", x, y + 2, Ui.TEXT);
        int third = (w - 8) / 3;
        toggle(m, g, x, y + 13, third, "Game chat", AuctionHost.fromChat, () -> AuctionHost.fromChat = !AuctionHost.fromChat);
        toggle(m, g, x + third + 4, y + 13, third, "Payments", AuctionHost.fromPay,
                () -> AuctionHost.fromPay = !AuctionHost.fromPay);
        toggle(m, g, x + (third + 4) * 2, y + 13, third, "Stream chat", AuctionHost.fromStream,
                () -> AuctionHost.fromStream = !AuctionHost.fromStream);
        String word = AuctionHost.word.isBlank() ? "(just the number)" : AuctionHost.word;
        m.button(g, x, y + 31, w, "Word before a bid: " + word, false, () -> m.ask("Word before a bid",
                "e.g. bid (or - for just a number)", AuctionHost.word, t -> {
                    String s = t.trim();
                    if (s.contains(" ") || s.length() > 12) return false;
                    AuctionHost.word = s.equals("-") ? "" : s;
                    AuctionHost.save();
                    return true;
                }));
        m.button(g, x, y + 49, w, "Each bid must beat the last by: "
                        + (AuctionHost.increment <= 0 ? "anything" : Money.format(AuctionHost.increment)), false,
                () -> askMoney(m, "Smallest raise", AuctionHost.increment, v -> AuctionHost.increment = v));
        m.button(g, x, y + 67, w, "Late bid adds time: "
                        + (AuctionHost.antiSnipe == 0 ? "Off" : "up to " + AuctionHost.antiSnipe + "s left"), false,
                () -> m.askNumber("Seconds left after a late bid (0 = off)", AuctionHost.antiSnipe, 0, 120, v -> {
                    AuctionHost.antiSnipe = v;
                    AuctionHost.save();
                }));
        String[] how = {"Game chat: players type  " + (AuctionHost.word.isBlank() ? "" : AuctionHost.word + " ") + "500k",
                "Payments: players /pay you, and their total is the bid.",
                "You hand over the item and pay losers back yourself.",
                "Stream chat: connect it on the Giveaway tab."};
        for (int i = 0; i < how.length; i++) g.drawString(font, how[i], x, y + 88 + i * 11, Ui.DIM);
    }

    private static void history(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom) {
        List<AuctionHost.Sale> all = AuctionHost.history;
        if (refunds >= 0 && refunds < all.size()) {
            refunds(m, g, font, x, y, w, bottom, all.get(refunds));
            return;
        }
        if (all.isEmpty()) {
            g.drawString(font, "Finished auctions show here.", x, y + 4, Ui.DIM);
            return;
        }
        int rows = Math.max(1, (bottom - y) / 17);
        scroll = Math.max(0, Math.min(scroll, all.size() - rows));
        for (int i = 0; i < rows && scroll + i < all.size(); i++) {
            int at = scroll + i, ry = y + i * 17;
            AuctionHost.Sale s = all.get(at);
            Ui.round(g, x, ry, w, 16, Ui.CARD);
            Identifier id = Identifier.tryParse(s.item());
            if (id != null) g.renderItem(new ItemStack(BuiltInRegistries.ITEM.getValue(id)), x + 2, ry);
            g.drawString(font, font.plainSubstrByWidth(s.amount() + "x " + s.name(), w - 226), x + 21, ry + 4, Ui.TEXT);
            g.drawString(font, font.plainSubstrByWidth(s.winner().isEmpty() ? "not sold" : s.winner(), 84),
                    x + w - 200, ry + 4, s.winner().isEmpty() ? Ui.DIM : 0xFFFFD23F);
            if (!s.winner().isEmpty()) g.drawString(font, Money.format(s.price()), x + w - 112, ry + 4, Ui.GREEN);
            if (!s.others().isEmpty()) {
                m.button(g, x + w - 54, ry + 1, 52, "Refunds", false, () -> {
                    refunds = at;
                    scroll = 0;
                });
            }
        }
    }

    /** Everyone who paid and didn't win. Copying gives the command to paste into chat. */
    private static void refunds(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom,
                                AuctionHost.Sale sale) {
        m.button(g, x, y, 60, "< Back", false, () -> {
            refunds = -1;
            said = "";
            scroll = 0;
        });
        g.drawString(font, "Copy, then paste into chat", x + 66, y + 3, Ui.DIM);
        String[] others = sale.others().split(" ");
        int rows = Math.max(1, (bottom - y - 18) / 17);
        scroll = Math.max(0, Math.min(scroll, others.length - rows));
        for (int i = 0; i < rows && scroll + i < others.length; i++) {
            String[] f = others[scroll + i].split(":");
            if (f.length != 2) continue;
            int ry = y + 18 + i * 17;
            double sent;
            try {
                sent = Double.parseDouble(f[1]);
            } catch (NumberFormatException e) {
                continue;
            }
            String command = "/pay " + f[0] + " " + (long) sent;
            Ui.round(g, x, ry, w, 16, Ui.CARD);
            g.drawString(font, f[0] + "  " + Money.format(sent), x + 5, ry + 4, Ui.TEXT);
            m.button(g, x + w - 54, ry + 1, 52, said.equals(command) ? "Copied" : "Copy", said.equals(command), () -> {
                Minecraft.getInstance().keyboardHandler.setClipboard(command);
                said = command;
            });
        }
    }
}
