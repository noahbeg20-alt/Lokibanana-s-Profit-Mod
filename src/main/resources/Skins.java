package me.donutprofit;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Arrays;
import java.util.ArrayList;
import com.mojang.math.Axis;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Seventy goofy characters. The one you wear is a 3D model that walks; the sheet of pictures of them,
 * sixteen across and four to each, is for the Skins tab.
 * The one picked is worn by your own player, which only you can see.
 */
public final class Skins {
    static final String[] NAMES = {
            "Tom the Tomato", "Benny Banana", "Pete the Pickle", "Olly Onion",
            "Carl Carrot", "Brock Oli", "Mel Melon", "Polly Pineapple",
            "Sally Strawberry", "Lenny Lemon", "Gary Grape", "Andy Avocado",
            "Chilli Charlie", "Pumpkin Pat", "Eggbert", "Fried Freddie",
            "Toasty Tim", "Cheesy Chaz", "Pizza Pablo", "Donny Donut",
            "Cookie Chris", "Cara Cupcake", "Corny Colin", "Frank Furter",
            "Burger Bob", "Tony Taco", "Sushi Sue", "Milky Mike",
            "Sid Soda", "Bella Boba", "Izzy Ice Cream", "Max Mallow",
            "Jess Jelly", "Murray Mushroom", "Cactus Jack", "Potato Phil",
            "Cobby Corn", "Rocky Rock", "Clive Cloud", "Sunny Sam",
            "Luna Moon", "Stu Star", "Gus Ghost", "Sol Slime",
            "Ken Cone", "Rita Roll", "Sonny Sock", "Barry Bin",
            "Rick Brick", "Lou Bulb",
            "Pip the Pea", "Bolt the Robot", "Ninja Nico", "Astro Ava", "Percy Penguin", "Freddo Frog", "Derek Duck", "Barney Bear", "Mittens Cat", "Bamboo Bo", "Zed the Alien", "Skully", "Wally Wizard", "Sir Kev", "Shaun Shark", "Chilly the Snowman", "Dex Dino", "Bo Bunny", "Axel Axolotl", "Buzz Bee"};
    static final int WIDE = 128, TALL = 144, FEET = 138, ROWS = 18; // one picture, and where its shoes touch the ground
    static final Identifier SHEET = Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/skins.png");
    private static final int PER_PAGE = 10;
    private static int page;
    private static final int[] WALK = {0, 1, 2, 1};

    /** Picture 0 to 3; 1 is standing still. */
    static void blit(GuiGraphics g, int who, int frame, int x, int y, int w, int h) {
        int n = who * 4 + frame;
        g.blit(RenderPipelines.GUI_TEXTURED, SHEET, x, y, n % 16 * WIDE, n / 16 * TALL, w, h, WIDE, TALL,
                16 * WIDE, ROWS * TALL);
    }

    static void page(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom) {
        int pages = (NAMES.length + PER_PAGE - 1) / PER_PAGE;
        int third = (w - 8) / 3;
        m.button(g, x, y, third, "Wearing: " + (Settings.wearing ? "On" : "Off"), Settings.wearing, () -> {
            Settings.wearing = !Settings.wearing;
            Settings.save();
        });
        m.button(g, x + third + 4, y, third, "< Back", false, () -> page = (page + pages - 1) % pages);
        m.button(g, x + (third + 4) * 2, y, third, "Next " + (page + 1) + "/" + pages + " >", false,
                () -> page = (page + 1) % pages);

        int top = y + 18, cellW = (w - 16) / 5, cellH = (bottom - top - 4) / 2;
        long time = System.currentTimeMillis();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < NAMES.length; i++) {
            int who = page * PER_PAGE + i;
            int cx = x + i % 5 * (cellW + 4), cy = top + i / 5 * (cellH + 4);
            boolean picked = Settings.wearing && Settings.character == who;
            m.tile(g, cx, cy, cellW, cellH, picked, () -> {
                Settings.character = who;
                Settings.wearing = true;
                Settings.save();
            });
            int tall = cellH - 12, wide = tall * WIDE / TALL;
            if (wide > cellW - 4) {
                wide = cellW - 4;
                tall = wide * TALL / WIDE;
            }
            blit(g, who, picked ? WALK[(int) (time / 150 % 4)] : 1, cx + (cellW - wide) / 2, cy + 2, wide, tall);
            String name = NAMES[who];
            float fit = Math.min(0.75F, (cellW - 4) / (float) font.width(name));
            g.pose().pushMatrix();
            g.pose().translate(cx + cellW / 2F, cy + cellH - 9);
            g.pose().scale(fit, fit);
            g.drawCenteredString(font, name, 0, 0, picked ? 0xFFFFD23F : Ui.TEXT);
            g.pose().popMatrix();
        }
    }

    /** How big each one is next to the rest: the pea is tiny. */
    static float size(int who) {
        return NAMES[who].equals("Pip the Pea") ? 0.45F : 1F;
    }

    // ---------- the 3D character you wear ----------

    private static final float BLOCKS = 1.8F / 31F; // one unit of a character, in blocks: about as tall as a player
    private static final float WHITE_U = 15.5F / 16F, WHITE_V = (ROWS - 0.5F) / ROWS; // a white patch on the sheet

    /** A four-cornered piece: corners and the way each faces, as x y z nx ny nz, and a colour for each corner. */
    private record Quad(float[] v, int[] color) {}

    /** What the walking arms and legs need to know about a character. */
    private record Shape(List<Quad> body, int main, int limb, int shoe, double armOut, double armHigh, double hip) {}

    private static final Shape[] SHAPES = new Shape[NAMES.length];

    /** Draws the character where your own player would be. True if it did, so the player should not be drawn. */
    public static boolean wear(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector out,
                               CameraRenderState camera) {
        var player = Minecraft.getInstance().player;
        if (!Settings.wearing || player == null || player.isInvisible()) return false;
        if (!(state instanceof AvatarRenderState avatar) || avatar.id != player.getId()) return false;

        Shape shape = shape(Settings.character);
        double walk = Math.min(1, state.walkAnimationSpeed * 1.1), step = state.walkAnimationPos * 0.6662;
        // how far into swimming and into gliding, 0 to 1, read from your own player
        float partial = Math.max(0F, Math.min(1F, state.ageInTicks - player.tickCount));
        double fly = 0;
        if (player.isFallFlying()) {
            double t = player.getFallFlyingTicks() + partial;
            fly = Math.max(0, Math.min(1, t * t / 100));
        }
        double swim = fly > 0 ? 0 : player.getSwimAmount(partial);
        boolean tread = fly == 0 && swim == 0 && player.isInWater() && !player.onGround();
        boolean wings = player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        List<Quad> quads = figure(shape, step, walk, state.ageInTicks, swim, fly, wings, tread);
        int light = state.lightCoords;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-state.bodyRot)); // face the way you face
        float big = size(Settings.character);
        double flat = Math.max(swim, fly);
        if (flat > 0) { // tip over about the middle, head first, following where you look
            double look = fly > 0 || player.isInWater() ? player.getXRot() : 0;
            float middle = top(shape) * BLOCKS * big / 2F;
            pose.translate(0F, (float) (middle + (0.35 - middle) * flat), 0F);
            pose.mulPose(Axis.XP.rotationDegrees((float) (flat * (90 + look))));
            pose.translate(0F, -middle, 0F);
        }
        pose.scale(BLOCKS * big, BLOCKS * big, BLOCKS * big);
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(SHEET), (at, buffer) -> {
            for (Quad q : quads) {
                for (int i = 0; i < 24; i += 6) corner(buffer, at, q.v(), i, q.color()[i / 6], light);
            }
        });
        pose.popPose();
        return true;
    }

    /**
     * The character's arm where yours would be in first person. side is -1 for the right arm, 1 for the
     * left. True if it drew one, so your own arm should not be drawn.
     */
    public static boolean hand(PoseStack pose, SubmitNodeCollector out, int light, int side) {
        if (!Settings.wearing) return false;
        Shape s = shape(Settings.character);
        // measured in skin pixels, where the game's own arm hangs: from the shoulder at y 0 down to y 12
        double x = side * 5.6;
        List<Quad> quads = new ArrayList<>();
        ellipsoid(quads, s.main(), side * 5, 0, 0, 2.4, 2.4, 2.4, 8, 14); // a shoulder in the body's colour
        tube(quads, s.limb(), 12, new double[][]{{side * 5, 0.5, 0, 1.5}, {x, 4.5, 0.5, 1.3}, {x, 8.5, 0, 1.15}});
        tube(quads, s.shoe(), 14, new double[][]{{x, 7.4, 0, 1.6}, {x, 8.6, 0, 1.6}}); // wristband
        List<Quad> glove = new ArrayList<>();
        hand(glove, s.limb(), 0, 0, 0, side);
        for (Quad q : glove) { // hang it from the wrist, a size up
            float[] v = q.v().clone();
            for (int i = 0; i < 24; i += 6) {
                v[i] = (float) (x + v[i] * 1.5);
                v[i + 1] = (float) (8.8 - v[i + 1] * 1.5);
                v[i + 2] *= 1.5F;
            }
            quads.add(new Quad(v, q.color()));
        }

        pose.pushPose();
        pose.scale(1F / 16, 1F / 16, 1F / 16);
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(SHEET), (at, buffer) -> {
            for (Quad q : quads) {
                for (int i = 0; i < 24; i += 6) corner(buffer, at, q.v(), i, q.color()[i / 6], light);
            }
        });
        pose.popPose();
        return true;
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose at, float[] v, int i, int color, int light) {
        buffer.addVertex(at, v[i], v[i + 1], v[i + 2]).setColor(color).setUv(WHITE_U, WHITE_V)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, v[i + 3], v[i + 4], v[i + 5]);
    }

    /** The whole character at one moment: the body swaying over two jointed legs, arms swinging against them. */
    private static List<Quad> figure(Shape s, double step, double walk, double age, double swim, double fly,
                                     boolean wings, boolean tread) {
        double flat = Math.max(swim, fly);
        List<Quad> limbs = new ArrayList<>();
        double hip = s.hip() + 2.5, leg = (hip - 1.6) / 2, low = 99;
        double[][] legs = new double[2][];
        for (int i = 0; i < 2; i++) {
            double q = step + i * Math.PI;
            double swing = Math.sin(q) * 0.62 * walk, bend = Math.max(0, Math.cos(q)) * 1.15 * walk;
            // swimming: quick flutter kicks. Gliding: legs straight out behind
            double kick = age * 0.75 + i * Math.PI;
            swing = swing * (1 - flat) + swim * Math.sin(kick) * 0.5 + fly * (i == 0 ? -0.04 : 0.04);
            bend = bend * (1 - flat) + swim * (0.2 + 0.2 * Math.cos(kick));
            double kneeY = hip - leg * Math.cos(swing), kneeZ = leg * Math.sin(swing);
            double footY = kneeY - leg * Math.cos(swing - bend), footZ = kneeZ + leg * Math.sin(swing - bend);
            if (tread) { // pedalling under the water
                swing = Math.sin(age * 0.3 + i * Math.PI) * 0.6;
                bend = 0.6 + 0.4 * Math.cos(age * 0.3 + i * Math.PI);
                kneeY = hip - leg * Math.cos(swing);
                kneeZ = leg * Math.sin(swing);
                footY = kneeY - leg * Math.cos(swing - bend);
                footZ = kneeZ + leg * Math.sin(swing - bend);
            }
            low = Math.min(low, footY);
            legs[i] = new double[]{kneeY, kneeZ, footY, footZ};
        }
        double drop = tread ? 0 : (low - 1.75) * (1 - flat); // so the lower shoe is always on the ground
        int shoe = s.shoe(), skin = s.limb(), white = 0xFFF4F2EE;
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            double x = side * 3.2;
            double[] hipAt = {x, hip + 1 - drop, 0}, knee = {x, legs[i][0] - drop, legs[i][1]},
                    ankle = {x, legs[i][2] - drop, legs[i][3]};
            tube(limbs, skin, 10, new double[][]{at(hipAt, 1.3), between(hipAt, knee, 0.5, 1.08), at(knee, 0.92)});
            tube(limbs, skin, 10, new double[][]{at(knee, 0.92), between(knee, ankle, 0.35, 1.04), at(ankle, 0.74)});
            tube(limbs, white, 10, new double[][]{between(knee, ankle, 0.72, 0.98), at(ankle, 0.96)}); // sock
            tube(limbs, shoe, 10, new double[][]{between(knee, ankle, 0.75, 1.02), between(knee, ankle, 0.8, 1.02)});
            double ax = x, ay = ankle[1], az = ankle[2];
            ellipsoid(limbs, shoe, ax, ay + 0.05, az + 0.35, 1.75, 1.45, 2.0, 8, 12);
            ellipsoid(limbs, shoe, ax, ay - 0.3, az + 2.0, 1.85, 1.2, 2.1, 8, 14);
            ellipsoid(limbs, 0xFFF0EEE8, ax, ay - 0.52, az + 3.1, 1.55, 0.9, 1.15, 6, 12); // toe cap
            ellipsoid(limbs, dim(shoe, 0.6), ax, ay + 1.0, az + 0.3, 1.2, 0.5, 1.3, 6, 10); // collar
            ellipsoid(limbs, 0xFFE4E2DC, ax, ay - 1.15, az + 1.35, 2.02, 0.55, 3.35, 6, 14); // sole
            ellipsoid(limbs, 0xFF4A4A52, ax, ay - 1.5, az + 1.35, 1.85, 0.28, 3.1, 4, 12);
            for (int k = 0; k < 3; k++) { // laces
                double zz = az + 1.25 + k * 0.7, yy = ay + 1.02 - k * 0.2;
                tube(limbs, 0xFFFFFFFF, 5, new double[][]{{ax - 0.95, yy - 0.28, zz, 0.17}, {ax, yy, zz + 0.15, 0.19},
                        {ax + 0.95, yy - 0.28, zz, 0.17}});
            }
            for (int sx = -1; sx <= 1; sx += 2) { // stripes
                ellipsoid(limbs, 0xFFFFFFFF, ax + sx * 1.75, ay - 0.35, az + 1.2, 0.18, 0.42, 1.5, 4, 8);
            }
        }
        double breath = Math.sin(age * 0.09) * 0.22 * (1 - walk);
        for (int side = -1; side <= 1; side += 2) {
            double q = step + (side > 0 ? 0 : Math.PI);
            double swing = Math.sin(q) * 0.7 * walk, bend = 0.25 + 0.45 * walk, up = 5;
            if (swim > 0) { // front crawl: each arm goes right round, over the head and back down
                double stroke = (age * 0.32 + (side > 0 ? 0 : Math.PI)) % (Math.PI * 2);
                if (stroke > Math.PI) stroke -= Math.PI * 2;
                double mix = swim < 1 ? swim : 1;
                swing = swing * (1 - mix) + stroke * mix;
                bend = bend * (1 - mix) + 0.25 * mix;
            }
            if (tread) { // arms sweeping in front to stay up
                swing = 0.9 + Math.sin(age * 0.3) * 0.35;
                bend = 0.7 + Math.cos(age * 0.3) * 0.35;
            }
            swing = swing * (1 - fly) - 0.12 * fly; // gliding: arms back along the sides
            bend = bend * (1 - fly) + 0.05 * fly;
            double[] top = {side * (s.armOut() - 1), s.armHigh() + breath - drop, 0};
            double[] elbow = {side * (s.armOut() + 2.2), s.armHigh() + breath - drop - up * Math.cos(swing),
                    up * Math.sin(swing)};
            double[] wrist = {side * (s.armOut() + 2.9), elbow[1] - up * Math.cos(swing + bend),
                    elbow[2] + up * Math.sin(swing + bend)};
            ellipsoid(limbs, skin, top[0], top[1], top[2], 1.4, 1.4, 1.4, 7, 12);
            tube(limbs, skin, 10, new double[][]{at(top, 1.18), between(top, elbow, 0.5, 0.98), at(elbow, 0.82)});
            tube(limbs, skin, 10, new double[][]{at(elbow, 0.82), between(elbow, wrist, 0.4, 0.92), at(wrist, 0.66)});
            ellipsoid(limbs, skin, elbow[0], elbow[1], elbow[2], 0.92, 0.92, 0.92, 6, 10);
            tube(limbs, white, 10, new double[][]{between(elbow, wrist, 0.86, 0.98), between(elbow, wrist, 1.02, 1.12)});
            hand(limbs, skin, wrist[0], wrist[1], wrist[2], side);
        }

        double roll = Math.sin(step) * 0.07 * walk, lean = 0.06 * walk; // the body sways about the hips
        double cr = Math.cos(roll), sr = Math.sin(roll), cl = Math.cos(lean), sl = Math.sin(lean);
        List<Quad> all = new ArrayList<>(s.body().size() + limbs.size());
        for (Quad quad : s.body()) {
            float[] v = quad.v(), moved = new float[24];
            for (int i = 0; i < 24; i += 6) {
                double x = v[i], y = v[i + 1] + breath - hip, z = v[i + 2];
                double x1 = x * cr - y * sr, y1 = x * sr + y * cr;
                moved[i] = (float) x1;
                moved[i + 1] = (float) (y1 * cl - z * sl + hip - drop);
                moved[i + 2] = (float) (y1 * sl + z * cl);
                double nx = v[i + 3] * cr - v[i + 4] * sr, ny = v[i + 3] * sr + v[i + 4] * cr, nz = v[i + 5];
                moved[i + 3] = (float) nx;
                moved[i + 4] = (float) (ny * cl - nz * sl);
                moved[i + 5] = (float) (ny * sl + nz * cl);
            }
            all.add(new Quad(moved, quad.color()));
        }
        all.addAll(limbs);
        if (wings) elytra(all, s, drop, fly);
        return all;
    }

    /** Two elytra wings on the back: folded down when walking, spread wide when gliding. */
    private static void elytra(List<Quad> out, Shape s, double drop, double open) {
        double high = s.armHigh() + 1.5, back = 0;
        for (Quad q : s.body()) { // sit just behind whatever shape the back is at shoulder height
            for (int i = 0; i < 24; i += 6) {
                if (Math.abs(q.v()[i]) < 3 && Math.abs(q.v()[i + 1] - s.armHigh()) < 3) back = Math.min(back, q.v()[i + 2]);
            }
        }
        double angle = 0.22 + 1.15 * open, cos = Math.cos(angle), sin = Math.sin(angle), size = 1.15 + 0.35 * open;
        // outline of one wing: across from the spine, and down from the shoulder
        double[][] outline = {{0, 0}, {4.6, -0.6}, {5.8, -7}, {3.8, -14.5}, {1.6, -11}, {-0.4, -5}};
        int[][] faces = {{0, 1, 2, 5}, {5, 2, 3, 4}};
        for (int side = -1; side <= 1; side += 2) {
            for (int f = 0; f < 2; f++) {
                float[] v = new float[24];
                for (int c = 0; c < 4; c++) {
                    double u = outline[faces[f][c]][0] * size, d = outline[faces[f][c]][1] * size;
                    v[c * 6] = (float) (side * (0.8 + u * cos - d * sin));
                    v[c * 6 + 1] = (float) (high - drop + u * sin + d * cos);
                    v[c * 6 + 2] = (float) (back - 0.5 - c % 3 * 0.1);
                    v[c * 6 + 5] = -1;
                }
                int shade = f == 0 ? 0xFF9A9AB4 : 0xFF6E6E88;
                out.add(new Quad(v, new int[]{shade, shade, dim(shade, 0.8), dim(shade, 0.8)}));
            }
        }
    }

    /** The highest point of a character. */
    private static float top(Shape s) {
        float high = 0;
        for (Quad q : s.body()) {
            for (int i = 1; i < 24; i += 6) high = Math.max(high, q.v()[i]);
        }
        return high;
    }

    // ---------- building the shapes ----------

    private static int color(String hex) {
        return 0xFF000000 | Integer.parseInt(hex, 16);
    }

    // gloss, mottle, grain size, bump, ridges, freckle colour, freckle amount; in the same order as NAMES
    private static final double[][] MATERIAL = {
            {0.55, 0.14, 0.35, 0.05, 6, 0xffb070, 0.04}, {0.25, 0.16, 0.5, 0.06, 5, 0x7a5216, 0.07}, {0.4, 0.34, 0.8, 0.6, 8, 0xc8e06a, 0.06},
            {0.4, 0.16, 0.3, 0.05, 14, 0, 0}, {0.15, 0.2, 0.8, 0.3, 0, 0xb4560c, 0.12}, {0.12, 0.3, 0.75, 0.45, 0, 0, 0},
            {0.3, 0.14, 0.6, 0.05, 0, 0, 0}, {0.2, 0.24, 0.9, 0.35, 0, 0, 0}, {0.5, 0.12, 0.6, 0.15, 0, 0, 0},
            {0.35, 0.14, 1.3, 0.28, 0, 0, 0}, {0.5, 0.08, 0.5, 0, 0, 0, 0}, {0.22, 0.3, 1, 0.25, 0, 0, 0},
            {0.65, 0.1, 0.3, 0.06, 4, 0, 0}, {0.3, 0.18, 0.4, 0.1, 0, 0, 0}, {0.3, 0.07, 1.4, 0.03, 0, 0xc8a880, 0.08},
            {0.35, 0.14, 0.5, 0.25, 0, 0, 0}, {0.08, 0.34, 0.42, 0.3, 0, 0x6e3a14, 0.16}, {0.22, 0.12, 0.5, 0.12, 0, 0, 0},
            {0.18, 0.3, 0.55, 0.25, 0, 0xb8501c, 0.12}, {0.4, 0.14, 0.5, 0.18, 0, 0, 0}, {0.08, 0.34, 0.42, 0.3, 0, 0x6e3a14, 0.16},
            {0.25, 0.1, 0.5, 0.2, 12, 0, 0}, {0.14, 0.09, 0.35, 0.22, 0, 0, 0}, {0.35, 0.2, 0.5, 0.08, 0, 0x8a3018, 0.1},
            {0.08, 0.34, 0.42, 0.3, 0, 0x6e3a14, 0.16}, {0.08, 0.34, 0.42, 0.3, 0, 0x6e3a14, 0.16}, {0.35, 0.12, 1.6, 0.2, 0, 0, 0},
            {0.65, 0.05, 0.25, 0, 0, 0, 0}, {0.65, 0.05, 0.25, 0, 0, 0, 0}, {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.18, 0.12, 0.6, 0.35, 0, 0x5a3a20, 0.06}, {0.14, 0.09, 0.35, 0.22, 0, 0, 0}, {0.6, 0.06, 0.4, 0, 0, 0, 0},
            {0.22, 0.14, 0.6, 0.1, 0, 0, 0}, {0.18, 0.2, 0.7, 0.15, 10, 0, 0}, {0.06, 0.3, 0.45, 0.6, 0, 0x6a4420, 0.12},
            {0.35, 0.12, 0.8, 0.08, 0, 0, 0}, {0.04, 0.34, 0.5, 0.75, 0, 0x4a3a30, 0.14}, {0.06, 0.06, 0.25, 0.5, 0, 0, 0},
            {0.2, 0.2, 0.4, 0.15, 0, 0, 0}, {0.1, 0.2, 0.45, 0.35, 0, 0xb89c50, 0.16}, {0.65, 0.05, 0.25, 0, 0, 0, 0},
            {0.2, 0.08, 0.25, 0.12, 0, 0, 0}, {0.75, 0.12, 0.3, 0.2, 0, 0, 0}, {0.4, 0.08, 0.5, 0, 0, 0, 0},
            {0.02, 0.1, 2.2, 0.06, 0, 0, 0}, {0.03, 0.22, 1.5, 0.1, 0, 0, 0}, {0.55, 0.16, 0.5, 0.05, 16, 0, 0},
            {0.04, 0.34, 0.5, 0.75, 0, 0x4a3a30, 0.14}, {0.85, 0.05, 0.3, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.08, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.08, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0}};

    private static double[] at(double[] p, double radius) {
        return new double[]{p[0], p[1], p[2], radius};
    }

    private static double[] between(double[] a, double[] b, double f, double radius) {
        return new double[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f, radius};
    }

    private static int dim(int color, double light) {
        int r = (int) ((color >> 16 & 255) * light), gr = (int) ((color >> 8 & 255) * light);
        return 0xFF000000 | r << 16 | gr << 8 | (int) ((color & 255) * light);
    }

    /** A gloved hand: a palm, four jointed fingers and a thumb, hanging from the wrist. */
    private static void hand(List<Quad> o, int skin, double x, double y, double z, int side) {
        ellipsoid(o, skin, x, y - 0.75, z, 1.45, 1.55, 1.05, 8, 14);
        double[][] fingers = {{-1.05, 1.35}, {-0.35, 1.7}, {0.35, 1.65}, {1.05, 1.25}};
        for (double[] f : fingers) {
            double bx = x + side * f[0] * 0.95;
            tube(o, skin, 6, new double[][]{{bx, y - 1.4, z, 0.44}, {bx + side * f[0] * 0.18, y - 1.7 - f[1] * 0.55,
                    z + 0.2, 0.4}, {bx + side * f[0] * 0.26, y - 1.7 - f[1], z + 0.65, 0.34}});
        }
        tube(o, skin, 8, new double[][]{{x - side * 1.0, y - 0.35, z + 0.35, 0.6},
                {x - side * 2.05, y - 1.05, z + 0.85, 0.48}, {x - side * 2.25, y - 1.9, z + 1.1, 0.36}});
    }

    private static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1440662683;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xffff) / 65535.0;
    }

    private static double noise(double x, double y, double z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        double a = mixed(mixed(hash(ix, iy, iz), hash(ix + 1, iy, iz), fx),
                mixed(hash(ix, iy + 1, iz), hash(ix + 1, iy + 1, iz), fx), fy);
        double b = mixed(mixed(hash(ix, iy, iz + 1), hash(ix + 1, iy, iz + 1), fx),
                mixed(hash(ix, iy + 1, iz + 1), hash(ix + 1, iy + 1, iz + 1), fx), fy);
        return mixed(a, b, fz);
    }

    private static double mixed(double a, double b, double f) {
        return a + (b - a) * f;
    }

    /** One piece of a body as written in DATA: its kind, colour and numbers. */
    private record Part(char kind, int color, double[] n) {
        boolean inside(double x, double y, double z) {
            if (kind == 'E') {
                double a = (x - n[0]) / n[3], b = (y - n[1]) / n[4], c = (z - n[2]) / n[5];
                return a * a + b * b + c * c < 1;
            }
            if (kind == 'B') return Math.abs(x - n[0]) < n[3] && Math.abs(y - n[1]) < n[4] && Math.abs(z - n[2]) < n[5];
            if (kind != 'L') return false;
            for (int i = 3; i + 3 < n.length; i += 2) {
                double y0 = n[i], r0 = n[i + 1], y1 = n[i + 2], r1 = n[i + 3];
                if (y0 == y1 || y < Math.min(y0, y1) || y > Math.max(y0, y1)) continue;
                double r = r0 + (r1 - r0) * (y - y0) / (y1 - y0), dx = x - n[0], dz = (z - n[1]) / n[2];
                return dx * dx + dz * dz < r * r;
            }
            return false;
        }
    }

    /**
     * Gives every corner of the body its own colour: the grain of the skin, bumps and ridges, freckles, shade
     * where pieces meet and toward the feet, and a shine from above.
     */
    private static void finish(List<Quad> o, int[] owner, List<Part> parts, int who) {
        double[] m = MATERIAL[who]; // gloss, mottle, grain size, bump, ridges, freckle colour, freckle amount
        double gloss = m[0], mottle = m[1], grain = m[2], bump = m[3], amount = m[6];
        int ridges = (int) m[4], freckle = (int) m[5];
        double lowest = 99, highest = -99;
        for (Quad q : o) {
            for (int i = 1; i < 24; i += 6) {
                lowest = Math.min(lowest, q.v()[i]);
                highest = Math.max(highest, q.v()[i]);
            }
        }
        double len = Math.sqrt(0.4 * 0.4 + 0.6 * 0.6 + 0.7 * 0.7);
        for (int k = 0; k < o.size(); k++) {
            Quad q = o.get(k);
            int part = owner[k];
            int base = q.color()[0];
            for (int c = 0; c < 4; c++) {
                int i = c * 6;
                float[] v = q.v();
                double x = v[i], y = v[i + 1], z = v[i + 2], nx = v[i + 3], ny = v[i + 4], nz = v[i + 5];
                double a = noise(x * grain + 11, y * grain + 5, z * grain + 3);
                double b = noise(x * grain * 2.7, y * grain * 2.7 + 9, z * grain * 2.7);
                double tone = a * 0.65 + b * 0.35 - 0.5, push = bump * (b - 0.5) * 1.4, ridge = 0;
                if (ridges > 0) {
                    ridge = Math.cos(Math.atan2(x, z) * ridges);
                    push += 0.22 * ridge;
                }
                double light = 1 + mottle * tone * 2.2 + 0.05 * ridge;
                double r = (base >> 16 & 255) / 255.0 * light, gr = (base >> 8 & 255) / 255.0 * light,
                        bl = (base & 255) / 255.0 * light;
                if (amount > 0 && noise(x * 1.9 + 40, y * 1.9, z * 1.9 + 17) > 1 - amount * 2.2) {
                    r = r * 0.25 + (freckle >> 16 & 255) / 255.0 * 0.75;
                    gr = gr * 0.25 + (freckle >> 8 & 255) / 255.0 * 0.75;
                    bl = bl * 0.25 + (freckle & 255) / 255.0 * 0.75;
                }
                double shade = 0.74 + 0.32 * (y - lowest) / Math.max(1, highest - lowest);
                for (int j = 0; j < parts.size(); j++) {
                    if (j != part && parts.get(j).inside(x + nx * 1.1, y + ny * 1.1, z + nz * 1.1)) {
                        shade *= 0.68;
                        break;
                    }
                }
                if (who == 7) { // the pineapple's criss-cross skin
                    double turn = Math.atan2(x, z) * 7, u = Math.abs(Math.sin(turn + y * 1.25)),
                            w = Math.abs(Math.sin(turn - y * 1.25));
                    if ((base & 0xFFFFFF) == 0xF0BC30 && Math.min(u, w) < 0.24) shade *= 0.62;
                }
                if (who == 1 && (base & 0xFFFFFF) == 0xF6D23A && (y > 28.6 || x < -4.4)) { // the banana's ripe ends
                    r = r * 0.45 + 106 / 255.0 * 0.55;
                    gr = gr * 0.45 + 68 / 255.0 * 0.55;
                    bl = bl * 0.45 + 22 / 255.0 * 0.55;
                }
                r *= shade;
                gr *= shade;
                bl *= shade * (1 + 0.08 * Math.max(0, -ny));
                double shine = Math.pow(Math.max(0, (-nx * 0.4 + ny * 0.6 + nz * 0.7) / len), 18) * gloss;
                q.color()[c] = 0xFF000000 | channel(r + (1 - r) * shine) << 16 | channel(gr + (1 - gr) * shine) << 8
                        | channel(bl + (1 - bl) * shine);
                v[i] = (float) (x + nx * push);
                v[i + 1] = (float) (y + ny * push);
                v[i + 2] = (float) (z + nz * push);
            }
        }
    }

    private static int channel(double v) {
        return (int) (Math.max(0, Math.min(1, v)) * 255);
    }

    private static Shape shape(int who) {
        if (SHAPES[who] != null) return SHAPES[who];
        String[] data = DATA[who].split(";");
        String[] h = data[0].split(" ");
        List<Part> parts = new ArrayList<>();
        List<Quad> o = new ArrayList<>();
        List<Integer> owners = new ArrayList<>();
        for (int i = 1; i < data.length; i++) {
            String[] w = data[i].split(" ");
            double[] n = new double[w.length - 2];
            for (int k = 0; k < n.length; k++) n[k] = Double.parseDouble(w[k + 2]);
            int c = color(w[1]);
            parts.add(new Part(w[0].charAt(0), c, n));
            switch (w[0]) {
                case "E" -> {
                    double big = Math.max(n[3], Math.max(n[4], n[5]));
                    ellipsoid(o, c, n[0], n[1], n[2], n[3], n[4], n[5], big > 6 ? 18 : big > 3 ? 12 : 8,
                            big > 6 ? 28 : big > 3 ? 18 : 12);
                }
                case "B" -> fineBox(o, c, n);
                case "L" -> lathe(o, c, fine(n));
                case "T" -> {
                    List<double[]> points = new ArrayList<>();
                    for (int k = 0; k < n.length / 4; k++) {
                        double[] next = Arrays.copyOfRange(n, k * 4, k * 4 + 4);
                        if (k > 0) {
                            double[] from = points.get(points.size() - 1);
                            int steps = (int) Math.ceil(Math.sqrt(Math.pow(next[0] - from[0], 2)
                                    + Math.pow(next[1] - from[1], 2) + Math.pow(next[2] - from[2], 2)) / 1.6);
                            for (int m = 1; m < steps; m++) {
                                double[] mid = between(from, next, m / (double) steps,
                                        mixed(from[3], next[3], m / (double) steps));
                                points.add(mid);
                            }
                        }
                        points.add(next);
                    }
                    tube(o, c, 12, points.toArray(new double[0][]));
                }
                default -> extrude(o, c, n);
            }
            while (owners.size() < o.size()) owners.add(i - 1);
        }
        int[] owner = new int[owners.size()];
        for (int i = 0; i < owner.length; i++) owner[i] = owners.get(i);
        finish(o, owner, parts, who);
        int limb = color(h[1]);
        face(o, h[6], Double.parseDouble(h[7]), Double.parseDouble(h[8]), Double.parseDouble(h[9]),
                Double.parseDouble(h[10]), limb);
        return SHAPES[who] = new Shape(o, parts.get(0).color(), limb, color(h[2]), Double.parseDouble(h[3]),
                Double.parseDouble(h[4]), Double.parseDouble(h[5]));
    }

    /** A box cut into small squares, so colour can change across it. */
    private static void fineBox(List<Quad> o, int color, double[] n) {
        double[] mid = {n[0], n[1], n[2]}, half = {n[3], n[4], n[5]};
        for (int axis = 0; axis < 3; axis++) {
            for (int s = -1; s <= 1; s += 2) {
                int u = (axis + 1) % 3, w = (axis + 2) % 3;
                int across = Math.max(1, (int) (2 * half[u] / 1.8)), down = Math.max(1, (int) (2 * half[w] / 1.8));
                double[] normal = new double[3];
                normal[axis] = s;
                for (int i = 0; i < across; i++) {
                    for (int j = 0; j < down; j++) {
                        double[][] p = new double[4][];
                        int[][] round = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
                        for (int k = 0; k < 4; k++) {
                            p[k] = mid.clone();
                            p[k][axis] += s * half[axis];
                            p[k][u] += -half[u] + 2 * half[u] * (i + round[k][0]) / across;
                            p[k][w] += -half[w] + 2 * half[w] * (j + round[k][1]) / down;
                        }
                        quad(o, color, p, new double[][]{normal, normal, normal, normal});
                    }
                }
            }
        }
    }

    /** The same turned shape with its long sides cut into short steps. */
    private static double[] fine(double[] n) {
        List<Double> out = new ArrayList<>(List.of(n[0], n[1], n[2], n[3], n[4]));
        for (int i = 3; i + 3 < n.length; i += 2) {
            double y0 = n[i], r0 = n[i + 1], y1 = n[i + 2], r1 = n[i + 3];
            int steps = Math.max(1, (int) Math.ceil(Math.hypot(y1 - y0, r1 - r0) / 1.6));
            for (int k = 1; k <= steps; k++) {
                out.add(y0 + (y1 - y0) * k / steps);
                out.add(r0 + (r1 - r0) * k / steps);
            }
        }
        return out.stream().mapToDouble(Double::doubleValue).toArray();
    }

    private static void lips(List<Quad> o, int color, double radius, double[][] points) {
        double[][] p = new double[points.length][];
        for (int i = 0; i < p.length; i++) p[i] = at(points[i], radius);
        tube(o, color, 8, p);
    }

    /** Eyes with lids and lashes, brows, cheeks, a nose, lips and teeth. */
    private static void face(List<Quad> o, String kind, double y, double z, double gap, double s, int lid) {
        double my = y - s - 2.2;
        int dark = color("2a1c18"), white = color("ffffff");
        if (kind.equals("none")) return; // its face is built from pieces
        if (kind.equals("cute")) {
            for (int side = -1; side <= 1; side += 2) {
                double x = side * gap;
                ellipsoid(o, color("140c10"), x, y, z + 0.2, s * 0.72, s * 0.9, s * 0.45, 9, 16);
                ellipsoid(o, white, x - s * 0.22, y + s * 0.35, z + s * 0.5 + 0.2, s * 0.26, s * 0.28, 0.15, 5, 10);
                ellipsoid(o, white, x + s * 0.2, y - s * 0.35, z + s * 0.48 + 0.2, s * 0.12, s * 0.12, 0.1, 4, 8);
                ellipsoid(o, color("ff8ca0"), x + side * s * 0.9, y - s * 1.1, z - 0.1, s * 0.5, s * 0.28, 0.4, 5, 10);
            }
            lips(o, color("5a1c28"), 0.28, new double[][]{{-1.2, y - s * 0.95, z + 0.4}, {-0.4, y - s * 1.3, z + 0.65},
                    {0.4, y - s * 1.3, z + 0.65}, {1.2, y - s * 0.95, z + 0.4}});
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            double x = side * gap;
            if (kind.equals("shades")) {
                ellipsoid(o, color("101016"), x, y, z + 0.75, s * 1.2, s * 0.85, 0.65, 8, 16);
                ellipsoid(o, color("2c3c66"), x, y + 0.1, z + 1.15, s * 0.98, s * 0.64, 0.36, 7, 14);
                ellipsoid(o, color("a8c8ff"), x - s * 0.45, y + s * 0.32, z + 1.5, s * 0.34, s * 0.1, 0.1, 4, 8);
                ellipsoid(o, white, x - s * 0.62, y + s * 0.1, z + 1.5, s * 0.1, s * 0.08, 0.08, 4, 6);
                tube(o, color("101016"), 6, new double[][]{{x + side * s * 1.1, y + 0.2, z + 0.8, 0.24},
                        {x + side * (s * 1.4 + 1), y + 0.1, z - 1.6, 0.2}});
                tube(o, dark, 6, new double[][]{{x - side * s * 0.9, y + s * 1.15, z + 0.9, 0.28},
                        {x, y + s * 1.4, z + 1.15, 0.42}, {x + side * s, y + s * 1.2, z + 0.8, 0.22}});
                continue;
            }
            double r = s * (kind.equals("crazy") ? side > 0 ? 1.15 : 0.84 : 1), ix = x - side * 0.25;
            String[] iris = switch (kind) {
                case "crazy" -> new String[]{"245c30", "58b060"};
                case "angry" -> new String[]{"5a1c10", "b04c28"};
                case "sleepy" -> new String[]{"3c2414", "8c6038"};
                default -> new String[]{"1e4c80", "4a90d0"};
            };
            ellipsoid(o, color("3a2824"), x, y, z - 0.18, r * 1.08, r * 1.14, r * 0.62, 9, 16); // the socket
            ellipsoid(o, color("f4f2ee"), x, y, z, r * 0.95, r * 1.04, r * 0.75, 10, 18);
            ellipsoid(o, color(iris[0]), ix, y - 0.12, z + r * 0.66, r * 0.58, r * 0.58, r * 0.2, 6, 14);
            ellipsoid(o, color(iris[1]), ix, y - 0.2, z + r * 0.76, r * 0.43, r * 0.41, r * 0.15, 6, 12);
            ellipsoid(o, color("0a070a"), ix, y - 0.12, z + r * 0.87, r * 0.25, r * 0.27, r * 0.1, 5, 10);
            ellipsoid(o, white, ix - r * 0.2, y + r * 0.18, z + r * 0.97, r * 0.14, r * 0.14, r * 0.07, 4, 8);
            ellipsoid(o, white, ix + r * 0.16, y - r * 0.24, z + r * 0.95, r * 0.06, r * 0.06, r * 0.04, 3, 6);
            double drop = switch (kind) {
                case "angry" -> 0.5;
                case "sleepy" -> 0.2;
                case "crazy" -> 1.0;
                default -> 0.86;
            };
            boolean angry = kind.equals("angry");
            arc(o, lid, x, y + r * drop * 0.55, z, r, side, angry, r * 0.5, r * 0.24, r * 0.86); // top eyelid
            arc(o, dark, x, y + r * drop * 0.55 - r * 0.15, z, r, side, angry, r * 0.48, r * 0.08, r * 0.97); // lashes
            arc(o, lid, x, y - r * 0.82, z, r, side, angry, -r * 0.2, r * 0.15, r * 0.62);
            double by = switch (kind) {
                case "angry" -> 1.15;
                case "sleepy" -> 1.32;
                case "crazy" -> side > 0 ? 1.62 : 1.35;
                default -> 1.5;
            };
            double inner = angry ? -0.55 : kind.equals("sleepy") ? 0.2 : kind.equals("crazy") ? 0.25 * side : 0;
            tube(o, dark, 6, new double[][]{{x - side * r * 0.85, y + r * (by + inner), z + r * 0.5, r * 0.14},
                    {x, y + r * (by + 0.22 + inner * 0.4), z + r * 0.66, r * 0.24},
                    {x + side * r * 0.95, y + r * by, z + r * 0.3, r * 0.1}});
            ellipsoid(o, color("e8707e"), x + side * r * 1.05, y - r * 1.25, z - 0.25, r * 0.5, r * 0.3, 0.42, 6, 10);
        }
        ellipsoid(o, lid, 0, y - s * 0.9, z + 0.55, s * 0.36, s * 0.31, s * 0.5, 7, 12); // nose
        ellipsoid(o, white, -s * 0.1, y - s * 0.8, z + 0.55 + s * 0.44, s * 0.08, s * 0.07, 0.08, 3, 6);
        int lip = color("7c2430"), mouth = color("2c0a10");
        if (kind.equals("shades")) {
            lips(o, lip, 0.34, new double[][]{{-2.1, my + 0.1, z + 0.35}, {-1, my - 0.45, z + 0.75},
                    {0.4, my - 0.5, z + 0.85}, {1.6, my, z + 0.75}, {2.4, my + 0.8, z + 0.35}});
            lips(o, color("b85060"), 0.2, new double[][]{{-1, my - 0.95, z + 0.55}, {0.4, my - 1.05, z + 0.65},
                    {1.4, my - 0.6, z + 0.5}});
        } else if (kind.equals("sleepy")) {
            ellipsoid(o, lip, 0, my, z + 0.25, 1.25, 1.4, 0.55, 7, 14);
            ellipsoid(o, mouth, 0, my, z + 0.55, 0.85, 1.0, 0.35, 6, 12);
            ellipsoid(o, color("d86070"), 0, my - 0.55, z + 0.7, 0.6, 0.38, 0.22, 4, 8);
        } else {
            boolean angry = kind.equals("angry");
            double w = 2.7, top = my + 0.75, low = my - (angry ? 1.05 : 1.35);
            ellipsoid(o, mouth, 0, my - 0.1, z + 0.1, w, angry ? 1.15 : 1.4, 0.62, 9, 18);
            if (kind.equals("crazy")) {
                ellipsoid(o, color("e06478"), 0.8, my - 1.35, z + 0.75, 1.15, 1.55, 0.45, 7, 12);
                tube(o, color("b03c54"), 5, new double[][]{{0.8, my - 0.7, z + 1.15, 0.13}, {0.85, my - 2.2, z + 1.1, 0.08}});
            } else {
                ellipsoid(o, color("d85868"), 0, my - 0.75, z + 0.5, 1.45, 0.55, 0.28, 5, 10);
            }
            for (int i = -2; i <= 2; i++) { // teeth, one by one
                double tx = i * 0.82;
                ellipsoid(o, color("f8f4e8"), tx, top - 0.12 - 0.05 * i * i, z + 0.72 - 0.05 * i * i, 0.39, 0.46, 0.2, 4, 8);
                if (angry) {
                    ellipsoid(o, color("f0ead8"), tx, low + 0.4 + 0.04 * i * i, z + 0.72 - 0.05 * i * i, 0.39, 0.42, 0.2, 4, 8);
                }
            }
            double bend = angry ? -0.55 : 0.35;
            lips(o, lip, 0.28, new double[][]{{-w, my + bend * 1.4, z + 0.35}, {-w * 0.55, top, z + 0.78},
                    {0, top + 0.12, z + 0.9}, {w * 0.55, top, z + 0.78}, {w, my + bend * 1.4, z + 0.35}});
            lips(o, lip, 0.33, new double[][]{{-w, my + bend * 1.4, z + 0.35}, {-w * 0.55, low + 0.2, z + 0.74},
                    {0, low - 0.05, z + 0.86}, {w * 0.55, low + 0.2, z + 0.74}, {w, my + bend * 1.4, z + 0.35}});
        }
    }

    /** A curved line over or under an eye. */
    private static void arc(List<Quad> o, int color, double x, double yy, double z, double r, int side,
                            boolean slant, double lift, double radius, double forward) {
        double[][] p = new double[7][];
        for (int i = 0; i < 7; i++) {
            double t = -1 + i / 3.0, tilt = slant ? -side * t * 0.34 * r : 0;
            p[i] = new double[]{x + t * r * 0.98, yy + lift * (1 - t * t) + tilt, z + forward * (1 - 0.55 * t * t),
                    radius * (1 - 0.45 * Math.abs(t))};
        }
        tube(o, color, 6, p);
    }

    private static double[] unit(double x, double y, double z) {
        double len = Math.sqrt(x * x + y * y + z * z);
        return len > 1e-9 ? new double[]{x / len, y / len, z / len} : new double[]{0, 1, 0};
    }

    /** Four points {x, y, z} and the four ways they face. */
    private static void quad(List<Quad> o, int color, double[][] p, double[][] n) {
        float[] v = new float[24];
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < 3; k++) {
                v[i * 6 + k] = (float) p[i][k];
                v[i * 6 + 3 + k] = (float) n[i][k];
            }
        }
        o.add(new Quad(v, new int[]{color, color, color, color}));
    }

    private static void ellipsoid(List<Quad> o, int color, double x, double y, double z, double rx, double ry,
                                  double rz, int stacks, int slices) {
        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                int[][] at = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
                double[][] p = new double[4][], n = new double[4][];
                for (int k = 0; k < 4; k++) {
                    double a = -Math.PI / 2 + Math.PI * at[k][0] / stacks, b = 2 * Math.PI * at[k][1] / slices;
                    double dx = Math.cos(a) * Math.sin(b), dy = Math.sin(a), dz = Math.cos(a) * Math.cos(b);
                    p[k] = new double[]{x + dx * rx, y + dy * ry, z + dz * rz};
                    n[k] = unit(dx / rx, dy / ry, dz / rz);
                }
                quad(o, color, p, n);
            }
        }
    }

    private static void box(List<Quad> o, int color, double x, double y, double z, double hx, double hy, double hz) {
        double[] mid = {x, y, z}, half = {hx, hy, hz};
        int[][] round = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int axis = 0; axis < 3; axis++) {
            for (int s = -1; s <= 1; s += 2) {
                int u = (axis + 1) % 3, w = (axis + 2) % 3;
                double[][] p = new double[4][], n = new double[4][];
                for (int k = 0; k < 4; k++) {
                    p[k] = mid.clone();
                    p[k][axis] += s * half[axis];
                    p[k][u] += round[k][0] * half[u];
                    p[k][w] += round[k][1] * half[w];
                    n[k] = new double[3];
                    n[k][axis] = s;
                }
                quad(o, color, p, n);
            }
        }
    }

    /** A shape turned round its middle. n: x, z, how flat front to back, then pairs of height and radius. */
    private static void lathe(List<Quad> o, int color, double[] n) {
        double x = n[0], z = n[1], flat = n[2];
        int count = (n.length - 3) / 2;
        double[][] seg = new double[count - 1][];
        for (int i = 0; i < count - 1; i++) {
            seg[i] = unit(n[5 + i * 2] - n[3 + i * 2], -(n[6 + i * 2] - n[4 + i * 2]), 0);
        }
        int slices = 28;
        for (int s = 0; s < count - 1; s++) {
            for (int j = 0; j < slices; j++) {
                int[][] at = {{s, j}, {s, j + 1}, {s + 1, j + 1}, {s + 1, j}};
                double[][] p = new double[4][], normal = new double[4][];
                for (int k = 0; k < 4; k++) {
                    int point = at[k][0], other = point == s ? s - 1 : s + 1;
                    double[] face = seg[s];
                    if (other >= 0 && other < seg.length && seg[s][0] * seg[other][0] + seg[s][1] * seg[other][1] > 0.6) {
                        face = unit(seg[s][0] + seg[other][0], seg[s][1] + seg[other][1], 0); // a gentle bend
                    }
                    double y = n[3 + point * 2], r = n[4 + point * 2], a = 2 * Math.PI * at[k][1] / slices;
                    p[k] = new double[]{x + Math.sin(a) * r, y, z + Math.cos(a) * r * flat};
                    normal[k] = unit(Math.sin(a) * face[0], face[1], Math.cos(a) * face[0] / flat);
                }
                quad(o, color, p, normal);
            }
        }
    }

    /** A bendy rounded tube through points {x, y, z, radius}. */
    private static void tube(List<Quad> o, int color, int slices, double[][] points) {
        int count = points.length;
        double[][][] ring = new double[count][slices][], out = new double[count][slices][];
        for (int i = 0; i < count; i++) {
            double[] a = points[Math.max(i - 1, 0)], b = points[Math.min(i + 1, count - 1)];
            double[] t = unit(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
            boolean deep = Math.abs(t[2]) > 0.9;
            double rx = deep ? 1 : 0, rz = deep ? 0 : 1;
            double[] u = unit(t[1] * rz, t[2] * rx - t[0] * rz, -t[1] * rx);
            double[] w = {t[1] * u[2] - t[2] * u[1], t[2] * u[0] - t[0] * u[2], t[0] * u[1] - t[1] * u[0]};
            for (int j = 0; j < slices; j++) {
                double angle = 2 * Math.PI * j / slices, c = Math.cos(angle), s = Math.sin(angle);
                out[i][j] = new double[]{u[0] * c + w[0] * s, u[1] * c + w[1] * s, u[2] * c + w[2] * s};
                ring[i][j] = new double[3];
                for (int k = 0; k < 3; k++) ring[i][j][k] = points[i][k] + out[i][j][k] * points[i][3];
            }
        }
        for (int i = 0; i + 1 < count; i++) {
            for (int j = 0; j < slices; j++) {
                int m = (j + 1) % slices;
                quad(o, color, new double[][]{ring[i][j], ring[i][m], ring[i + 1][m], ring[i + 1][j]},
                        new double[][]{out[i][j], out[i][m], out[i + 1][m], out[i + 1][j]});
            }
        }
        for (int i : new int[]{0, count - 1}) { // rounded ends
            double r = points[i][3];
            if (r > 0.3) ellipsoid(o, color, points[i][0], points[i][1], points[i][2], r, r, r, 6, slices);
        }
    }

    /** A flat cut-out made thick. n: back, front, then the outline as x y pairs. */
    private static void extrude(List<Quad> o, int color, double[] n) {
        double back = n[0], front = n[1], cx = 0, cy = 0;
        int count = (n.length - 2) / 2;
        for (int i = 0; i < count; i++) {
            cx += n[2 + i * 2] / count;
            cy += n[3 + i * 2] / count;
        }
        double[] f = {0, 0, 1}, b = {0, 0, -1};
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
            double ax = n[2 + i * 2], ay = n[3 + i * 2], bx = n[2 + j * 2], by = n[3 + j * 2];
            quad(o, color, new double[][]{{cx, cy, front}, {ax, ay, front}, {bx, by, front}, {bx, by, front}},
                    new double[][]{f, f, f, f});
            quad(o, color, new double[][]{{cx, cy, back}, {ax, ay, back}, {bx, by, back}, {bx, by, back}},
                    new double[][]{b, b, b, b});
            double[] side = unit(by - ay, ax - bx, 0);
            if (side[0] * ((ax + bx) / 2 - cx) + side[1] * ((ay + by) / 2 - cy) < 0) side = unit(-side[0], -side[1], 0);
            quad(o, color, new double[][]{{ax, ay, back}, {bx, by, back}, {bx, by, front}, {ax, ay, front}},
                    new double[][]{side, side, side, side});
        }
    }

    /** Each character: its limb and shoe colours, arm and hip places and face, then the shapes of its body. */
    private static final String[] DATA = {
            "H e03426 d83838 9.6 18 9 happy 19 9 3 2.2;E e03426 0 18 0 10 9.4 9.4;T 3f9a3c 0 27.2 0 1.7 3.6 27.8 0 1.1 6 26.4 0 0.25;T 3f9a3c 0 27.2 0 1.7 1.8 27.8 3.12 1.1 3 26.4 5.2 0.25;T 3f9a3c 0 27.2 0 1.7 -1.8 27.8 3.12 1.1 -3 26.4 5.2 0.25;T 3f9a3c 0 27.2 0 1.7 -3.6 27.8 0 1.1 -6 26.4 0 0.25;T 3f9a3c 0 27.2 0 1.7 -1.8 27.8 -3.12 1.1 -3 26.4 -5.2 0.25;T 3f9a3c 0 27.2 0 1.7 1.8 27.8 -3.12 1.1 3 26.4 -5.2 0.25;T 5c7a2a 0 27 0 1 0.4 29.4 0 0.8 1.4 30.6 0 0.6",
            "H e0bc2c 3c6ee6 6.5 18 9 shades 21 7.4 2.4 1.9;T f6d23a -1 30.5 0 1.2 1.6 28 0 2.6 3.6 22 0 4.3 3.2 16 0 4.8 0.6 11.5 0 4 -4 9.6 0 2.2 -6 9.6 0 0.9;T 7a4a28 -1.2 30.4 0 1 -2.2 32 0 0.9",
            "H 648c30 d83838 6 19 9 crazy 22 5.8 2.6 2;L 648c30 0 0 1 8 0 9 3.6 12 5.8 19 6.2 26 5.6 29.5 3.4 30.5 0;E 4a6e24 2.18 27.21 2.09 0.7 0.7 0.7;E 4a6e24 -4.74 24.22 1.62 0.7 0.7 0.7;E 4a6e24 -3.7 25.34 2.51 0.7 0.7 0.7;E 4a6e24 -4.94 17.27 -3.23 0.7 0.7 0.7;E 4a6e24 5.38 19.57 -2.63 0.7 0.7 0.7;E 4a6e24 -5.7 16.03 0.06 0.7 0.7 0.7;E 4a6e24 -0.99 26.39 3.63 0.7 0.7 0.7;E 4a6e24 -4.92 13.58 -0.32 0.7 0.7 0.7;E 4a6e24 -4.86 22.9 2.5 0.7 0.7 0.7;E 4a6e24 5.25 14.64 -0.94 0.7 0.7 0.7;E 4a6e24 5.46 21.74 1.77 0.7 0.7 0.7;E 4a6e24 -1.78 9.97 0.58 0.7 0.7 0.7;E 4a6e24 0.46 10.72 -2.91 0.7 0.7 0.7;E 4a6e24 -0.45 9.58 -0.62 0.7 0.7 0.7;E 4a6e24 1.11 19.65 -5.88 0.7 0.7 0.7;E 4a6e24 3.19 26.57 1.72 0.7 0.7 0.7;E 4a6e24 -4.07 24.76 -2.49 0.7 0.7 0.7;E 4a6e24 3.18 12.87 3.3 0.7 0.7 0.7;E 4a6e24 -0.09 9.79 -1.46 0.7 0.7 0.7;E 4a6e24 0.32 21.54 -5.77 0.7 0.7 0.7;E 4a6e24 -5.45 20.56 -2.3 0.7 0.7 0.7;E 4a6e24 0.77 22.94 -5.4 0.7 0.7 0.7",
            "H c884b8 d83838 9.6 17 9 sleepy 18 9.4 3 2.2;L c884b8 0 0 1 8 0 9.5 5 13 9.2 18 10 23 7.6 26.5 3.6 29 1.4 30 0;T 78be46 0 29 0 0.8 -2.6 33 0 0.3;T 78be46 0 29 0 0.8 0.4 34 0 0.3;T 78be46 0 29 0 0.8 2.8 32.4 0 0.3",
            "H f28420 d83838 5.6 20 8 angry 22 5.9 2.5 2;L f28420 0 0 1 6 0 7 1.2 13 3.6 20 5.8 26 7 28 6 29 0;T 3f9a3c 0 28 0 1 -2.8 32 0 1.1 -5.6 34 0 0.3;T 3f9a3c 0 28 0 1 0 32 0 1.1 0 34 0 0.3;T 3f9a3c 0 28 0 1 2.8 32 0 1.1 5.6 34 0 0.3;E be5a14 -2 13 3.6 0.5 0.6 0.3;E be5a14 2.4 16 4.4 0.5 0.6 0.3;E be5a14 -1 10 2.4 0.5 0.6 0.3",
            "H 96c85a d83838 3.6 16 9 happy 16 3.9 2 1.6;L 96c85a 0 0 1 8 0 9 3.4 16 3.8 22 5 23 0;E 378a37 -6 24 0 4.8 4.8 4.8;E 378a37 6 24 0 4.8 4.8 4.8;E 378a37 -3 28 1 5 5 5;E 378a37 3 28 -1 5 5 5;E 378a37 0 25 -3 6 6 6;E 378a37 0 29 2 4 4 4;E 378a37 -5 27 -3 4 4 4;E 378a37 5 27 3 3.6 3.6 3.6;E 378a37 0 24 2 4 4 4",
            "H ea4250 3c6ee6 7 17 9 happy 19.5 3.1 2.6 2;X ea4250 -3 3 -11 11 11 11 0 31;X 3c963c -3.4 3.4 -12 8.6 12 8.6 11 11 -11 11;X e1f0c8 -3.5 3.5 -11.2 10.6 11.2 10.6 11 11.4 -11 11.4;E 281414 0 26.5 3 0.75 0.9 0.45;E 281414 -4 15 3 0.75 0.9 0.45;E 281414 4 15 3 0.75 0.9 0.45;E 281414 -6.5 13 3 0.75 0.9 0.45;E 281414 6.5 13 3 0.75 0.9 0.45;E 281414 0 13 3 0.75 0.9 0.45",
            "H f0bc30 d83838 7.6 17 9 shades 20 7.8 3 2.2;L f0bc30 0 0 1 8 0 9 4.5 12 7 19 7.8 24 6.6 26.5 4 27 0;E b47c18 2.05 10.71 -4.47 0.75 0.75 0.75;E b47c18 -5.65 22.5 2.65 0.75 0.75 0.75;E b47c18 -2.76 25.37 2.38 0.75 0.75 0.75;E b47c18 -3.56 25.05 -2 0.75 0.75 0.75;E b47c18 -2.54 10.16 3.51 0.75 0.75 0.75;E b47c18 -0.9 23.47 -5.54 0.75 0.75 0.75;E b47c18 0.77 10.99 5.12 0.75 0.75 0.75;E b47c18 2.52 22.82 5.5 0.75 0.75 0.75;E b47c18 -4.36 11.98 -4.01 0.75 0.75 0.75;E b47c18 4.59 18.34 5.89 0.75 0.75 0.75;E b47c18 6.74 19.86 2.65 0.75 0.75 0.75;E b47c18 -0.89 22.95 -5.9 0.75 0.75 0.75;E b47c18 -3.99 10.74 -2.94 0.75 0.75 0.75;E b47c18 -5.81 21.7 3.21 0.75 0.75 0.75;E b47c18 -5.68 18.24 4.86 0.75 0.75 0.75;E b47c18 2.38 14.58 -6.69 0.75 0.75 0.75;E b47c18 6.94 14.97 -1.91 0.75 0.75 0.75;E b47c18 -0.63 22.17 -6.38 0.75 0.75 0.75;E b47c18 -3.68 10.47 2.89 0.75 0.75 0.75;E b47c18 0.37 26.49 -0.04 0.75 0.75 0.75;E b47c18 -6.28 22.35 -0.65 0.75 0.75 0.75;E b47c18 4.34 23.62 -3.39 0.75 0.75 0.75;E b47c18 -4.57 24.59 -0.69 0.75 0.75 0.75;E b47c18 -4.79 16.48 -5.71 0.75 0.75 0.75;E b47c18 1.01 24.67 -4.42 0.75 0.75 0.75;E b47c18 6.76 13.71 0.73 0.75 0.75 0.75;E b47c18 -7.24 15.19 0.41 0.75 0.75 0.75;E b47c18 -3.05 11.58 -4.76 0.75 0.75 0.75;E b47c18 -3.44 9.61 -1.1 0.75 0.75 0.75;E b47c18 2.54 24.4 4.09 0.75 0.75 0.75;E b47c18 7.31 18.64 -1.36 0.75 0.75 0.75;E b47c18 5.97 13.49 3.09 0.75 0.75 0.75;E b47c18 -3.23 18.94 -6.66 0.75 0.75 0.75;E b47c18 5.07 16.43 -5.45 0.75 0.75 0.75;T 3f9a3c 0 26 0 1.5 0 32 4 0.9 0 35 7 0.15;T 3f9a3c 0 26 0 1.5 3.13 28.2 2.49 0.9 5.47 31.2 4.36 0.15;T 3f9a3c 0 26 0 1.5 3.9 31.25 -0.89 0.9 6.82 34.25 -1.56 0.15;T 3f9a3c 0 26 0 1.5 1.74 29.55 -3.6 0.9 3.04 32.55 -6.31 0.15;T 3f9a3c 0 26 0 1.5 -1.74 29.55 -3.6 0.9 -3.04 32.55 -6.31 0.15;T 3f9a3c 0 26 0 1.5 -3.9 31.25 -0.89 0.9 -6.82 34.25 -1.56 0.15;T 3f9a3c 0 26 0 1.5 -3.13 28.2 2.49 0.9 -5.47 31.2 4.36 0.15;T 3f9a3c 0 26 0 1.4 0 35 0 0.2",
            "H ec2c42 fa78be 9 19 9 happy 20 8.9 3 2.2;L ec2c42 0 0 1 7 0 8.4 2.4 13 6.4 19 9.4 23 9 26 6 27 0;E ffeb96 5.32 11.8 1.09 0.55 0.55 0.55;E ffeb96 -6.45 13.22 -2.45 0.55 0.55 0.55;E ffeb96 -7.86 17.16 -3.37 0.55 0.55 0.55;E ffeb96 8.53 18.54 -0.91 0.55 0.55 0.55;E ffeb96 -1.89 13.83 -7.09 0.55 0.55 0.55;E ffeb96 -5.06 23.8 -3.09 0.55 0.55 0.55;E ffeb96 8.42 16.37 0.21 0.55 0.55 0.55;E ffeb96 7.75 20.54 -2.53 0.55 0.55 0.55;E ffeb96 -5.94 16.18 5.91 0.55 0.55 0.55;E ffeb96 5.6 18.82 6.47 0.55 0.55 0.55;E ffeb96 -7.71 20.59 -2.61 0.55 0.55 0.55;E ffeb96 -7.84 19.21 3.29 0.55 0.55 0.55;E ffeb96 -3.28 10.61 0.19 0.55 0.55 0.55;E ffeb96 -0.28 25.06 4.04 0.55 0.55 0.55;E ffeb96 1.45 25.75 -1.54 0.55 0.55 0.55;E ffeb96 -6.42 21.77 4.04 0.55 0.55 0.55;E ffeb96 -2.19 10.58 2.34 0.55 0.55 0.55;E ffeb96 -8.14 20.1 1.6 0.55 0.55 0.55;E ffeb96 -7.41 18.26 -4.36 0.55 0.55 0.55;E ffeb96 2.76 11.09 -3.34 0.55 0.55 0.55;E ffeb96 2.39 21.63 -7.28 0.55 0.55 0.55;E ffeb96 -5.02 21.08 -6.15 0.55 0.55 0.55;E ffeb96 6.78 13.28 1.51 0.55 0.55 0.55;E ffeb96 -5.14 24.41 -0.11 0.55 0.55 0.55;E ffeb96 -1.32 12.35 5.94 0.55 0.55 0.55;E ffeb96 4.15 21.87 6.28 0.55 0.55 0.55;E ffeb96 2.78 13.27 -6.36 0.55 0.55 0.55;E ffeb96 -3.19 23.08 -5.82 0.55 0.55 0.55;T 3f9a3c 0 26.6 0 1.7 4.5 27.2 0 1.1 7.5 25.8 0 0.25;T 3f9a3c 0 26.6 0 1.7 2.81 27.2 3.52 1.1 4.68 25.8 5.86 0.25;T 3f9a3c 0 26.6 0 1.7 -1 27.2 4.39 1.1 -1.67 25.8 7.31 0.25;T 3f9a3c 0 26.6 0 1.7 -4.05 27.2 1.95 1.1 -6.76 25.8 3.25 0.25;T 3f9a3c 0 26.6 0 1.7 -4.05 27.2 -1.95 1.1 -6.76 25.8 -3.25 0.25;T 3f9a3c 0 26.6 0 1.7 -1 27.2 -4.39 1.1 -1.67 25.8 -7.31 0.25;T 3f9a3c 0 26.6 0 1.7 2.81 27.2 -3.52 1.1 4.68 25.8 -5.86 0.25",
            "H fce246 d83838 10 16 9 sleepy 19 8.1 3 2.2;E fce246 0 18 0 10.5 8 8.5;E fce246 -10.5 18 0 2 1.8 1.8;E fce246 10.5 18 0 2 1.8 1.8;T 3f9a3c 0 25.6 0 0.6 3 28.4 0 2 6 28.6 0 0.2",
            "H 8446b2 d83838 8.4 19 10 crazy 20 7.6 2.6 2;E 8446b2 -5 26 0 3.7 3.7 3.7;E 8446b2 0 27 -1 3.7 3.7 3.7;E 8446b2 5 26 0 3.7 3.7 3.7;E 8446b2 -6.4 21 0 3.7 3.7 3.7;E 8446b2 6.4 21 0 3.7 3.7 3.7;E 8446b2 -3 23 3 3.7 3.7 3.7;E 8446b2 3 23 3 3.7 3.7 3.7;E 8446b2 0 23 -3.6 3.7 3.7 3.7;E 8446b2 -4 17 2 3.7 3.7 3.7;E 8446b2 4 17 2 3.7 3.7 3.7;E 8446b2 0 19 4 3.7 3.7 3.7;E 8446b2 -2.6 13 1 3.7 3.7 3.7;E 8446b2 2.6 13 1 3.7 3.7 3.7;E 8446b2 0 10.6 0 3.7 3.7 3.7;E 8446b2 0 16 -3 3.7 3.7 3.7;E 8446b2 -4 21 -3 3.7 3.7 3.7;E 8446b2 4 21 -3 3.7 3.7 3.7;E 8446b2 0 19 1 5.5 6 5;T 5c7a2a 0 28 0 1 0.4 30.4 0 0.8 1.4 31.6 0 0.6",
            "H 9ab850 d83838 7.6 18 9 happy 23 5.4 2.2 1.8;L 466e2d 0 0 0.72 7 0 8.2 6 13 9.4 18 8.4 23 5.8 28 4.6 30.5 2.6 31 0;L d0e078 0 1.5 0.72 8.4 0 9.4 5 13 7.8 18 6.8 23 4.4 28 3.2 29.6 0;E 8a5428 0 13.5 6 3.8 3.8 2.6",
            "H d6241e d83838 5.6 18 10 angry 23 5.4 2.4 1.9;T d6241e 0 27 0 5 0 22 0 5.6 0.6 16 0 4.6 2 11.4 0 3 5 8.4 0 1.6 8 8.4 0 0.4;E 3f9a3c 0 29.6 0 4.4 2 4.4;T 5c7a2a 0 30 0 1 0.4 32.4 0 0.8 1.4 33.6 0 0.6",
            "H f07c1c d83838 10 18 9 crazy 19 9.2 3 2.2;E f07c1c -5 18 0 5.4 8.6 5.8;E f07c1c 5 18 0 5.4 8.6 5.8;E f07c1c -2.6 18 3 5.4 8.6 5.8;E f07c1c 2.6 18 3 5.4 8.6 5.8;E f07c1c -2.6 18 -3 5.4 8.6 5.8;E f07c1c 2.6 18 -3 5.4 8.6 5.8;E f07c1c 0 18 3.4 5.4 8.6 5.8;E f07c1c 0 18 -3.4 5.4 8.6 5.8;T 7a5a2a 0 26 0 1 0.4 28.4 0 0.8 1.4 29.6 0 0.6",
            "H e8dcc0 d83838 8.4 17 9 happy 20 8.9 3 2.2;L faeed6 0 0 1 8 0 9 5 13 8.6 18 9 23 7.6 28 4.6 31 2 31.6 0;T 221820 -6 26 5.09 0.35 -4 24.6 6.88 0.35 -2 26.4 7.75 0.35 0 24.4 8.02 0.35 2 26.4 7.75 0.35 4 24.6 6.88 0.35 6 26 5.09 0.35",
            "H ece8dc d83838 9.6 18 9 sleepy 20 5.4 2.7 2;X faf8f0 -2 1.4 -6 9 -10 13 -9 18 -11 23 -6 28 0 27 5 30 10 25 9 20 11 14 6 9 0 10.6;E ffbc14 0 19 1.6 7 7 4",
            "H c89450 d83838 8.6 17 9 shades 20 3.6 3 2.2;B b9813e 0 17 -0.2 8.6 8 3.2;E b9813e -4.6 25 -0.2 5.2 5 3.2;E b9813e 4.6 25 -0.2 5.2 5 3.2;B e8ba70 0 17 0.5 7.6 7.4 3;E e8ba70 -4.2 24.6 0.5 4.4 4.2 3;E e8ba70 4.2 24.6 0.5 4.4 4.2 3;B ffe050 0 27 4 2.4 2 0.7",
            "H e0b020 d83838 11 16 9 happy 18 5.2 2.8 2;X ffcc2c -5 5 -11 9 11 9 11 28 -11 16;E d09614 -7 12 5 1.4 1.68 0.84;E d09614 7 12 5 1.4 1.68 0.84;E d09614 7 25 5 1.4 1.68 0.84;E d09614 -6 17 5 1.4 1.68 0.84;E d09614 1 11 5 1.4 1.68 0.84",
            "H e0a830 d83838 7 20 8 crazy 20 2.2 2.6 2;X ffc846 -2 2 0 8 11 27 -11 27;T c47c34 -11 28 0 2.4 0 29.4 0 2.6 11 28 0 2.4;E c83024 -6 25 2 2 2 0.9;E c83024 6 24.6 2 2 2 0.9;E c83024 -1 14 2 2 2 0.9;E c83024 2 26 2 2 2 0.9",
            "H c08440 d83838 10.4 18 9 happy 25.6 5.2 2.4 1.8;T d69650 6.8 19 0 4.2 6.39 21.33 0 4.2 5.21 23.37 0 4.2 3.4 24.89 0 4.2 1.18 25.7 0 4.2 -1.18 25.7 0 4.2 -3.4 24.89 0 4.2 -5.21 23.37 0 4.2 -6.39 21.33 0 4.2 -6.8 19 0 4.2 -6.39 16.67 0 4.2 -5.21 14.63 0 4.2 -3.4 13.11 0 4.2 -1.18 12.3 0 4.2 1.18 12.3 0 4.2 3.4 13.11 0 4.2 5.21 14.63 0 4.2 6.39 16.67 0 4.2 6.8 19 0 4.2;T ff70b2 6.8 19 1.2 3.9 6.39 21.33 1.2 3.9 5.21 23.37 1.2 3.9 3.4 24.89 1.2 3.9 1.18 25.7 1.2 3.9 -1.18 25.7 1.2 3.9 -3.4 24.89 1.2 3.9 -5.21 23.37 1.2 3.9 -6.39 21.33 1.2 3.9 -6.8 19 1.2 3.9 -6.39 16.67 1.2 3.9 -5.21 14.63 1.2 3.9 -3.4 13.11 1.2 3.9 -1.18 12.3 1.2 3.9 1.18 12.3 1.2 3.9 3.4 13.11 1.2 3.9 5.21 14.63 1.2 3.9 6.39 16.67 1.2 3.9 6.8 19 1.2 3.9;T ff5050 6 19 5.1 0.4 6.9 19.5 5.1 0.4;T 50c8ff 4.23 24.33 5.1 0.4 5.13 24.83 5.1 0.4;T ffffff -5.42 21.56 5.1 0.4 -4.52 22.06 5.1 0.4;T 78e678 -6.1 15.99 5.1 0.4 -5.2 16.49 5.1 0.4;T ff5050 -1.6 11.57 5.1 0.4 -0.7 12.07 5.1 0.4;T 50c8ff 3.81 14.36 5.1 0.4 4.71 14.86 5.1 0.4;T ffe63c 6.8 19.11 5.1 0.4 7.7 19.61 5.1 0.4;T ff5050 -6.2 21.8 5.1 0.4 -5.3 22.3 5.1 0.4;T 50c8ff -6.76 15.52 5.1 0.4 -5.86 16.02 5.1 0.4;T ffe63c -1.17 13.11 5.1 0.4 -0.27 13.61 5.1 0.4;T ffffff 4.4 13.82 5.1 0.4 5.3 14.32 5.1 0.4;T 78e678 7.6 19.26 5.1 0.4 8.5 19.76 5.1 0.4",
            "H b07c40 d83838 10 18 9 angry 20 4.6 2.8 2.1;E ce9654 0 19 0 10.4 10.4 4.6;E 7a4a28 -6 25 3.6 1.7 1.7 1;E 7a4a28 4 26.4 3.4 1.4 1.4 1;E 7a4a28 7.4 17 3.4 1.5 1.5 1;E 7a4a28 -7 15 3.2 1.4 1.4 1;E 7a4a28 3 11.6 3.6 1.6 1.6 1;E 7a4a28 -2 28 2.2 1 1 1",
            "H e87cac d83838 7.6 15 9 happy 21.5 8.4 2.6 1.9;L ff96c4 0 0 1 17 0 17.5 9.4 21 8.6 23 6.4 26 5.4 28 3 30 0;L 5abedc 0 0 1 8 0 8.2 5.6 18 8 18.5 0;E d8322c 0 31 0 2.4 2.4 2.4;E fff08c 3.13 18.36 -0.02 0.6 0.6 0.6;E fff08c -3.03 23.43 -7.8 0.6 0.6 0.6;E fff08c 1.65 24.59 -7.79 0.6 0.6 0.6;E fff08c 6 19.96 2.93 0.6 0.6 0.6;E fff08c -2.42 19.16 -4.81 0.6 0.6 0.6;E fff08c -7.24 25.44 -1.19 0.6 0.6 0.6;E fff08c 5.29 19.12 -0.01 0.6 0.6 0.6;E fff08c -3.09 24.6 -7.33 0.6 0.6 0.6;E fff08c -1.88 23.68 -8.11 0.6 0.6 0.6;E fff08c 5.83 23.63 5.96 0.6 0.6 0.6;E fff08c 5.08 19.91 -4.22 0.6 0.6 0.6;E fff08c -1.48 26.25 6.21 0.6 0.6 0.6;E fff08c -4.85 20.53 -5.46 0.6 0.6 0.6;E fff08c -7.62 21.15 -1.72 0.6 0.6 0.6",
            "H e8c878 3c6ee6 6.4 16 9 crazy 16 6.9 2.4 2;L f4f0e8 0 0 1 8 0 8.2 4.6 22 7.8 22.4 0;T d8322c 1.88 8.6 4.53 0.9 2.98 22 7.21 1.3;T d8322c 4.53 8.6 1.88 0.9 7.21 22 2.98 1.3;T d8322c 4.53 8.6 -1.88 0.9 7.21 22 -2.98 1.3;T d8322c 1.88 8.6 -4.53 0.9 2.98 22 -7.21 1.3;T d8322c -1.88 8.6 -4.53 0.9 -2.98 22 -7.21 1.3;T d8322c -4.53 8.6 -1.88 0.9 -7.21 22 -2.98 1.3;T d8322c -4.53 8.6 1.88 0.9 -7.21 22 2.98 1.3;T d8322c -1.88 8.6 4.53 0.9 -2.98 22 7.21 1.3;E ffeca8 -5 23 2 2.7 2.7 2.7;E ffeca8 0 23.4 4 2.7 2.7 2.7;E ffeca8 5 23 1 2.7 2.7 2.7;E ffeca8 -3 25.6 -2 2.7 2.7 2.7;E ffeca8 3 25.8 2 2.7 2.7 2.7;E ffeca8 0 24 -4 2.7 2.7 2.7;E ffeca8 -5 23 -3 2.7 2.7 2.7;E ffeca8 5 23 -3 2.7 2.7 2.7;E ffeca8 0 27.4 0 2.7 2.7 2.7",
            "H b84430 d83838 7.6 18 9 shades 22 4.9 2.2 1.8;T ce4e34 0 11 0 4.6 0 29 0 4.6;T deaa5c -4.6 11.5 -1.6 3.6 -4.8 23 -1.6 3.6;T deaa5c 4.6 11.5 -1.6 3.6 4.8 23 -1.6 3.6;E deaa5c 0 11 -1 6.6 3.4 5;T f8d438 -2 30 4 0.5 1.6 27.6 4.6 0.6 -2 26 4.9 0.6;T f8d438 -2 17 4.9 0.6 2 15 4.9 0.6 -2 13 4.9 0.6",
            "H c88438 d83838 9.8 15 9 sleepy 21 9 2.6 1.9;L da9442 0 0 1 9 0 9.4 8.6 12.4 9.4 13 0;L 6c4124 0 0 1 13 0 13.2 10.2 15.6 10.2 16 0;X f8d438 -8 8 -9 16 9 16 9 16.8 -9 16.8;E 60be42 8.6 17.2 0 2.6 1 2.6;E 60be42 7.45 17.2 4.3 2.6 1 2.6;E 60be42 4.3 17.2 7.45 2.6 1 2.6;E 60be42 0 17.2 8.6 2.6 1 2.6;E 60be42 -4.3 17.2 7.45 2.6 1 2.6;E 60be42 -7.45 17.2 4.3 2.6 1 2.6;E 60be42 -8.6 17.2 0 2.6 1 2.6;E 60be42 -7.45 17.2 -4.3 2.6 1 2.6;E 60be42 -4.3 17.2 -7.45 2.6 1 2.6;E 60be42 -0 17.2 -8.6 2.6 1 2.6;E 60be42 4.3 17.2 -7.45 2.6 1 2.6;E 60be42 7.45 17.2 -4.3 2.6 1 2.6;L e8a448 0 0 1 17.6 0 17.8 9.6 22 9 25.6 6.4 27.6 0;E fff4c8 -4.09 17.44 -1.27 0.55 0.55 0.55;E fff4c8 2.77 27.04 0.72 0.55 0.55 0.55;E fff4c8 -3.63 18.52 4.92 0.55 0.55 0.55;E fff4c8 6.33 22.71 -4.78 0.55 0.55 0.55;E fff4c8 -4.09 26.61 0.87 0.55 0.55 0.55;E fff4c8 -6.64 21.78 -4.46 0.55 0.55 0.55;E fff4c8 -4.71 19.54 -5.34 0.55 0.55 0.55;E fff4c8 5.46 21.58 -5.81 0.55 0.55 0.55;E fff4c8 1.74 24.38 -6.97 0.55 0.55 0.55;E fff4c8 -2 16.85 -1.35 0.55 0.55 0.55;E fff4c8 -8 22.09 -0.23 0.55 0.55 0.55;E fff4c8 -2.1 17.13 -2.73 0.55 0.55 0.55",
            "H d8a838 d83838 10.6 16 9 happy 16.4 4.3 2.8 2;X f4c44c -4.2 -2 -11 19 -9 13 -4 9.4 4 9.4 9 13 11 19 6 22 -6 22;X f4c44c 2 4.2 -11 19 -9 13 -4 9.4 4 9.4 9 13 11 19 6 21 -6 21;B 7a4a28 0 17 0 8.4 4 2;E 60be42 -7 22.6 0 2.8 2.4 2.4;E 60be42 -3.5 22.6 0 2.8 2.4 2.4;E 60be42 0 22.6 0 2.8 2.4 2.4;E 60be42 3.5 22.6 0 2.8 2.4 2.4;E 60be42 7 22.6 0 2.8 2.4 2.4;E d8322c -5 23.6 1 1.8 1.8 1.8;E d8322c 1.8 23.6 1 1.8 1.8 1.8;E d8322c 5.6 23.6 1 1.8 1.8 1.8",
            "H e4e0d4 d83838 8 16 9 happy 17.5 6.5 2.8 2.1;L f8f6ee 0 0 0.8 8 0 8.6 6.8 11 8 21 8 23 6.4 23.4 0;L 1c3426 0 0 0.8 9.4 0 9.6 8.25 12.6 8.25 12.8 0;T fa805c -7 23 0 3.4 -3 25.4 0 4 3 25.4 0 4 7 23 0 3.4;T ffd6c4 -5 28.6 1.5 0.45 -3 26 4 0.45;T ffd6c4 -1 28.6 1.5 0.45 1 26 4 0.45;T ffd6c4 3 28.6 1.5 0.45 5 26 4 0.45",
            "H c4d0e0 4682e6 7 18 9 happy 20 5.2 2.8 2.1;B ecf2fa 0 17 0 7 9 5;X ecf2fa -5 5 -7 26 7 26 3 30.6 -3 30.6;B 4682e6 0 31.4 0 3.4 1 1.2;B 4682e6 0 11 0 7.15 2.4 5.15",
            "H 1e8aa4 d83838 7.4 18 9 shades 21 7.4 2.8 2;L 26aac8 0 0 1 8 0 8.4 6 10 7.4 26 7.4 27.6 6 28 0;L c8ced6 0 0 1 28 0 28.1 5.6 29 5.6 29.1 0;B 808690 0 29.4 1 1.2 0.35 2.2;L f4f0e8 0 0 1 12 0 12.2 7.55 14.4 7.55 14.6 0",
            "H c09870 9664e6 6.8 17 9 happy 19.5 7.2 2.6 2;L deb48c 0 0 1 8 0 8.2 5.4 25 8 25.4 0;L ff8cbe 0 0 1 25 0 25.2 8.6 27 8.4 28 5 28.4 0;T 785adc 1 27 0 1.1 3.6 35 0 1.1;E 3a221c 0 10 5.5 1.3 1.3 1.3;E 3a221c 3.23 10 4.45 1.3 1.3 1.3;E 3a221c 5.23 10 1.7 1.3 1.3 1.3;E 3a221c 5.23 10 -1.7 1.3 1.3 1.3;E 3a221c 3.23 10 -4.45 1.3 1.3 1.3;E 3a221c 0 10 -5.5 1.3 1.3 1.3;E 3a221c -3.23 10 -4.45 1.3 1.3 1.3;E 3a221c -5.23 10 -1.7 1.3 1.3 1.3;E 3a221c -5.23 10 1.7 1.3 1.3 1.3;E 3a221c -3.23 10 4.45 1.3 1.3 1.3;E 3a221c 2.3 12.6 5.43 1.3 1.3 1.3;E 3a221c 5.05 12.6 3.05 1.3 1.3 1.3;E 3a221c 5.88 12.6 -0.51 1.3 1.3 1.3;E 3a221c 4.46 12.6 -3.86 1.3 1.3 1.3;E 3a221c 1.34 12.6 -5.75 1.3 1.3 1.3;E 3a221c -2.3 12.6 -5.43 1.3 1.3 1.3;E 3a221c -5.05 12.6 -3.05 1.3 1.3 1.3;E 3a221c -5.88 12.6 0.51 1.3 1.3 1.3;E 3a221c -4.46 12.6 3.86 1.3 1.3 1.3;E 3a221c -1.34 12.6 5.75 1.3 1.3 1.3",
            "H 74c4a8 d83838 8 19 8 crazy 23.4 8.2 2.8 2;E 92e2c4 0 22 0 8.6 6.6 8.6;E 92e2c4 0 28.6 0 5.6 4.6 5.6;L dca050 0 0 1 7 0 8 1.6 19 6.8 19.4 0;E d8322c 2 33.4 0 1.8 1.8 1.8;E 92e2c4 2.57 18.4 6.08 2.4 2.8 2.4;E 92e2c4 6.12 18.4 2.48 2.4 2.8 2.4;E 92e2c4 6.08 18.4 -2.57 2.4 2.8 2.4;E 92e2c4 2.48 18.4 -6.12 2.4 2.8 2.4;E 92e2c4 -2.57 18.4 -6.08 2.4 2.8 2.4;E 92e2c4 -6.12 18.4 -2.48 2.4 2.8 2.4;E 92e2c4 -6.08 18.4 2.57 2.4 2.8 2.4;E 92e2c4 -2.48 18.4 6.12 2.4 2.8 2.4",
            "H dcc8cc d83838 7.8 17 9 sleepy 19.4 8 2.8 2;L fcecf0 0 0 1 9 0 9.4 6.4 11 8 25 8 26.6 6.4 27 0;T 7a4a28 3 27 0 0.7 8 34 0 0.6;E ffa0b4 -5 16 6.4 1.5 1 0.6;E ffa0b4 5 16 6.4 1.5 1 0.6",
            "H 78d250 d83838 7.8 17 9 happy 19 7.5 2.7 2.1;L 78d250 0 0 1 8 0 8.2 11 10 10.4 15 8 21 7.4 25 6 27.4 3.4 28 0;E d8322c 0 29.4 0 2.4 2.4 2.4;T 5c7a2a 0 30.6 0 1 0.4 33 0 0.8 1.4 34.2 0 0.6",
            "H d8c49c d83838 5.4 16 9 happy 15 5.6 2.2 1.7;L f0dcb4 0 0 1 8 0 8.4 5 12 5.8 21 4.8 22 0;L d8322c 0 0 1 19 0 19.2 11 21 11.2 25 9 28.6 5.4 30 0;E f4f0e8 -6 26 5.2 2.2 1.54 2.2;E f4f0e8 3 28.4 4.4 1.7 1.19 1.7;E f4f0e8 8 23.6 5 2 1.4 2;E f4f0e8 -1 23 9.6 1.3 0.91 1.3;E f4f0e8 0 29.4 -3 2 1.4 2;E f4f0e8 -9 23 -3 1.8 1.26 1.8;E f4f0e8 7 26 -5 2 1.4 2",
            "H 40a054 7a4a28 5.2 15 9 shades 23 5.4 2.4 1.8;L 40a054 0 0 1 8 0 8.4 5 27 5.4 30 3.6 31 0;T 40a054 -5 17 0 2.4 -9 18 0 2.4 -9.4 24 0 2.4;T 40a054 5 19 0 2.4 9 20 0 2.4 9.4 26 0 2.4;E ff6eaa 1.8 31.8 0 1.5 1 1.5;E ff6eaa 0.56 31.8 1.71 1.5 1 1.5;E ff6eaa -1.46 31.8 1.06 1.5 1 1.5;E ff6eaa -1.46 31.8 -1.06 1.5 1 1.5;E ff6eaa 0.56 31.8 -1.71 1.5 1 1.5;E f8d438 0 32.4 0 1.2 1.2 1.2;E e6f5c8 1.76 24.41 -4.28 0.35 0.35 0.35;E e6f5c8 -0.45 24.98 4.39 0.35 0.35 0.35;E e6f5c8 2.17 28.02 0.96 0.35 0.35 0.35;E e6f5c8 2.48 20.46 -4.84 0.35 0.35 0.35;E e6f5c8 -4.26 22.47 -2.92 0.35 0.35 0.35;E e6f5c8 2.74 24.06 3.87 0.35 0.35 0.35;E e6f5c8 -0.09 27.37 -3.01 0.35 0.35 0.35;E e6f5c8 -5.18 19.94 1.78 0.35 0.35 0.35;E e6f5c8 -3.69 11.74 0.82 0.35 0.35 0.35;E e6f5c8 -3.09 26.87 1.41 0.35 0.35 0.35;E e6f5c8 -0.69 27.93 -2.38 0.35 0.35 0.35;E e6f5c8 -1.33 11.71 3.52 0.35 0.35 0.35;E e6f5c8 -3.65 16.88 3.95 0.35 0.35 0.35;E e6f5c8 5.09 18.21 2.05 0.35 0.35 0.35;E e6f5c8 0.33 10.22 2.61 0.35 0.35 0.35;E e6f5c8 5.35 16.71 -0.08 0.35 0.35 0.35;E e6f5c8 -3.8 11.99 -0.99 0.35 0.35 0.35;E e6f5c8 4.12 13.38 1.92 0.35 0.35 0.35;E e6f5c8 4.71 19.85 2.8 0.35 0.35 0.35;E e6f5c8 3.88 12.92 2 0.35 0.35 0.35;E e6f5c8 -5.33 21.22 0.57 0.35 0.35 0.35;E e6f5c8 -2.47 10.08 -0.28 0.35 0.35 0.35;E e6f5c8 -2.25 19.98 -4.99 0.35 0.35 0.35;E e6f5c8 2.48 10.44 -1.38 0.35 0.35 0.35;E e6f5c8 -1.08 25.34 -4.11 0.35 0.35 0.35;E e6f5c8 -1.61 27.35 -2.56 0.35 0.35 0.35;E e6f5c8 -5.23 21.17 -1.22 0.35 0.35 0.35;E e6f5c8 3.65 11.68 0.84 0.35 0.35 0.35;E e6f5c8 2.21 25.26 -3.68 0.35 0.35 0.35;E e6f5c8 3.46 15.02 -3.67 0.35 0.35 0.35",
            "H c49258 5a5a64 9 17 9 sleepy 21 6.8 2.9 2.1;E c49258 -1 21 0 8.4 9.4 7;E c49258 1 15 0 9.4 8 7.4;E 825a30 0.03 25.37 -4.87 0.6 0.6 0.6;E 825a30 -5.69 14.77 -5.07 0.6 0.6 0.6;E 825a30 0.38 27.38 -2.48 0.6 0.6 0.6;E 825a30 -6.44 23.65 2.96 0.6 0.6 0.6;E 825a30 1.01 8.07 -0.22 0.6 0.6 0.6;E 825a30 3.96 9.5 -2.08 0.6 0.6 0.6;E 825a30 -5.81 13.62 -4.5 0.6 0.6 0.6;E 825a30 -1.61 8.38 1.48 0.6 0.6 0.6;E 825a30 0.56 17.26 -7.17 0.6 0.6 0.6;E 825a30 -8.77 17.12 1.48 0.6 0.6 0.6;E 825a30 -7.33 15.46 -3.75 0.6 0.6 0.6;E 825a30 -4.67 24.8 -3.73 0.6 0.6 0.6;E 825a30 -0.28 26.34 -3.96 0.6 0.6 0.6;E 825a30 -5.93 24.52 2.71 0.6 0.6 0.6",
            "H e0b828 d83838 6.4 15 9 happy 21.6 5.5 2.2 1.8;L f0c428 0 0 1 9 0 10 4.4 20 5.4 27 4 30.6 0;E ffe258 0 16 5.2 1.25 1.25 1.25;E ffe258 2.6 16 4.5 1.25 1.25 1.25;E ffe258 4.5 16 2.6 1.25 1.25 1.25;E ffe258 5.2 16 0 1.25 1.25 1.25;E ffe258 4.5 16 -2.6 1.25 1.25 1.25;E ffe258 2.6 16 -4.5 1.25 1.25 1.25;E ffe258 0 16 -5.2 1.25 1.25 1.25;E ffe258 -2.6 16 -4.5 1.25 1.25 1.25;E ffe258 -4.5 16 -2.6 1.25 1.25 1.25;E ffe258 -5.2 16 -0 1.25 1.25 1.25;E ffe258 -4.5 16 2.6 1.25 1.25 1.25;E ffe258 -2.6 16 4.5 1.25 1.25 1.25;E ffe258 1.49 18.4 5.19 1.25 1.25 1.25;E ffe258 3.89 18.4 3.75 1.25 1.25 1.25;E ffe258 5.24 18.4 1.3 1.25 1.25 1.25;E ffe258 5.19 18.4 -1.49 1.25 1.25 1.25;E ffe258 3.75 18.4 -3.89 1.25 1.25 1.25;E ffe258 1.3 18.4 -5.24 1.25 1.25 1.25;E ffe258 -1.49 18.4 -5.19 1.25 1.25 1.25;E ffe258 -3.89 18.4 -3.75 1.25 1.25 1.25;E ffe258 -5.24 18.4 -1.3 1.25 1.25 1.25;E ffe258 -5.19 18.4 1.49 1.25 1.25 1.25;E ffe258 -3.75 18.4 3.89 1.25 1.25 1.25;E ffe258 -1.3 18.4 5.24 1.25 1.25 1.25;E ffe258 0 25.6 4.6 1.25 1.25 1.25;E ffe258 2.3 25.6 3.98 1.25 1.25 1.25;E ffe258 3.98 25.6 2.3 1.25 1.25 1.25;E ffe258 4.6 25.6 0 1.25 1.25 1.25;E ffe258 3.98 25.6 -2.3 1.25 1.25 1.25;E ffe258 2.3 25.6 -3.98 1.25 1.25 1.25;E ffe258 0 25.6 -4.6 1.25 1.25 1.25;E ffe258 -2.3 25.6 -3.98 1.25 1.25 1.25;E ffe258 -3.98 25.6 -2.3 1.25 1.25 1.25;E ffe258 -4.6 25.6 -0 1.25 1.25 1.25;E ffe258 -3.98 25.6 2.3 1.25 1.25 1.25;E ffe258 -2.3 25.6 3.98 1.25 1.25 1.25;E ffe258 0.88 28 3.08 1.25 1.25 1.25;E ffe258 2.3 28 2.22 1.25 1.25 1.25;E ffe258 3.11 28 0.77 1.25 1.25 1.25;E ffe258 3.08 28 -0.88 1.25 1.25 1.25;E ffe258 2.22 28 -2.3 1.25 1.25 1.25;E ffe258 0.77 28 -3.11 1.25 1.25 1.25;E ffe258 -0.88 28 -3.08 1.25 1.25 1.25;E ffe258 -2.3 28 -2.22 1.25 1.25 1.25;E ffe258 -3.11 28 -0.77 1.25 1.25 1.25;E ffe258 -3.08 28 0.88 1.25 1.25 1.25;E ffe258 -2.22 28 2.3 1.25 1.25 1.25;E ffe258 -0.77 28 3.11 1.25 1.25 1.25;T 6eb43c 0 9 2 3 -6 14 2 2.6 -7.4 22 1 0.3;T 6eb43c 0 9 2 3 6 14 2 2.6 7.4 22 1 0.3;T 6eb43c 0 9 -2 3 0 16 -5.6 3 0 23 -5.4 0.3",
            "H 70727c 50505f 9.4 17 9 angry 19 7.7 3 2.1;E 8a8c96 0 18 0 9 9 7.6;E 8a8c96 -5 14 1 5.6 5.6 5.6;E 8a8c96 5 23 -1 5.4 5.4 5.4;E 80828c 5.6 13 0 5 5 5;E 94969f -4 24 0 5 5 5;T 3f9a3c -2 27 2 0.5 -5 29.4 2 1.8 -8 29 2 0.2",
            "H c8d4e8 5aa0f0 10 16 10 sleepy 19 8.2 2.8 2;E e8f2ff -7 17 0 5.4 5.4 5.4;E e8f2ff 7 17 0 5.4 5.4 5.4;E e8f2ff -3 23 0 6.4 6.4 6.4;E e8f2ff 4 22 0 6 6 6;E e8f2ff 0 17 1 7.4 7.4 7.4;E e8f2ff 0 17 -2 7 7 7;E e8f2ff 9 20 0 3.6 3.6 3.6;E e8f2ff -9 20 0 3.4 3.4 3.4",
            "H f0a820 f0781e 8.4 17 10 shades 21 6.1 2.8 2;E ffce24 0 20 0 8.4 8.4 6;T ff8c1e 7 20 -1 2 12.6 20 -1 0.2;T ff8c1e 5.66 24.11 -1 2 10.19 27.41 -1 0.2;T ff8c1e 2.16 26.66 -1 2 3.89 31.98 -1 0.2;T ff8c1e -2.16 26.66 -1 2 -3.89 31.98 -1 0.2;T ff8c1e -5.66 24.11 -1 2 -10.19 27.41 -1 0.2;T ff8c1e -7 20 -1 2 -12.6 20 -1 0.2;T ff8c1e -5.66 15.89 -1 2 -10.19 12.59 -1 0.2;T ff8c1e -2.16 13.34 -1 2 -3.89 8.02 -1 0.2;T ff8c1e 2.16 13.34 -1 2 3.89 8.02 -1 0.2;T ff8c1e 5.66 15.89 -1 2 10.19 12.59 -1 0.2",
            "H e8d070 9664e6 9 18 9 sleepy 20.4 4.9 1.9 1.6;T ffec96 4.7 26.75 0 0.6 1 27.8 0 2.6 -3.24 26.39 0 4 -5.95 22.67 0 4.8 -6.15 17.98 0 5 -3.76 14.02 0 4.8 0.36 12.23 0 4 4.7 13.25 0 2.6 7.53 16.34 0 0.6;E e2c86e -7 22 4.6 1.2 1.44 0.72;E e2c86e -2 13.4 4.4 1.2 1.44 0.72;E e2c86e -6 16 4.8 1.2 1.44 0.72",
            "H e4bc20 3c6ee6 8 18 9 happy 20.6 3.2 2.4 1.9;X ffda30 -3 3 0 33.5 4 25.5 12.84 24.17 6.47 17.9 7.94 9.08 0 13.2 -7.94 9.08 -6.47 17.9 -12.84 24.17 -4 25.5",
            "H c8c4e0 7864b4 8.2 18 9 crazy 22 8.5 3 2.2;L eeecfc 0 0 1 9 0 9.2 9 14 8.2 22 8.6 27 6.4 30 3 30.6 0;E eeecfc 0 9.6 7 2.8 2.6 2.8;E eeecfc 4.95 9.6 4.95 2.8 2.6 2.8;E eeecfc 7 9.6 0 2.8 2.6 2.8;E eeecfc 4.95 9.6 -4.95 2.8 2.6 2.8;E eeecfc 0 9.6 -7 2.8 2.6 2.8;E eeecfc -4.95 9.6 -4.95 2.8 2.6 2.8;E eeecfc -7 9.6 -0 2.8 2.6 2.8;E eeecfc -4.95 9.6 4.95 2.8 2.6 2.8",
            "H 34b4a0 6e50dc 9.8 15 9 happy 17.4 9.2 3 2.2;L 46d6be 0 0 1 8 0 8.4 10 12 11 17 9 22 7.4 26 4 29 2 31 0;E b4faf0 -4 21 6 1.4 1.8 1;E b4faf0 5 13 9 1 1 0.8",
            "H d85c14 d83838 5 18 9 angry 20 5 2.1 1.8;L f8701e 0 0 1 9 0 9.2 7.6 30 2 31 0;B f06418 0 8.8 0 9 1 8;L f4f0e8 0 0 1 13 0 13.1 6.75 16 5.95 16.1 0;L f4f0e8 0 0 1 23.6 0 23.7 3.95 26.4 3.25 26.5 0",
            "H cfc8bc 64b4f0 8.6 17 9 crazy 20 8.5 3 2.2;L f4f0e8 0 0 1 9 0 9.2 8.6 26.8 8.6 27 0;L e4ded2 0 0 1 27 0 27.05 7.4 27.4 7.4 27.45 0;L a06e3c 0 0 1 27.4 0 27.5 3 27.9 3 28 0;X f4f0e8 5 6.4 6 25 11 23 11 11 9.4 12.4 7.8 11 6 12.4",
            "H 4668c0 fad63c 5.8 18 9 happy 21.4 6 2.4 1.9;T 5a82e6 0 30 0 6 0 17 0 6 1 13 1 6 4 11 2 5.4 8 11 2.6 4.6;T f4f0e8 0 27.6 0 6.2 0 26 0 6.2;T f4f0e8 0 30.6 0 6.25 0 29.4 0 6.25;E fa5a5a 10 11 2.8 3.6 4.2 4",
            "H 5a6c78 46505a 7.8 18 9 angry 19 7.9 2.9 2.1;L 8296a0 0 0 1 8 0 8.2 6.6 25 8.4 25.2 0;L a0b2bc 0 0 1 25 0 25.2 9.4 27 9.2 28.4 4 29 0;B a0b2bc 0 29.8 0 2.6 0.9 1.2;T fad63c 5 26 3 0.8 8 30 3 1.6 10.6 31 3 0.2;T 5a6c78 5.58 10 -4.06 0.55 6.71 23 -4.88 0.55;T 5a6c78 -5.58 10 -4.06 0.55 -6.71 23 -4.88 0.55;T 5a6c78 0.01 10 -6.9 0.55 0.01 23 -8.3 0.55;T 5a6c78 6.65 10 1.85 0.55 8 23 2.22 0.55;T 5a6c78 -6.65 10 1.85 0.55 -8 23 2.22 0.55",
            "H 983c2c f0be28 11 18 9 shades 19 5.3 3 2.2;B be4c38 0 18 0 11 8 5;B e8c8aa 0 13 0 11.1 0.35 5.1;B e8c8aa 0 23 0 11.1 0.35 5.1;B e8c8aa -5.5 25.4 0 0.35 2.5 5.1;B e8c8aa 5.5 25.4 0 0.35 2.5 5.1;B e8c8aa -7 10.6 0 0.35 2.5 5.1;B e8c8aa 7 10.6 0 0.35 2.5 5.1",
            "H dcd060 d83838 6.4 19 9 happy 23 8.7 2.8 2.1;L fff078 0 0 1 12 0 12.4 4 17 6 22 9 27 7.8 30.4 4.4 31.4 0;L a0aab8 0 0 1 7.6 0 8 3.4 9 4.2 13 4.2 13.4 0;L 5f697a 0 0 1 9.4 0 9.5 4.4 10.2 4.4 10.3 0;L 5f697a 0 0 1 11.4 0 11.5 4.4 12.2 4.4 12.3 0",
            "H 7cc840 3c6ee6 8.6 16 9 cute 19 8.6 3.4 2.5;E 86d24a 0 18 0 9.4 9.4 9.2;T 4f9a2c 0 27 0 1 1.5 30 0 0.7 4 30.5 0 0.4;E 6cc03a 5 30.2 0 2.6 1 1.6",
            "H 8a94a8 e04040 8 17 9 none 23 6.4 2.6 1.7;B b8c2d4 0 15 0 7 6 4.5;B d4dcea 0 26 0 7.5 5 6;B 5a6478 0 21 0 3 1.5 3;T 8a94a8 0 31 0 0.6 0 35 0 0.5;E ff3030 0 36 0 1.5 1.5 1.5;E ffd23f -3 15 4.6 1.2 1.2 1.2;E 40e060 0 15 4.6 1.2 1.2 1.2;E 40b0ff 3 15 4.6 1.2 1.2 1.2;E 5a6478 -8 26 0 1.4 2.4 2.4;E 5a6478 8 26 0 1.4 2.4 2.4;E 182030 0 26 4.8 6 3.2 1.4;E 40e0ff -2.8 26.6 6.1 1.5 1.5 0.5;E 40e0ff 2.8 26.6 6.1 1.5 1.5 0.5;E ff5050 0 23.9 6.1 3 0.5 0.5",
            "H 262630 16161c 6 17 9 cute 24 6.6 2.4 1.6;L 262630 0 0 0.85 9 3 11 6 18 6.5 20 4;E 262630 0 25 0 7.4 7 7;E f0c8a0 0 24.4 3.2 5.6 2.4 4.2;B d02838 0 28.4 0 7.3 0.9 6.9;T d02838 -3 28.4 -6.5 1 -8 27 -9 0.9 -12 28 -10 0.4;B d02838 0 13 0 6.3 0.9 5.6;T c0c8d8 -7 9 -6 0.6 7 25 -6 0.6",
            "H e8ecf4 6a7488 8 17 9 cute 24.5 8 2.8 1.9;L e8ecf4 0 0 0.8 9 4 11 7 18 7.4 20 5;E e8ecf4 0 25.5 -1 8.6 8.4 7.8;E f0c8a0 0 24.8 1.5 6.6 6.4 6.4;T ff8a20 -7 19 3 0.8 0 18 6 0.8 7 19 3 0.8;B 8a94a8 0 16 -6 5 5 2;E ff3030 -2.5 15 6 1 1 1;E 40b0ff 2.5 15 6 1 1 1;B ff8a20 0 11.5 0 7 0.8 5.8",
            "H 1c2030 f59a20 8 17 9 cute 23.5 7.2 2.6 1.9;L 1c2030 0 0 0.85 8 3 10 8 16 9 22 7.6 28 6 31 2;E f4f6fa 0 16 3.4 6.6 7.6 5;E f59a20 0 20.6 8 2.4 1.1 2.6",
            "H 56b83c 2e7d22 8.6 16 9 none 19 8.6 3.6 2;E 62c844 0 17 0 9.6 8.4 8;E 62c844 -4.5 25 1 3.8 3.8 3.8;E 62c844 4.5 25 1 3.8 3.8 3.8;E ffffff -4.5 25.4 3.6 2.4 2.4 2.4;E ffffff 4.5 25.4 3.6 2.4 2.4 2.4;E 101010 -4.5 25.4 5.6 1.2 1.2 1.2;E 101010 4.5 25.4 5.6 1.2 1.2 1.2;E d6f0a8 0 13.5 4.6 6 5 4;E 2a1010 0 18.4 7.6 4.6 0.7 0.8;E ff8ca0 -6 19.6 6.2 1.4 0.9 0.8;E ff8ca0 6 19.6 6.2 1.4 0.9 0.8",
            "H ffd630 f57a20 8 16 9 cute 25 6 2.4 1.7;E ffd630 0 15 0 8.4 7 7.6;E ffd630 0 25 1 6.4 6.4 6.4;E f59a20 0 22.8 7.6 3 1.1 2.8;T ffd630 0 16 -7 2.4 0 19 -10 0.6;T e8b820 0 31 1 0.6 1.5 34 0 0.3",
            "H 9a6030 6a3c1c 8.6 17 9 cute 25 6.8 2.6 1.8;E 9a6030 0 15 0 8.6 8 7;E 9a6030 0 26 0 7.6 7 6.6;E 9a6030 -6 32 0 2.6 2.6 2.6;E 9a6030 6 32 0 2.6 2.6 2.6;E d8a878 -6 32 1.6 1.5 1.5 1.5;E d8a878 6 32 1.6 1.5 1.5 1.5;E d8a878 0 23 5.6 3.2 2.4 2;E 201008 0 24 7.6 1.1 0.8 0.8;E d8a878 0 14 4.4 5 5.4 3.4",
            "H f0a040 ffffff 8 17 9 cute 25 6.6 2.8 2;E f0a040 0 15 0 7.4 7.4 6;E f0a040 0 26 0 8 6.8 6.6;X f0a040 -1.5 1.5 -7.5 29 -6 36 -2 32;X f0a040 -1.5 1.5 7.5 29 6 36 2 32;E e86a90 0 23.6 6.8 0.9 0.7 0.6;T ffffff -2 23 6.2 0.15 -9 24 5 0.1;T ffffff 2 23 6.2 0.15 9 24 5 0.1;E fff0dc 0 14 3.6 4.4 5 3;T f0a040 0 11 -5 1.4 5 12 -9 1.3 8 20 -8 1.1 6 24 -7 0.9",
            "H 202024 101014 9 17 9 cute 25 7 3 1.8;E f4f4f0 0 15 0 8.8 8 7.2;E f4f4f0 0 26 0 8 7.2 6.8;E 202024 -6.4 32 0 2.8 2.8 2.8;E 202024 6.4 32 0 2.8 2.8 2.8;E 202024 -3 25.2 5.2 2.6 3 1.6;E 202024 3 25.2 5.2 2.6 3 1.6;E 202024 0 22.6 6.8 1.1 0.8 0.7;E 202024 0 18 0 9 2 7.4",
            "H 8ce878 7040d0 5 15 9 cute 24 7.6 3.4 2.8;L 7040d0 0 0 0.8 9 3 11 5 17 4.6 18 2;E 8ce878 0 25 0 9 8 7.4;T 8ce878 -3 31 0 0.6 -7 37 0 0.4;T 8ce878 3 31 0 0.6 7 37 0 0.4;E ff60d0 -7 37.4 0 1.4 1.4 1.4;E ff60d0 7 37.4 0 1.4 1.4 1.4",
            "H e8e4d4 6a6460 7 17 9 none 26 6 2.6 1.8;E ece8d8 0 26 0 7 6.6 6;B ece8d8 0 20.6 1 4 1.6 3.6;T ece8d8 0 19 0 1.2 0 10 0 1.2;T ece8d8 -5 17 1 0.8 0 17.6 3 0.8 5 17 1 0.8;T ece8d8 -5 14.5 1 0.8 0 15 3 0.8 5 14.5 1 0.8;T ece8d8 -4 12 1 0.8 0 12.5 2.6 0.8 4 12 1 0.8;B ece8d8 0 10 0 4.4 1.4 2.4;T ece8d8 -7 18 0 0.9 7 18 0 0.9;E 201820 -2.6 26.8 5.2 2 2.3 1;E 201820 2.6 26.8 5.2 2 2.3 1;E 201820 0 23.8 5.8 0.9 1 0.6;E 201820 0 20.8 4.4 3 0.45 0.5",
            "H 5a38b0 40207a 6.4 17 9 cute 23 5.6 2.4 1.6;L 5a38b0 0 0 0.85 7 8 9 7.6 19 4.4 20 2;E f0c8a0 0 23.6 0 5.6 5 5.2;T f4f4f4 0 19.5 4.6 3 0 15 6 2 0 10 6 0.4;L 5a38b0 0 0 1 26.6 10 27.6 9.6 28 5.6 34 3 40 0.4;E ffd23f 0 31 4.4 1.2 1.2 1.2;E ffd23f -2 35 2.2 0.7 0.7 0.7;E ffd23f 6 13 5.4 0.9 0.9 0.9;E ffd23f -5 15 4.6 0.7 0.7 0.7;T 8a5a2a 9 6 3 0.6 9 28 3 0.5;E 60e0ff 9 30 3 1.8 1.8 1.8",
            "H a8b0c0 6a7080 8 17 9 none 24 6.4 2.4 1.5;L b8c0d0 0 0 0.8 9 4 11 6.6 17 7.6 20 5;L c8d0e0 0 0 1 20 5.6 22 6.4 28 6.4 31 4 32 0.5;B 202430 0 24 5.6 4.6 2.2 0.8;T d02838 0 32 0 1.4 0 36 -2 2 0 34 -8 0.8;B d02838 0 15 5.6 1.2 3.6 0.5;B d02838 0 16 5.7 3.4 1 0.5;E ffd23f 0 11.4 5.4 1.4 1.4 1.4;E ffe040 -2 24.2 6.4 1 0.7 0.4;E ffe040 2 24.2 6.4 1 0.7 0.4",
            "H 6a8cb0 3a5878 7.6 16 9 crazy 24 6.4 3 1.8;L 6a8cb0 0 0 0.8 8 2.4 11 6.6 18 8.6 25 7.4 31 4 35 0.6;E eef2f6 0 15 2.6 6 7.6 4.6;X 567898 -1 1 -1 30 1.5 40 5 30;T 6a8cb0 0 12 -5 2.4 0 8 -10 1 0 12 -13 0.5;T 6a8cb0 0 8 -10 1 0 3 -13 0.4",
            "H 6a4424 202028 7 17 9 cute 27 5 2 1.4;E f6faff 0 13 0 8 7 7.4;E f6faff 0 20.5 0 6.2 5 5.8;E f6faff 0 27 0 5 4.8 4.8;T f57a20 0 26 4.6 1 0 25.6 9 0.2;L 202028 0 0 1 31 5.4 31.8 5.2 32 3.6 37 3.6 37.4 0.4;T d02838 -5 23.4 2 1.2 0 23 5.4 1.2 5 23.4 2 1.2 3 23.4 -4 1.2 -3 23.4 -4 1.2 -5 23.4 2 1.2;T d02838 3 23 5 1 4 17 7 0.9;E 202028 0 19 6 0.8 0.8 0.8;E 202028 0 16 6 0.8 0.8 0.8;E 202028 0 13 7.2 0.8 0.8 0.8",
            "H 4aa858 e8a020 7.6 16 9 cute 25 8 2.6 1.7;E 52b860 0 15 0 7.6 7.6 7;E 52b860 0 25 1.4 6.4 6 6.6;E 52b860 0 23 6 4.6 3.4 3;T 52b860 0 13 -5 3.4 0 9 -11 2 0 9 -16 0.4;E d8e890 0 14 3.8 5 6 3.6;X ffa030 -0.7 0.7 -1 30 1 35 3 30;E ffa030 0 26 -5.6 1 2.4 1.6;E ffa030 0 20 -7 1 2.4 1.6;E ffa030 0 15 -8 1 2.2 1.6",
            "H f2eef2 f080a8 7.4 16 9 cute 23 6.4 2.6 1.9;E f2eef2 0 14 0 7 6.6 6;E f2eef2 0 23.5 0 7 6.4 6;T f2eef2 -3 28 0 2.2 -4.4 34 0 2.4 -5 40 0 1;T f2eef2 3 28 0 2.2 4.4 34 0 2.4 5 40 0 1;T f8b0c8 -3.2 29 1.6 0.9 -4.6 37 1.9 0.8;T f8b0c8 3.2 29 1.6 0.9 4.6 37 1.9 0.8;E f080a8 0 21.6 6.2 0.9 0.7 0.6;E ffffff 0 11 -6.4 2.8 2.8 2.8",
            "H ffa8c0 e86a90 8.4 16 9 cute 23 7 3.6 1.9;L ffa8c0 0 0 0.8 8 2.4 10 6 16 6 19 4;E ffa8c0 0 23 0 9 6.6 6.6;T f0608c -7 20.4 0 1.2 -12 18.6 0 0.6;T f0608c -7 23.0 0 1.2 -12 23.0 0 0.6;T f0608c -7 25.6 0 1.2 -12 27.4 0 0.6;T f0608c 7 20.4 0 1.2 12 18.6 0 0.6;T f0608c 7 23.0 0 1.2 12 23.0 0 0.6;T f0608c 7 25.6 0 1.2 12 27.4 0 0.6;E ffd0dc 0 13 3.4 4 4.6 2.6;T ffa8c0 0 11 -4 2 0 8 -10 0.6",
            "H 282420 282420 8 16 9 cute 23 7.4 3 2;E ffcc20 0 18 0 8.2 9.6 7.4;L 282420 0 0 0.9 12 7.2 14 8.4;L 282420 0 0 0.9 16 8.5 18 8.6;T 282420 -2.5 27 0 0.5 -5 33 1 0.4;T 282420 2.5 27 0 0.5 5 33 1 0.4;E 282420 -5 33.4 1 1.3 1.3 1.3;E 282420 5 33.4 1 1.3 1.3 1.3;E d8f0ff -9 23 -6 6 4 0.6;E d8f0ff 9 23 -6 6 4 0.6;T 282420 0 11 -5 1.4 0 8 -9 0.2"};
}
