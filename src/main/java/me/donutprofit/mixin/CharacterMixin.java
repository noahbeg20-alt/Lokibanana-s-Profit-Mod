package me.donutprofit.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.donutprofit.Emotes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import me.donutprofit.Skins;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class CharacterMixin {
    // require = 0: if the game ever changes this method, you just look normal instead of crashing
    @Unique
    private boolean donutprofit$tipped;

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At("RETURN"), require = 0)
    private void donutprofit$upright(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector out,
                                     CameraRenderState camera, CallbackInfo ci) {
        if (donutprofit$tipped) {
            pose.popPose();
            donutprofit$tipped = false;
        }
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At("HEAD"), cancellable = true,
            require = 0)
    private void donutprofit$wear(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector out,
                                  CameraRenderState camera, CallbackInfo ci) {
        boolean own = donutprofit$ownName(state);
        if (Skins.wear(state, pose, out, camera)) {
            if (own) { // a mod skin replaces the whole player, so the name has to be sent by itself
                out.submitNameTag(pose, state.nameTagAttachment, 0, state.nameTag, !state.isDiscrete,
                        state.lightCoords, state.distanceToCameraSq, camera);
            }
            ci.cancel();
            return;
        }
        var player = net.minecraft.client.Minecraft.getInstance().player;
        double[] emote = me.donutprofit.Emotes.now();
        if (emote != null && player != null
                && state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState avatar
                && avatar.id == player.getId()) {
            state.bodyRot -= (float) Math.toDegrees(emote[16]); // spins turn the whole of you
            pose.pushPose(); // hops happen here, so that they still go up when you are upside down
            pose.translate(0F, (float) (Math.max(-2, emote[15]) / 16), 0F);
            donutprofit$tipped = true;
            if (emote[19] != 0) { // flips and floor moves tip you about your middle
                float turn = (float) emote[19];
                pose.translate(0F, (float) (0.9 - 0.6 * Math.abs(Math.sin(turn))), 0F);
                pose.mulPose(Axis.YP.rotationDegrees(-state.bodyRot));
                pose.mulPose(Axis.XP.rotation(turn));
                pose.mulPose(Axis.YP.rotationDegrees(state.bodyRot));
                pose.translate(0F, -0.9F, 0F);
            }
        }
        me.donutprofit.Cosmetics.wear(state, pose, out);
    }

    /** The game never shows your own name. In third person we add it. True if it did. */
    @Unique
    private static boolean donutprofit$ownName(LivingEntityRenderState state) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || player.isInvisible() || mc.options.hideGui || mc.options.getCameraType().isFirstPerson()
                || mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)
                || !(state instanceof AvatarRenderState avatar) || avatar.id != player.getId()) {
            return false;
        }
        state.nameTag = player.getDisplayName();
        state.nameTagAttachment = new net.minecraft.world.phys.Vec3(0, Skins.nameHeight(state.boundingBoxHeight), 0);
        return true;
    }
}

/** Poses your own player (and the armour on it) while you emote. */
@Mixin(HumanoidModel.class)
abstract class EmoteMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL"), require = 0)
    private void donutprofit$dance(HumanoidRenderState state, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        double[] p = Emotes.now();
        if (p == null || player == null || !(state instanceof AvatarRenderState avatar) || avatar.id != player.getId()) {
            return;
        }
        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        // no elbows or knees on your own skin, so each limb takes the middle of the two halves
        bend(m.rightArm, -(p[0] + p[2] * 0.5), p[1] + p[3] * 0.5);
        bend(m.leftArm, -(p[4] + p[6] * 0.5), -(p[5] + p[7] * 0.5));
        // sitting cross-legged keeps the thighs out flat
        bend(m.rightLeg, -(p[10] > 2 ? p[8] : p[8] - p[10] * 0.25), p[9]);
        bend(m.leftLeg, -(p[13] > 2 ? p[11] : p[11] - p[13] * 0.25), -p[12]);
        float sway = (float) p[14], lean = (float) p[18], tilt = (float) p[17];
        m.body.xRot = lean;
        m.body.zRot = tilt;
        for (ModelPart part : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
            part.x += sway;
        }
        for (ModelPart leg : new ModelPart[]{m.rightLeg, m.leftLeg}) leg.z += (float) (10 * Math.sin(lean));
    }

    private static void bend(ModelPart part, double x, double z) {
        part.xRot = (float) x;
        part.yRot = 0;
        part.zRot = (float) z;
    }
}
