package me.donutprofit;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/** Space skies for the End. Each picture holds the six sides of the sky, three across and two down. */
public final class EndSky {
    static final String[] NAMES = {"Black Hole", "Galaxy", "Nebula", "Supernova",
            "Planets", "Aurora", "Blood Moon", "Synthwave", "Cloudy Day", "Rainbow Day", "Golden Storm"};
    private static GpuBuffer cube;
    private static final AbstractTexture[] PICTURES = new AbstractTexture[118]; // painted skies, then from WEATHER on, one a weather

    /**
     * Called every tick. A picture can't be uploaded while the sky is being drawn (the game crashes),
     * so the chosen one and the cube are made ready here, outside drawing.
     */
    static void load() {
        int sky = chosen();
        if (sky < 0) return;
        if (cube == null) cube = build();
        if (PICTURES[sky] == null) {
            PICTURES[sky] = Minecraft.getInstance().getTextureManager().getTexture(
                    Identifier.fromNamespaceAndPath("donutprofit", file(sky)));
        }
    }

    static final int AURORA = 5, CLOUDY = 8, RAINBOW = 9, GOLDEN = 10, WEATHER = 100;

    /** The painted sky you've put over the Overworld, or -1. */
    static int outdoors() {
        return over(Settings.sky < 0 && Nature.shown(Settings.weather) ? Settings.weather : -1);
    }

    /** The same, as it would be with this weather on. A sky you've picked yourself comes first. */
    static int over(int weather) {
        if (Settings.clouds >= 0) return Settings.clouds;
        if (Settings.aurora) return AURORA;
        return Settings.weatherSky && weather >= 0 ? WEATHER + weather : -1;
    }

    static String file(int sky) {
        return "textures/sky/" + (sky >= WEATHER ? "wx_" + (sky - WEATHER) : "end_" + sky) + ".png";
    }

    /** Which picture to hang up where you are, or -1 for the game's own sky. */
    private static int chosen() {
        var level = Minecraft.getInstance().level;
        if (level == null) return Settings.endSky;
        if (level.dimension() == Level.END) return Settings.endSky >= 0 ? Settings.endSky : outdoors();
        return level.dimension() == Level.OVERWORLD ? outdoors() : -1;
    }

    /** True while the Overworld should be given this kind of sky instead of its own. */
    public static boolean overhead() {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.OVERWORLD && ready();
    }

    private static boolean ready() {
        int sky = chosen();
        return sky >= 0 && cube != null && PICTURES[sky] != null;
    }

    public static GpuBuffer buffer(GpuBuffer original) {
        return ready() ? cube : original;
    }

    public static GpuTextureView texture(GpuTextureView original) {
        return ready() ? PICTURES[chosen()].getTextureView() : original;
    }

    /** The same cube the game uses, but with one picture per side instead of a repeated pattern. */
    private static GpuBuffer build() {
        float quarter = (float) (Math.PI / 2);
        Matrix4f[] sides = {new Matrix4f(), new Matrix4f().rotationX(quarter), new Matrix4f().rotationX(-quarter),
                new Matrix4f().rotationX(quarter * 2), new Matrix4f().rotationZ(quarter),
                new Matrix4f().rotationZ(-quarter)};
        int[][] corners = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        float edge = 0.5F / 768; // stops one side bleeding into the next
        try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(
                24 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
            BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS,
                    DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int i = 0; i < 6; i++) {
                for (int[] c : corners) {
                    float s = Math.clamp(c[0], edge, 1 - edge), t = Math.clamp(c[1], edge, 1 - edge);
                    builder.addVertex(sides[i], c[0] * 200 - 100, -100, c[1] * 200 - 100)
                            .setUv((i % 3 + s) / 3F, (i / 3 + t) / 2F)
                            .setColor(-1);
                }
            }
            try (MeshData mesh = builder.buildOrThrow()) {
                return RenderSystem.getDevice().createBuffer(() -> "Donut Profit End sky", 40, mesh.vertexBuffer());
            }
        }
    }
}
