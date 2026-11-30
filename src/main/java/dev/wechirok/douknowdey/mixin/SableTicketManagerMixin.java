package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.ryanhcode.sable.sublevel.system.ticket.PhysicsChunkTicketManager;
import dev.wechirok.douknowdey.ShipFlight;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.system.ticket.PhysicsChunkTicketManager", priority = 900, remap = false)
abstract class SableTicketManagerMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void prepareShipFlight(ServerLevel level, ServerSubLevelContainer container, SubLevelPhysicsSystem system,
                                   PhysicsPipeline pipeline, double dt, CallbackInfo ci) {
        ShipFlight.update(level, container, (PhysicsChunkTicketManager)(Object)this, pipeline);
    }

    @WrapOperation(method = "update", at = @At(value = "INVOKE",
        target = "Ldev/ryanhcode/sable/sublevel/ServerSubLevel;isRemoved()Z"))
    private boolean skipExternalTickets(ServerSubLevel ship, Operation<Boolean> original) {
        return original.call(ship) || ShipFlight.skipsSableTickets(ship);
    }

}
