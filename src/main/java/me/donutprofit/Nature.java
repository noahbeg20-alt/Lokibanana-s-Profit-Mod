package me.donutprofit;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** Custom skies and weather. Visual only: the server never sees any of it. */
public final class Nature {
    static final String[] SKIES = {"Galaxy", "Sunset", "Blood", "Toxic", "Ocean", "Candy", "Black", "White", "Aurora", "Rainbow", "Gold", "Purple", "Midnight", "Ice", "Lava", "Matrix", "Cherry", "Vaporwave", "Mint", "Peach", "Storm", "Coffee", "Neon", "Royal", "Cyber", "Desert", "Forest", "Deep sea"};
    static final String[] WEATHERS = {"Rain", "Thunderstorm", "Snow", "Blizzard",
            "Cherry Petals", "Falling Leaves", "Fireflies", "Meteor Shower",
            "Drizzle", "Downpour", "Hailstorm", "Sandstorm", "Volcanic Ash", "Rising Embers", "Thick Fog", "Blood Rain"};

    // top of the sky, horizon, and how bright the stars are (out of 10)
    private static final int[][] COLORS = {
            {0x1B0F4A, 0x3A1A6E, 8},
            {0xFF7A45, 0xFFB38A, 1},
            {0x4A0508, 0x8A1016, 3},
            {0x1E5A08, 0x5CC21E, 0},
            {0x0A4C8A, 0x1585C0, 0},
            {0xFF9AD0, 0xFFC8E8, 0},
            {0x000000, 0x050505, 6},
            {0xE8ECF8, 0xFFFFFF, 0},
            {0x07303A, 0x127A63, 7},
            {0x5566EE, 0xAA66EE, 0},
            {0xC88A00, 0xFFC845, 0},
            {0x3A0A78, 0x7A30C8, 3},
            {0x02031A, 0x121448, 9},
            {0x9AD4FF, 0xDDF4FF, 0},
            {0x4A0E02, 0xC2460C, 1},
            {0x001A04, 0x06400E, 4},
            {0xFFB0CC, 0xFFE0EC, 0},
            {0x5A1E8A, 0xFF6AC2, 4},
            {0x7AE8C0, 0xD0FFE8, 0},
            {0xFFB088, 0xFFDCC0, 0},
            {0x303844, 0x586270, 0},
            {0x3A2416, 0x8A6040, 1},
            {0x22005A, 0xFF10C0, 5},
            {0x101C68, 0x3048C0, 4},
            {0x061024, 0x00B8D8, 6},
            {0xE8B060, 0xFFE0A8, 0},
            {0x2A5A38, 0x80B080, 1},
            {0x01101E, 0x063A5C, 0},
    };

    static int top(int sky) {
        return COLORS[sky][0];
    }

    static int horizon(int sky) {
        return COLORS[sky][1];
    }

    /** The sky drifts gently towards its horizon colour; Rainbow goes round every colour. */
    private static int moving(int sky, boolean high) {
        double speed = new double[]{0.5, 1, 2, 4}[Settings.skySpeed];
        double t = System.currentTimeMillis() / 1000.0 * speed;
        if (SKIES[sky].equals("Rainbow")) {
            float hue = (float) ((t / 20 + (high ? 0 : 0.15)) % 1);
            return java.awt.Color.HSBtoRGB(hue, 0.65F, 0.95F) & 0xFFFFFF;
        }
        double f = (Math.sin(t * 0.6) + 1) * 0.18;
        return blend(COLORS[sky][high ? 0 : 1], COLORS[sky][high ? 1 : 0], f);
    }

    private static int blend(int a, int b, double f) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255, to = b >> shift & 255;
            out |= (int) (from + (to - from) * f) << shift;
        }
        return out;
    }

    private static int thunderWait = 100;

    /** Only change things in the world being drawn, not a singleplayer server. */
    private static boolean drawing() {
        return RenderSystem.isOnRenderThread();
    }

    private static boolean overworld() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.OVERWORLD;
    }

    public static Object attribute(EnvironmentAttribute<?> key, Object original) {
        int sky = Settings.sky;
        if (sky < 0 || !overworld()) return original;
        if (key == EnvironmentAttributes.SKY_COLOR) return tint((Integer) original, moving(sky, true));
        if (key == EnvironmentAttributes.FOG_COLOR) return tint((Integer) original, moving(sky, false));
        if (key == EnvironmentAttributes.CLOUD_COLOR) {
            return tint((Integer) original, blend(moving(sky, false), 0xFFFFFF, 0.3));
        }
        if (key == EnvironmentAttributes.SUNRISE_SUNSET_COLOR) return 0x80000000 | moving(sky, false);
        if (key == EnvironmentAttributes.STAR_BRIGHTNESS) return COLORS[sky][2] / 10F;
        return original;
    }

    /** New colour, same see-through amount. */
    private static int tint(int original, int rgb) {
        return (original & 0xFF000000) | rgb;
    }

    private static final int THUNDER = 1, SNOW = 2, BLIZZARD = 3, PETALS = 4, LEAVES = 5, FIREFLIES = 6, METEORS = 7,
            DRIZZLE = 8, DOWNPOUR = 9, HAIL = 10, SAND = 11, ASH = 12, EMBERS = 13, FOG = 14, BLOOD = 15;

    private static boolean rainy(int w) {
        return w == 0 || w == THUNDER || w == DRIZZLE || w == DOWNPOUR || w == BLOOD;
    }

    public static float rain(float original) {
        int w = Settings.weather;
        if (w < 0 || !drawing() || !overworld()) return original;
        if (w == DRIZZLE) return 0.4F;
        if (rainy(w) || w == SNOW || w == BLIZZARD) return 1F;
        return w == HAIL || w == ASH || w == SAND ? 0.01F : 0F; // the others clear the game's own rain
    }

    public static float thunder(float original) {
        int w = Settings.weather;
        if (w < 0 || !drawing() || !overworld()) return original;
        return w == THUNDER || w == DOWNPOUR || w == BLOOD || w == ASH ? 1F : 0F; // darkens the sky
    }

    public static Biome.Precipitation precipitation(Biome.Precipitation original) {
        int w = Settings.weather;
        if (w < 0 || !drawing() || !overworld()) return original;
        if (w == SNOW || w == BLIZZARD) return Biome.Precipitation.SNOW;
        return rainy(w) ? Biome.Precipitation.RAIN : original;
    }

    /** True where the game draws its own rain and snow: under open sky in the Overworld. */
    private static boolean outside(Minecraft mc) {
        return overworld() && mc.player != null && mc.level.canSeeSky(BlockPos.containing(
                mc.player.getX(), mc.player.getY() + 2, mc.player.getZ()));
    }

    static void tick(Minecraft mc) {
        int w = Settings.weather;
        ClientLevel level = mc.level;
        if (w < 0 || level == null || mc.player == null || mc.isPaused()) return;
        RandomSource r = level.getRandom();
        boolean own = !outside(mc); // indoors, the Nether and the End need all of it from here
        if ((w == THUNDER || w == DOWNPOUR) && --thunderWait <= 0) {
            thunderWait = 80 + r.nextInt(160);
            level.setSkyFlashTime(3);
            flashAt = System.currentTimeMillis();
            level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1F, 0.8F + r.nextFloat() * 0.3F, false);
        }
        if (own && rainy(w)) { // real drops that fall and splash on your floor
            int heavy = w == DOWNPOUR ? 40 : w == DRIZZLE ? 6 : 18;
            scatter(mc, r, ParticleTypes.FALLING_WATER, heavy, 0, 0);
            scatter(mc, r, ParticleTypes.RAIN, heavy, 0, 0);
            if (r.nextInt(5) == 0) {
                level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), SoundEvents.WEATHER_RAIN,
                        SoundSource.WEATHER, w == DRIZZLE ? 0.08F : 0.2F, 1F, false);
            }
        }
        if (own && w == SNOW) scatter(mc, r, ParticleTypes.SNOWFLAKE, 24, 0.01, -0.04);
        if (!own && w == SNOW) scatter(mc, r, ParticleTypes.SNOWFLAKE, 6, 0.01, -0.04); // thicker than the game's
        if (w == BLIZZARD) scatter(mc, r, ParticleTypes.SNOWFLAKE, own ? 60 : 30, 0.35, -0.08);
        if (w == PETALS) scatter(mc, r, ParticleTypes.CHERRY_LEAVES, 8, 0, 0);
        if (w == LEAVES) {
            scatter(mc, r, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES,
                    r.nextBoolean() ? 0xFFD9731A : 0xFFB33A1E), 8, 0, 0);
        }
        if (w == FIREFLIES) scatter(mc, r, ParticleTypes.FIREFLY, 4, 0, 0);
        if (w == HAIL) {
            scatter(mc, r, ParticleTypes.SNOWFLAKE, 26, 0.04, -0.9);
            scatter(mc, r, ParticleTypes.SPLASH, 6, 0, 0);
        }
        if (w == SAND) scatter(mc, r, ParticleTypes.WHITE_ASH, 60, 0.6, 0);
        if (w == ASH) {
            scatter(mc, r, ParticleTypes.ASH, 60, 0, 0);
            scatter(mc, r, ParticleTypes.WHITE_ASH, 12, 0, 0);
        }
        if (w == EMBERS) scatter(mc, r, ParticleTypes.SMALL_FLAME, 5, 0.005, 0.03);
        if (w == FOG) scatter(mc, r, ParticleTypes.CLOUD, 2, 0.01, 0);
        if (w == METEORS && r.nextInt(8) == 0) {
            double x = mc.player.getX() + r.nextInt(30) - 15;
            double y = mc.player.getY() + (own ? 6 : 14) + r.nextInt(6);
            double z = mc.player.getZ() + r.nextInt(30) - 15;
            for (int i = 0; i < 20; i++) { // a slanted streak
                level.addParticle(ParticleTypes.END_ROD, x + i * 0.3, y - i * 0.18, z, 0.25, -0.15, 0);
            }
        }
    }

    private static void scatter(Minecraft mc, RandomSource r, ParticleOptions particle,
                                int count, double windX, double fall) {
        for (int i = 0; i < count; i++) {
            double x = mc.player.getX() + r.nextDouble() * 20 - 10;
            double y = mc.player.getY() + r.nextDouble() * 7;
            double z = mc.player.getZ() + r.nextDouble() * 20 - 10;
            mc.level.addParticle(particle, x, y, z, windX, fall, 0);
        }
    }

    private static long flashAt;

    /**
     * What is drawn over the screen: haze and colour for each weather, and, where the game draws no rain
     * or snow of its own, three depths of it, which slide as you look around.
     */
    static void overlay(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        int w = Settings.weather;
        if (w < 0 || mc.level == null || mc.player == null) return;
        if (mc.screen instanceof MenuScreen) return; // the menu is slow enough without weather behind it
        int wide = g.guiWidth(), high = g.guiHeight();
        long time = System.currentTimeMillis() % 3_600_000;
        int turnX = (int) (mc.player.getYRot() * wide / 90), turnY = (int) (mc.player.getXRot() * high / 120);
        boolean own = !outside(mc);
        switch (w) {
            case SNOW, BLIZZARD -> {
                if (w == BLIZZARD) haze(g, wide, high, 0xDCE8F8, 0x30);
                boolean storm = w == BLIZZARD; // lighter outside, where the game's own snow is falling too
                snowfall(g, time, turnX, turnY, storm ? (own ? 220 : 140) : (own ? 170 : 100), storm ? 300 : 52,
                        storm ? 380 : 14);
            }
            case HAIL -> {
                haze(g, wide, high, 0x607088, 0x28);
                streaks(g, time, turnX, turnY, 90, 2, 5, 900, 60, 0xC8F0F8FF);
            }
            case SAND -> {
                haze(g, wide, high, 0xC89850, 0x58);
                streaks(g, time, turnX, turnY, 170, 14, 1, 60, 900, 0x80F0D090);
                flakes(g, time, turnX, turnY, 120, 90, 520, 0xD8B070);
            }
            case ASH -> {
                haze(g, wide, high, 0x28242A, 0x48);
                flakes(g, time, turnX, turnY, 150, 38, 30, 0xA8A4A8);
            }
            case EMBERS -> {
                g.fillGradient(0, high / 2, wide, high, 0x00FF6010, 0x48FF6010);
                flakes(g, time, turnX, turnY, 70, -55, 25, 0xFFA030);
            }
            case FOG -> {
                haze(g, wide, high, 0xC8CCD4, 0x50);
                for (int i = 0; i < 9; i++) { // banks of it drifting past
                    int bx = (int) Math.floorMod(i * 211L + time / (25 + i * 4) - turnX / 2, wide + 240L) - 240;
                    int by = i * 97 % Math.max(1, high);
                    for (int k = 0; k < 4; k++) {
                        g.fill(bx + k * 14, by - k * 7, bx + 240 - k * 14, by + 22 + k * 7, 0x0CDDE0E8);
                    }
                }
            }
            case BLOOD -> {
                haze(g, wide, high, 0x500008, 0x38);
                streaks(g, time, turnX, turnY, own ? 150 : 90, 1, 12, 700, 40, 0xB0B00010);
            }
            case DRIZZLE -> {
                haze(g, wide, high, 0x8090A8, 0x14);
                rainfall(g, time, turnX, turnY, own ? 130 : 80, 14, 520, 30, 0.55);
            }
            case 0, THUNDER, DOWNPOUR -> {
                if (w != 0) haze(g, wide, high, 0x101828, w == DOWNPOUR ? 0x40 : 0x28);
                if (w == 0) haze(g, wide, high, 0x506078, 0x18);
                boolean pouring = w == DOWNPOUR;
                rainfall(g, time, turnX, turnY, pouring ? (own ? 240 : 170) : (own ? 150 : 90),
                        pouring ? 46 : 32, pouring ? 1150 : 850, pouring ? 150 : 60, pouring ? 1 : 0.85);
            }
            default -> {
            }
        }
        long since = System.currentTimeMillis() - flashAt;
        if ((w == THUNDER || w == DOWNPOUR) && since < 260 && (since < 70 || since > 130)) {
            g.fill(0, 0, wide, high, (int) (90 * (1 - since / 260.0)) << 24 | 0xDDE6FF);
        }
    }

    /** A wash of colour, thicker towards the top and sides like air with something in it. */
    private static void haze(GuiGraphics g, int w, int h, int rgb, int strength) {
        g.fillGradient(0, 0, w, h / 2, strength << 24 | rgb, (strength / 3) << 24 | rgb);
        g.fillGradient(0, h / 2, w, h, (strength / 3) << 24 | rgb, (strength * 2 / 3) << 24 | rgb);
    }

    /** Falling lines. speed and drift are screen pixels a second; nearer ones are longer and quicker. */
    private static void streaks(GuiGraphics g, long time, int turnX, int turnY, int count, int wide, int tall,
                                int speed, int drift, int color) {
        int w = g.guiWidth(), h = g.guiHeight();
        for (int i = 0; i < count; i++) {
            double depth = 0.55 + (i % 3) * 0.3;
            long x = Math.floorMod((long) (i * 7919L % 10007 + time * drift / 1000 * depth - turnX * depth), w + 20L) - 10;
            long y = Math.floorMod((long) (i * 6547L % 9973 + time * speed / 1000 * depth - turnY * depth), h + 40L) - 30;
            int length = Math.max(1, (int) (tall * depth)), lean = drift * length / Math.max(1, speed) / 3;
            int alpha = (int) ((color >>> 24) * (0.45 + (i % 3) * 0.27));
            int shade = Math.min(255, alpha) << 24 | color & 0xFFFFFF;
            for (int k = 0; k < 3; k++) { // three short steps make a slant
                g.fill((int) x + lean * k, (int) y + length * k / 3, (int) x + lean * k + wide,
                        (int) y + length * (k + 1) / 3 + 1, shade);
            }
        }
    }

    /**
     * Rain in three depths, drawn at half a screen pixel so the drops stay thin. Each drop is a streak that
     * fades away behind it; the few near ones are longer, faster and brighter.
     */
    private static void rainfall(GuiGraphics g, long time, int turnX, int turnY, int count, int tall, int speed,
                                 int wind, double strength) {
        int w = g.guiWidth() * 2, h = g.guiHeight() * 2;
        g.pose().pushMatrix();
        g.pose().scale(0.5F, 0.5F);
        for (int i = 0; i < count; i++) {
            int layer = i % 6 < 3 ? 0 : i % 6 < 5 ? 1 : 2; // half are far off, a sixth are close
            double depth = layer == 0 ? 0.55 : layer == 1 ? 0.85 : 1.3;
            int length = (int) (tall * depth * (0.8 + i % 5 * 0.1));
            long x = Math.floorMod((long) (i * 7919L % 10007 + time * wind * 2 / 1000.0 * depth - turnX * 2 * depth),
                    w + 40L) - 20;
            long y = Math.floorMod((long) (i * 6547L % 9973 + time * speed * 2 / 1000.0 * depth - turnY * 2 * depth),
                    h + 100L) - 80;
            double lean = (double) wind / speed * length;
            int head = (int) ((layer == 0 ? 70 : layer == 1 ? 112 : 160) * strength);
            int thick = layer == 2 ? 2 : 1;
            for (int k = 0; k < 2; k++) { // faint tail, bright head
                int a = head * (k + 1) / 2;
                int x0 = (int) (x + lean * k / 2);
                g.fill(x0, (int) y + length * k / 2, x0 + thick, (int) y + length * (k + 1) / 2, a << 24 | 0xC4D6F6);
            }
        }
        g.pose().popMatrix();
    }

    /** Snow in three depths: fine specks far off, round flakes nearer, a few big soft ones close by. */
    private static void snowfall(GuiGraphics g, long time, int turnX, int turnY, int count, int speed, int wind) {
        int w = g.guiWidth() * 2, h = g.guiHeight() * 2;
        g.pose().pushMatrix();
        g.pose().scale(0.5F, 0.5F);
        for (int i = 0; i < count; i++) {
            int kind = i % 13 == 0 ? 2 : i % 5 < 2 ? 1 : 0;
            double depth = kind == 2 ? 1.5 : kind == 1 ? 1.0 : 0.55 + i % 4 * 0.08;
            double sway = (Math.sin(time / (700.0 + i % 7 * 90) + i) * 14 + Math.sin(time / 260.0 + i * 2) * 3) * depth;
            long x = Math.floorMod((long) (i * 7919L % 10007 + time * wind * 2 / 1000.0 * depth + sway
                    - turnX * 2 * depth), w + 24L) - 12;
            long y = Math.floorMod((long) (i * 6547L % 9973 + time * speed * 2 / 1000.0 * depth * (0.85 + i % 5 * 0.08)
                    - turnY * 2 * depth), h + 24L) - 12;
            int px = (int) x, py = (int) y;
            if (kind == 0) {
                g.fill(px, py, px + 2, py + 2, (100 + i % 4 * 25) << 24 | 0xEEF4FF);
            } else if (kind == 1) { // a round flake: a bright middle with softened corners
                g.fill(px + 1, py, px + 3, py + 4, 0xB4F8FAFF);
                g.fill(px, py + 1, px + 4, py + 3, 0xB4F8FAFF);
            } else { // close to your eye, so out of focus
                g.fill(px, py + 1, px + 8, py + 7, 0x48FFFFFF);
                g.fill(px + 2, py + 2, px + 6, py + 6, 0x90FFFFFF);
            }
        }
        g.pose().popMatrix();
    }

    /** Soft dots that wobble as they fall (or rise, with a negative speed). */
    private static void flakes(GuiGraphics g, long time, int turnX, int turnY, int count, int speed, int drift, int rgb) {
        int w = g.guiWidth(), h = g.guiHeight();
        for (int i = 0; i < count; i++) {
            double depth = 0.5 + (i % 4) * 0.25;
            double sway = Math.sin(time / 600.0 + i) * 5 * depth;
            long x = Math.floorMod((long) (i * 7919L % 10007 + time * drift / 1000 * depth + sway - turnX * depth), w + 8L) - 4;
            long y = Math.floorMod((long) (i * 6547L % 9973 + time * speed / 1000 * depth - turnY * depth), h + 8L) - 4;
            int size = 1 + i % 4 / 2;
            g.fill((int) x, (int) y, (int) x + size, (int) y + size, (90 + i % 4 * 40) << 24 | rgb);
            if (size > 1) g.fill((int) x - 1, (int) y, (int) x + size + 1, (int) y + size - 1, 0x40000000 | rgb);
        }
    }
}
