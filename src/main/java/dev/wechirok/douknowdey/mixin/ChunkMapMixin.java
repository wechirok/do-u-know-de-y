package dev.wechirok.douknowdey.mixin;

import dev.wechirok.douknowdey.PlayerFlight;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
    @Inject(method = "skipPlayer", at = @At("HEAD"), cancellable = true)
    private void skipAstralTicket(ServerPlayer player, CallbackInfoReturnable<Boolean> result) {
        if (PlayerFlight.skipTickets(player)) result.setReturnValue(true);
    }

    @Inject(method = "dropChunk", at = @At("RETURN"))
    private static void forgetTerrain(ServerPlayer player, ChunkPos pos, CallbackInfo ci) {
        PlayerFlight.forget(player, pos);
    }

    @Inject(method = "isChunkTracked", at = @At("HEAD"), cancellable = true)
    private void hideTerrainUpdates(ServerPlayer player, int x, int z, CallbackInfoReturnable<Boolean> result) {
        if (PlayerFlight.hides(player,x,z)) result.setReturnValue(false);
    }
}
