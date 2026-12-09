package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.wechirok.douknowdey.AstralSimulation;
import dev.wechirok.douknowdey.ShipFlight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.ServerSubLevel", remap = false)
abstract class ShipPhysicsTickMixin {
    @WrapMethod(method = "prePhysicsTick")
    private void runPhysics(SubLevelPhysicsSystem physics, RigidBodyHandle handle, double dt, Operation<Void> tick) {
        var ship = (ServerSubLevel)(Object)this;
        if (ShipFlight.astral(ship)) AstralSimulation.withoutGeneration(ship.getLevel(), () -> tick.call(physics, handle, dt));
        else tick.call(physics, handle, dt);
    }
}
