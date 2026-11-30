package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.wechirok.douknowdey.FlightRocket;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
abstract class ServerEntityTickMixin {
    @WrapOperation(method = "lambda$tick$2", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/DistanceManager;inEntityTickingRange(J)Z"))
    private boolean tickPilotRocket(DistanceManager manager, long chunk, Operation<Boolean> original,
                                    @Local(argsOnly = true) Entity entity) {
        return original.call(manager, chunk) || FlightRocket.pilot(entity) != null;
    }
}
