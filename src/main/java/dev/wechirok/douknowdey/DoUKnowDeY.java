package dev.wechirok.douknowdey;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod("douknowdey")
public final class DoUKnowDeY {
    public DoUKnowDeY(ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, FlightConfig.SPEC, "douknowdey-server.toml");
    }
}
