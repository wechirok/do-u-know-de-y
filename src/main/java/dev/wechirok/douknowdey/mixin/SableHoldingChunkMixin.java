package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.wechirok.douknowdey.ShipFlight;
import java.util.Collection;
import java.util.List;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.storage.holding.SubLevelHoldingChunkMap", remap = false)
abstract class SableHoldingChunkMixin {
    @ModifyExpressionValue(method = "processUnload", at = @At(value = "INVOKE",
        target = "Ldev/ryanhcode/sable/api/SubLevelHelper;getLoadingDependencyChain(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;)Ljava/util/Collection;"))
    private Collection<ServerSubLevel> keepCrewInFlight(Collection<ServerSubLevel> group) {
        return ShipFlight.hasAstralCrew(group) ? List.of() : group;
    }

    @Inject(method = "moveToUnloaded", at = @At(value = "INVOKE",
        target = "Ljava/util/Collection;stream()Ljava/util/stream/Stream;"), cancellable = true)
    private void keepConnectedPartsInFlight(ServerSubLevel ship, ChunkPos pos, CallbackInfo ci,
                                            @Local Collection<ServerSubLevel> group) {
        if (ShipFlight.hasAstralCrew(group)) ci.cancel();
    }
}
