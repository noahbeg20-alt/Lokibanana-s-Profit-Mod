package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag any HUD anywhere. The places are saved when you let go. */
final class HudScreen extends Screen {
    private final Screen back;
    private int dragging = -1; // 0 to 3 small HUDs, 4 money card, 5 giveaway box, 6 pay pop-up, 7 lyrics, 8 pinned auction, 9 auction box, 10 auction item
    private double grabX, grabY;

    HudScreen(Screen back) {
        super(Component.literal("Edit HUD"));
        this.back = back;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 - 30, height / 2 + 6, 60, 16).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // keep the game clear while placing the tracker
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Drag Your HUDs Where You Want Them", width / 2, height / 2 - 10, Ui.TEXT);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int[] pop = Popups.box(width, height), box = Giveaway.box(width, height);
        Popups.draw(g, "Lokibanana", 100e6, pop[0] + pop[2] / 2, pop[1], 1F, width);
        Giveaway.draw(g, box[0], box[1]);
        if (Settings.music && Settings.lyricsHud) Lyrics.hud(g, true);
        Auctions.hud(g, true);
        AuctionHost.hud(g, true);
        if (Settings.hud) DonutProfit.drawCard(g, mc);
        for (int i = 0; i < Overlay.NAMES.length; i++) Overlay.hud(g, i);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() == 0) {
            for (int i = 21; i >= 0; i--) {
                int[] b = box(i);
                if (b != null && event.x() >= b[0] && event.x() < b[0] + b[2]
                        && event.y() >= b[1] && event.y() < b[1] + b[3]) {
                    dragging = i;
                    grabX = event.x() - b[0];
                    grabY = event.y() - b[1];
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubled);
    }

    private int[] box(int which) {
        if (which < 4) return Overlay.box(which, width, height);
        if (which > 10) return Overlay.box(which - 7, width, height); // 11 to 21: the extra small HUDs
        if (which == 5) return Giveaway.box(width, height);
        if (which == 6) return Popups.box(width, height);
        if (which == 7) return Settings.music && Settings.lyricsHud ? Lyrics.box(width, height) : null;
        if (which == 9) return AuctionHost.box ? AuctionHost.box(width, height) : null;
        if (which == 10) return AuctionHost.bigItem ? AuctionHost.itemBox(width, height) : null;
        if (which == 8) return Settings.pinned.isEmpty() ? null : Auctions.box(width, height);
        if (!Settings.hud) return null;
        int w = DonutProfit.cardWidth(Minecraft.getInstance()), h = DonutProfit.cardHeight();
        return new int[]{DonutProfit.cardLeft(width, w), DonutProfit.cardTop(height, h), w, h};
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging < 0) return super.mouseDragged(event, dx, dy);
        int[] b = box(dragging);
        if (b == null) return true;
        float x = (float) Math.clamp((event.x() - grabX) / Math.max(1, width - b[2]), 0.0, 1.0);
        float y = (float) Math.clamp((event.y() - grabY) / Math.max(1, height - b[3]), 0.0, 1.0);
        if (dragging == 4) {
            Settings.posX = x;
            Settings.posY = y;
        } else if (dragging == 5) {
            Settings.boxX = x;
            Settings.boxY = y;
        } else if (dragging == 9) {
            AuctionHost.boxX = x;
            AuctionHost.boxY = y;
        } else if (dragging == 10) {
            AuctionHost.itemX = x;
            AuctionHost.itemY = y;
        } else if (dragging == 8) {
            Settings.pinX = x;
            Settings.pinY = y;
        } else if (dragging == 7) {
            Settings.lyricX = x;
            Settings.lyricY = y;
            Settings.lyricArea = LyricWords.MY_SPOT; // dragging it picks the spot
        } else if (dragging == 6) {
            Settings.popX = x;
            Settings.popY = y;
        } else {
            int small = dragging < 4 ? dragging : dragging - 7;
            Settings.smallX[small] = x;
            Settings.smallY[small] = y;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging >= 0) {
            dragging = -1;
            Settings.save();
            AuctionHost.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        Settings.save();
        Minecraft.getInstance().setScreen(back);
    }
}
