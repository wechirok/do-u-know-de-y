package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import dev.ryanhcode.sable.physics.impl.rapier.collider.RapierVoxelColliderData;
import dev.wechirok.douknowdey.ShipColliders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.collider.RapierVoxelColliderBakery", remap = false)
abstract class RapierShipBakeryMixin {
    @WrapOperation(method = "buildPhysicsDataForBlock", at = @At(value = "INVOKE",
        target = "Ldev/ryanhcode/sable/physics/impl/rapier/Rapier3D;createVoxelColliderEntry(DDDZLdev/ryanhcode/sable/api/physics/callback/BlockSubLevelCollisionCallback;)Ldev/ryanhcode/sable/physics/impl/rapier/collider/RapierVoxelColliderData;"))
    private RapierVoxelColliderData shipCallback(double friction, double volume, double restitution, boolean liquid,
        BlockSubLevelCollisionCallback callback, Operation<RapierVoxelColliderData> original) {
        return original.call(friction, volume, restitution, liquid, ShipColliders.callback(callback));
    }
}
