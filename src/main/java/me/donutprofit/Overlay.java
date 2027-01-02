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

/** The away screen: a sunset island with you on it, a camera drifting round, and the time until you're back. */
final class AfkScreen extends Screen {
    static final String[] SAYS = {"Starting soon", "Be right back", "Ending", "Thanks"};
    static final String[] SCENES = {"Island", "Snow", "Space", "Beach", "Disco"};
    static final String[] POSES = {"Standing", "Snack", "Toilet"};
    static final String[] COLOR_NAMES = {"Gold", "White", "Pink", "Aqua", "Green", "Red"};
    static final int[] COLORS = {0xFFFFD060, 0xFFFFFFFF, 0xFFFF6FC0, 0xFF52F0F0, 0xFF6CF27A, 0xFFFF5560};
    private static final int STARTING = 0, SNACK = 1, TOILET = 2; // places in POSES
    private static AfkScreen behindMenu;
    // where the palms stand (x, z), how tall each is and which way it leans
    private static final double[][] PALMS = {{-50, 6, 30, -6}, {-27, -40, 28, -3}, {16, -52, 26, 3},
            {40, -20, 33, 2}, {52, 22, 31, 5}};
    private final Screen back;
    private int kind; // the pose, read from the settings as it is drawn
    private long endAt;
    private int horizon;
    private double lensF, eyeFar, eyeHigh = 26;
    private float u = 1; // how big one "dot" is, so details keep their size at any resolution

    AfkScreen(Screen back) {
        super(Component.literal("AFK"));
        this.back = back;
        endAt = System.currentTimeMillis() + Settings.afkSeconds * 1000L;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(back);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
    }

    /** Behind the menu: just the scene's colours. Drawing the whole moving picture there froze the game. */
    static void preview(GuiGraphics g, int w, int h) {
        int[][] looks = {{0xFFFFB076, 0xFFFFE2A8, 0xFFE9C887}, {0xFF8FB4D8, 0xFFE8F2FA, 0xFFF0F6FC},
                {0xFF03020E, 0xFF1C1040, 0xFF55586A}, {0xFF2E96EC, 0xFFC4ECFF, 0xFFF6DCA0},
                {0xFF12041F, 0xFF3A0C58, 0xFF22063A}};
        int[] c = looks[Settings.screenScene];
        g.fillGradient(0, 0, w, h * 2 / 5, c[0], c[1]);
        g.fill(0, h * 2 / 5, w, h, c[2]);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // drawn at the menus' own pixel size, which is many times cheaper than real screen pixels
        float k = 1F; // at full screen resolution this was tens of thousands of shapes a frame
        int guiWide = width, guiHigh = height;
        width = Math.round(guiWide * k);
        height = Math.round(guiHigh * k);
        u = Math.max(1F, height / 240F);
        g.pose().pushMatrix();
        g.pose().scale(1F / k, 1F / k);
        picture(g);
        g.pose().popMatrix();
        width = guiWide;
        height = guiHigh;
    }

    private void picture(GuiGraphics g) {
        kind = Settings.screenPose;
        int scenery = Settings.screenScene;
        long now = System.currentTimeMillis();
        double t = now % 3_600_000 / 1000.0;
        int w = width, h = height;
        horizon = h * 40 / 100;
        double yaw = Math.sin(t / 3.6) * 0.55; // the camera swings round and drifts in and out
        eyeFar = 110 + Math.sin(t / 5.3) * 13;
        lensF = 0.35 * h * 110 / 32;

        backdrop(g, scenery, t, yaw);

        Scene3D scene = new Scene3D(g, w / 2.0, horizon);
        scene.camera(yaw, 0, lensF / eyeFar, 0, eyeHigh, 0);
        scene.lens(eyeFar);
        if (scenery == 0 || scenery == 3) grains(g, scene);
        shadow(g, scene, 0, 0, kind == STARTING ? 9 : 12);
        if (scenery == 2) { // nothing grows in space
            character(g, scene, t);
        } else if (scenery == 4) {
            disco(g, scene, t, false);
            character(g, scene, t);
            disco(g, scene, t, true);
        } else {
            for (double[] palm : PALMS) shadow(g, scene, palm[0] + 6, palm[1] + 3, 13);
            for (double[] palm : PALMS) { // those behind you
                if (scene.project(palm[0], eyeHigh, palm[1])[2] <= 0) tree(g, scene, palm, t, scenery);
            }
            character(g, scene, t);
            for (double[] palm : PALMS) { // those between you and the camera
                if (scene.project(palm[0], eyeHigh, palm[1])[2] > 0) tree(g, scene, palm, t, scenery);
            }
        }
        if (scenery == 1) {
            for (int i = 0; i < 130; i++) { // falling snow
                int size = Math.round((1 + i % 3 * 0.5F) * u);
                int sx = (int) Math.floorMod((long) (i * 97 + (Math.sin(t + i) * 8 - yaw * 60) * u), (long) w);
                int sy = (int) Math.floorMod((long) (i * 53 + t * (18 + i % 5 * 9) * u), (long) h);
                disc(g, sx, sy, Math.max(1, size / 2 + 1), 0xE6FFFFFF);
            }
        }

        int says = Settings.screenSays;
        String title = !Settings.screenTitle.isBlank() ? Settings.screenTitle.toUpperCase(java.util.Locale.ROOT)
                : new String[]{"STARTING SOON", "BE RIGHT BACK", "STREAM ENDING", "THANKS FOR WATCHING"}[says];
        String line = !Settings.screenLine.isBlank() ? Settings.screenLine : switch (says) {
            case 0 -> "Grab a snack, we're starting in a moment!";
            case 1 -> kind == TOILET ? "Toilet break, back in a moment!" : "Grab a snack, back in a moment!";
            case 2 -> "That's all for today, see you next time!";
            default -> "Drop a follow so you don't miss the next one!";
        };
        float size = Math.min(h / 55F, (w - 16F) / font.width(title));
        int top = h * 5 / 100;
        for (int d = Math.round(3 * u); d >= 1; d--) big(g, title, w / 2 + d, top + d, size, 0xFF43321A);
        big(g, title, w / 2, top, size, COLORS[Settings.screenColor]);
        int under = top + (int) (size * 10) + Math.round(4 * u);
        float small = Math.min(1.25F * u, (w - 16F) / Math.max(1, font.width(line)));
        big(g, line, w / 2 + Math.round(u), under + Math.round(u), small, 0xFF4A3520);
        big(g, line, w / 2, under, small, 0xFFFFFFFF);

        long left = Math.max(0, (endAt - now + 999) / 1000);
        String time = left > 0 ? String.format("%02d:%02d", left / 60, left % 60) : "ANY SECOND";
        float clock = 4F * u;
        int boxW = (int) (font.width(time) * clock + 24 * u), boxH = (int) (9 * clock + 14 * u),
                boxY = h - boxH - Math.round(16 * u);
        Ui.round(g, w / 2 - boxW / 2, boxY, boxW, boxH, Math.round(8 * u), 0xC8201C14);
        big(g, time, w / 2 + Math.round(2 * u), boxY + Math.round(10 * u), clock, 0xFF000000);
        big(g, time, w / 2, boxY + Math.round(8 * u), clock, 0xFFFFFFFF);
        if (this != behindMenu) {
            big(g, "Esc when you're back", w - (int) ((font.width("Esc when you're back") / 2F + 4) * u * 0.8F),
                    h - Math.round(11 * u), u * 0.8F, 0x90FFFFFF);
        }
    }

    private void character(GuiGraphics g, Scene3D scene, double t) {
        String me = Minecraft.getInstance().getUser().getName();
        boolean custom = Settings.wearing;
        double bite = Math.max(0, Math.sin(t * 2.4)), seat = kind == TOILET ? 7 : 2;
        if (kind == SNACK) {
            for (int i = 0; i < 6; i++) { // a striped towel
                scene.blockNow(new Scene3D.Pose(), -15 + i * 5, 0, -8, -10 + i * 5, 0.5, 13,
                        i % 2 == 0 ? 0xFFE8384F : 0xFFF8F4EC);
            }
        }
        if (kind == TOILET) {
            scene.block(new Scene3D.Pose(), -5, 0, -3, 5, 2, 3, 0xFFD8DCE4);
            scene.block(new Scene3D.Pose(), -6, 2, -4, 6, 5, 4, 0xFFFFFFFF);
            scene.block(new Scene3D.Pose(), -6.5, 5, -4, 6.5, 6, 5, 0xFFE6EAF2);
            scene.block(new Scene3D.Pose(), -7, 4, -9, 7, 18, -4.5, 0xFFF4F6FA);
        }
        boolean dance = Settings.screenDance && kind == STARTING;
        double stroll = kind == STARTING && !dance ? Math.sin(t / 2.1) * 9 : 0;
        double hop = kind == STARTING ? Math.abs(Math.sin(t * (dance ? 8 : 2.6))) * (dance ? 0.7 : 1.2) : 0;
        if (!custom) {
            if (kind == STARTING) {
                if (dance) scene.orangeJustice(me, new Scene3D.Pose().move(0, hop, 0), t);
                else scene.waving(me, new Scene3D.Pose().move(stroll, hop, 0).turnY(Math.cos(t / 2.1) * 0.35),
                        Math.sin(t * 5.2) * 0.22, Math.sin(t * 7) * 0.45);
            } else {
                scene.sitting(me, new Scene3D.Pose().move(0, seat + Math.sin(t * 2) * 0.15, 0), kind == TOILET
                        ? Math.PI / 2 + Math.sin(t * 3) * 0.12 : Math.sin(t * 2.2) * 0.06,
                        kind == TOILET ? 0.8 + Math.sin(t * 1.3) * 0.15 : 1.1 + bite * 1.2);
            }
        }
        scene.flush();
        double[] feet = scene.project(stroll, hop, 0), head = scene.project(stroll, hop + 36, 0);
        double unit = (feet[1] - head[1]) / 36;
        int mid = (int) feet[0], floor = (int) scene.project(0, 0, 0)[1];
        if (custom) { // your picked character, walking on the spot
            int tall = (int) (40 * unit), wide = tall * Skins.WIDE / Skins.TALL;
            int up = kind == TOILET ? (int) (3 * unit) : (int) (floor - feet[1]);
            int frame = kind == STARTING ? new int[]{0, 1, 2, 1}[(int) (t * 6) % 4] : 0;
            Skins.blit(g, Settings.character, frame, mid - wide / 2,
                    (int) (floor - up - tall * Skins.FEET / (double) Skins.TALL), wide, tall);
            if (kind == TOILET) { // the front of the bowl covers their legs
                g.fill((int) (mid - 8 * unit), (int) (floor - 10 * unit), (int) (mid + 8 * unit), (int) (floor - 8 * unit), 0xFFE6EAF2);
                g.fill((int) (mid - 7 * unit), (int) (floor - 8 * unit), (int) (mid + 7 * unit), (int) (floor - 3 * unit), 0xFFFFFFFF);
                g.fill((int) (mid - 5 * unit), (int) (floor - 3 * unit), (int) (mid + 5 * unit), floor, 0xFFD8DCE4);
            }
        }
        if (kind == SNACK) { // a cookie going up for another bite
            double[] hand = scene.project(-6, seat + 10 + (bite * 6 - 2), 9 - bite * 3);
            int sx = custom ? (int) (mid + 9 * unit) : (int) hand[0];
            int sy = custom ? (int) (floor - (14 + bite * 8) * unit) : (int) hand[1];
            int r = (int) (3 * unit);
            disc(g, sx, sy, r, 0xFFD99A4E);
            for (int i = 0; i < 6; i++) {
                int dx = (int) (Math.cos(i * 2.4) * r * 0.55), dy = (int) (Math.sin(i * 2.4) * r * 0.55);
                disc(g, sx + dx, sy + dy, Math.max(1, r / 6), 0xFF5A3418);
            }
        }
    }

    /** A circle lying on the sand, drawn row by row so it has true perspective and stays cheap. */
    private void ground(GuiGraphics g, double cx, double cz, double radius, int color) {
        for (int row = horizon + 1; row < height; row++) {
            double depth = lensF * eyeHigh / (row - horizon + 0.5), z = eyeFar - depth - cz;
            if (Math.abs(z) >= radius) continue;
            int half = (int) Math.round(Math.sqrt(radius * radius - z * z) * lensF / depth);
            int mid = (int) Math.round(width / 2.0 + cx * lensF / depth);
            g.fill(Math.max(0, mid - half), row, Math.min(width, mid + half), row + 1, color);
        }
    }

    private void shadow(GuiGraphics g, Scene3D scene, double x, double z, double radius) {
        double[] c = scene.project(x, 0, z);
        double far = eyeFar - c[2];
        if (far < 20) return;
        int rx = (int) (radius * lensF / far), ry = (int) Math.max(1, rx * eyeHigh / far);
        for (int i = -ry; i < ry; i++) {
            double f = (i + 0.5) / ry;
            int half = (int) Math.round(rx * Math.sqrt(Math.max(0, 1 - f * f)));
            g.fill((int) c[0] - half, (int) c[1] + i, (int) c[0] + half, (int) c[1] + i + 1, 0x38704818);
        }
    }

    private void palm(GuiGraphics g, Scene3D scene, double[] p, double t) {
        if (eyeFar - scene.project(p[0], eyeHigh, p[1])[2] < 32) return; // too close to the camera
        double x = p[0], z = p[1], tall = p[2], lean = p[3];
        double sway = Math.sin(t * 0.9 + x) * 1.2;
        double[] below = scene.project(x, 0, z);
        double wide = 3.2;
        for (int i = 1; i <= 11; i++) { // a tapering trunk in rings, lit on the left
            double q = i / 11.0;
            double[] above = scene.project(x + lean * q * q + sway * q * q, tall * q, z);
            double a = wide * lensF / (eyeFar - below[2]), b = (wide - 0.16) * lensF / (eyeFar - above[2]);
            wide -= 0.16;
            int dark = i % 2 == 0 ? 0xFF6A4A2E : 0xFF5C3F27, light = i % 2 == 0 ? 0xFF96704A : 0xFF84613E;
            triangle(g, below[0] - a, below[1], below[0] + a, below[1], above[0] + b, above[1], dark);
            triangle(g, below[0] - a, below[1], above[0] + b, above[1], above[0] - b, above[1], dark);
            triangle(g, below[0] - a, below[1], below[0], below[1], above[0], above[1], light);
            triangle(g, below[0] - a, below[1], above[0], above[1], above[0] - b, above[1], light);
            below = above;
        }
        double tx = x + lean + sway, ty = tall;
        for (int leaf = 0; leaf < 7; leaf++) {
            double turn = leaf * Math.PI * 2 / 7 + 0.3 + x, dx = Math.cos(turn), dz = Math.sin(turn);
            double droop = -9 + Math.sin(t * 1.7 + leaf + x) * 1.3 + (leaf % 2) * 4;
            int color = leaf % 3 == 0 ? 0xFF4DB955 : leaf % 3 == 1 ? 0xFF3A9C45 : 0xFF2C7F3A;
            int shaded = 0xFF000000 | (color >> 1 & 0x7F7F7F) + (color >> 2 & 0x3F3F3F);
            double[] last = scene.project(tx, ty, z);
            for (int i = 1; i <= 5; i++) { // a curved spine with a pair of leaflets at every step
                double q = i / 5.0, far = 25 * q, up = 11 * Math.sin(q * Math.PI) + droop * q * q;
                double[] next = scene.project(tx + dx * far, ty + up, z + dz * far);
                double broad = 7.5 * Math.sin((q * 0.85 + 0.08) * Math.PI);
                for (int side = -1; side <= 1; side += 2) {
                    double[] tip = scene.project(tx + dx * (far + 3) - dz * broad * side, ty + up - 2.6,
                            z + dz * (far + 3) + dx * broad * side);
                    triangle(g, last[0], last[1], next[0], next[1], tip[0], tip[1], side < 0 ? color : shaded);
                }
                last = next;
            }
        }
        for (int i = 0; i < 3; i++) { // coconuts
            double[] nut = scene.project(tx + (i - 1) * 2.6, ty - 2 - (i % 2) * 1.5, z + 1.5);
            int r = (int) (2.1 * lensF / (eyeFar - nut[2]));
            disc(g, (int) nut[0], (int) nut[1], r, 0xFF5A3A1E);
            disc(g, (int) nut[0] - r / 3, (int) nut[1] - r / 3, r / 3, 0xFF8A6236);
        }
    }

    /** Specks of darker and lighter sand, so the ground isn't one flat colour. */
    private void grains(GuiGraphics g, Scene3D scene) {
        for (int i = 0; i < 110; i++) {
            double turn = i * 2.39996, out = 82 * Math.sqrt((i + 0.5) / 110);
            double[] c = scene.project(Math.cos(turn) * out, 0, Math.sin(turn) * out);
            if (eyeFar - c[2] < 35 || c[1] <= horizon + 2) continue;
            double big = (0.25 + i % 4 * 0.12) * lensF / (eyeFar - c[2]);
            int rx = (int) Math.max(1, big), ry = (int) Math.max(1, big * 0.45);
            g.fill((int) c[0] - rx, (int) c[1] - ry, (int) c[0] + rx, (int) c[1] + ry,
                    i % 5 == 0 ? 0x90FFFFF0 : 0x50A87838);
        }
    }

    private void triangle(GuiGraphics g, double ax, double ay, double bx, double by, double cx, double cy, int color) {
        int from = (int) Math.max(0, Math.floor(Math.min(ay, Math.min(by, cy))));
        int to = (int) Math.min(height, Math.ceil(Math.max(ay, Math.max(by, cy))));
        double[][] p = {{ax, ay}, {bx, by}, {cx, cy}};
        for (int row = from; row < to; row += 2) { // two rows at a time
            double y = row + 1, low = 1e9, high = -1e9;
            for (int i = 0; i < 3; i++) {
                double[] a = p[i], b = p[(i + 1) % 3];
                if ((a[1] <= y) == (b[1] <= y)) continue;
                double x = a[0] + (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]);
                low = Math.min(low, x);
                high = Math.max(high, x);
            }
            if (high > low) g.fill((int) Math.round(low), row, (int) Math.max(Math.round(high), Math.round(low) + 1), Math.min(row + 2, to), color);
        }
    }

    private void big(GuiGraphics g, String text, int x, int y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawString(font, text, -font.width(text) / 2, 0, color, false);
        g.pose().popMatrix();
    }

    private static void disc(GuiGraphics g, int x, int y, int r, int color) {
        for (int i = -r; i < r; i++) {
            int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - (i + 0.5) * (i + 0.5))));
            g.fill(x - half, y + i, x + half, y + i + 1, color);
        }
    }

    private void backdrop(GuiGraphics g, int scenery, double t, double yaw) {
        int w = width, h = height;
        int[][] sky = {{0xFFFFB076, 0xFFFFE2A8}, {0xFF8FB4D8, 0xFFE8F2FA}, {0xFF03020E, 0xFF1C1040},
                {0xFF2E96EC, 0xFFC4ECFF}, {0xFF12041F, 0xFF3A0C58}};
        g.fillGradient(0, 0, w, horizon, sky[scenery][0], sky[scenery][1]);
        int sunX = (int) (w / 2 + w * 0.3 - yaw * w * 0.5);
        if (scenery == 0 || scenery == 3) {
            disc(g, sunX, horizon - h / 9, h / 9, 0x40FFF0C0);
            disc(g, sunX, horizon - h / 9, h / 14, scenery == 0 ? 0xFFFFF0B8 : 0xFFFFE45C);
        }
        if (scenery == 2) {
            g.fillGradient(0, horizon, w, h, 0xFF1C1040, 0xFF03020E);
            for (int i = 0; i < 160; i++) {
                int sx = (int) Math.floorMod((long) (i * 149 - yaw * (60 + i % 3 * 50)), (long) w), sy = i * 83 % h;
                int a = (int) (150 + 105 * Math.sin(t * 2 + i));
                disc(g, sx, sy, Math.max(1, Math.round((i % 11 == 0 ? 1.3F : 0.6F) * u)), a << 24 | 0xFFFFFF);
            }
            disc(g, sunX, horizon - h / 8, h / 10, 0xFF3A6CD8);
            disc(g, sunX - h / 30, horizon - h / 8 - h / 30, h / 20, 0x8060C878);
            ground(g, 0, 0, 74, 0xFF55586A);
            ground(g, 0, 0, 68, 0xFF80849A);
            ground(g, -30, -20, 13, 0xFF6A6E82);
            ground(g, 34, 18, 10, 0xFF6A6E82);
            ground(g, 14, -38, 8, 0xFF6A6E82);
            return;
        }
        if (scenery == 4) {
            for (int beam = 0; beam < 6; beam++) { // spotlights sweeping
                int color = java.awt.Color.HSBtoRGB((float) (beam / 6.0 + t / 9), 0.8F, 1F) & 0xFFFFFF;
                double reach = Math.sin(t * 1.3 + beam * 1.7) * w * 0.35;
                for (int row = 0; row < horizon; row += 3) {
                    double q = row / (double) horizon;
                    int mid = (int) (w * (beam + 0.5) / 6 + reach * q), half = 2 + (int) (q * w / 22);
                    g.fill(mid - half, row, mid + half, row + 3, 0x30000000 | color);
                }
            }
            g.fillGradient(0, horizon, w, h, 0xFF22063A, 0xFF0A0214);
            return;
        }
        for (int i = 0; i < 4; i++) { // soft clouds
            int cx = (int) Math.floorMod((long) ((t * (4 + i) + i * 211 - yaw * 90) * u), (long) (w + 160 * u)) - (int) (80 * u);
            int cy = h / 16 + i * 29 % (h / 5);
            disc(g, cx, cy, h / 26, 0x70FFFFFF);
            disc(g, cx + h / 22, cy - h / 60, h / 19, 0x70FFFFFF);
            disc(g, cx + h / 10, cy, h / 28, 0x70FFFFFF);
        }
        if (scenery == 1) { // snowfields and far hills
            for (int i = 0; i < 6; i++) {
                int cx = (int) (i * w / 4.5 - (yaw * 70 + 20) * u);
                disc(g, cx, horizon + h / 14, h / 7, 0xFFCBDCEC);
            }
            g.fillGradient(0, horizon, w, h, 0xFFD6E6F4, 0xFFF8FCFF);
            ground(g, 0, 0, 60, 0xFFFFFFFF);
            return;
        }
        g.fillGradient(0, horizon, w, h, scenery == 0 ? 0xFF8FC4BE : 0xFF1478C8, scenery == 0 ? 0xFF5FA8B0 : 0xFF2FC4D8);
        for (int i = 0; i < 70; i++) { // glints, closer together toward the horizon
            double q = (i * 37 % 100) / 100.0;
            int gy = horizon + 1 + (int) (q * q * (h - horizon));
            int len = (int) ((3 + q * 22) * u);
            int gx = (int) Math.floorMod((long) (i * 131 + (t * (3 + q * 18) - yaw * 140 * q) * u), (long) (w + len)) - len;
            g.fill(gx, gy, gx + len, gy + Math.max(1, Math.round((float) q * 1.5F * u)), 0x80FFF4DC);
        }
        for (int i = 0; i < 26; i++) { // the sun broken up on the water
            double q = i / 26.0;
            int gy = horizon + (int) (q * h * 0.22);
            int half = (int) ((4 + q * 30 + Math.sin(t * 3 + i * 1.9) * 7) * u);
            if (half > 0) g.fill(sunX - half, gy, sunX + half, gy + Math.max(1, Math.round(2 * u)), 0x55FFF0B0);
        }
        int foam = (int) (Math.sin(t * 1.6) * 2);
        if (scenery == 0) { // a round island
            ground(g, 0, 0, 100 + foam, 0xB0FFFFFF);
            ground(g, 0, 0, 95, 0xFFE9C887);
            ground(g, 0, 0, 86, 0xFFF4D99C);
            ground(g, 0, 0, 42, 0xFFFCE6B0);
        } else { // a long shore: a circle so big that its edge is nearly straight
            ground(g, 0, 300, 372 + foam * 2, 0xB0FFFFFF);
            ground(g, 0, 300, 366, 0xFFD9AE63);
            ground(g, 0, 300, 352, 0xFFF6DCA0);
        }
    }

    /** A lit dance floor, and a mirror ball above it. */
    private void disco(GuiGraphics g, Scene3D scene, double t, boolean over) {
        if (over) {
            double[] ball = scene.project(0, 58, -10);
            int r = height / 22, x = (int) ball[0], y = (int) ball[1];
            g.fill(x, 0, x + Math.round(u), y, 0xFF888898);
            disc(g, x, y, r, 0xFFB8C0D8);
            for (int i = 0; i < 14; i++) {
                int dx = (int) (Math.sin(i * 2.1 + t * 2) * r * 0.75), dy = (int) (Math.cos(i * 3.7) * r * 0.75);
                disc(g, x + dx, y + dy, Math.max(1, r / 7), i % 2 == 0 ? 0xFFFFFFFF : 0xFF6C7898);
            }
            return;
        }
        for (int i = -4; i < 4; i++) {
            for (int j = -4; j < 4; j++) {
                float hue = Math.floorMod(i * 3 + j * 5 + (int) (t * 2.5), 12) / 12F;
                int color = 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.8F, (i + j) % 2 == 0 ? 0.95F : 0.55F) & 0xFFFFFF;
                double[] a = scene.project(i * 13, 0, j * 13), b = scene.project(i * 13 + 12, 0, j * 13),
                        c = scene.project(i * 13 + 12, 0, j * 13 + 12), d = scene.project(i * 13, 0, j * 13 + 12);
                triangle(g, a[0], a[1], b[0], b[1], c[0], c[1], color);
                triangle(g, a[0], a[1], c[0], c[1], d[0], d[1], color);
            }
        }
    }

    private void tree(GuiGraphics g, Scene3D scene, double[] p, double t, int scenery) {
        if (scenery != 1) {
            palm(g, scene, p, t);
            return;
        }
        if (eyeFar - scene.project(p[0], eyeHigh, p[1])[2] < 32) return; // too close to the camera
        double[] foot = scene.project(p[0], 0, p[1]), top = scene.project(p[0], 8, p[1]);
        g.fill((int) (foot[0] - 3 * u), (int) top[1], (int) (foot[0] + 3 * u), (int) foot[1], 0xFF6A4A2E);
        double scale = lensF / (eyeFar - top[2]);
        for (int tier = 0; tier < 3; tier++) { // a pine with snow on each branch
            double[] low = scene.project(p[0], 7 + tier * 9, p[1]), peak = scene.project(p[0], 22 + tier * 10, p[1]);
            double wide = (13 - tier * 3) * scale;
            triangle(g, low[0] - wide, low[1], low[0] + wide, low[1], peak[0], peak[1], 0xFF2C6A4A);
            triangle(g, peak[0] - wide * 0.4, peak[1] + (low[1] - peak[1]) * 0.4, peak[0] + wide * 0.4,
                    peak[1] + (low[1] - peak[1]) * 0.4, peak[0], peak[1], 0xFFF4FAFF);
        }
    }
}

