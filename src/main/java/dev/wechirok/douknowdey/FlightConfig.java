package dev.wechirok.douknowdey;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

final class FlightConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue ENABLED = B.define("enabled", true);
    static final ModConfigSpec.ConfigValue<List<? extends String>> DIMENSIONS =
        B.defineListAllowEmpty("dimensions", List.of("minecraft:overworld"), () -> "minecraft:overworld",
            value -> value instanceof String id && ResourceLocation.tryParse(id) != null);
    static final ModConfigSpec.DoubleValue ENTRY = B.defineInRange("entry_height", 250.0, -20000000.0, 20000000.0);
    static final ModConfigSpec.DoubleValue EXIT = B.defineInRange("exit_height", 250.0, -20000000.0, 20000000.0);
    static final ModConfigSpec.ConfigValue<List<? extends String>> OVERRIDES =
        B.defineListAllowEmpty("dimension_heights", List.<String>of(), () -> "minecraft:overworld=250,250",
            value -> value instanceof String text && parseOverride(text) != null);
    static final ModConfigSpec.BooleanValue PLAYERS = B.define("affect_players", true);
    static final ModConfigSpec.BooleanValue SHIPS = B.define("affect_ships", true);
    static final ModConfigSpec.BooleanValue UNCREWED = B.define("affect_uncrewed_ships", true);
    static final ModConfigSpec.BooleanValue SHOW = B.define("show_loaded_terrain", true);
    static final ModConfigSpec.ConfigValue<String> RADIUS = B.define("visible_terrain_radius", "server",
        value -> value instanceof String s && (s.equals("server") || s.matches("[1-9]|[12][0-9]|3[0-2]")));
    static final ModConfigSpec.ConfigValue<String> COLLISION = B.define("terrain_collision_mode",
        "when_visible_ahead", value -> "phase".equals(value) || "when_visible_ahead".equals(value));
    static final ModConfigSpec.DoubleValue MANEUVER = B.defineInRange("maneuver_time_seconds", 3.0, 0.0, 60.0);
    static final ModConfigSpec.DoubleValue CLEARANCE = B.defineInRange("exit_clearance_blocks", 2.0, 0.0, 64.0);
    static final ModConfigSpec.BooleanValue DEBUG = B.define("debug_logging", false);
    static final ModConfigSpec SPEC = B.build();

    record Override(ResourceLocation dimension, FlightRules.Heights heights) {}

    private static Override parseOverride(String text) {
        String[] parts = text.split("[=,]", -1);
        if (parts.length != 3) return null;
        ResourceLocation id = ResourceLocation.tryParse(parts[0].trim());
        if (id == null) return null;
        try {
            return new Override(id, new FlightRules.Heights(
                Double.parseDouble(parts[1].trim()), Double.parseDouble(parts[2].trim())));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    static FlightRules.Heights heights(ResourceLocation dimension) {
        for (String entry : OVERRIDES.get()) {
            Override rule = parseOverride(entry);
            if (rule != null && rule.dimension().equals(dimension)) return rule.heights();
        }
        return new FlightRules.Heights(ENTRY.get(), Math.min(ENTRY.get(), EXIT.get()));
    }

    static int radius(int server) {
        String limit = RADIUS.get();
        return limit.equals("server") ? server : Math.min(server, Integer.parseInt(limit));
    }
}
