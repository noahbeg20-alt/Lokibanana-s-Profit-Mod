package me.donutprofit.mixin;

import me.donutprofit.Nature;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Biome.class)
public class BiomeMixin {
    @Inject(method = "getPrecipitationAt", at = @At("RETURN"), cancellable = true)
    private void donutprofit$precipitation(BlockPos pos, int seaLevel,
                                           CallbackInfoReturnable<Biome.Precipitation> cir) {
        cir.setReturnValue(Nature.precipitation(cir.getReturnValue()));
    }
}
