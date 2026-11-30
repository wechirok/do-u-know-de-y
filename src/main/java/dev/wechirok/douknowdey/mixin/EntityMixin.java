package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.wechirok.douknowdey.FlightMovement;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
abstract class EntityMixin {
    @WrapOperation(method = "setPosRaw", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;getChunk(II)Lnet/minecraft/world/level/chunk/LevelChunk;"))
    private LevelChunk avoidMovementChunkLoad(Level level, int x, int z, Operation<LevelChunk> original) {
        return FlightMovement.skipPositionLoad(this, level) ? null : original.call(level, x, z);
    }

    @WrapOperation(method = "move", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
    private BlockHitResult clipVisibleTerrain(Level level, ClipContext clip, Operation<BlockHitResult> original) {
        return FlightMovement.masksTerrainFor(this, level) ? FlightMovement.terrainView(level).clip(clip) : original.call(level, clip);
    }
}
