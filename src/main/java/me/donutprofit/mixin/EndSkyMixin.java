package me.donutprofit.mixin;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.textures.GpuTextureView;
import me.donutprofit.EndSky;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// require = 0: if these don't match, the End keeps its normal sky instead of crashing the game
@Mixin(SkyRenderer.class)
public class EndSkyMixin {
    @ModifyArg(method = "renderEndSky", require = 0, index = 1, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderPass;setVertexBuffer(ILcom/mojang/blaze3d/buffers/GpuBuffer;)V"))
    private GpuBuffer donutprofit$cube(GpuBuffer original) {
        return EndSky.buffer(original);
    }

    @ModifyArg(method = "renderEndSky", require = 0, index = 1, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderPass;bindTexture"))
    private GpuTextureView donutprofit$picture(GpuTextureView original) {
        return EndSky.texture(original);
    }
}
