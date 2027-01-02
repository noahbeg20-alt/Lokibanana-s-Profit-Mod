package me.donutprofit.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import me.donutprofit.Skins;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class CharacterMixin {
    // require = 0: if the game ever changes this method, you just look normal instead of crashing
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At("HEAD"), cancellable = true,
            require = 0)
    private void donutprofit$wear(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector out,
                                  CameraRenderState camera, CallbackInfo ci) {
        if (Skins.wear(state, pose, out, camera)) ci.cancel();
    }
}
