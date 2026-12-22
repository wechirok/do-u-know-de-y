package dev.wechirok.douknowdey;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class FlightRules {
    enum Phase { NORMAL, ASTRAL, RETURNING }

    record Heights(double entry, double exit) {
        Heights {
            if (!Double.isFinite(entry) || !Double.isFinite(exit) || exit > entry) {
                throw new IllegalArgumentException("exit_height must be at most entry_height");
            }
        }
    }

    static Phase phase(Phase previous, boolean eligible, double y, Heights limits, boolean clear) {
        return phase(previous, eligible, y, limits, true, clear);
    }

    /** {@code open} only gates entering Astral; a flight already in Astral stays there down to the exit height. */
    static Phase phase(Phase previous, boolean eligible, double y, Heights limits, boolean open, boolean clear) {
        if (eligible && (open && y >= limits.entry() || previous == Phase.ASTRAL && y >= limits.exit())) {
            return Phase.ASTRAL;
        }
        return previous == Phase.NORMAL || clear ? Phase.NORMAL : Phase.RETURNING;
    }

    static AABB returnVolume(AABB body) {
        return body.deflate(1.0e-7);
    }

    static boolean overlapsColumn(AABB body, ChunkPos pos) {
        return body.minX < pos.getMaxBlockX() + 1 && body.maxX > pos.getMinBlockX()
            && body.minZ < pos.getMaxBlockZ() + 1 && body.maxZ > pos.getMinBlockZ();
    }

    static boolean safeToReveal(AABB body, Vec3 velocityPerTick, AABB terrain, double seconds, double clearance) {
        AABB envelope = body.inflate(clearance);
        if (envelope.intersects(terrain)) return false;
        Vec3 travel = velocityPerTick.scale(20 * seconds);
        double start = 0;
        double end = 1;
        for (var axis : net.minecraft.core.Direction.Axis.values()) {
            double speed = travel.get(axis);
            double low = terrain.min(axis) - envelope.max(axis);
            double high = terrain.max(axis) - envelope.min(axis);
            if (speed == 0) {
                if (low > 0 || high < 0) return true;
            } else {
                double a = low / speed;
                double b = high / speed;
                start = Math.max(start, Math.min(a, b));
                end = Math.min(end, Math.max(a, b));
                if (start > end) return true;
            }
        }
        return false;
    }

    static AABB columnBounds(LevelHeightAccessor world, LevelChunk chunk) {
        int top = chunk.getHighestFilledSectionIndex();
        if (top < 0) return null;
        var pos = chunk.getPos();
        return new AABB(pos.getMinBlockX(), world.getMinBuildHeight(), pos.getMinBlockZ(),
            pos.getMaxBlockX() + 1, (world.getSectionYFromSectionIndex(top) + 1) * 16, pos.getMaxBlockZ() + 1);
    }
}
