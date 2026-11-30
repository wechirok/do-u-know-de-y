package dev.wechirok.douknowdey;

import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public final class FlightMovement {
    private static final ThreadLocal<ServerPlayer> MOVING = new ThreadLocal<>();

    private FlightMovement() {}

    public static void run(ServerPlayer player, Runnable movement) {
        if (!player.serverLevel().getServer().isSameThread() || !PlayerFlight.isActive(player)) {
            movement.run();
            return;
        }
        ServerPlayer previous = MOVING.get();
        MOVING.set(player);
        try {
            movement.run();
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
        ServerPlayer player = MOVING.get();
        if (player != null && level == player.serverLevel()
            && (entity == player || entity instanceof Entity projectile && FlightRocket.pilot(projectile) == player)) return true;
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
