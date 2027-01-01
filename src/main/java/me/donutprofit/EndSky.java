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
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

/** Space skies for the End. Each picture holds the six sides of the sky, three across and two down. */
public final class EndSky {
    static final String[] NAMES = {"Black Hole", "Galaxy", "Nebula", "Supernova",
            "Planets", "Aurora", "Blood Moon", "Synthwave"};
    private static GpuBuffer cube;

    public static GpuBuffer buffer(GpuBuffer original) {
        if (Settings.endSky < 0) return original;
        if (cube == null) cube = build();
        return cube;
    }

    public static GpuTextureView texture(GpuTextureView original) {
        if (Settings.endSky < 0) return original;
        return Minecraft.getInstance().getTextureManager().getTexture(Identifier.fromNamespaceAndPath(
                "donutprofit", "textures/sky/end_" + Settings.endSky + ".png")).getTextureView();
    }

    /** The same cube the game uses, but with one picture per side instead of a repeated pattern. */
    private static GpuBuffer build() {
        float quarter = (float) (Math.PI / 2);
        Matrix4f[] sides = {new Matrix4f(), new Matrix4f().rotationX(quarter), new Matrix4f().rotationX(-quarter),
                new Matrix4f().rotationX(quarter * 2), new Matrix4f().rotationZ(quarter),
                new Matrix4f().rotationZ(-quarter)};
        int[][] corners = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        float edge = 0.5F / 512; // stops one side bleeding into the next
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
