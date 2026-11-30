package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.physics.impl.rapier.collider.RapierVoxelColliderBakery;
import dev.ryanhcode.sable.physics.impl.rapier.collider.RapierVoxelColliderData;
import dev.ryanhcode.sable.util.LevelAccelerator;
import dev.wechirok.douknowdey.ShipColliders;
import dev.wechirok.douknowdey.ShipFlight;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline", remap = false)
abstract class RapierShipPipelineMixin {
    @Shadow @Final private ServerLevel level;
    @Shadow @Final private LevelAccelerator accelerator;
    @Unique private RapierVoxelColliderBakery douknowdey$shipBakery;

    @WrapOperation(method = "handleChunkSectionAddition", at = @At(value = "INVOKE",
        target = "Ldev/ryanhcode/sable/physics/impl/rapier/collider/RapierVoxelColliderBakery;getPhysicsDataForBlock(Lnet/minecraft/world/level/block/state/BlockState;)Ldev/ryanhcode/sable/physics/impl/rapier/collider/RapierVoxelColliderData;"))
    private RapierVoxelColliderData shipSection(RapierVoxelColliderBakery bakery, BlockState state,
        Operation<RapierVoxelColliderData> original, @Local(argsOnly = true, ordinal = 0) int x,
        @Local(argsOnly = true, ordinal = 2) int z) {
        return ShipFlight.plotChunk(level, x, z) ? douknowdey$bakeShip(state) : original.call(bakery, state);
    }

    @WrapOperation(method = "handleBlockChange", at = @At(value = "INVOKE", ordinal = 0,
        target = "Ldev/ryanhcode/sable/physics/impl/rapier/collider/RapierVoxelColliderBakery;getPhysicsDataForBlock(Lnet/minecraft/world/level/block/state/BlockState;)Ldev/ryanhcode/sable/physics/impl/rapier/collider/RapierVoxelColliderData;"))
    private RapierVoxelColliderData shipNeighbor(RapierVoxelColliderBakery bakery, BlockState state,
        Operation<RapierVoxelColliderData> original, @Local(ordinal = 1) BlockPos pos) {
        return douknowdey$bakeForPosition(bakery, state, original, pos);
    }

    @WrapOperation(method = "handleBlockChange", at = @At(value = "INVOKE", ordinal = 1,
        target = "Ldev/ryanhcode/sable/physics/impl/rapier/collider/RapierVoxelColliderBakery;getPhysicsDataForBlock(Lnet/minecraft/world/level/block/state/BlockState;)Ldev/ryanhcode/sable/physics/impl/rapier/collider/RapierVoxelColliderData;"))
    private RapierVoxelColliderData shipBlock(RapierVoxelColliderBakery bakery, BlockState state,
        Operation<RapierVoxelColliderData> original, @Local BlockPos pos) {
        return douknowdey$bakeForPosition(bakery, state, original, pos);
    }

    @Unique
    private RapierVoxelColliderData douknowdey$bakeForPosition(RapierVoxelColliderBakery bakery, BlockState state,
        Operation<RapierVoxelColliderData> original, BlockPos pos) {
        return ShipFlight.plotChunk(level, SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()))
            ? douknowdey$bakeShip(state) : original.call(bakery, state);
    }

    @Unique
    private RapierVoxelColliderData douknowdey$bakeShip(BlockState state) {
        if (douknowdey$shipBakery == null) douknowdey$shipBakery = new RapierVoxelColliderBakery(accelerator);
        return ShipColliders.bake(level, douknowdey$shipBakery, state);
    }
}
