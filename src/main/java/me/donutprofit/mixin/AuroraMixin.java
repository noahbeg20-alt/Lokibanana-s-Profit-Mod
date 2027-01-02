package me.donutprofit.mixin;

import me.donutprofit.EndSky;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hangs the aurora over the Overworld, by having its sky drawn the way the End's is. */
@Mixin(LevelRenderer.class)
public class AuroraMixin {
    @Shadow
    @Final
    private LevelRenderState levelRenderState;

    @Inject(method = "addSkyPass", require = 0, at = @At("HEAD"))
    private void donutprofit$aurora(CallbackInfo ci) {
        if (EndSky.overhead()) levelRenderState.skyRenderState.skybox = DimensionType.Skybox.END;
    }
}
