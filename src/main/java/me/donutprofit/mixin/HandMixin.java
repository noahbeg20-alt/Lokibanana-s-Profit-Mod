package me.donutprofit.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import me.donutprofit.Skins;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Your own arm in first person becomes the arm of the character you are wearing. */
@Mixin(AvatarRenderer.class)
public class HandMixin {
    @Inject(method = "renderRightHand(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;Z)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void donutprofit$right(PoseStack pose, SubmitNodeCollector out, int light, Identifier skin,
                                   boolean sleeve, CallbackInfo ci) {
        if (Skins.hand(pose, out, light, -1)) ci.cancel();
    }

    @Inject(method = "renderLeftHand(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;Z)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void donutprofit$left(PoseStack pose, SubmitNodeCollector out, int light, Identifier skin,
                                  boolean sleeve, CallbackInfo ci) {
        if (Skins.hand(pose, out, light, 1)) ci.cancel();
    }
}
