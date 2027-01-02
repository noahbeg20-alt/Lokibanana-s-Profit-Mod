package me.donutprofit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

/** The Cosmetics tab: end crystal looks, PvP item looks, capes, wings and accessories. Only you see them. */
public final class Cosmetics {
    private static final String[] PAGES = {"Crystals", "PvP", "Capes", "Wings", "Accessories"};
    private static final String PACK = "LokisLooks";
    private static int page;
    private static String problem = "";

    static void draw(MenuScreen m, GuiGraphics g, int x, int y, int w) {
        int fifth = (w - 12) / 5;
        for (int i = 0; i < PAGES.length; i++) {
            int pick = i;
            m.button(g, x + i * (fifth + 3), y, fifth, PAGES[i], page == i, () -> page = pick);
        }
        int quarter = (w - 12) / 4;
        var font = Minecraft.getInstance().font;
        int top = y + 20;
        if (page < 2) {
            String[] names = page == 0 ? LookArt.CRYSTALS : LookArt.PVP;
            int now = page == 0 ? Settings.crystalLook : Settings.pvpLook;
            for (int i = 0; i <= names.length; i++) { // 0 is the game's own
                int pick = i;
                int bx = x + i % 4 * (quarter + 4), by = top + i / 4 * 16;
                m.button(g, bx, by, quarter, i == 0 ? "Normal" : names[i - 1], now == i, () -> choose(pick));
                if (i > 0) g.fill(bx + 1, by + 2, bx + 3, by + 12, page == 0 ? LookArt.crystalColor(i - 1) : LookArt.main(i - 1));
            }
            g.drawString(font, problem.isEmpty() ? "Picking one reloads your textures" : problem,
                    x, top + (names.length / 4 + 1) * 16 + 2, Ui.DIM);
            return;
        }
        if (page == 4) {
            accessories(m, g, x, top, w);
            return;
        }
        boolean capes = page == 2;
        String[] names = capes ? WearShapes.CAPES : WearShapes.WINGS;
        int now = capes ? Settings.cape : Settings.wings;
        int wide = w - 108, third = (wide - 8) / 3;
        for (int i = 0; i <= names.length; i++) {
            int pick = i;
            m.button(g, x + i % 3 * (third + 4), top + i / 3 * 16, third, i == 0 ? "None" : names[i - 1], now == i, () -> {
                if (capes) Settings.cape = pick;
                else Settings.wings = pick;
                Settings.save();
            });
        }
        fitting(g, x + w - 104, top);
    }

    private static void accessories(MenuScreen m, GuiGraphics g, int x, int top, int w) {
        int wide = w - 108, half = (wide - 4) / 2;
        for (int i = 0; i <= WearShapes.HEADS.length; i++) {
            int pick = i;
            m.button(g, x + i % 2 * (half + 4), top + i / 2 * 16, half, i == 0 ? "None" : WearShapes.HEADS[i - 1],
                    Settings.headwear == i, () -> {
                        Settings.headwear = pick;
                        Settings.save();
                    });
        }
        m.button(g, x + half + 4, top + 96, half, "Cat Tail", Settings.catTail, () -> {
            Settings.catTail = !Settings.catTail;
            Settings.save();
        });
        fitting(g, x + w - 104, top);
    }

    /** Your own skin wearing everything you have picked, turning all the way round. */
    private static void fitting(GuiGraphics g, int x, int top) {
        Minecraft mc = Minecraft.getInstance();
        int w = 104, h = 136;
        Ui.round(g, x, top, w, h, 0xB0202830);
        long now = System.currentTimeMillis();
        double age = now % 600_000 / 50.0, angle = now % 7_000 / 7_000.0 * Math.PI * 2;
        double scale = Settings.wings > 0 ? 1.55 : 2.6;
        Scene3D s = new Scene3D(g, x + w / 2.0, top + h - 20);
        g.enableScissor(x + 1, top + 1, x + w - 1, top + h - 14);
        s.stillHeads = true;
        s.camera(0, 0, scale, 0, 0, 0);
        Scene3D.Pose stand = new Scene3D.Pose().turnY(angle);
        s.playerSteady(mc.getUser().getName(), stand, 0, 0);
        List<WearShapes.Piece> worn = new java.util.ArrayList<>();
        if (Settings.cape > 0) worn.addAll(WearShapes.cape(Settings.cape - 1, null, age));
        if (Settings.wings > 0) worn.addAll(WearShapes.wings(Settings.wings - 1, 0, age));
        if (Settings.headwear > 0) worn.addAll(WearShapes.head(Settings.headwear - 1, age));
        if (Settings.catTail) worn.addAll(WearShapes.tail(Settings.headwear - 1, age));
        for (WearShapes.Piece p : worn) s.piece(stand, p);
        s.flush();
        g.disableScissor();
        g.drawCenteredString(mc.font, "F5 to see in game", x + w / 2, top + h - 12, Ui.DIM);
        String me = mc.getUser().getName();
        net.minecraft.network.chat.Component tag = Ranks.styled(me);
        g.drawCenteredString(mc.font, tag != null ? tag : net.minecraft.network.chat.Component.literal(me),
                x + w / 2, top + 5, 0xFFFFFFFF);
    }

    /** One four-cornered piece on screen, a row of pixels at a time. */
    static void fill(GuiGraphics g, double[] x, double[] y, int color) {
        // Most pieces are slanted boxes: one stretched square draws the whole of one, not a strip per row.
        if (Math.abs(x[0] + x[2] - x[1] - x[3]) < 1.5 && Math.abs(y[0] + y[2] - y[1] - y[3]) < 1.5) {
            double ux = x[1] - x[0], uy = y[1] - y[0], vx = x[3] - x[0], vy = y[3] - y[0];
            if (ux * vy - uy * vx < 0) { // the back of a piece: swap the edges so it still faces us
                double sx = ux, sy = uy;
                ux = vx;
                uy = vy;
                vx = sx;
                vy = sy;
            }
            if (ux * vy - uy * vx > 6) { // thinner than that is drawn the careful way
                g.pose().pushMatrix();
                g.pose().mul(new org.joml.Matrix3x2f((float) (ux / 64), (float) (uy / 64), (float) (vx / 64),
                        (float) (vy / 64), (float) x[0], (float) y[0]));
                g.fill(0, 0, 64, 64, color);
                g.pose().popMatrix();
                return;
            }
        }
        double low = Math.min(Math.min(y[0], y[1]), Math.min(y[2], y[3]));
        double high = Math.max(Math.max(y[0], y[1]), Math.max(y[2], y[3]));
        int from = (int) Math.round(low), to = Math.max(from + 1, (int) Math.round(high));
        for (int row = from; row < to; row += 2) { // two at a time is half the work
            double at = Math.max(low, Math.min(high, row + 1.0)), left = 1e9, right = -1e9;
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                if (at < Math.min(y[i], y[j]) || at > Math.max(y[i], y[j]) || y[i] == y[j]) continue;
                double cross = x[i] + (x[j] - x[i]) * (at - y[i]) / (y[j] - y[i]);
                left = Math.min(left, cross);
                right = Math.max(right, cross);
            }
            if (right < left) continue;
            int l = (int) Math.round(left);
            g.fill(l, row, Math.max(l + 1, (int) Math.round(right)), Math.min(to, row + 2), color);
        }
    }

    private static void choose(int pick) {
        if (page == 0) Settings.crystalLook = pick;
        else Settings.pvpLook = pick;
        Settings.save();
        try {
            apply();
            problem = "";
        } catch (IOException | RuntimeException e) {
            problem = "Could not change textures";
        }
    }

    /** Writes the chosen looks as a small resource pack of our own, then switches it on or off. */
    private static void apply() throws IOException {
        Minecraft mc = Minecraft.getInstance();
        Path pack = mc.getResourcePackDirectory().resolve(PACK);
        if (Files.exists(pack)) {
            try (Stream<Path> old = Files.walk(pack)) {
                for (Path p : old.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
            }
        }
        int crystal = Settings.crystalLook - 1, pvp = Settings.pvpLook - 1;
        boolean wanted = crystal >= 0 || pvp >= 0;
        if (wanted) {
            Path textures = pack.resolve("assets/minecraft/textures");
            Files.createDirectories(textures.resolve("item"));
            Files.createDirectories(textures.resolve("entity/end_crystal"));
            Files.writeString(pack.resolve("pack.mcmeta"),
                    "{\"pack\":{\"description\":\"Loki's looks\",\"min_format\":75,\"max_format\":75}}");
            if (crystal >= 0) {
                Files.write(textures.resolve("entity/end_crystal/end_crystal.png"),
                        LookArt.png(LookArt.crystal(crystal), LookArt.CW, LookArt.CH));
            }
            for (String item : LookArt.ITEMS) {
                boolean isCrystal = item.equals("end_crystal");
                int look = isCrystal && crystal >= 0 ? nearest(crystal) : pvp;
                if (look < 0) continue;
                Files.write(textures.resolve("item/" + item + ".png"),
                        LookArt.png(LookArt.item(item, look), LookArt.SIZE, LookArt.SIZE));
            }
        }
        var repo = mc.getResourcePackRepository();
        repo.reload();
        String id = "file/" + PACK;
        boolean on = repo.getSelectedIds().contains(id);
        if (wanted && !on) repo.addPack(id);
        if (!wanted && on) repo.removePack(id);
        if (wanted != on) mc.options.updateResourcePacks(repo);
        else if (wanted) mc.reloadResourcePacks();
    }

    /** The PvP colours closest to a crystal's, so the one in your hand matches the one you place. */
    private static int nearest(int crystal) {
        int c = LookArt.crystalColor(crystal), best = 0, far = Integer.MAX_VALUE;
        for (int i = 0; i < LookArt.PVP.length - 1; i++) {
            int m = LookArt.main(i), d = 0;
            for (int s = 0; s <= 16; s += 8) d += Math.abs((c >> s & 255) - (m >> s & 255));
            if (d < far) {
                far = d;
                best = i;
            }
        }
        return best;
    }

    private static WearShapes.Cloth cloth = new WearShapes.Cloth();
    private static long clothAt;
    private static float clothYaw;

    /** Moves the cape on by however long it has been, using how your player is really moving. */
    private static WearShapes.Cloth simulate(net.minecraft.client.player.LocalPlayer player) {
        long now = System.nanoTime();
        double seconds = (now - clothAt) / 1e9;
        float yaw = player.yBodyRot;
        if (seconds > 0.5) { // just put on, or not drawn for a while: start it hanging
            cloth = new WearShapes.Cloth();
            seconds = 0;
            clothYaw = yaw;
        }
        var move = player.getDeltaMovement();
        double r = Math.toRadians(yaw), fast = 20 * 16 / 0.9375; // blocks a tick to skin pixels a second
        double side = (move.x * Math.cos(r) + move.z * Math.sin(r)) * fast;
        double forward = (-move.x * Math.sin(r) + move.z * Math.cos(r)) * fast;
        double up = player.onGround() ? 0 : move.y * fast;
        float turned = (yaw - clothYaw + 540F) % 360F - 180F;
        cloth.step(seconds, side, up, forward, Math.toRadians(turned), player.isCrouching());
        clothAt = now;
        clothYaw = yaw;
        return cloth;
    }

    /** Draws what you picked on your own player, over your normal skin. */
    public static void wear(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector out) {
        var player = Minecraft.getInstance().player;
        boolean back = Settings.cape + Settings.wings > 0 || Settings.catTail;
        if (!back && Settings.headwear == 0 || player == null || player.isInvisible()) return;
        if (!(state instanceof AvatarRenderState avatar) || avatar.id != player.getId()) return;
        if (player.isSleeping() || player.isSwimming() || player.isFallFlying()) return; // lying flat
        boolean elytra = player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        boolean crouch = player.isCrouching();
        double walk = Math.min(1, state.walkAnimationSpeed * 1.1), age = state.ageInTicks;
        int light = state.lightCoords;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-state.bodyRot));
        pose.scale(0.9375F / 16, 0.9375F / 16, 0.9375F / 16);
        if (back) {
            pose.pushPose();
            if (Settings.cape > 0 && !elytra) { // the cloth does its own sneaking
                Skins.flat(pose, out, light, WearShapes.cape(Settings.cape - 1, simulate(player), age));
            }
            if (crouch) { // lean with the back
                pose.translate(0F, 20.8F, 0F);
                pose.mulPose(Axis.XP.rotation(0.5F));
                pose.translate(0F, -24F, 0F);
            }
            if (Settings.wings > 0 && !elytra) Skins.flat(pose, out, light, WearShapes.wings(Settings.wings - 1, walk, age));
            if (Settings.catTail) Skins.flat(pose, out, light, WearShapes.tail(Settings.headwear - 1, age));
            pose.popPose();
        }
        if (Settings.headwear > 0) { // turns and nods with your head
            pose.translate(0F, crouch ? 19.8F : 24F, 0F);
            pose.mulPose(Axis.YP.rotationDegrees(-state.yRot));
            pose.mulPose(Axis.XP.rotationDegrees(state.xRot));
            pose.translate(0F, -24F, 0F);
            Skins.flat(pose, out, light, WearShapes.head(Settings.headwear - 1, age));
        }
        pose.popPose();
    }
}
