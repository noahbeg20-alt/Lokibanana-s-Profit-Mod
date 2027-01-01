package me.donutprofit.mixin;

import me.donutprofit.ChatColors;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
public class ChatMixin {
    @ModifyVariable(require = 0, argsOnly = true, at = @At("HEAD"), method =
            "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V")
    private Component donutprofit$colors(Component message) {
        return ChatColors.paint(message);
    }
}
