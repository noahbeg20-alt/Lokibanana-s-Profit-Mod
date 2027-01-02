package me.donutprofit;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** A picture of each game's map, all in one sheet: eight across, in the same order as Games.NAMES. */
final class Icons {
    private static final Identifier SHEET = Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/games.png");

    static void draw(GuiGraphics g, int game, int x, int y, int w, int h) {
        g.blit(RenderPipelines.GUI_TEXTURED, SHEET, x, y, game % 8 * 128, game / 8 * 64, w, h, 128, 64, 1024, 448);
    }
}
