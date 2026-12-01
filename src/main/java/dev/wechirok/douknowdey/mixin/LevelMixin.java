package dev.wechirok.douknowdey.mixin;

import dev.wechirok.douknowdey.AstralSimulation;
import dev.wechirok.douknowdey.FlightMovement;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class LevelMixin {
    @Inject(method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;",
        at = @At("HEAD"), cancellable = true)
    private void readAstralChunk(int x, int z, ChunkStatus status, boolean required,
                                 CallbackInfoReturnable<ChunkAccess> result) {
        ChunkAccess chunk = AstralSimulation.read((Level)(Object)this, x, z, status, required);
        if (chunk != null) result.setReturnValue(chunk);
    }

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
        at = @At("HEAD"), cancellable = true)
    private void rejectWritesToAir(BlockPos pos, BlockState state, int flags, int recursion,
                                   CallbackInfoReturnable<Boolean> result) {
        if (AstralSimulation.blocksWrite((Level)(Object)this, pos.getX(), pos.getZ())) result.setReturnValue(false);
    }

    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
    private void maskHiddenBlock(BlockPos pos, CallbackInfoReturnable<BlockState> result) {
        if (FlightMovement.hidesBlock((Level)(Object)this, pos.getX(), pos.getZ())) {
            result.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }

    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
    private void maskHiddenFluid(BlockPos pos, CallbackInfoReturnable<FluidState> result) {
        if (FlightMovement.hidesBlock((Level)(Object)this, pos.getX(), pos.getZ())) {
            result.setReturnValue(Fluids.EMPTY.defaultFluidState());
        }
    }
}
