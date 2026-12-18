package dev.aviatefuelcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aviatefuelcompat.EngineConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.cappe.aviate.content.display.FuelConsumptionDisplaySource", remap = false)
abstract class FuelConsumptionDisplayMixin {
    @ModifyExpressionValue(method = "provideLine", at = @At(value = "INVOKE", target =
            "Lcom/cappe/aviate/content/FuelBurning;fuelBurnPerTick()F"))
    private float aviateFuelCompat$scaleDisplayedFuelDraw(float rate) {
        return EngineConfig.scaleFuelConsumption(rate);
    }
}
