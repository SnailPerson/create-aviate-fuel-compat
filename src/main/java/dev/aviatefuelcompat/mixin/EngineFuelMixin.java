package dev.aviatefuelcompat.mixin;

import com.cappe.aviate.content.EngineFuel;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aviatefuelcompat.CreateAviateFuelCompat;
import dev.aviatefuelcompat.EngineConfig;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = {
        "com.cappe.aviate.content.AircraftEngineBlockEntity",
        "com.cappe.aviate.content.TurbopropEngineBlockEntity"
}, remap = false)
abstract class EngineFuelMixin {
    @Shadow(remap = false)
    public abstract FluidTank getTank();

    @Inject(method = "addBehaviours(Ljava/util/List;)V", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/cappe/aviate/content/EngineFuel;restrict(Lcom/simibubi/create/foundation/blockEntity/behaviour/fluid/SmartFluidTankBehaviour;)V"))
    private void aviateFuelCompat$installFuelValidator(CallbackInfo ci) {
        getTank().setValidator(this::aviateFuelCompat$acceptsFuel);
    }

    @Redirect(method = "validFS()Z", at = @At(value = "INVOKE", target =
            "Lcom/cappe/aviate/content/EngineFuel;isFuel(Lnet/neoforged/neoforge/fluids/FluidStack;)Z"))
    private boolean aviateFuelCompat$canBurn(FluidStack fuel) {
        return aviateFuelCompat$acceptsFuel(fuel);
    }

    // The first burn-rate call supplies the stock load for the cooling and oil calculation.
    @ModifyExpressionValue(method = "tick()V", at = @At(value = "INVOKE", target = "fuelBurnPerTick()F", ordinal = 1))
    private float aviateFuelCompat$scaleFuelDraw(float rate) {
        return EngineConfig.scaleFuelConsumption(rate);
    }

    @ModifyExpressionValue(method = {
            "write(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;Z)V",
            "readingFuelFlow()F"
    }, at = @At(value = "INVOKE", target = "fuelBurnPerTick()F"), require = 2)
    private float aviateFuelCompat$scaleFuelGauge(float rate) {
        return EngineConfig.scaleFuelConsumption(rate);
    }

    @Unique
    private boolean aviateFuelCompat$acceptsFuel(FluidStack fuel) {
        return EngineFuel.isFuel(fuel)
                || CreateAviateFuelCompat.acceptsAdditionalFuel(((BlockEntity) (Object) this).getBlockState(), fuel);
    }
}
