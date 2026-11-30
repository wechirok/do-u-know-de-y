package dev.wechirok.douknowdey;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public interface FlightRocket {
    ServerPlayer douknowdey$pilot();

    static ServerPlayer pilot(Entity entity) {
        return entity instanceof FlightRocket rocket ? rocket.douknowdey$pilot() : null;
    }

    static boolean followsPilot(Entity entity) {
        ServerPlayer pilot = pilot(entity);
        return pilot != null && pilot.level() == entity.level() && pilot.isAlive();
    }
}
