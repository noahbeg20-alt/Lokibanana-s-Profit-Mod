package me.donutprofit;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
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
    /** The weathers on offer, as places in WEATHERS, in the order the menu shows them. */
    static final int[] SHOWN = {16, 2, 3, 8, 0, 1, 4, 5, 13, 6, 10, 11, 14, 17, 12};

    static boolean shown(int weather) {
        for (int w : SHOWN) if (w == weather) return true;
        return false;
    }

    static final String[] WEATHERS = {"Rain", "Thunderstorm", "Snow", "Blizzard",
            "Cherry petals", "Autumn leaves", "Fireflies", "Meteor Shower",
            "Light rain", "Downpour", "Hail", "Sandstorm", "Falling ash", "Embers", "Thick fog", "Blood Rain",
            "Light snow", "Sun shower"};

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
        if (EndSky.outdoors() >= EndSky.WEATHER && overworld()) { // the haze matches that weather's sky
            int[] colours = SCENES[Settings.weather];
            if (key == EnvironmentAttributes.SKY_COLOR) return tint((Integer) original, colours[0]);
            if (key == EnvironmentAttributes.FOG_COLOR) return tint((Integer) original, colours[1]);
            if (key == EnvironmentAttributes.CLOUD_COLOR) return 0;
            if (key == EnvironmentAttributes.SUNRISE_SUNSET_COLOR) return 0;
            if (key == EnvironmentAttributes.STAR_BRIGHTNESS) return 0F;
        }
        if (Settings.clouds >= 0 && overworld()) { // painted clouds, so hide the blocky ones and match the haze
            boolean gold = Settings.clouds == EndSky.GOLDEN;
            if (key == EnvironmentAttributes.SKY_COLOR) return tint((Integer) original, gold ? 0xC07818 : 0x5894D8);
            if (key == EnvironmentAttributes.FOG_COLOR) return tint((Integer) original, gold ? 0xF8B030 : 0xDCD8CC);
            if (key == EnvironmentAttributes.CLOUD_COLOR) return 0;
            if (key == EnvironmentAttributes.SUNRISE_SUNSET_COLOR) return 0;
            if (key == EnvironmentAttributes.STAR_BRIGHTNESS) return 0F;
        }
        if (Settings.aurora && overworld()) { // night, with the haze matched to the bottom of the aurora
            if (key == EnvironmentAttributes.SKY_COLOR) return tint((Integer) original, 0x061430);
            if (key == EnvironmentAttributes.FOG_COLOR) return tint((Integer) original, 0x175058);
            if (key == EnvironmentAttributes.CLOUD_COLOR) return 0; // no blocky clouds in front of it
            if (key == EnvironmentAttributes.SUNRISE_SUNSET_COLOR) return 0;
            if (key == EnvironmentAttributes.STAR_BRIGHTNESS) return 1F;
        }
        if (Settings.weather == SUNSHOWER && overworld()) { // everything turned gold
            if (key == EnvironmentAttributes.SKY_COLOR) return tint((Integer) original, 0xD89838);
            if (key == EnvironmentAttributes.FOG_COLOR) return tint((Integer) original, 0xF8C468);
            if (key == EnvironmentAttributes.CLOUD_COLOR) return tint((Integer) original, 0xA87838);
        }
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

    static final int THUNDER = 1, SNOW = 2, BLIZZARD = 3, PETALS = 4, LEAVES = 5, FIREFLIES = 6, METEORS = 7,
            DRIZZLE = 8, DOWNPOUR = 9, HAIL = 10, SAND = 11, ASH = 12, EMBERS = 13, FOG = 14, BLOOD = 15,
            LIGHT_SNOW = 16, SUNSHOWER = 17;

    private static boolean rainy(int w) {
        return w == 0 || w == THUNDER || w == DRIZZLE || w == DOWNPOUR || w == BLOOD || w == SUNSHOWER;
    }

    public static float rain(float original) {
        int w = Settings.weather;
        if (w < 0 || !drawing() || !overworld()) return original;
        if (w == DRIZZLE || w == SUNSHOWER || w == LIGHT_SNOW) return 0.4F;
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
        if (w == SNOW || w == BLIZZARD || w == LIGHT_SNOW) return Biome.Precipitation.SNOW;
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
            int heavy = w == DOWNPOUR ? 40 : w == DRIZZLE || w == SUNSHOWER ? 6 : 18;
            scatter(mc, r, ParticleTypes.FALLING_WATER, heavy, 0, 0);
            scatter(mc, r, ParticleTypes.RAIN, heavy, 0, 0);
            if (r.nextInt(5) == 0) {
                level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), SoundEvents.WEATHER_RAIN,
                        SoundSource.WEATHER, w == DRIZZLE ? 0.08F : 0.2F, 1F, false);
            }
        }
        if (w == LIGHT_SNOW && own) scatter(mc, r, ParticleTypes.SNOWFLAKE, 8, 0.005, -0.03);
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
    private static int paneW, paneH; // the size being painted: the screen, or the menu's preview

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
        paint(g, w, wide, high, time, turnX, turnY, !outside(mc), 1);
        long since = System.currentTimeMillis() - flashAt;
        if ((w == THUNDER || w == DOWNPOUR) && since < 260 && (since < 70 || since > 130)) {
            g.fill(0, 0, wide, high, (int) (90 * (1 - since / 260.0)) << 24 | 0xDDE6FF);
        }
    }

    /** One weather's haze and falling things. much scales how many there are. */
    private static void paint(GuiGraphics g, int w, int wide, int high, long time, int turnX, int turnY, boolean own,
                              double much) {
        paneW = wide;
        paneH = high;
        // haze first, in ordinary menu units
        switch (w) {
            case BLIZZARD -> haze(g, wide, high, 0xDCE8F8, 0x38);
            case 0 -> haze(g, wide, high, 0x506078, 0x18);
            case THUNDER -> haze(g, wide, high, 0x101828, 0x30);
            case DOWNPOUR -> haze(g, wide, high, 0x101828, 0x40);
            case DRIZZLE -> haze(g, wide, high, 0x8090A8, 0x12);
            case SUNSHOWER -> haze(g, wide, high, 0xFFB838, 0x30);
            case HAIL -> haze(g, wide, high, 0x607088, 0x28);
            case SAND -> haze(g, wide, high, 0xC89850, 0x60);
            case ASH -> haze(g, wide, high, 0x28242A, 0x50);
            case FOG -> haze(g, wide, high, 0xC8CCD4, 0x58);
            case BLOOD -> haze(g, wide, high, 0x500008, 0x38);
            case EMBERS -> g.fillGradient(0, high / 2, wide, high, 0x00FF6010, 0x50FF6010);
            default -> {
            }
        }
        // then the things in the air, on real screen pixels
        int scale = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
        g.pose().pushMatrix();
        g.pose().scale(1F / scale, 1F / scale);
        Air air = new Air(g, time, turnX * scale, turnY * scale, wide * scale, high * scale, scale / 3.0, much);
        switch (w) {
            case LIGHT_SNOW -> snow(air, own ? 240 : 160, 34, 8);
            case SNOW -> snow(air, own ? 600 : 420, 55, 14);
            case BLIZZARD -> snow(air, own ? 1300 : 900, 260, 420);
            case 0 -> rain(air, own ? 650 : 450, 52, 950, 140, 0xDCE8FF, 210);
            case DRIZZLE -> rain(air, own ? 420 : 300, 26, 620, 70, 0xDCE8FF, 180);
            case THUNDER -> rain(air, own ? 950 : 700, 72, 1250, 300, 0xD0E0FF, 225);
            case DOWNPOUR -> rain(air, own ? 520 : 380, 54, 1350, 260, 0xC0D2F4, 170);
            case SUNSHOWER -> rain(air, own ? 520 : 360, 52, 900, 170, 0xFFF4C8, 235);
            case BLOOD -> rain(air, own ? 300 : 200, 38, 850, 60, 0xC01020, 200);
            case HAIL -> {
                rain(air, 60, 26, 1300, 120, 0xE8F4FF, 100);
                drift(air, 6, 110, 8, 1000, 120, 0, 0xF0F8FF, 235);
            }
            case SAND -> {
                rain(air, 200, 40, 90, 1100, 0xF4D89C, 120);
                drift(air, 0, 260, 4, 110, 760, 10, 0xE8C080, 210);
            }
            case ASH -> {
                drift(air, 0, 220, 7, 40, 30, 26, 0xB8B4B8, 190);
                drift(air, 5, 45, 9, 55, 34, 30, 0x6A666C, 210);
            }
            case EMBERS -> {
                drift(air, 3, 90, 16, -70, 22, 30, 0xFF7018, 170);
                drift(air, 0, 90, 5, -70, 22, 30, 0xFFD060, 240);
            }
            case FIREFLIES -> {
                drift(air, 3, 55, 22, -6, 10, 60, 0xC8FF50, 150);
                drift(air, 0, 55, 5, -6, 10, 60, 0xF8FFB0, 255);
            }
            case PETALS -> drift(air, 4, 130, 13, 60, 45, 40, 0xFFB4D0, 240);
            case LEAVES -> {
                drift(air, 5, 55, 17, 75, 55, 46, 0xE8862A, 245);
                drift(air, 5, 40, 15, 85, 40, 46, 0xC0441C, 245);
                drift(air, 5, 30, 14, 65, 65, 46, 0xE8B830, 245);
            }
            case FOG -> drift(air, 3, 26, 260, 0, 26, 20, 0xE4E8F0, 54);
            default -> {
            }
        }
        g.pose().popMatrix();
    }

    /** Where the falling things are being drawn, in real screen pixels. */
    private record Air(GuiGraphics g, long time, int turnX, int turnY, int w, int h, double unit, double much) {}

    /** A wash of colour, thicker towards the top and sides like air with something in it. */
    private static void haze(GuiGraphics g, int w, int h, int rgb, int strength) {
        g.fillGradient(0, 0, w, h / 2, strength << 24 | rgb, (strength / 3) << 24 | rgb);
        g.fillGradient(0, h / 2, w, h, (strength / 3) << 24 | rgb, (strength * 2 / 3) << 24 | rgb);
    }

    /** A steady, well-mixed number between 0 and 1 for this thing. */
    private static double luck(int i, int which) {
        return ((i + 1) * 2654435761L * (which * 2L + 1) >>> 11 & 4095) / 4095.0;
    }

    private static int wrap(double v, int size, int edge) {
        return (int) Math.floorMod((long) v, size + edge * 2L) - edge;
    }

    /** A slow push and let-up in the wind, bigger when it's already blowing. */
    private static double gust(Air a, int wind) {
        return (Math.sin(a.time / 1900.0) + 0.5 * Math.sin(a.time / 730.0)) * (6 + wind * 0.08);
    }

    /** Rain: thin trails, slanted by the wind, the near ones longer, faster and brighter. */
    private static void rain(Air a, int count, int length, int speed, int wind, int rgb, int strength) {
        double px = a.unit * 3; // real pixels to one of the menu's usual ones
        float lean = (float) -Math.atan2(wind, speed);
        for (int i = 0; i < count * a.much; i++) {
            double depth = 0.5 + luck(i, 0) * luck(i, 0) * 0.9;
            int tall = Math.max(8, (int) (length * depth * px / 3 / 4) * 4), wide = depth > 1.05 ? 4 : depth > 0.75 ? 3 : 2;
            int x = wrap(luck(i, 1) * (a.w + 200) + a.time * wind * depth * px / 3000 + gust(a, wind) * depth * px
                    - a.turnX * depth, a.w, 100);
            int y = wrap(luck(i, 2) * (a.h + 200) + a.time * speed * depth * px / 3000 - a.turnY * depth, a.h, 100);
            int alpha = (int) Math.min(255, strength * (0.45 + depth * 0.6));
            a.g.pose().pushMatrix();
            a.g.pose().translate(x, y);
            a.g.pose().rotate(lean);
            Identifier id = sprite(100_000 + wide * 10_000 + tall, wide, tall, () -> SnowArt.streak(wide, tall));
            a.g.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0F, 0F, wide, tall, wide, tall, wide, tall,
                    alpha << 24 | rgb);
            a.g.pose().popMatrix();
        }
    }

    /** Lots of small flakes far off, bigger ones nearer, a few blurred right by your eye and the odd crystal. */
    private static void snow(Air a, int count, int speed, int wind) {
        double px = a.unit * 3;
        for (int i = 0; i < count * a.much; i++) {
            int kind = i % 53 == 7 ? 2 : i % 23 == 0 ? 1 : 0;
            double own = luck(i, 0);
            double depth = kind == 2 ? 1.2 : kind == 1 ? 1.5 : 0.35 + own * own * 0.9;
            int size = Math.max(3, (int) Math.round(a.unit * (kind == 2 ? 15 + own * 8 : kind == 1 ? 22 + own * 16
                    : 2.5 + depth * 6.5)));
            double sway = (Math.sin(a.time / (900.0 + i % 7 * 160) + i) * 11 + Math.sin(a.time / 370.0 + i * 2.7) * 2)
                    * depth * px;
            int x = wrap(luck(i, 1) * (a.w + 64) + a.time * wind * depth * px / 3000 + sway + gust(a, wind) * depth * px
                    - a.turnX * depth, a.w, 32);
            int y = wrap(luck(i, 2) * (a.h + 64) + a.time * speed * depth * (0.8 + own * 0.4) * px / 3000
                    - a.turnY * depth, a.h, 32);
            int alpha = kind == 1 ? 150 : kind == 2 ? 225 : (int) Math.min(255, 110 + depth * 130);
            mark(a.g, x, y, size, kind, alpha << 24 | 0xFFFFFF, 0);
        }
    }

    /**
     * Anything else in the air. speed is downwards (negative rises), sway how far it wanders. Petals and
     * leaves tumble as they go; embers and fireflies breathe.
     */
    private static void drift(Air a, int kind, int count, int size, int speed, int wind, int sway, int rgb,
                              int strength) {
        double px = a.unit * 3;
        for (int i = 0; i < count * a.much; i++) {
            double own = luck(i, 0), depth = 0.5 + own * own * 0.9;
            int s = Math.max(3, (int) Math.round(size * depth * a.unit));
            if (s > 40) s = s / 16 * 16; // fewer different pictures of the big soft ones
            double wobble = (Math.sin(a.time / (700.0 + i % 9 * 130) + i) + Math.sin(a.time / 290.0 + i * 1.7) * 0.3)
                    * sway * depth * px / 3;
            double bob = kind == 3 || speed == 0 ? Math.sin(a.time / (1100.0 + i % 5 * 200) + i * 2) * sway * px / 3 : 0;
            int x = wrap(luck(i, 1) * (a.w + s * 2) + a.time * wind * depth * px / 3000 + wobble - a.turnX * depth,
                    a.w, s);
            int y = wrap(luck(i, 2) * (a.h + s * 2) + a.time * speed * depth * px / 3000 + bob - a.turnY * depth,
                    a.h, s);
            double glow = kind == 3 || speed < 0 || size == 5 ? 0.65 + 0.35 * Math.sin(a.time / 260.0 + i * 5) : 1;
            int alpha = (int) Math.min(255, strength * glow * Math.min(1, 0.5 + depth * 0.5));
            float turn = kind == 4 || kind == 5 ? (float) (a.time / (500.0 + i % 7 * 140) + i) : 0;
            mark(a.g, x, y, s, kind, alpha << 24 | rgb, turn);
        }
    }

    private static final java.util.Map<Integer, Identifier> SPRITES = new java.util.HashMap<>();

    /** A picture made once at exactly the size it will be drawn. */
    private static Identifier sprite(int key, int wide, int tall, java.util.function.Supplier<int[]> draw) {
        return SPRITES.computeIfAbsent(key, k -> {
            int[] pixels = draw.get();
            NativeImage image = new NativeImage(wide, tall, false);
            for (int y = 0; y < tall; y++) {
                for (int x = 0; x < wide; x++) image.setPixel(x, y, pixels[y * wide + x]);
            }
            Identifier made = Identifier.fromNamespaceAndPath("donutprofit", "air_" + k);
            Minecraft.getInstance().getTextureManager().register(made, new DynamicTexture(() -> "Weather", image));
            return made;
        });
    }

    private static void mark(GuiGraphics g, int x, int y, int size, int kind, int color, float turn) {
        Identifier id = sprite(kind * 1000 + size, size, size, () -> SnowArt.pixels(size, kind));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        if (turn != 0) g.pose().rotate(turn);
        g.blit(RenderPipelines.GUI_TEXTURED, id, -size / 2, -size / 2, 0F, 0F, size, size, size, size, size, size, color);
        g.pose().popMatrix();
    }


    // the middle of the sky and the horizon of each weather's sky
    private static final int[][] SCENES = {
            {0x586474, 0x848E9A}, {0x4A5C80, 0xA89C98}, {0xA9B6C8, 0xD4DAE2},
            {0x98A4B6, 0xC9D0DA}, {0xB9AEE8, 0xFFD3DA}, {0x8C9CB8, 0xF4C084},
            {0x0C1C3E, 0x244458}, {0x100A34, 0x33245C}, {0x89A0B8, 0xBCC6CE},
            {0x586474, 0x848E9A}, {0x4A6260, 0x93A494}, {0xC09460, 0xD8AC70},
            {0x383032, 0x80685E}, {0x301410, 0x8A3012}, {0xBCC4CE, 0xBEC4CC},
            {0x22040A, 0x621018},
            {0x93B6DE, 0xDCE4EE}, {0x80ACDC, 0xFFDFA8}};

    /** The same land every time: only the light, the haze and what's in the sky change. */
    private static McScene.Look look(int which) {
        boolean aurora = Settings.aurora && Settings.clouds < 0;
        // how bright, what colour the light is, and how dark the shadows of the clouds are
        double light = 1;
        int hue = 0xFFFFFF;
        double shade = 0;
        switch (which) {
            case LIGHT_SNOW -> { light = 1.0; hue = 0xE4EEFF; shade = 0.25; }
            case SNOW -> { light = 0.92; hue = 0xDCE6F8; }
            case BLIZZARD -> { light = 0.82; hue = 0xD0DCF0; }
            case DRIZZLE -> { light = 0.86; hue = 0xDCE4EC; shade = 0.15; }
            case 0 -> { light = 0.66; hue = 0xC8D4E8; }
            case THUNDER -> { light = 0.56; hue = 0xBCC4EC; shade = 0.25; }
            case PETALS -> { light = 1.08; hue = 0xFFE0E4; shade = 0.35; }
            case LEAVES -> { light = 1.1; hue = 0xFFD8A4; shade = 0.35; }
            case EMBERS -> { light = 0.62; hue = 0xFF9868; }
            case FIREFLIES -> { light = 0.46; hue = 0xA4BCF0; shade = 0.3; }
            case HAIL -> { light = 0.72; hue = 0xD0E8DC; }
            case SAND -> { light = 0.9; hue = 0xFFD49C; }
            case FOG -> light = 0.88;
            case SUNSHOWER -> { light = 1.18; hue = 0xFFE4B8; shade = 0.42; }
            case ASH -> { light = 0.52; hue = 0xD8B0A4; }
            default -> { }
        }
        double fog = which == FOG ? 0.88 : which == SAND ? 0.45 : which == BLIZZARD ? 0.42 : which == ASH ? 0.22
                : rainy(which) && which != SUNSHOWER ? 0.18 : 0;
        if (aurora) { light = 1; hue = 0xC8F0F0; shade = 0; }
        return new McScene.Look(aurora ? 0x1A3C78 : SCENES[which][0], aurora ? 0x58C0C0 : SCENES[which][1],
                false, false, aurora || which == FIREFLIES || which == EMBERS, false, 0x59AE30, 0x7CBD4B,
                fog, aurora, light, hue, shade);
    }

    private static final java.util.Map<Integer, Identifier> VIEWS = new java.util.HashMap<>();
    private static boolean noViews; // if painting one ever fails, fall back to plain sky

    /** A block texture from the game (or your resource pack): its first 16 by 16. */
    private static int[] block(String name) {
        var found = Minecraft.getInstance().getResourceManager()
                .getResource(Identifier.fromNamespaceAndPath("minecraft", "textures/block/" + name + ".png"));
        if (found.isEmpty()) return null;
        try (var in = found.get().open(); NativeImage image = NativeImage.read(in)) {
            int size = image.getWidth(), step = Math.max(1, size / 16);
            int[] pixels = new int[256];
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) pixels[y * 16 + x] = image.getPixel(x * step, y * step);
            }
            return pixels;
        } catch (IOException e) {
            return null;
        }
    }

    /** A sky picture out of the mod, so the preview shows exactly what you'll get. */
    private static int[] skyPicture(int which) {
        var found = Minecraft.getInstance().getResourceManager()
                .getResource(Identifier.fromNamespaceAndPath("donutprofit", EndSky.file(which)));
        if (found.isEmpty()) return null;
        try (var in = found.get().open(); NativeImage image = NativeImage.read(in)) {
            if (image.getWidth() != 2304 || image.getHeight() != 1536) return null;
            int[] pixels = new int[2304 * 1536];
            for (int y = 0; y < 1536; y++) {
                for (int x = 0; x < 2304; x++) pixels[y * 2304 + x] = image.getPixel(x, y);
            }
            return pixels;
        } catch (IOException e) {
            return null;
        }
    }

    private static final java.util.Map<Integer, java.util.concurrent.CompletableFuture<int[]>> PAINTING =
            new java.util.HashMap<>();
    private static final java.util.Map<Integer, Integer> SIZES = new java.util.HashMap<>();

    /** The picture for a weather at this size, or null while it's still being painted. */
    private static Identifier view(int which, int w, int h) {
        int overhead = EndSky.over(which), slot = which + 1000 * (overhead + 1), size = w * 10_000 + h;
        if (noViews) return null;
        if (VIEWS.containsKey(slot) && SIZES.get(slot) == size) return VIEWS.get(slot);
        var painting = PAINTING.get(slot);
        try {
            if (painting == null) {
                java.util.Map<String, int[]> textures = new java.util.HashMap<>();
                for (String name : McScene.textureNames()) { // read here, painted over there
                    int[] found = block(name);
                    if (found != null) textures.put(name, found);
                }
                int[] sky = overhead >= 0 ? skyPicture(overhead) : null;
                McScene.Look look = look(which);
                SIZES.put(slot, size);
                VIEWS.remove(slot);
                PAINTING.put(slot, java.util.concurrent.CompletableFuture.supplyAsync(
                        () -> McScene.render(look, w, h, textures::get, sky)));
            } else if (painting.isDone()) {
                PAINTING.remove(slot);
                int[] pixels = painting.join();
                int wide = SIZES.get(slot) / 10_000, high = SIZES.get(slot) % 10_000;
                NativeImage image = new NativeImage(wide, high, false);
                for (int y = 0; y < high; y++) {
                    for (int x = 0; x < wide; x++) image.setPixel(x, y, pixels[y * wide + x]);
                }
                Identifier id = Identifier.fromNamespaceAndPath("donutprofit", "weather_view_" + slot);
                Minecraft.getInstance().getTextureManager().register(id,
                        new DynamicTexture(() -> "Weather preview", image));
                VIEWS.put(slot, id);
            }
        } catch (RuntimeException e) {
            noViews = true;
        }
        return VIEWS.get(slot);
    }

    /** A moving picture of a weather in a little Minecraft world, for the menu. */
    static void preview(GuiGraphics g, int which, int x, int y, int w, int h) {
        long time = System.currentTimeMillis() % 3_600_000;
        g.enableScissor(x, y, x + w, y + h);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        int scale = Math.max(1, Math.min(4, (int) Minecraft.getInstance().getWindow().getGuiScale()));
        Identifier view = view(which, w * scale, h * scale);
        if (view != null) {
            g.blit(RenderPipelines.GUI_TEXTURED, view, 0, 0, 0F, 0F, w, h, w * scale, h * scale, w * scale, h * scale,
                    0xD2FFFFFF); // a little see-through, like the rest of the menu
        } else {
            g.fillGradient(0, 0, w, h, 0xFF000000 | SCENES[which][0], 0xFF000000 | SCENES[which][1]);
        }
        paint(g, which, w, h, time, 0, 0, true, 0.5);
        if ((which == THUNDER || which == DOWNPOUR) && time % 2300 < 130) g.fill(0, 0, w, h, 0x50DDE6FF);
        g.pose().popMatrix();
        g.disableScissor();
    }
}
