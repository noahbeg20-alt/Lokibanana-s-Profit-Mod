package me.donutprofit.mixin;

import me.donutprofit.Nature;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public class LevelMixin {
    @Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true)
    private void donutprofit$rain(float delta, CallbackInfoReturnable<Float> cir) {
        if (((Level) (Object) this).isClientSide()) cir.setReturnValue(Nature.rain(cir.getReturnValueF()));
    }

    @Inject(method = "getThunderLevel", at = @At("RETURN"), cancellable = true)
    private void donutprofit$thunder(float delta, CallbackInfoReturnable<Float> cir) {
        if (((Level) (Object) this).isClientSide()) cir.setReturnValue(Nature.thunder(cir.getReturnValueF()));
    }
}
