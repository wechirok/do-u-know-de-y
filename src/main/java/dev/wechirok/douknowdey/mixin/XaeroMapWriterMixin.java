package dev.wechirok.douknowdey.mixin;

import dev.wechirok.douknowdey.AstralMap;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * While in Astral, behave as if Xaero's World Map "Update Chunks" option were off, so the
 * temporary empty chunks the server sends never overwrite map tiles that were already explored.
 * New, never-mapped chunks are still written according to Xaero's own settings.
 */
@Pseudo
@Mixin(targets = "xaero.map.MapWriter", remap = false)
abstract class XaeroMapWriterMixin {
    @ModifyVariable(method = "writeChunk", at = @At("HEAD"), argsOnly = true, index = 8, require = 0)
    private boolean keepExploredTiles(boolean updateChunks) {
        return updateChunks && !AstralMap.active();
    }
}
