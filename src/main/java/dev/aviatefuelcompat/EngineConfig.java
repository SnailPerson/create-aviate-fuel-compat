package dev.aviatefuelcompat;

import com.cappe.aviate.content.AircraftEngineFamily;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class EngineConfig {
    private static final String FILE_NAME = "create_aviate_fuel_compat-server.toml";
    private static final EngineConfig CONFIG;
    private static final ModConfigSpec SPEC;
    private static final Settings DEFAULTS = new Settings(1, 1, Map.of(), Set.of(), Map.of());
    private static volatile Settings current = DEFAULTS;

    static {
        var spec = new ModConfigSpec.Builder().configure(EngineConfig::new);
        CONFIG = spec.getLeft();
        SPEC = spec.getRight();
    }

    private record Settings(float fuelConsumption, float oilConsumption,
                            Map<ResourceLocation, Map<ResourceLocation, Double>> fuels,
                            Set<ResourceLocation> oils, Map<ResourceLocation, Double> coolants) {}

    private record FuelTable(ResourceLocation engine, ModConfigSpec.ConfigValue<UnmodifiableConfig> value) {}

    private final ModConfigSpec.DoubleValue fuelConsumption;
    private final ModConfigSpec.DoubleValue oilConsumption;
    private final List<FuelTable> fuels = new ArrayList<>();
    private final ModConfigSpec.ConfigValue<List<? extends String>> oils;
    private final ModConfigSpec.ConfigValue<UnmodifiableConfig> coolants;

    private EngineConfig(ModConfigSpec.Builder builder) {
        builder.push("consumption");
        fuelConsumption = builder.comment("Multiplier for fuel burned by all aircraft engines, including the turboprop.")
                .defineInRange("fuel", 1.0, 0.0, 1000.0);
        oilConsumption = builder.comment("Multiplier for oil consumed by all aircraft engines.")
                .defineInRange("oil", 1.0, 0.0, 1000.0);
        builder.pop();

        builder.comment("Extra fuels by engine family. Built-in fuels are accepted automatically.",
                "Add quoted fluid IDs with a number, for example \"tfmg:creosote\" = 0.7.",
                "Potency is reserved for later and currently has no effect.").push("fuels");
        for (var family : AircraftEngineFamily.values()) {
            var engine = ResourceLocation.fromNamespaceAndPath("create_aviate", family.registryName());
            fuels.add(new FuelTable(engine, fluidTable(builder, family.name().toLowerCase(Locale.ROOT))));
        }
        builder.pop();

        builder.comment("Extra engine oils accepted by all engines. Use fluid IDs, for example \"createaddition:seed_oil\".")
                .push("oils");
        oils = builder.defineListAllowEmpty("additional", List.of(), () -> "createaddition:seed_oil",
                value -> value instanceof String name && fluidId(name) != null);
        builder.pop();

        builder.comment("Extra coolant fluids. Potency is reserved for later and currently has no effect.").push("coolants");
        coolants = fluidTable(builder, "additional");
        builder.pop();
    }

    private static ModConfigSpec.ConfigValue<UnmodifiableConfig> fluidTable(ModConfigSpec.Builder builder, String key) {
        return builder.<UnmodifiableConfig>define(key, TomlFormat::newConfig, value -> value instanceof UnmodifiableConfig);
    }

    static void register(ModContainer container, IEventBus modBus) {
        modBus.addListener(ModConfigEvent.Loading.class, EngineConfig::refresh);
        modBus.addListener(ModConfigEvent.Reloading.class, EngineConfig::refresh);
        modBus.addListener(ModConfigEvent.Unloading.class, event -> {
            if (event.getConfig().getSpec() == SPEC) {
                current = DEFAULTS;
            }
        });
        container.registerConfig(ModConfig.Type.SERVER, SPEC, FILE_NAME);
    }

    private static void refresh(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) {
            return;
        }

        Map<ResourceLocation, Map<ResourceLocation, Double>> fuels = new HashMap<>();
        for (var table : CONFIG.fuels) {
            fuels.put(table.engine(), readPotencies(table.value()));
        }
        Set<ResourceLocation> oils = new HashSet<>();
        for (String oil : CONFIG.oils.get()) {
            var id = fluidId(oil);
            if (id != null) {
                oils.add(id);
            }
        }
        current = new Settings(CONFIG.fuelConsumption.get().floatValue(), CONFIG.oilConsumption.get().floatValue(),
                Map.copyOf(fuels), Set.copyOf(oils), readPotencies(CONFIG.coolants));
    }

    private static Map<ResourceLocation, Double> readPotencies(ModConfigSpec.ConfigValue<UnmodifiableConfig> table) {
        Map<ResourceLocation, Double> result = new HashMap<>();
        for (var entry : table.get().entrySet()) {
            String name = entry.getKey();
            Object value = entry.getValue();
            var id = fluidId(name);
            if (id != null && value instanceof Number number
                    && Double.isFinite(number.doubleValue()) && number.doubleValue() >= 0.0) {
                result.put(id, number.doubleValue());
            } else {
                LogUtils.getLogger().warn("Ignoring invalid fluid or potency {} in {}", name, String.join(".", table.getPath()));
            }
        }
        return Map.copyOf(result);
    }

    private static ResourceLocation fluidId(String name) {
        String trimmed = name.trim();
        return trimmed.isEmpty() ? null : ResourceLocation.tryParse(trimmed);
    }

    public static boolean acceptsFuel(BlockState engine, FluidStack fluid) {
        var id = BuiltInRegistries.BLOCK.getKey(engine.getBlock());
        var fuels = current.fuels().get(id);
        return fuels != null && containsFluid(fuels.keySet(), fluid);
    }

    public static boolean acceptsOil(FluidStack fluid) {
        return containsFluid(current.oils(), fluid);
    }

    public static boolean acceptsCoolant(FluidStack fluid) {
        return containsFluid(current.coolants().keySet(), fluid);
    }

    private static boolean containsFluid(Set<ResourceLocation> fluids, FluidStack stack) {
        if (fluids.isEmpty() || stack.isEmpty()) {
            return false;
        }
        var fluid = stack.getFluid();
        return fluids.contains(BuiltInRegistries.FLUID.getKey(fluid)) || fluid instanceof FlowingFluid flowing
                && fluids.contains(BuiltInRegistries.FLUID.getKey(flowing.getSource()));
    }

    public static float scaleFuelConsumption(float amount) {
        return amount * current.fuelConsumption();
    }

    public static float scaleOilConsumption(float amount) {
        return amount * current.oilConsumption();
    }
}
