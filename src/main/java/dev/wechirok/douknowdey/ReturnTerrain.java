package dev.wechirok.douknowdey;

import java.util.Comparator;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

final class ReturnTerrain {
    private static final TicketType<ChunkPos> DESCENT = TicketType.create(
        "douknowdey_descent", Comparator.comparingLong(ChunkPos::toLong), 20);

    private ReturnTerrain() {}

    static void request(ServerLevel level, AABB body, boolean physics) {
        var source = level.getChunkSource();
        AABB area = body.inflate(1, 0, 1);
        for (int x = section(area.minX); x <= section(area.maxX); x++) {
            for (int z = section(area.minZ); z <= section(area.maxZ); z++) {
                ChunkPos pos = new ChunkPos(x, z);
                source.addRegionTicket(DESCENT, pos, physics ? 2 : 0, pos);
            }
        }
    }

    static boolean clear(ServerLevel level, AABB body, boolean physics) {
        return loaded(level, body, physics) && FlightMovement.withRealTerrain(
            () -> !level.getBlockCollisions(null, FlightRules.returnVolume(body)).iterator().hasNext());
    }

    static boolean loaded(ServerLevel level, AABB body, boolean physics) {
        AABB interior = FlightRules.returnVolume(body);
        for (int x = section(interior.minX); x <= section(interior.maxX); x++) {
            for (int z = section(interior.minZ); z <= section(interior.maxZ); z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null || physics && (chunk.getFullStatus() != FullChunkStatus.ENTITY_TICKING
                    || !level.areEntitiesLoaded(chunk.getPos().toLong()))) return false;
            }
        }
        return true;
    }

    private static int section(double value) {
        return SectionPos.posToSectionCoord(value);
    }
}
