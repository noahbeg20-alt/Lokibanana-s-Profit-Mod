package me.donutprofit;

import com.mojang.blaze3d.vertex.PoseStack;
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
 * Fifty goofy characters. The sheet holds four walking pictures of each, sixteen pictures across.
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
            "Rick Brick", "Lou Bulb"};
    static final int WIDE = 128, TALL = 144, FEET = 138; // one picture, and where its shoes touch the ground
    static final Identifier SHEET = Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/skins.png");
    private static final int PER_PAGE = 10;
    private static int page;

    /** Picture 0 to 3; 1 is standing still. */
    static void blit(GuiGraphics g, int who, int frame, int x, int y, int w, int h) {
        int n = who * 4 + frame;
        g.blit(RenderPipelines.GUI_TEXTURED, SHEET, x, y, n % 16 * WIDE, n / 16 * TALL, w, h, WIDE, TALL,
                16 * WIDE, 13 * TALL);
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
            blit(g, who, picked ? (int) (time / 130 % 4) : 1, cx + (cellW - wide) / 2, cy + 2, wide, tall);
            String name = NAMES[who];
            float fit = Math.min(0.75F, (cellW - 4) / (float) font.width(name));
            g.pose().pushMatrix();
            g.pose().translate(cx + cellW / 2F, cy + cellH - 9);
            g.pose().scale(fit, fit);
            g.drawCenteredString(font, name, 0, 0, picked ? 0xFFFFD23F : Ui.TEXT);
            g.pose().popMatrix();
        }
    }

    private static final float TALL_BLOCKS = 2.07F, ACROSS = TALL_BLOCKS * WIDE / TALL; // in blocks

    /** Draws the character where your own player would be. True if it did, so the player should not be drawn. */
    public static boolean wear(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector out,
                               CameraRenderState camera) {
        var player = Minecraft.getInstance().player;
        if (!Settings.wearing || player == null || player.isInvisible()) return false;
        if (!(state instanceof AvatarRenderState avatar) || avatar.id != player.getId()) return false;

        int frame = state.walkAnimationSpeed > 0.05F ? Math.floorMod((int) (state.walkAnimationPos * 0.6F), 4) : 1;
        int n = Settings.character * 4 + frame;
        float u0 = n % 16 / 16F, u1 = u0 + 1 / 16F, v0 = n / 16 / 13F, v1 = v0 + 1 / 13F;
        float low = -TALL_BLOCKS * (TALL - FEET) / TALL, high = low + TALL_BLOCKS, half = ACROSS / 2;
        int light = state.lightCoords;

        pose.pushPose();
        pose.mulPose(camera.orientation); // always face whoever is looking
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(SHEET), (at, buffer) -> {
            corner(buffer, at, -half, low, u0, v1, light);
            corner(buffer, at, half, low, u1, v1, light);
            corner(buffer, at, half, high, u1, v0, light);
            corner(buffer, at, -half, high, u0, v0, light);
        });
        pose.popPose();
        return true;
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose at, float x, float y, float u, float v,
                               int light) {
        buffer.addVertex(at, x, y, 0).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(at, 0, 1, 0);
    }
}
