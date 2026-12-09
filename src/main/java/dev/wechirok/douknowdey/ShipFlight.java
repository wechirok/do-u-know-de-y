package dev.wechirok.douknowdey;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.holding.SubLevelHoldingChunkMap;
import dev.ryanhcode.sable.sublevel.system.ticket.PhysicsChunkTicketManager;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

public final class ShipFlight {
    private static final Map<ServerSubLevel, ShipFlight> FLIGHTS = new WeakHashMap<>();
    private final Long2ObjectOpenHashMap<LevelChunk> visible = new Long2ObjectOpenHashMap<>();
    private FlightRules.Phase phase = FlightRules.Phase.NORMAL;
    private AABB body;
    private Vec3 speed = Vec3.ZERO;
    private boolean maskAll;

    private ShipFlight() {}

    public static ServerSubLevel shipOf(ServerPlayer player) {
        if (Sable.HELPER.getTrackingOrVehicleSubLevel(player) instanceof ServerSubLevel ship && !ship.isRemoved()) return ship;
        return Sable.HELPER.getContaining(player) instanceof ServerSubLevel ship && !ship.isRemoved() ? ship : null;
    }

    public static ShipFlight of(ServerSubLevel ship) {
        return ship == null ? null : FLIGHTS.get(ship);
    }

    public static ShipFlight of(ServerPlayer player) {
        return of(shipOf(player));
    }

    static boolean isOnShip(ServerPlayer player) {
        return shipOf(player) != null;
    }

    public static boolean plotChunk(ServerLevel level, int x, int z) {
        var container = SubLevelContainer.getContainer(level);
        return container != null && container.inBounds(x, z);
    }

    static void addSimulationArea(ServerLevel level, AstralSimulation.Area area) {
        var container = SubLevelContainer.getContainer(level);
        if (container == null) return;
        for (ServerSubLevel ship : container.getAllSubLevels()) {
            if (!skipsSableTickets(ship) || ship.isRemoved()) continue;
            var center = ship.logicalPose().position();
            area.add(level, center.x(), center.y(), center.z());
        }
    }

    FlightRules.Phase phase() {
        return phase;
    }

    public static boolean skipsSableTickets(ServerSubLevel ship) {
        return of(ship) != null;
    }

    public static boolean astral(ServerSubLevel ship) {
        ShipFlight flight = of(ship);
        return flight != null && flight.phase == FlightRules.Phase.ASTRAL;
    }

    public static boolean astralPlot(ServerLevel level, BlockPos pos) {
        if (FLIGHTS.isEmpty()) return false;
        var container = SubLevelContainer.getContainer(level);
        int x = SectionPos.blockToSectionCoord(pos.getX()), z = SectionPos.blockToSectionCoord(pos.getZ());
        if (container == null || !container.inBounds(x, z)) return false;
        var plot = container.getPlot(x, z);
        return plot != null && plot.getSubLevel() instanceof ServerSubLevel ship && astral(ship);
    }

    public static boolean removedForExternalTickets(ServerSubLevel ship) {
        return ship.isRemoved() || skipsSableTickets(ship);
    }

    public static boolean unloadForExternalTickets(SubLevelHoldingChunkMap storage, ServerSubLevel ship, ChunkPos chunk) {
        storage.moveToUnloaded(ship, chunk);
        return ship.isRemoved();
    }

    public static boolean hasAstralCrew(Collection<ServerSubLevel> group) {
        if (FLIGHTS.isEmpty()) return false;
        for (ServerSubLevel part : group) {
            if (!skipsSableTickets(part)) continue;
            for (ServerPlayer player : part.getLevel().players()) {
                if (!player.isAlive() || player.isSpectator() && !player.isPassenger()) continue;
                var aboard = shipOf(player);
                if (aboard != null && group.contains(aboard)) return true;
            }
            break;
        }
        return false;
    }

    boolean approved(LevelChunk chunk) {
        return !maskAll && visible.get(chunk.getPos().toLong()) == chunk;
    }

    private boolean solid(long chunk) {
        return !maskAll && visible.containsKey(chunk);
    }

    public static boolean suppressContact(ServerLevel level, BlockPos shipBlock, BlockPos worldBlock, Vector3d point) {
        if (worldBlock == null || FLIGHTS.isEmpty()) return false;
        var container = SubLevelContainer.getContainer(level);
        int sx = SectionPos.blockToSectionCoord(shipBlock.getX());
        int sz = SectionPos.blockToSectionCoord(shipBlock.getZ());
        int wx = SectionPos.blockToSectionCoord(worldBlock.getX());
        int wz = SectionPos.blockToSectionCoord(worldBlock.getZ());
        if (container == null || container.inBounds(wx, wz)) return false;
        var plot = container.getPlot(sx, sz);
        if (plot == null || !(plot.getSubLevel() instanceof ServerSubLevel ship)) return false;
        ShipFlight flight = of(ship);
        if (flight == null || flight.solid(ChunkPos.asLong(wx, wz))) return false;
        Vector3d projected = ship.logicalPose().transformPosition(new Vector3d(point));
        double tolerance = 2 + flight.speed.length();
        return Math.abs(projected.x - worldBlock.getX() - 0.5) < tolerance
            && Math.abs(projected.y - worldBlock.getY() - 0.5) < tolerance
            && Math.abs(projected.z - worldBlock.getZ() - 0.5) < tolerance;
    }

    public static void update(ServerLevel level, ServerSubLevelContainer container,
                              PhysicsChunkTicketManager manager, PhysicsPipeline pipeline) {
        var dimension = level.dimension().location();
        var heights = FlightConfig.heights(dimension);
        boolean enabled = FlightConfig.ENABLED.get() && FlightConfig.SHIPS.get()
            && FlightConfig.DIMENSIONS.get().contains(dimension.toString());
        int serverRadius = FlightConfig.radius(level.getServer().getPlayerList().getViewDistance());
        var occupied = new HashMap<ServerSubLevel, Integer>();
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator()) {
                ServerSubLevel ship = shipOf(player);
                if (ship != null) occupied.merge(ship, Math.max(2, player.requestedViewDistance()), Math::min);
            }
        }
        FLIGHTS.keySet().removeIf(ship -> ship.isRemoved());
        for (ServerSubLevel ship : container.getAllSubLevels()) {
            if (ship.isRemoved()) continue;
            ShipFlight flight = of(ship);
            double y = ship.logicalPose().position().y();
            boolean eligible = enabled && (FlightConfig.UNCREWED.get() || occupied.containsKey(ship));
            if (flight == null) {
                if (!eligible || y < heights.entry()) continue;
                flight = new ShipFlight();
                FLIGHTS.put(ship, flight);
            }
            var box = ship.boundingBox();
            flight.body = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
            Vector3d velocity = pipeline.getLinearVelocity(ship, new Vector3d());
            flight.speed = new Vec3(velocity.x * 0.05, velocity.y * 0.05, velocity.z * 0.05);
            var previous = flight.phase;
            boolean leaving = !eligible || y < heights.exit();
            if (leaving) ReturnTerrain.request(level, flight.body, true);
            boolean clear = leaving && ReturnTerrain.clear(level, flight.body, true);
            flight.phase = FlightRules.phase(previous, eligible, y, heights, clear);
            if (previous != flight.phase && FlightConfig.DEBUG.get()) {
                LogUtils.getLogger().info("Ship flight {} for {}", flight.phase, ship.getUniqueId());
            }
            if (flight.phase == FlightRules.Phase.NORMAL) {
                FLIGHTS.remove(ship);
                continue;
            }
            flight.maskAll = flight.phase == FlightRules.Phase.ASTRAL
                && (!FlightConfig.SHOW.get() || FlightConfig.COLLISION.get().equals("phase"));
            flight.observeTerrain(level, Math.min(serverRadius, occupied.getOrDefault(ship, serverRadius)));
            flight.uploadLoadedPhysics(level, manager, pipeline);
        }
    }

    private AABB nearHull() {
        return body.inflate(Math.max(1, FlightConfig.CLEARANCE.get()));
    }

    private void observeTerrain(ServerLevel level, int radius) {
        var chunks = level.getChunkSource();
        var center = body.getCenter();
        int cx = section(center.x), cz = section(center.z);
        visible.long2ObjectEntrySet().removeIf(entry -> {
            var pos = entry.getValue().getPos();
            return Math.max(Math.abs(pos.x - cx), Math.abs(pos.z - cz)) > radius
                || chunks.getChunkNow(pos.x, pos.z) != entry.getValue();
        });
        if (maskAll) {
            visible.clear();
            return;
        }
        int hx0 = Math.min(cx - radius, section(body.minX));
        int hx1 = Math.max(cx + radius, section(body.maxX));
        int hz0 = Math.min(cz - radius, section(body.minZ));
        int hz1 = Math.max(cz + radius, section(body.maxZ));
        for (int x = hx0; x <= hx1; x++) {
            for (int z = hz0; z <= hz1; z++) {
                long key = ChunkPos.asLong(x, z);
                if (visible.containsKey(key) || plotChunk(level, x, z)) continue;
                LevelChunk chunk = chunks.getChunkNow(x, z);
                if (chunk == null) continue;
                if (phase == FlightRules.Phase.RETURNING) {
                    if (!FlightRules.overlapsColumn(FlightRules.returnVolume(body), chunk.getPos())) visible.put(key, chunk);
                    continue;
                }
                AABB terrain = FlightRules.columnBounds(level, chunk);
                if (terrain == null || FlightRules.safeToReveal(body, speed, terrain,
                    FlightConfig.MANEUVER.get(), FlightConfig.CLEARANCE.get())) {
                    visible.put(key, chunk);
                }
            }
        }
    }

    private void uploadLoadedPhysics(ServerLevel level, PhysicsChunkTicketManager manager, PhysicsPipeline pipeline) {
        AABB area = nearHull().expandTowards(speed.scale(2));
        int bottom = Math.max(section(area.minY), level.getMinSection());
        int top = Math.min(section(area.maxY), level.getMaxSection() - 1);
        for (int x = section(area.minX); x <= section(area.maxX); x++) {
            for (int z = section(area.minZ); z <= section(area.maxZ); z++) {
                if (plotChunk(level, x, z) || !PhysicsChunkTicketManager.isChunkLoadedEnough(level, x, z)) continue;
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (int y = bottom; y <= top; y++) {
                    manager.addSectionIfNotTracked(level, chunk.getSection(level.getSectionIndexFromSectionY(y)),
                        SectionPos.of(x, y, z), pipeline);
                }
            }
        }
    }

    private static int section(double value) {
        return SectionPos.posToSectionCoord(value);
    }
}
