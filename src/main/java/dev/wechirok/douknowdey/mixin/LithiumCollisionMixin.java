package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.wechirok.douknowdey.PlayerFlight;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.lithium.common.entity.movement.ChunkAwareBlockCollisionSweeper", remap = false)
abstract class LithiumCollisionMixin {
    @Shadow @Final private CollisionContext context;

    @WrapOperation(method = "nextSection", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;"))
    private ChunkAccess omitHiddenTerrain(Level level, int x, int z, ChunkStatus status, boolean load,
                                          Operation<ChunkAccess> original) {
        if (context instanceof EntityCollisionContext ctx && ctx.getEntity() instanceof ServerPlayer player
            && PlayerFlight.hides(player, x, z)) return null;
        return original.call(level, x, z, status, load);
    }
}
