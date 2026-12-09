package dev.wechirok.douknowdey;

import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public final class FlightMovement {
    private static final ThreadLocal<ServerPlayer> MOVING = new ThreadLocal<>();
    private static final float SPECTATOR_DISTANCE_SQUARED = 32 * 32;

    private FlightMovement() {}

    public static float spectatorMovementLimit(ServerPlayer player, float vanilla) {
        return isFreeSpectator(player) ? Math.max(vanilla, SPECTATOR_DISTANCE_SQUARED) : vanilla;
    }

    private static boolean isFreeSpectator(ServerPlayer player) {
        return player.isSpectator() && player.getCamera() == player
            && FlightConfig.ENABLED.get() && FlightConfig.PLAYERS.get()
            && FlightConfig.DIMENSIONS.get().contains(player.serverLevel().dimension().location().toString());
    }

    public static void run(ServerPlayer player, Runnable movement) {
        if (!player.serverLevel().getServer().isSameThread()
            || !PlayerFlight.isActive(player) && !isFreeSpectator(player)) {
            movement.run();
            return;
        }
        ServerPlayer previous = MOVING.get();
        MOVING.set(player);
        try {
            if (PlayerFlight.skipTickets(player)) AstralSimulation.withoutGeneration(player.serverLevel(), movement);
            else movement.run();
        } finally {
            if (previous == null) MOVING.remove();
            else MOVING.set(previous);
        }
    }

    public static boolean hidesBlock(Level level, int x, int z) {
        ServerPlayer player = MOVING.get();
        return player != null && level == player.serverLevel()
            && PlayerFlight.hides(player, SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
    }

    public static boolean skipPositionLoad(Object entity, Level level) {
        if (masksTerrainFor(entity, level)) return true;
        return entity instanceof ServerPlayer carried && level == carried.serverLevel()
            && carried.serverLevel().getServer().isSameThread() && PlayerFlight.skipCarriedMovementLoad(carried);
    }

    public static boolean masksTerrainFor(Object entity, Level level) {
        ServerPlayer player = MOVING.get();
        return player != null && entity == player && level == player.serverLevel();
    }

    public static BlockGetter terrainView(Level level) {
        return new TerrainView(level);
    }

    private record TerrainView(Level level) implements BlockGetter {
        @Override public BlockEntity getBlockEntity(BlockPos pos) {
            return hidesBlock(level, pos.getX(), pos.getZ()) ? null : level.getBlockEntity(pos);
        }

        @Override public BlockState getBlockState(BlockPos pos) {
            return level.getBlockState(pos);
        }

        @Override public FluidState getFluidState(BlockPos pos) {
            return level.getFluidState(pos);
        }

        @Override public int getHeight() {
            return level.getHeight();
        }

        @Override public int getMinBuildHeight() {
            return level.getMinBuildHeight();
        }
    }

    static boolean withRealTerrain(BooleanSupplier check) {
        ServerPlayer player = MOVING.get();
        if (player == null) return check.getAsBoolean();
        MOVING.remove();
        try {
            return check.getAsBoolean();
        } finally {
            MOVING.set(player);
        }
    }
}
