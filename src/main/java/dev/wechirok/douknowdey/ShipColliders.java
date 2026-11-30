package dev.wechirok.douknowdey;

import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback.CollisionResult;
import dev.ryanhcode.sable.physics.impl.rapier.collider.RapierVoxelColliderBakery;
import dev.ryanhcode.sable.physics.impl.rapier.collider.RapierVoxelColliderData;
import java.lang.ref.WeakReference;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

public final class ShipColliders {
    private static final ThreadLocal<ServerLevel> BAKING = new ThreadLocal<>();
    private static final CollisionResult PASS_THROUGH = new CollisionResult(new Vector3d(), true);

    private ShipColliders() {}

    public static RapierVoxelColliderData bake(ServerLevel level, RapierVoxelColliderBakery bakery, BlockState state) {
        ServerLevel previous = BAKING.get();
        BAKING.set(level);
        try {
            return bakery.getPhysicsDataForBlock(state);
        } finally {
            if (previous == null) BAKING.remove();
            else BAKING.set(previous);
        }
    }

    public static BlockSubLevelCollisionCallback callback(BlockSubLevelCollisionCallback original) {
        ServerLevel level = BAKING.get();
        if (level == null) return original;
        var world = new WeakReference<>(level);
        return (own, other, point, speed) -> {
            ServerLevel active = world.get();
            if (active != null && ShipFlight.suppressContact(active, own, other, point)) return PASS_THROUGH;
            return original == null ? CollisionResult.NONE : original.sable$onCollision(own, other, point, speed);
        };
    }
}
