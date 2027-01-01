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
    static final String[] SKIES = {"Sunset", "Golden Hour", "Galaxy", "Aurora",
            "Blood Moon", "Cotton Candy", "Synthwave", "Deep Ocean"};
    static final String[] WEATHERS = {"Rain", "Thunderstorm", "Snow", "Blizzard",
            "Cherry Petals", "Falling Leaves", "Fireflies", "Meteor Shower"};

    // sky, horizon fog, clouds, horizon glow (ARGB, 0 = none)
    private static final int[][] COLORS = {
            {0x4B3F8F, 0xFF8A5C, 0xFFB38A, 0xFFFF5E3A},
            {0x6FA8DC, 0xFFD27F, 0xFFE6B0, 0xC0FFB347},
            {0x0B0724, 0x2A1458, 0x4B2E83, 0},
            {0x03182B, 0x127A63, 0x3CE0A8, 0x9030FFC0},
            {0x1A0205, 0x5C0A0A, 0x7A1515, 0xC0FF2020},
            {0x8EC5FF, 0xFFB7E0, 0xFFD6F0, 0x80FF9AD5},
            {0x1B0B45, 0xFF2D95, 0x00E5FF, 0xE0FF6AD5},
            {0x021B3A, 0x0A6C8F, 0x2FA4C4, 0},
    };
    private static final float[] STARS = {0.15F, 0F, 1F, 0.8F, 0.6F, 0F, 0.7F, 0.3F};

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
        if (key == EnvironmentAttributes.SKY_COLOR) return tint((Integer) original, COLORS[sky][0]);
        if (key == EnvironmentAttributes.FOG_COLOR) return tint((Integer) original, COLORS[sky][1]);
        if (key == EnvironmentAttributes.CLOUD_COLOR) return tint((Integer) original, COLORS[sky][2]);
        if (key == EnvironmentAttributes.SUNRISE_SUNSET_COLOR) return COLORS[sky][3];
        if (key == EnvironmentAttributes.STAR_BRIGHTNESS) return STARS[sky];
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
