package dev.aviatefuelcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.aviatefuelcompat.EngineConfig;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "com.cappe.aviate.content.EngineCooling", remap = false)
abstract class EngineCoolingMixin {
    @ModifyReturnValue(method = "isOil", at = @At("RETURN"))
    private static boolean aviateFuelCompat$acceptConfiguredOil(boolean accepted, FluidStack fluid) {
        return EngineConfig.acceptsOil(fluid, accepted);
    }

    @ModifyReturnValue(method = "isCoolant", at = @At("RETURN"))
    private static boolean aviateFuelCompat$acceptConfiguredCoolant(boolean accepted, FluidStack fluid) {
        return EngineConfig.acceptsCoolant(fluid, accepted);
    }

    // this arg is just for the little bits of oil used each tick
    @ModifyVariable(method = "tick(Lnet/minecraft/world/level/block/entity/BlockEntity;Ljava/util/List;ZFFFF)Z",
            at = @At("HEAD"), argsOnly = true, index = 6)
    private float aviateFuelCompat$scaleOilDraw(float burnRate) {
        return EngineConfig.scaleOilConsumption(burnRate);
    }
}
