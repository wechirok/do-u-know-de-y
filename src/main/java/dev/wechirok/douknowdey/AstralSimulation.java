package dev.wechirok.douknowdey;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = "douknowdey")
public final class AstralSimulation {
    public interface Host {
        void douknowdey$setAstralArea(LongSet columns, LongSet sections);
        boolean douknowdey$isAstralSection(long section);
        EmptyLevelChunk douknowdey$emptyChunk(int x, int z);
    }

    private static final ThreadLocal<ServerLevel> SIMULATING = new ThreadLocal<>();

    private AstralSimulation() {}

    @SubscribeEvent
    public static void update(LevelTickEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Area area = new Area();
        for (ServerPlayer player : level.players()) {
            if (PlayerFlight.isActive(player)) {
                area.add(level, player.getX(), player.getY(), player.getZ());
            }
        }
        if (ModList.get().isLoaded("sable")) ShipFlight.addSimulationArea(level, area);
        ((Host) level).douknowdey$setAstralArea(area.columns, area.sections);
    }

    static final class Area {
        private LongSet columns = LongSets.EMPTY_SET;
        private LongSet sections = LongSets.EMPTY_SET;

        void add(ServerLevel level, double posX, double posY, double posZ) {
            if (columns == LongSets.EMPTY_SET) {
                columns = new LongOpenHashSet();
                sections = new LongOpenHashSet();
            }
            int centerX = SectionPos.posToSectionCoord(posX);
            int centerY = SectionPos.posToSectionCoord(posY);
            int centerZ = SectionPos.posToSectionCoord(posZ);
            boolean sable = ModList.get().isLoaded("sable");
            for (int x = centerX - 1; x <= centerX + 1; x++) {
                for (int z = centerZ - 1; z <= centerZ + 1; z++) {
                    if (sable && ShipFlight.plotChunk(level, x, z)) continue;
                    columns.add(ChunkPos.asLong(x, z));
                    for (int y = centerY - 1; y <= centerY + 1; y++) sections.add(SectionPos.asLong(x, y, z));
                }
            }
        }
    }

    public static boolean canTick(ServerLevel level, Entity entity) {
        return ((Host) level).douknowdey$isAstralSection(SectionPos.asLong(entity.blockPosition()));
    }

    public static void run(ServerLevel level, Entity entity, Runnable action) {
        if (!canTick(level, entity)
            || level.getChunkSource().chunkMap.getDistanceManager().inEntityTickingRange(entity.chunkPosition().toLong())) {
            action.run();
            return;
        }
        withoutGeneration(level, action);
    }

    public static void withoutGeneration(ServerLevel level, Runnable action) {
        ServerLevel previous = SIMULATING.get();
        if (previous == level) {
            action.run();
            return;
        }
        SIMULATING.set(level);
        try {
            action.run();
        } finally {
            if (previous == null) SIMULATING.remove();
            else SIMULATING.set(previous);
        }
    }

    public static ChunkAccess read(Level level, int x, int z, ChunkStatus status, boolean required) {
        if (SIMULATING.get() != level || !(level instanceof ServerLevel serverLevel)) return null;
        if (ModList.get().isLoaded("sable") && ShipFlight.plotChunk(serverLevel, x, z)) return null;
        ChunkAccess real = serverLevel.getChunkSource().getChunkNow(x, z);
        if (real != null || !required) return real;
        return ((Host) serverLevel).douknowdey$emptyChunk(x, z);
    }

    public static boolean blocksWrite(Level level, int blockX, int blockZ) {
        if (SIMULATING.get() != level || !(level instanceof ServerLevel serverLevel)) return false;
        int x = SectionPos.blockToSectionCoord(blockX);
        int z = SectionPos.blockToSectionCoord(blockZ);
        return !(ModList.get().isLoaded("sable") && ShipFlight.plotChunk(serverLevel, x, z))
            && serverLevel.getChunkSource().getChunkNow(x, z) == null;
    }

    public static EmptyLevelChunk emptyChunk(ServerLevel level, int x, int z) {
        return new EmptyLevelChunk(level, new ChunkPos(x, z),
            level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.THE_VOID));
    }
}
