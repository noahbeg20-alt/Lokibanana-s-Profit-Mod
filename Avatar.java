package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/** An entrant as they appear in the games: their own skin, with their IGN above it. */
final class Avatar {
    /**
     * Stands them with their feet at (cx, feet), inside a space maxW wide and maxH tall.
     * With little room it shows just the face; the name shows when there is space for it.
     */
    static void stand(GuiGraphics g, Font font, String name, int cx, int feet, int maxW, int maxH,
                      boolean walking) {
        int room = maxH >= 14 && maxW >= 18 ? 5 : 0; // for the half size name
        int tall = Math.min(32, maxH - room);
        PlayerSkin skin = Popups.skinOf(Minecraft.getInstance(), name);
        Identifier texture = skin.body().texturePath();
        int top;
        if (tall >= 14 && maxW >= tall / 2) {
            top = feet - tall;
            body(g, texture, skin.model() == PlayerModelType.SLIM, cx, feet, tall / 32F,
                    walking ? (float) Math.sin(System.currentTimeMillis() / 130.0 + name.hashCode()) * 0.6F : 0F);
        } else {
            int face = Math.max(2, Math.min(16, Math.min(maxH - room, maxW)));
            top = feet - face;
            part(g, texture, cx - face / 2, top, face, face, 8, 8, 8, 8);
            part(g, texture, cx - face / 2, top, face, face, 40, 8, 8, 8); // hat layer
        }
        if (room > 0) name(g, font, name, cx, top - 5, maxW, Ui.TEXT);
    }

    static void name(GuiGraphics g, Font font, String name, int cx, int y, int maxW, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, y);
        g.pose().scale(0.5F, 0.5F);
        g.drawCenteredString(font, font.plainSubstrByWidth(name, maxW * 2), 0, 0, color);
        g.pose().popMatrix();
    }

    /** Drawn in skin pixels (16 wide, 32 tall) with arms and legs that swing. */
    private static void body(GuiGraphics g, Identifier texture, boolean slim, int cx, int feet, float scale,
                             float swing) {
        int arm = slim ? 3 : 4;
        g.pose().pushMatrix();
        g.pose().translate(cx, feet);
        g.pose().scale(scale, scale);
        limb(g, texture, -4, -12, 4, 4, 20, swing);   // right leg
        limb(g, texture, 0, -12, 4, 20, 52, -swing);  // left leg
        limb(g, texture, -4 - arm, -24, arm, 44, 20, -swing);
        limb(g, texture, 4, -24, arm, 36, 52, swing);
        part(g, texture, -4, -24, 8, 12, 20, 20, 8, 12);
        part(g, texture, -4, -32, 8, 8, 8, 8, 8, 8);
        part(g, texture, -4, -32, 8, 8, 40, 8, 8, 8);
        g.pose().popMatrix();
    }

    private static void limb(GuiGraphics g, Identifier texture, int x, int y, int w, int u, int v, float angle) {
        g.pose().pushMatrix();
        g.pose().translate(x + w / 2F, y);
        g.pose().rotate(angle);
        g.pose().translate(-w / 2F, 0);
        part(g, texture, 0, 0, w, 12, u, v, w, 12);
        g.pose().popMatrix();
    }

    private static void part(GuiGraphics g, Identifier texture, int x, int y, int w, int h,
                             int u, int v, int regionW, int regionH) {
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, w, h, regionW, regionH, 64, 64);
    }
}
