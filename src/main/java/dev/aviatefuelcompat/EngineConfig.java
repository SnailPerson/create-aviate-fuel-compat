package dev.aviatefuelcompat;

import com.cappe.aviate.content.AircraftEngineFamily;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class EngineConfig {
    private static final String FILE_NAME = "create_aviate_fuel_compat-server.toml";
    private static final List<String> DEFAULT_FUELS = List.of("create_aviate:octanated_lava",
            "createdieselgenerators:gasoline", "tfmg:gasoline", "petrochem:gasoline",
            "createdieselgenerators:ethanol", "createaddition:bioethanol");
    private static final List<String> DEFAULT_OILS = List.of("create_aviate:castor_oil",
            "tfmg:lubrication_oil", "petrochem:lubricant");
    private static final List<String> DEFAULT_COOLANTS = List.of("minecraft:water", "create_aviate:antifreeze",
            "create_aviate:profreeze", "estrogen:horse_urine", "estrogen:filtrated_horse_urine");
    private static final EngineConfig CONFIG;
    private static final ModConfigSpec SPEC;
    private static volatile Settings current;

    static {
        var spec = new ModConfigSpec.Builder().configure(EngineConfig::new);
        CONFIG = spec.getLeft();
        SPEC = spec.getRight();
    }

    private record Settings(float fuelConsumption, float oilConsumption,
                            Map<ResourceLocation, FluidList> fuels, FluidList oils, FluidList coolants) {}

    private record FuelTable(ResourceLocation engine, ModConfigSpec.ConfigValue<UnmodifiableConfig> value) {}

    private record FluidList(Map<ResourceLocation, Double> ids, Map<TagKey<Fluid>, Double> tags) {
        boolean contains(FluidStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            var fluid = stack.getFluid();
            return contains(fluid) || fluid instanceof FlowingFluid flowing && contains(flowing.getSource());
        }

        private boolean contains(Fluid fluid) {
            return ids.containsKey(BuiltInRegistries.FLUID.getKey(fluid))
                    || !tags.isEmpty() && tags.keySet().stream().anyMatch(BuiltInRegistries.FLUID.wrapAsHolder(fluid)::is);
        }
    }

    private final ModConfigSpec.BooleanValue fullFluidLists;
    private final ModConfigSpec.ConfigValue<Number> fuelConsumption;
    private final ModConfigSpec.ConfigValue<Number> oilConsumption;
    private final List<FuelTable> fuels = new ArrayList<>();
    private final ModConfigSpec.ConfigValue<List<? extends String>> oils;
    private final ModConfigSpec.ConfigValue<UnmodifiableConfig> coolants;

    private EngineConfig(ModConfigSpec.Builder builder) {
        fullFluidLists = builder.comment("set by the mod after filling in defaults once. leave this alone when editing the lists")
                .define("full_fluid_lists", false);

        builder.push("consumption");
        fuelConsumption = builder.comment("Factor (multiplier) for fuel burnt by all engines, default = 1.0 / 100%")
                .define("fuel", (Number) 1.0, EngineConfig::validConsumption);
        oilConsumption = builder.comment("Multiplier for oil consumed by all aircraft engines.")
                .define("oil", (Number) 1.0, EngineConfig::validConsumption);
        builder.pop();

        builder.comment("Full fuel list for each piston engine family. Remove a fluid to disable it for that family.",
                "Add quoted fluid IDs with a number, for example \"tfmg:creosote\" = 0.7.",
                "the number represents the potency / power of the fuel. its currently only there as a placeholder, i want to add this in the future so keep everything at 1.0 for now.",
                "A quoted #tag can also be added to allow all fluids in that tag.").push("fuels");
        for (var family : AircraftEngineFamily.values()) {
            var engine = ResourceLocation.fromNamespaceAndPath("create_aviate", family.registryName());
            fuels.add(new FuelTable(engine, fluidTable(builder, family.name().toLowerCase(Locale.ROOT), DEFAULT_FUELS)));
        }
        builder.pop();

        builder.comment("Full list of engine oils. Use fluid IDs or #tags.")
                .push("oils");
        oils = builder.defineListAllowEmpty("additional", DEFAULT_OILS, () -> "createaddition:seed_oil",
                value -> value instanceof String name && fluidId(name) != null);
        builder.pop();

        builder.comment("Full list of coolants. Use fluid IDs or #tags.",
                "potency means how well a liquid cools an engine, currenly also only placeholders. sowwy").push("coolants");
        coolants = fluidTable(builder, "additional", DEFAULT_COOLANTS);
        builder.pop();
    }

    private static boolean validConsumption(Object value) {
        return value instanceof Number number && number.doubleValue() >= 0.0 && number.doubleValue() <= 1000.0;
    }

    private static ModConfigSpec.ConfigValue<UnmodifiableConfig> fluidTable(ModConfigSpec.Builder builder, String key,
            List<String> defaults) {
        return builder.<UnmodifiableConfig>define(key, () -> defaultTable(defaults),
                value -> value instanceof UnmodifiableConfig);
    }

    private static CommentedConfig defaultTable(List<String> defaults) {
        var table = TomlFormat.newConfig(LinkedHashMap::new);
        for (String id : defaults) {
            table.set(List.of(id), 1.0);
        }
        return table;
    }

    static void register(ModContainer container, IEventBus modBus) {
        modBus.addListener(ModConfigEvent.Loading.class, EngineConfig::refresh);
        modBus.addListener(ModConfigEvent.Reloading.class, EngineConfig::refresh);
        modBus.addListener(ModConfigEvent.Unloading.class, event -> {
            if (event.getConfig().getSpec() == SPEC) {
                current = null;
            }
        });
        container.registerConfig(ModConfig.Type.SERVER, SPEC, FILE_NAME);
    }

    private static void refresh(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) {
            return;
        }

        if (!CONFIG.fullFluidLists.get()) {
            // old confgs only had the extras so fill the rest in once
            for (var table : CONFIG.fuels) {
                addDefaults(table.value(), DEFAULT_FUELS);
            }
            var oils = new LinkedHashSet<>(DEFAULT_OILS);
            oils.addAll(CONFIG.oils.get());
            CONFIG.oils.set(List.copyOf(oils));
            addDefaults(CONFIG.coolants, DEFAULT_COOLANTS);
            CONFIG.fullFluidLists.set(true);
            SPEC.save();
            return;
        }

        Map<ResourceLocation, FluidList> fuels = new HashMap<>();
        for (var table : CONFIG.fuels) {
            fuels.put(table.engine(), readPotencies(table.value()));
        }
        Map<String, Double> oils = new HashMap<>();
        for (String oil : CONFIG.oils.get()) {
            oils.put(oil, 1.0);
        }
        current = new Settings(CONFIG.fuelConsumption.get().floatValue(), CONFIG.oilConsumption.get().floatValue(),
                Map.copyOf(fuels), readFluids(oils), readPotencies(CONFIG.coolants));
    }

    private static void addDefaults(ModConfigSpec.ConfigValue<UnmodifiableConfig> value, List<String> defaults) {
        var merged = defaultTable(defaults);
        for (var entry : value.get().entrySet()) {
            merged.set(List.of(entry.getKey()), entry.getValue());
        }
        value.set(merged);
    }

    private static FluidList readPotencies(ModConfigSpec.ConfigValue<UnmodifiableConfig> table) {
        Map<String, Double> result = new HashMap<>();
        for (var entry : table.get().entrySet()) {
            String name = entry.getKey();
            Object value = entry.getValue();
            if (fluidId(name) != null && value instanceof Number number
                    && Double.isFinite(number.doubleValue()) && number.doubleValue() >= 0.0) {
                result.put(name, number.doubleValue());
            } else {
                LogUtils.getLogger().warn("Ignoring invalid fluid or potency {} in {}", name, String.join(".", table.getPath()));
            }
        }
        return readFluids(result);
    }

    private static FluidList readFluids(Map<String, Double> entries) {
        Map<ResourceLocation, Double> ids = new HashMap<>();
        Map<TagKey<Fluid>, Double> tags = new HashMap<>();
        entries.forEach((name, potency) -> {
            var id = fluidId(name);
            if (id != null) {
                if (name.strip().startsWith("#")) {
                    tags.put(TagKey.create(Registries.FLUID, id), potency);
                } else {
                    ids.put(id, potency);
                }
            }
        });
        return new FluidList(Map.copyOf(ids), Map.copyOf(tags));
    }

    private static ResourceLocation fluidId(String name) {
        String trimmed = name.strip();
        if (trimmed.startsWith("#")) {
            trimmed = trimmed.substring(1);
        }
        return trimmed.isEmpty() ? null : ResourceLocation.tryParse(trimmed);
    }

    static boolean acceptsFuel(BlockState engine, FluidStack fluid, boolean fallback) {
        var settings = current;
        if (settings == null) {
            return fallback;
        }
        var id = BuiltInRegistries.BLOCK.getKey(engine.getBlock());
        var fuels = settings.fuels().get(id);
        return fuels == null ? fallback : fuels.contains(fluid);
    }

    public static boolean acceptsOil(FluidStack fluid, boolean fallback) {
        var settings = current;
        return settings == null ? fallback : settings.oils().contains(fluid);
    }

    public static boolean acceptsCoolant(FluidStack fluid, boolean fallback) {
        var settings = current;
        return settings == null ? fallback : settings.coolants().contains(fluid);
    }

    public static float scaleFuelConsumption(float amount) {
        var settings = current;
        return settings == null ? amount : amount * settings.fuelConsumption();
    }

    public static float scaleOilConsumption(float amount) {
        var settings = current;
        return settings == null ? amount : amount * settings.oilConsumption();
    }
}
