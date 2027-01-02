package me.donutprofit.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import me.donutprofit.ChatColors;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
public class ChatMixin {
    @ModifyVariable(require = 0, argsOnly = true, at = @At("HEAD"), method =
            "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V")
    private Component donutprofit$colors(Component message) {
        return ChatColors.paint(message);
    }
}

/** Lives in this file to keep the project small enough to upload. Hands ping answers to the ping HUD. */
@Mixin(ClientPacketListener.class)
abstract class PingMixin {
    @Inject(method = "handlePongResponse", at = @At("HEAD"), require = 0)
    private void donutprofit$pong(ClientboundPongResponsePacket packet, CallbackInfo ci) {
        me.donutprofit.Overlay.pong(packet.time());
    }
}
