package dev.wechirok.douknowdey;

import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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

    /**
     * Whether the 5x5x5 cube under the feet holds no world blocks. Reads the world's own chunks, so blocks of
     * Sable structures never count. False while a chunk is still loading, since its blocks aren't known yet.
     */
    static boolean openBelow(ServerLevel level, Vec3 feet) {
        int top = Mth.ceil(feet.y) - 1;
        int bottom = top - 4;
        if (bottom >= level.getMaxBuildHeight() || top < level.getMinBuildHeight()) return true;
        int centerX = Mth.floor(feet.x), centerZ = Mth.floor(feet.z);
        var pos = new BlockPos.MutableBlockPos();
        for (int x = centerX - 2; x <= centerX + 2; x++) {
            for (int z = centerZ - 2; z <= centerZ + 2; z++) {
                var chunk = level.getChunkSource().getChunkNow(
                    SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
                if (chunk == null) return false;
                for (int y = bottom; y <= top; y++) {
                    if (!chunk.getBlockState(pos.set(x, y, z)).isAir()) return false;
                }
            }
        }
        return true;
    }

    private static int section(double value) {
        return SectionPos.posToSectionCoord(value);
    }
}
