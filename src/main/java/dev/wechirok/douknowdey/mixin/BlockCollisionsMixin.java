package dev.wechirok.douknowdey.mixin;

import dev.wechirok.douknowdey.PlayerFlight;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockCollisions.class)
abstract class BlockCollisionsMixin {
    @Shadow @Final private CollisionContext context;

    @Inject(method = "getChunk", at = @At("HEAD"), cancellable = true)
    private void omitHiddenTerrain(int blockX, int blockZ, CallbackInfoReturnable<BlockGetter> result) {
        if (context instanceof EntityCollisionContext ctx && ctx.getEntity() instanceof ServerPlayer player
            && PlayerFlight.hides(player,SectionPos.blockToSectionCoord(blockX),SectionPos.blockToSectionCoord(blockZ))) {
            result.setReturnValue(null);
        }
    }
}
