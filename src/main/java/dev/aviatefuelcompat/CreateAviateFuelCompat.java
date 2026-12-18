package dev.aviatefuelcompat;

import com.cappe.aviate.content.EngineFuel;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.fluids.FluidStack;

@Mod(CreateAviateFuelCompat.MOD_ID)
public final class CreateAviateFuelCompat {
    public static final String MOD_ID = "create_aviate_fuel_compat";

    private static final ResourceKey<Block> TURBOPROP = ResourceKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("create_aviate", "turboprop_engine"));
    private static final TagKey<Fluid> PISTON_FUELS = TagKey.create(Registries.FLUID,
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "piston_fuels"));
    private static final TagKey<Fluid> TURBOPROP_FUELS = TagKey.create(Registries.FLUID,
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "turboprop_fuels"));

    public CreateAviateFuelCompat(ModContainer container, IEventBus modBus) {
        EngineConfig.register(container, modBus);
    }

    public static boolean acceptsFuel(BlockState engine, FluidStack fuel) {
        if (fuel == null || fuel.isEmpty()) {
            return false;
        }
        var aviateFuel = EngineFuel.isFuel(fuel);
        if (engine.is(TURBOPROP)) {
            return aviateFuel || fuel.is(TURBOPROP_FUELS);
        }
        // config gets the last say on piston fules
        return EngineConfig.acceptsFuel(engine, fuel, aviateFuel || fuel.is(PISTON_FUELS));
    }
}
