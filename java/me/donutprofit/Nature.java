package me.donutprofit;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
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
            "Cherry Petals", "Falling Leaves", "Fireflies", "Meteor Shower"};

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

    public static float rain(float original) {
        int w = Settings.weather;
        if (w < 0 || !drawing() || !overworld()) return original;
        return w <= 3 ? 1F : 0F; // the particle choices clear the rain
    }

    public static float thunder(float original) {
        int w = Settings.weather;
        if (w < 0 || !drawing() || !overworld()) return original;
        return w == 1 ? 1F : 0F;
    }

    public static Biome.Precipitation precipitation(Biome.Precipitation original) {
        int w = Settings.weather;
        if (w < 0 || w > 3 || !drawing() || !overworld()) return original;
        return w >= 2 ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN;
    }

    static void tick(Minecraft mc) {
        int w = Settings.weather;
        ClientLevel level = mc.level;
        if (w < 0 || level == null || mc.player == null || mc.isPaused() || !overworld()) return;
        RandomSource r = level.getRandom();
        if (w == 1) {
            if (--thunderWait <= 0) {
                thunderWait = 80 + r.nextInt(160);
                level.setSkyFlashTime(3);
                level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1F, 0.8F + r.nextFloat() * 0.3F, false);
            }
        } else if (w == 3) {
            scatter(mc, r, ParticleTypes.SNOWFLAKE, 30, 0.35, -0.08);
        } else if (w == 4) {
            scatter(mc, r, ParticleTypes.CHERRY_LEAVES, 6, 0, 0);
        } else if (w == 5) {
            scatter(mc, r, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES,
                    r.nextBoolean() ? 0xFFD9731A : 0xFFB33A1E), 6, 0, 0);
        } else if (w == 6) {
            scatter(mc, r, ParticleTypes.FIREFLY, 3, 0, 0);
        } else if (w == 7 && r.nextInt(8) == 0) {
            double x = mc.player.getX() + r.nextInt(30) - 15;
            double y = mc.player.getY() + 14 + r.nextInt(6);
            double z = mc.player.getZ() + r.nextInt(30) - 15;
            if (!level.canSeeSky(BlockPos.containing(x, y, z))) return;
            for (int i = 0; i < 20; i++) { // a slanted streak
                level.addParticle(ParticleTypes.END_ROD, x + i * 0.3, y - i * 0.18, z, 0.25, -0.15, 0);
            }
        }
    }

    private static void scatter(Minecraft mc, RandomSource r, ParticleOptions particle,
                                int count, double windX, double fall) {
        for (int i = 0; i < count; i++) {
            double x = mc.player.getX() + r.nextDouble() * 24 - 12;
            double y = mc.player.getY() + r.nextDouble() * 8;
            double z = mc.player.getZ() + r.nextDouble() * 24 - 12;
            if (mc.level.canSeeSky(BlockPos.containing(x, y, z))) { // not indoors
                mc.level.addParticle(particle, x, y, z, windX, fall, 0);
            }
        }
    }
}
