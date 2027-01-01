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
import org.joml.Matrix4f;

/** Space skies for the End. Each picture holds the six sides of the sky, three across and two down. */
public final class EndSky {
    static final String[] NAMES = {"Black Hole", "Galaxy", "Nebula", "Supernova",
            "Planets", "Aurora", "Blood Moon", "Synthwave"};
    private static GpuBuffer cube;
    private static final AbstractTexture[] PICTURES = new AbstractTexture[NAMES.length];

    /**
     * Called every tick. A picture can't be uploaded while the sky is being drawn (the game crashes),
     * so the chosen one and the cube are made ready here, outside drawing.
     */
    static void load() {
        int sky = Settings.endSky;
        if (sky < 0) return;
        if (cube == null) cube = build();
        if (PICTURES[sky] == null) {
            PICTURES[sky] = Minecraft.getInstance().getTextureManager().getTexture(
                    Identifier.fromNamespaceAndPath("donutprofit", "textures/sky/end_" + sky + ".png"));
        }
    }

    private static boolean ready() {
        return Settings.endSky >= 0 && cube != null && PICTURES[Settings.endSky] != null;
    }

    public static GpuBuffer buffer(GpuBuffer original) {
        return ready() ? cube : original;
    }

    public static GpuTextureView texture(GpuTextureView original) {
        return ready() ? PICTURES[Settings.endSky].getTextureView() : original;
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
