package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The end of every game: the winner crowned on a podium, second and third beside them, everyone else cheering. */
final class Ceremony {
    private static final int[] BRIGHT = {0xFFFFD23F, 0xFF52E0F0, 0xFF6CF27A, 0xFFFF6FC0, 0xFFA778FF, 0xFFFF7A45};

    /** places: the winner's name, then second and third if there are any. others: the rest, to stand behind. */
    static void draw(GuiGraphics g, int x, int y, int w, int h, List<String> places, List<String> others,
                     String prize, long seed, long since) {
        Font font = Minecraft.getInstance().font;
        long now = System.currentTimeMillis();
        g.fillGradient(x, y, x + w, y + h, 0xFF0B1030, 0xFF2A1450);
        for (int i = 0; i < 6; i++) { // spotlights sweeping from above
            g.pose().pushMatrix();
            g.pose().translate(x + w * (i + 0.5F) / 6, y - 10);
            g.pose().rotate((float) (Math.sin(now / 900.0 + i * 1.7) * 0.5));
            for (int k = 3; k >= 1; k--) g.fill(-k * 5, 0, k * 5, h + 40, 0x0CFFE8B0);
            g.pose().popMatrix();
        }

        double big = h >= 170 ? 1.45 : 1.0; // short screens: keep the crown clear of the title
        Scene3D s = new Scene3D(g, x + w / 2.0, y + h - (h >= 170 ? 24 : 18));
        s.game = true;
        s.named = false;
        s.camera(0, 0.24, 1, 0, 0, 0);
        s.discNow(0, -2, -10, w * 0.62, 0xFF1C1440);
        s.discNow(0, -1.5, -10, w * 0.42, 0xFF2A1C5C);

        int crowd = Math.min(22, others.size());
        for (int i = 0; i < crowd; i++) { // two rows at the back, jumping out of step
            int row = i % 2;
            double px = (i / 2 - (crowd - 1) / 4.0) * (w - 30) / Math.max(1, (crowd + 1) / 2) + row * 9;
            double jump = Math.abs(Math.sin(now / 260.0 + i * 2.1)) * 4;
            s.player(others.get(i), new Scene3D.Pose().move(px, 12 + row * 10 + jump, -70 - row * 30)
                    .turnY(Math.sin(i * 1.3) * 0.3).scale(0.55, 0.55, 0.55), 0, i % 3 == 0 ? 2.8 : 1.6);
        }
        s.flush();

        double[][] spot = {{0, 26}, {62, 17}, {-62, 11}}; // across, and how tall the block is
        int[] tops = {0xFFFFD85A, 0xFFE4E8F4, 0xFFE09A58}, sides = {0xFFC8961C, 0xFF9AA2B8, 0xFF9A5C2C};
        for (int i = places.size() - 1; i >= 0; i--) {
            double px = spot[i][0], tall = spot[i][1] * (big / 1.45);
            s.drumNow(px, tall, 0, i == 0 ? 30 : 24, tall, tops[i], sides[i]); // a drum hangs down from its top
            double[] front = s.project(px, tall / 2, i == 0 ? 30 : 24);
            g.drawCenteredString(font, String.valueOf(i + 1), (int) front[0], (int) front[1] - 4, 0xFF201808);
            double size = i == 0 ? big : big * 0.78;
            double jump = i == 0 ? Math.abs(Math.sin(now / 340.0)) * 6 : 0;
            double turn = i == 0 ? Math.sin(now / 800.0) * 0.35 : i == 1 ? -0.3 : 0.3;
            s.player(places.get(i), new Scene3D.Pose().move(px, tall + jump, 0).turnY(turn).scale(size, size, size),
                    0, i == 0 ? 2.8 : i == 1 ? 2.3 : 0.9 + Math.sin(now / 180.0) * 0.6);
            if (i == 0) { // the crown, floating just over their head
                double up = tall + jump + 36 * size + Math.sin(now / 300.0) * 1.5;
                s.box(0, up, 0, 18, 4, 8, 0xFFFFC81E);
                for (int k = -1; k <= 1; k++) s.box(k * 7, up + 5, 0, 4, k == 0 ? 9 : 6, 4, 0xFFFFD84A);
            } else {
                s.label(places.get(i), px, tall + 37 * size, 0, 0xFFFFFFFF);
            }
            s.flush();
        }
        s.names();

        Random random = new Random(seed);
        for (int i = 0; i < 90; i++) { // confetti
            double fall = (random.nextDouble() + since / (2200.0 + random.nextInt(2200))) % 1;
            int px = x + (int) (random.nextDouble() * w + Math.sin(since / 300.0 + i) * 6), py = y + (int) (fall * h);
            g.fill(px, py, px + (i % 2 == 0 ? 3 : 2), py + (i % 2 == 0 ? 2 : 3), BRIGHT[i % BRIGHT.length]);
        }

        double pop = Arena.ease(since / 350.0);
        g.fill(x, y + 3, x + w, y + (prize.isEmpty() ? 46 : 56), 0x90000000);
        big(g, font, "WINNER", x + w / 2F, y + 7, (float) (2.9 + (1 - pop) * 1.5), 0xFFFFD23F);
        String name = places.get(0);
        float scale = Math.min(1.6F, (w - 30F) / Math.max(1, font.width(name)));
        int half = (int) (font.width(name) * scale / 2);
        big(g, font, name, x + w / 2F + 8, y + 32, scale, 0xFFFFFFFF);
        Scene3D face = new Scene3D(g, x + w / 2.0 - half - 3, y + 44);
        face.game = true;
        face.named = false;
        face.camera(0, 0, 1, 0, 0, 0);
        face.head(name, new Scene3D.Pose().scale(1.6, 1.6, 1.6));
        face.flush();
        if (!prize.isEmpty()) big(g, font, "wins " + prize, x + w / 2F, y + 46, 1F, 0xFF6CF27A);
    }

    private static void big(GuiGraphics g, Font font, String text, float cx, float y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, y);
        g.pose().scale(scale, scale);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popMatrix();
    }

    /** Second and third: the last two to go out, or two of the others where nobody goes out. */
    static List<String> places(String winner, List<String> gone, List<String> everyone, long seed) {
        List<String> out = new ArrayList<>();
        out.add(winner);
        for (int i = gone.size() - 1; i >= 0 && out.size() < 3; i--) {
            if (!out.contains(gone.get(i))) out.add(gone.get(i));
        }
        List<String> rest = new ArrayList<>(everyone);
        Collections.shuffle(rest, new Random(seed));
        for (String who : rest) {
            if (out.size() >= 3) break;
            if (!out.contains(who)) out.add(who);
        }
        return out;
    }
}
