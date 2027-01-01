package me.donutprofit;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * The Auctions tab: searches the auction house through DonutSMP's own public API.
 * It only looks. Buying and selling are always confirmed by you in the game's /ah menus.
 */
final class Auctions {
    private record Listing(String id, String name, int count, double price, String seller, long endsAt,
                           boolean enchanted) {
        double each() {
            return price / Math.max(1, count);
        }
    }

    private static final String[] SORTS = {"lowest_price", "highest_price", "recently_listed"};
    private static final String[] SORT_NAMES = {"Cheapest", "Dearest", "Newest"};
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    static String query = "";
    private static int sort, scroll, request;
    private static volatile List<Listing> results = List.of();
    private static volatile String status = "";
    private static String searched = "";

    static void scroll(int by) {
        scroll = Math.max(0, scroll + by);
    }

    static void search() {
        String wanted = query.trim();
        searched = wanted;
        scroll = 0;
        results = List.of();
        if (Settings.apiKey.isBlank()) {
            status = "Add your key below to see prices here";
            return;
        }
        int mine = ++request;
        status = "Searching...";
        fetch(wanted, SORTS[sort], (found, problem) -> {
            if (mine != request) return; // a newer search has started
            results = found;
            status = problem;
        });
    }

    private static void fetch(String wanted, String order, BiConsumer<List<Listing>, String> done) {
        JsonObject body = new JsonObject();
        if (!wanted.isEmpty()) body.addProperty("search", wanted);
        body.addProperty("sort", order);
        try {
            HttpRequest ask = HttpRequest.newBuilder(URI.create("https://api.donutsmp.net/v1/auction/list/1"))
                    .timeout(Duration.ofSeconds(12))
                    .header("Authorization", "Bearer " + Settings.apiKey)
                    .header("Content-Type", "application/json")
                    .method("GET", HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();
            HTTP.sendAsync(ask, HttpResponse.BodyHandlers.ofString()).whenComplete((reply, error) -> {
                if (error != null) done.accept(List.of(), "Couldn't reach DonutSMP. Try again.");
                else if (reply.statusCode() == 401) done.accept(List.of(), "Key not accepted. Run /api and paste it again.");
                else if (reply.statusCode() == 429) done.accept(List.of(), "Too many searches. Wait a moment.");
                else if (reply.statusCode() != 200) done.accept(List.of(), "DonutSMP said no (" + reply.statusCode() + ")");
                else read(reply.body(), done);
            });
        } catch (IllegalArgumentException e) { // a key with spaces or line breaks in it
            done.accept(List.of(), "That key doesn't look right. Paste it again.");
        }
    }

    private static void read(String json, BiConsumer<List<Listing>, String> done) {
        try {
            List<Listing> found = new ArrayList<>();
            JsonArray list = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("result");
            for (JsonElement e : list) {
                if (!e.isJsonObject()) continue; // short pages are padded with nulls
                JsonObject o = e.getAsJsonObject(), item = o.getAsJsonObject("item");
                String id = text(item, "id"), name = text(item, "display_name");
                if (name.isBlank()) name = pretty(id);
                boolean enchanted = item.has("enchants") && item.get("enchants").toString().contains("levels\":{\"");
                String seller = o.has("seller") && o.get("seller").isJsonObject()
                        ? text(o.getAsJsonObject("seller"), "name") : "?";
                long left = o.has("time_left") && !o.get("time_left").isJsonNull() ? o.get("time_left").getAsLong() : 0;
                int count = item.has("count") ? item.get("count").getAsInt() : 1;
                found.add(new Listing(id, name.replaceAll("§.", ""), Math.max(1, count), o.get("price").getAsDouble(),
                        seller, System.currentTimeMillis() + left, enchanted));
            }
            done.accept(found, found.isEmpty() ? "Nothing listed for that" : "");
        } catch (RuntimeException e) {
            done.accept(List.of(), "Couldn't read DonutSMP's answer");
        }
    }

    private static String text(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }

    private static String pretty(String id) {
        return id.substring(id.indexOf(':') + 1).replace('_', ' ');
    }

    private static void command(String command) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.setScreen(null);
        mc.player.connection.sendCommand(command);
    }

    private static ItemStack held() {
        var player = Minecraft.getInstance().player;
        return player == null ? ItemStack.EMPTY : player.getMainHandItem();
    }

    // ---------------------------------------------------------------- my prices

    private static boolean myPrices;
    private static final Map<String, Integer> AMOUNTS = new HashMap<>(); // picked with - and +

    /** What you said each item is worth, by item id, in the order added. */
    private static Map<String, Double> worth() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (String part : Settings.prices.split(";")) {
            String[] pair = part.split("=");
            if (pair.length != 2) continue;
            try {
                map.put(pair[0], Double.parseDouble(pair[1]));
            } catch (NumberFormatException ignored) {
                // skip a damaged entry
            }
        }
        return map;
    }

    private static void keep(Map<String, Double> map) {
        StringBuilder out = new StringBuilder();
        map.forEach((id, price) -> out.append(id).append('=').append(price).append(';'));
        Settings.prices = out.toString();
        Settings.save();
    }

    private static String idOf(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** "250k", "1.5m" or "3,000" as a number, or 0 if it isn't a price. */
    private static double parse(String text) {
        String t = text.toLowerCase(Locale.ROOT).replace(" ", "").replace(",", "").replace("$", "");
        if (!t.matches("\\d+(\\.\\d+)?[kmb]?")) return 0;
        double times = t.endsWith("k") ? 1e3 : t.endsWith("m") ? 1e6 : t.endsWith("b") ? 1e9 : 1;
        return Double.parseDouble(times == 1 ? t : t.substring(0, t.length() - 1)) * times;
    }

    /** What one of an item is worth, as you said, or 0. */
    static double worthOf(String id) {
        return worth().getOrDefault(id, 0.0);
    }

    static void setWorth(String id, double each) {
        Map<String, Double> map = worth();
        map.put(id, each);
        keep(map);
    }

    private static void askPrice(MenuScreen m, String id, String name, double now) {
        m.ask("Price of 1 " + name, "e.g. 5000, 250k or 1.5m", now > 0 ? String.valueOf((long) now) : "", t -> {
            double price = parse(t);
            if (price < 1) return false;
            Map<String, Double> map = worth();
            map.put(id, price);
            keep(map);
            return true;
        });
    }

    private static void prices(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom) {
        m.button(g, x, y, w, "+ Add Item (the one you're holding, or typed above)", false, () -> {
            ItemStack stack = held();
            Identifier id = stack.isEmpty()
                    ? Identifier.tryParse(query.trim().toLowerCase(Locale.ROOT).replace(' ', '_'))
                    : Identifier.tryParse(idOf(stack));
            if (id == null || id.getPath().isEmpty() || !BuiltInRegistries.ITEM.containsKey(id)) {
                status = "Hold the item, or type its exact name above";
                return;
            }
            String name = new ItemStack(BuiltInRegistries.ITEM.getValue(id)).getHoverName().getString();
            askPrice(m, id.toString(), name, worth().getOrDefault(id.toString(), 0.0));
        });
        Map<String, Double> map = worth();
        if (map.isEmpty()) {
            g.drawString(font, "Add an item and say what it's worth. You only do it once.", x, y + 22, Ui.DIM);
        }
        g.drawString(font, status, x, bottom - 9, 0xFFFFD23F);
        List<String> ids = new ArrayList<>(map.keySet());
        int rowTop = y + 18, rows = Math.max(1, (bottom - rowTop - 12) / 18);
        scroll = Math.max(0, Math.min(scroll, ids.size() - rows));
        for (int i = 0; i < rows && scroll + i < ids.size(); i++) {
            String key = ids.get(scroll + i);
            Identifier id = Identifier.tryParse(key);
            if (id == null) continue;
            ItemStack icon = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
            ItemStack stack = held();
            boolean holding = !stack.isEmpty() && idOf(stack).equals(key);
            // starts at however many you're holding, until - or + is pressed
            int amount = AMOUNTS.getOrDefault(key, holding ? stack.getCount() : 1);
            double each = map.get(key), total = each * amount;
            int ry = rowTop + i * 18;
            Ui.round(g, x, ry, w, 17, Ui.CARD);
            g.renderItem(icon, x + 2, ry);
            g.drawString(font, font.plainSubstrByWidth(icon.getHoverName().getString(), w - 222), x + 21, ry + 5, Ui.TEXT);
            int right = x + w;
            m.button(g, right - 196, ry + 1, 44, Money.format(each), false,
                    () -> askPrice(m, key, icon.getHoverName().getString(), each));
            m.button(g, right - 149, ry + 1, 14, "-", false, () -> AMOUNTS.put(key, Math.max(1, amount - 1)));
            g.drawCenteredString(font, "x" + amount, right - 123, ry + 5, Ui.TEXT);
            m.button(g, right - 111, ry + 1, 14, "+", false,
                    () -> AMOUNTS.put(key, Math.min(icon.getMaxStackSize(), amount + 1)));
            g.drawString(font, Money.format(total), right - 93, ry + 5, Ui.GREEN);
            m.button(g, right - 45, ry + 1, 28, "Sell", false, () -> {
                // /ah sell lists the whole stack in your hand, so the amounts must match
                ItemStack now = held();
                if (now.isEmpty() || !idOf(now).equals(key) || now.getCount() != amount) {
                    status = "Hold exactly " + amount + " of it in your hand first";
                    return;
                }
                command("ah sell " + (long) total);
            });
            m.button(g, right - 15, ry + 1, 13, "x", false, () -> {
                Map<String, Double> left = worth();
                left.remove(key);
                AMOUNTS.remove(key);
                keep(left);
            });
        }
    }

    private static List<String> saved() {
        return new ArrayList<>(Settings.savedSearches.isEmpty() ? List.of()
                : List.of(Settings.savedSearches.split("\\|")));
    }

    /** Everything under the search box. */
    static void draw(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom, int mouseX, int mouseY) {
        int third = (w - 8) / 3;
        m.button(g, x, y, third, "Sort: " + SORT_NAMES[sort], false, () -> {
            sort = (sort + 1) % SORTS.length;
            search();
        });
        m.button(g, x + third + 4, y, third, "Open in /ah", false, () -> command(("ah " + query.trim()).trim()));
        m.button(g, x + (third + 4) * 2, y, third, myPrices ? "< Back" : "My Prices", myPrices, () -> {
            myPrices = !myPrices;
            scroll = 0;
            status = "";
        });
        if (myPrices) {
            prices(m, g, font, x, y + 18, w, bottom);
            return;
        }

        // saved searches: one click to check a price again
        List<String> saved = saved();
        int sx = x;
        m.button(g, sx, y + 18, 40, "+ Save", false, () -> {
            String wanted = query.trim().replace("|", "");
            List<String> list = saved();
            if (wanted.isEmpty() || list.stream().anyMatch(wanted::equalsIgnoreCase)) return;
            list.add(0, wanted);
            Settings.savedSearches = String.join("|", list.subList(0, Math.min(5, list.size())));
            Settings.save();
        });
        sx += 44;
        int each = saved.isEmpty() ? 0 : Math.min(70, (w - 44 - 18 - saved.size() * 3) / saved.size());
        for (String s : saved) {
            m.button(g, sx, y + 18, each, font.plainSubstrByWidth(s, each - 6), s.equalsIgnoreCase(searched), () -> {
                query = s;
                m.showQuery(s);
                search();
            });
            sx += each + 3;
        }
        if (!saved.isEmpty()) {
            m.button(g, x + w - 14, y + 18, 14, "x", false, () -> {
                List<String> list = saved();
                list.removeIf(searched::equalsIgnoreCase);
                Settings.savedSearches = String.join("|", list);
                Settings.save();
            });
        }

        int top = y + 36;
        if (Settings.apiKey.isBlank()) {
            g.drawString(font, "To see live prices here:", x, top + 2, Ui.TEXT);
            g.drawString(font, "1. Press Get Key (runs /api)", x, top + 16, Ui.DIM);
            g.drawString(font, "2. Copy the key it gives you", x, top + 28, Ui.DIM);
            g.drawString(font, "3. Open this tab and press Paste Key", x, top + 40, Ui.DIM);
            m.button(g, x, top + 56, w / 2 - 2, "Get Key", false, () -> command("api"));
            m.button(g, x + w / 2 + 2, top + 56, w / 2 - 2, "Paste Key", false, () -> {
                String clip = Minecraft.getInstance().keyboardHandler.getClipboard().trim();
                if (!clip.matches("[A-Za-z0-9._-]{16,200}")) {
                    status = "Copy the key first, then press Paste Key";
                    return;
                }
                Settings.apiKey = clip;
                Settings.save();
                search();
            });
            g.drawString(font, status, x, top + 74, 0xFFFFD23F);
            return;
        }

        List<Listing> list = results;
        if (!list.isEmpty()) {
            double[] prices = list.stream().mapToDouble(Listing::each).sorted().toArray();
            g.drawString(font, "Lowest " + Money.format(prices[0]) + " each", x, top + 1, Ui.GREEN);
            String typical = "Typical " + Money.format(prices[prices.length / 2]) + " (" + prices.length + " shown)";
            g.drawString(font, typical, x + w - font.width(typical), top + 1, Ui.DIM);
        } else {
            g.drawString(font, status.isEmpty() ? "Type an item and press Search" : status, x, top + 1, 0xFFFFD23F);
        }
        Listing over = null;
        if (Settings.auctionGrid) {
            over = grid(m, g, list, x, top + 13, w, bottom - 16, mouseX, mouseY);
        } else {
            int rowTop = top + 13, rows = Math.max(1, (bottom - rowTop - 12) / 17);
            scroll = Math.min(scroll, Math.max(0, list.size() - rows));
            for (int i = 0; i < rows && scroll + i < list.size(); i++) {
                Listing l = list.get(scroll + i);
                int ry = rowTop + i * 17;
                boolean hover = mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + 16;
                Ui.round(g, x, ry, w, 16, hover ? Ui.PURPLE_HOVER : Ui.CARD);
                Identifier id = Identifier.tryParse(l.id);
                if (id != null) g.renderItem(new ItemStack(BuiltInRegistries.ITEM.getValue(id)), x + 2, ry);
                String price = Money.format(l.price);
                String name = (l.count > 1 ? l.count + "x " : "") + l.name;
                g.drawString(font, font.plainSubstrByWidth(name, w - 180), x + 21, ry + 4,
                        l.enchanted ? 0xFF8FD8FF : Ui.TEXT);
                g.drawString(font, font.plainSubstrByWidth(l.seller, 70), x + w - 154, ry + 4, Ui.DIM);
                long mins = Math.max(0, (l.endsAt - System.currentTimeMillis()) / 60_000);
                g.drawString(font, mins >= 60 ? mins / 60 + "h" : mins + "m", x + w - 78, ry + 4, Ui.DIM);
                g.drawString(font, price, x + w - 4 - font.width(price), ry + 4, Ui.GREEN);
                m.hit(x, ry, w, 16, () -> command(("ah " + (searched.isEmpty() ? l.name : searched)).trim()));
            }
        }
        m.button(g, x, bottom - 12, 70, Settings.auctionGrid ? "View: Chest" : "View: List", false, () -> {
            Settings.auctionGrid = !Settings.auctionGrid;
            scroll = 0;
            Settings.save();
        });
        boolean isPinned = !Settings.pinned.isEmpty() && Settings.pinned.equalsIgnoreCase(searched);
        m.button(g, x + 74, bottom - 12, 90, isPinned ? "Unpin" : "Pin To Screen", isPinned, () -> {
            Settings.pinned = isPinned ? "" : searched;
            pinnedAt = 0;
            pinnedResults = List.of();
            Settings.save();
        });
        m.button(g, x + w - 70, bottom - 12, 70, "Remove Key", false, () -> {
            Settings.apiKey = "";
            results = List.of();
            status = "";
            Settings.save();
        });
        if (over != null) tooltip(g, font, over, mouseX, mouseY, x, w, bottom);
    }

    /** The listings laid out like the /ah chest, so you can see what's there. */
    private static Listing grid(MenuScreen m, GuiGraphics g, List<Listing> list, int x, int y, int w, int bottom,
                                int mouseX, int mouseY) {
        int cols = w / 22, rows = Math.max(1, (bottom - y) / 22), left = x + (w - cols * 22) / 2;
        scroll = Math.max(0, Math.min(scroll, (list.size() + cols - 1) / cols - rows));
        Font font = Minecraft.getInstance().font;
        Listing over = null;
        for (int i = 0; i < cols * rows; i++) {
            int sx = left + i % cols * 22, sy = y + i / cols * 22, at = scroll * cols + i;
            boolean here = mouseX >= sx && mouseX < sx + 21 && mouseY >= sy && mouseY < sy + 21;
            Ui.round(g, sx, sy, 21, 21, here ? Ui.PURPLE_HOVER : Ui.CARD);
            if (at >= list.size()) continue;
            Listing l = list.get(at);
            icon(g, l, sx + 2, sy + 2);
            if (l.count > 1) {
                String n = String.valueOf(l.count);
                g.drawString(font, n, sx + 20 - font.width(n), sy + 12, Ui.TEXT);
            }
            if (here) over = l;
            m.hit(sx, sy, 21, 21, () -> command(("ah " + (searched.isEmpty() ? l.name : searched)).trim()));
        }
        return over;
    }

    private static void icon(GuiGraphics g, Listing l, int x, int y) {
        Identifier id = Identifier.tryParse(l.id);
        if (id != null) g.renderItem(new ItemStack(BuiltInRegistries.ITEM.getValue(id)), x, y);
    }

    private static void tooltip(GuiGraphics g, Font font, Listing l, int mouseX, int mouseY, int x, int w, int bottom) {
        long mins = Math.max(0, (l.endsAt - System.currentTimeMillis()) / 60_000);
        String[] text = {(l.count > 1 ? l.count + "x " : "") + l.name,
                Money.format(l.price) + (l.count > 1 ? "  (" + Money.format(l.each()) + " each)" : ""),
                "Seller: " + l.seller, "Ends in " + (mins >= 60 ? mins / 60 + "h" : mins + "m"),
                "Click to open in /ah"};
        int width = 0;
        for (String t : text) width = Math.max(width, font.width(t));
        width += 8;
        int tx = Math.max(x, Math.min(mouseX + 10, x + w - width)), ty = Math.min(mouseY + 8, bottom - 56);
        g.nextStratum(); // above the item pictures
        Ui.round(g, tx, ty, width, 54, 0xF2100018);
        for (int i = 0; i < text.length; i++) {
            g.drawString(font, text[i], tx + 4, ty + 3 + i * 10, i == 1 ? Ui.GREEN : i == 0 ? Ui.TEXT : Ui.DIM);
        }
    }

    // ---------------------------------------------------------------- pinned on screen

    private static volatile List<Listing> pinnedResults = List.of();
    private static long pinnedAt;

    /** Refreshes the pinned search every 30 seconds, well inside the API's limit. */
    static void tick() {
        String wanted = Settings.pinned;
        if (wanted.isEmpty() || Settings.apiKey.isBlank() || System.currentTimeMillis() - pinnedAt < 30_000) return;
        pinnedAt = System.currentTimeMillis();
        fetch(wanted, SORTS[0], (found, problem) -> {
            if (wanted.equals(Settings.pinned)) pinnedResults = found;
        });
    }

    static int[] box(int screenWidth, int screenHeight) {
        int w = 150, h = 16 + 18 * 5;
        return new int[]{Math.round(Settings.pinX * (screenWidth - w)), Math.round(Settings.pinY * (screenHeight - h)), w, h};
    }

    /** The five cheapest of the pinned search, in front of you while you play. */
    static void hud(GuiGraphics g, boolean sample) {
        if (Settings.pinned.isEmpty() || (!sample && Settings.apiKey.isBlank())) return;
        Font font = Minecraft.getInstance().font;
        int[] b = box(g.guiWidth(), g.guiHeight());
        Ui.round(g, b[0], b[1], b[2], b[3], Ui.PANEL);
        g.drawString(font, font.plainSubstrByWidth("AH: " + Settings.pinned, b[2] - 10), b[0] + 5, b[1] + 4, Ui.TEXT);
        List<Listing> list = pinnedResults;
        if (list.isEmpty()) g.drawString(font, "Loading...", b[0] + 5, b[1] + 22, Ui.DIM);
        for (int i = 0; i < Math.min(5, list.size()); i++) {
            Listing l = list.get(i);
            int ry = b[1] + 16 + i * 18;
            icon(g, l, b[0] + 4, ry);
            if (l.count > 1) g.drawString(font, "x" + l.count, b[0] + 24, ry + 4, Ui.DIM);
            String price = Money.format(l.price);
            g.drawString(font, price, b[0] + b[2] - 5 - font.width(price), ry + 4, Ui.GREEN);
        }
    }
}
