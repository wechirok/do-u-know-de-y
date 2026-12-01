package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.wechirok.douknowdey.FlightMovement;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class PlayerMovementMixin {
    @Shadow public ServerPlayer player;

    @WrapMethod(method = "handleMovePlayer")
    private void moveInFlight(ServerboundMovePlayerPacket packet, Operation<Void> original) {
        FlightMovement.run(player, () -> original.call(packet));
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;doTick()V"))
    private void tickInFlight(ServerPlayer player, Operation<Void> original) {
        FlightMovement.run(player, () -> original.call(player));
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;absMoveTo(DDDFF)V"))
    private void restoreTickPosition(ServerPlayer player, double x, double y, double z, float yaw, float pitch,
                                      Operation<Void> original) {
        FlightMovement.run(player, () -> original.call(player, x, y, z, yaw, pitch));
    }
}
