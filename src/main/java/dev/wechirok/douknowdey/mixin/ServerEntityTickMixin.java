package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.wechirok.douknowdey.AstralSimulation;
import dev.wechirok.douknowdey.PlayerFlight;
import net.minecraft.server.level.ServerPlayer;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.entity.ChunkStatusUpdateListener;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerLevel.class)
abstract class ServerEntityTickMixin implements AstralSimulation.Host {
    @Shadow @Final private PersistentEntitySectionManager<Entity> entityManager;
    @Unique private final Long2ObjectOpenHashMap<EmptyLevelChunk> douknowdey$air = new Long2ObjectOpenHashMap<>();
    @Unique private final Long2ObjectOpenHashMap<FullChunkStatus> douknowdey$realStatus = new Long2ObjectOpenHashMap<>();
    @Unique private LongSet douknowdey$columns = LongSets.EMPTY_SET;
    @Unique private LongSet douknowdey$sections = LongSets.EMPTY_SET;

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerChunkCache;<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Ljava/util/concurrent/Executor;Lnet/minecraft/world/level/chunk/ChunkGenerator;IIZLnet/minecraft/server/level/progress/ChunkProgressListener;Lnet/minecraft/world/level/entity/ChunkStatusUpdateListener;Ljava/util/function/Supplier;)V"),
        index = 10)
    private ChunkStatusUpdateListener watchTerrainStatus(ChunkStatusUpdateListener listener) {
        return (chunk, status) -> {
            long key = chunk.toLong();
            if (status == FullChunkStatus.INACCESSIBLE) douknowdey$realStatus.remove(key);
            else douknowdey$realStatus.put(key, status);
            if (!douknowdey$columns.contains(key)) listener.onChunkStatusChange(chunk, status);
        };
    }

    @Override
    public void douknowdey$setAstralArea(LongSet columns, LongSet sections) {
        LongSet previous = douknowdey$columns;
        douknowdey$columns = columns;
        douknowdey$sections = sections;
        if (previous.isEmpty() && columns.isEmpty()) return;
        previous.forEach((long key) -> {
            if (!columns.contains(key)) {
                entityManager.updateChunkStatus(new ChunkPos(key),
                    douknowdey$realStatus.getOrDefault(key, FullChunkStatus.INACCESSIBLE));
            }
        });
        columns.forEach((long key) -> {
            if (!previous.contains(key)) {
                entityManager.updateChunkStatus(new ChunkPos(key), FullChunkStatus.ENTITY_TICKING);
            }
        });
        douknowdey$air.keySet().removeIf(key -> !columns.contains(key));
    }

    @Override
    public boolean douknowdey$isAstralSection(long section) {
        return douknowdey$sections.contains(section);
    }

    @Override
    public EmptyLevelChunk douknowdey$emptyChunk(int x, int z) {
        ServerLevel level = (ServerLevel)(Object)this;
        long key = ChunkPos.asLong(x, z);
        if (!douknowdey$columns.contains(key)) return AstralSimulation.emptyChunk(level, x, z);
        return douknowdey$air.computeIfAbsent(key, ignored -> AstralSimulation.emptyChunk(level, x, z));
    }

    @WrapOperation(method = "lambda$tick$2", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/DistanceManager;inEntityTickingRange(J)Z"))
    private boolean tickAstralColumn(DistanceManager manager, long chunk, Operation<Boolean> original,
                                    @Local(argsOnly = true) Entity entity) {
        return original.call(manager, chunk) || AstralSimulation.canTick((ServerLevel)(Object)this, entity);
    }

    @WrapMethod(method = "tickNonPassenger")
    private void tickWithoutGenerating(Entity entity, Operation<Void> original) {
        AstralSimulation.run((ServerLevel)(Object)this, entity, () -> original.call(entity));
    }

    @WrapMethod(method = "tickPassenger")
    private void tickCrew(Entity vehicle, Entity passenger, Operation<Void> tick) {
        if (passenger instanceof ServerPlayer player && PlayerFlight.skipTickets(player))
            AstralSimulation.withoutGeneration(player.serverLevel(), () -> tick.call(vehicle, passenger));
        else tick.call(vehicle, passenger);
    }
}
