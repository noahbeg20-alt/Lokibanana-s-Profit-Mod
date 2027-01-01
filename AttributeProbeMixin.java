package me.donutprofit.mixin;

import me.donutprofit.Nature;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeProbe.class)
public class AttributeProbeMixin {
    @Inject(method = "getValue", at = @At("RETURN"), cancellable = true)
    private void donutprofit$sky(EnvironmentAttribute<?> key, float delta, CallbackInfoReturnable<Object> cir) {
        cir.setReturnValue(Nature.attribute(key, cir.getReturnValue()));
    }
}
