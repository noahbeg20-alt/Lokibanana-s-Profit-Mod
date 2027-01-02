package me.donutprofit.mixin;

import me.donutprofit.Ranks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Media rank players get the icon and pink name over their heads. */
@Mixin(Player.class)
public class NameMixin {
    @Inject(method = "getDisplayName()Lnet/minecraft/network/chat/Component;", at = @At("RETURN"),
            cancellable = true, require = 0)
    private void donutprofit$media(CallbackInfoReturnable<Component> cir) {
        Player player = (Player) (Object) this;
        if (!player.level().isClientSide()) return;
        Component styled = Ranks.styled(player.getScoreboardName());
        if (styled != null) cir.setReturnValue(styled);
    }
}
