package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.wechirok.douknowdey.FlightMovement;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @WrapMethod(method = "doTick")
    private void tickInFlight(Operation<Void> original) {
        FlightMovement.run((ServerPlayer)(Object)this, () -> original.call());
    }
}
