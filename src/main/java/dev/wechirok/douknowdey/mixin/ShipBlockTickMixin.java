package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.wechirok.douknowdey.AstralSimulation;
import dev.wechirok.douknowdey.ShipFlight;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity")
abstract class ShipBlockTickMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/block/entity/BlockEntityTicker;tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;)V"))
    private void runMachinery(BlockEntityTicker<?> ticker, Level level, BlockPos pos, BlockState state,
                              BlockEntity entity, Operation<Void> tick) {
        if (level instanceof ServerLevel server && ShipFlight.astralPlot(server, pos)) {
            AstralSimulation.withoutGeneration(server, () -> tick.call(ticker, level, pos, state, entity));
        } else tick.call(ticker, level, pos, state, entity);
    }
}
