package dev.wechirok.douknowdey;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.BitSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "douknowdey")
public final class PlayerFlight {
    private static final Map<ServerPlayer, PlayerFlight> ACTIVE = new WeakHashMap<>();
    private static final BitSet NO_LIGHT = new BitSet();
    private final ServerLevel level;
    private final LongOpenHashSet withheld = new LongOpenHashSet();
    private final LongOpenHashSet placeholders = new LongOpenHashSet();
    private final LongOpenHashSet revealed = new LongOpenHashSet();
    private FlightRules.Phase phase = FlightRules.Phase.NORMAL;
    private ShipFlight ship;
    private Vec3 previous;
    private Vec3 speed = Vec3.ZERO;

    private PlayerFlight(ServerPlayer player) {
        level = player.serverLevel();
        previous = player.position();
        player.getChunkTrackingView().forEach(pos -> {
            long key = pos.toLong();
            if (!player.connection.chunkSender.isPending(key)
                && level.getChunkSource().chunkMap.getChunkToSend(key) != null) {
                revealed.add(key);
            }
        });
    }

    private static PlayerFlight current(ServerPlayer player) {
        PlayerFlight flight = ACTIVE.get(player);
        return flight != null && flight.level == player.serverLevel() ? flight : null;
    }

    public static boolean skipTickets(ServerPlayer player) {
        PlayerFlight flight = current(player);
        return flight != null && flight.phase == FlightRules.Phase.ASTRAL
            || ModList.get().isLoaded("sable") && shipSuppressesTickets(player);
    }

    private static boolean shipSuppressesTickets(ServerPlayer player) {
        ShipFlight flight = ShipFlight.of(player);
        return flight != null && flight.phase() == FlightRules.Phase.ASTRAL;
    }

    public static boolean skipCarriedMovementLoad(ServerPlayer player) {
        if (!ModList.get().isLoaded("sable")) return false;
        ShipFlight flight = ShipFlight.of(player);
        return flight != null && flight.phase() != FlightRules.Phase.NORMAL;
    }

    public static boolean isActive(ServerPlayer player) {
        PlayerFlight flight = current(player);
        return flight != null && flight.phase != FlightRules.Phase.NORMAL;
    }

    public static boolean seesSimulation(ServerPlayer player, Entity entity, int x, int z) {
        PlayerFlight flight = current(player);
        long chunk = ChunkPos.asLong(x, z);
        return flight != null && flight.placeholders.contains(chunk)
            && AstralSimulation.canTick(flight.level, entity)
            && flight.level.getChunkSource().getChunkNow(x, z) == null;
    }

    public static boolean hides(ServerPlayer player, int x, int z) {
        PlayerFlight flight = current(player);
        return flight != null && flight.phase != FlightRules.Phase.NORMAL
            && !isPlot(player.serverLevel(), x, z)
            && !flight.revealed.contains(ChunkPos.asLong(x, z));
    }

    public static boolean hold(ServerPlayer player, LevelChunk chunk) {
        PlayerFlight flight = current(player);
        if (flight == null) return false;
        ChunkPos pos = chunk.getPos();
        if (isPlot(player.serverLevel(), pos.x, pos.z)) return false;
        long key = pos.toLong();
        if (flight.revealed.contains(key)) return false;
        if (flight.mayReveal(player, chunk)) {
            flight.withheld.remove(key);
            flight.placeholders.remove(key);
            flight.revealed.add(key);
            return false;
        }
        flight.withheld.add(key);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void forget(ChunkWatchEvent.UnWatch event) {
        ServerPlayer player = event.getPlayer();
        PlayerFlight flight = current(player);
        if (flight == null || flight.level != event.getLevel()) return;
        ChunkPos pos = event.getPos();
        long key = pos.toLong();
        flight.revealed.remove(key);
        flight.withheld.remove(key);
        if (flight.placeholders.remove(key)) {
            player.connection.send(new ClientboundForgetLevelChunkPacket(pos));
        }
    }

    private boolean mayReveal(ServerPlayer player, LevelChunk chunk) {
        if (ship != null) return ship.approved(chunk);
        ChunkPos pos = chunk.getPos();
        AABB body = player.getBoundingBox();
        if (phase == FlightRules.Phase.RETURNING) {
            return player.isSpectator() || !FlightRules.overlapsColumn(FlightRules.returnVolume(body), pos)
                || ReturnTerrain.clear(level, body, false);
        }
        if (!FlightConfig.SHOW.get() || FlightConfig.COLLISION.get().equals("phase")) return false;
        if (player.chunkPosition().getChessboardDistance(pos) >
            FlightConfig.radius(level.getServer().getPlayerList().getViewDistance())) return false;
        if (player.isSpectator()) return true;
        AABB terrain = FlightRules.columnBounds(level, chunk);
        if (terrain == null) return true;
        return FlightRules.safeToReveal(body, speed, terrain, FlightConfig.MANEUVER.get(), FlightConfig.CLEARANCE.get());
    }

    private static boolean isPlot(ServerLevel level, int x, int z) {
        return ModList.get().isLoaded("sable") && ShipFlight.plotChunk(level, x, z);
    }

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator()) update(player);
    }

    public static void update(ServerPlayer player) {
        PlayerFlight flight = current(player);
        ServerLevel level = player.serverLevel();
        var dimension = level.dimension().location();
        boolean sable = ModList.get().isLoaded("sable");
        boolean spectator = player.isSpectator();
        boolean onShip = sable && !spectator && ShipFlight.isOnShip(player);
        ShipFlight ship = onShip && player.isAlive() ? ShipFlight.of(player) : null;
        boolean eligible = FlightConfig.ENABLED.get() && FlightConfig.PLAYERS.get()
            && FlightConfig.DIMENSIONS.get().contains(dimension.toString())
            && !player.isPassenger() && !onShip && player.isAlive();
        var heights = FlightConfig.heights(dimension);
        if (flight == null) {
            ACTIVE.remove(player);
            if (ship == null && (!eligible || player.getY() < heights.entry())) return;
            flight = new PlayerFlight(player);
            ACTIVE.put(player, flight);
        }
        var previousPhase = flight.phase;
        flight.ship = ship;
        boolean leaving = !eligible || player.getY() < heights.exit();
        boolean clear = false;
        if (ship == null && leaving && previousPhase != FlightRules.Phase.NORMAL) {
            AABB body = player.getBoundingBox();
            if (spectator) {
                clear = !level.getGameRules().getBoolean(GameRules.RULE_SPECTATORSGENERATECHUNKS)
                    || ReturnTerrain.loaded(level, body, false);
            } else {
                ReturnTerrain.request(level, body, false);
                clear = ReturnTerrain.clear(level, body, false);
            }
        }
        flight.phase = ship == null ? FlightRules.phase(previousPhase, eligible, player.getY(), heights, clear) : ship.phase();
        flight.speed = player.position().subtract(flight.previous);
        flight.previous = player.position();
        if (previousPhase != flight.phase) {
            if (FlightConfig.DEBUG.get()) LogUtils.getLogger().info("Flight {} for {}", flight.phase, player.getUUID());
            level.getChunkSource().move(player);
        }
        if (flight.phase == FlightRules.Phase.NORMAL) {
            flight.restore(player);
            ACTIVE.remove(player);
        } else {
            flight.refresh(player);
        }
    }

    private void refresh(ServerPlayer player) {
        ChunkPos center = player.chunkPosition();
        var chunks = level.getChunkSource().chunkMap;
        var tracking = player.getChunkTrackingView();
        boolean maskAll = phase == FlightRules.Phase.ASTRAL
            && (!FlightConfig.SHOW.get() || FlightConfig.COLLISION.get().equals("phase"));
        var visible = revealed.iterator();
        while (visible.hasNext()) {
            long key = visible.nextLong();
            ChunkPos pos = new ChunkPos(key);
            LevelChunk actual = chunks.getChunkToSend(key);
            if (!tracking.contains(pos) || actual == null || maskAll || ship != null && !ship.approved(actual)) {
                visible.remove();
                if (actual != null && tracking.contains(pos) && !isPlot(level, pos.x, pos.z)) withheld.add(key);
                player.connection.send(new ClientboundForgetLevelChunkPacket(pos));
            }
        }
        for (int x=center.x-1; x<=center.x+1; x++) {
            for (int z=center.z-1; z<=center.z+1; z++) {
                long key = ChunkPos.asLong(x,z);
                if (!tracking.contains(x, z) || revealed.contains(key) || placeholders.contains(key)
                    || isPlot(level, x, z)) continue;
                LevelChunk air = new LevelChunk(level, new ChunkPos(x, z));
                player.connection.send(new ClientboundLevelChunkWithLightPacket(air, level.getLightEngine(), NO_LIGHT, NO_LIGHT));
                placeholders.add(key);
                withheld.add(key);
            }
        }
        var pending = withheld.iterator();
        while (pending.hasNext()) {
            long key = pending.nextLong();
            LevelChunk chunk = chunks.getChunkToSend(key);
            if (chunk != null && mayReveal(player, chunk)) {
                pending.remove();
                player.connection.chunkSender.markChunkPendingToSend(chunk);
            }
        }
    }

    private void restore(ServerPlayer player) {
        withheld.addAll(placeholders);
        withheld.forEach((long key) -> {
            ChunkPos pos = new ChunkPos(key);
            if (!player.getChunkTrackingView().contains(pos)) return;
            LevelChunk chunk = level.getChunkSource().chunkMap.getChunkToSend(key);
            if (chunk != null) player.connection.chunkSender.markChunkPendingToSend(chunk);
            else if (placeholders.contains(key)) player.connection.send(new ClientboundForgetLevelChunkPacket(pos));
        });
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ACTIVE.remove(player);
    }
}
