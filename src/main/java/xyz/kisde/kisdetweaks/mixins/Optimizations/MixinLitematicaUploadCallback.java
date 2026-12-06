package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.SchematicBuildRecovery;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.render.schematic.ChunkRenderWorkerLitematica$2", remap = false)
public abstract class MixinLitematicaUploadCallback {
    @Inject(method = "onFailure", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lfi/dy/masa/litematica/render/schematic/ChunkRenderWorkerLitematica;access$000(Lfi/dy/masa/litematica/render/schematic/ChunkRenderWorkerLitematica;Lfi/dy/masa/litematica/render/schematic/ChunkCompileTaskGeneratorSchematic;)V"),
            cancellable = true, remap = false, require = 0)
    private void kisdetweaks$retryUpload(Throwable failure, CallbackInfo ci) {
        if (SchematicBuildRecovery.retryDrainedUpload(this, failure)) ci.cancel();
    }

    @Inject(method = "onSuccess(Ljava/util/List;)V", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lfi/dy/masa/litematica/render/schematic/RenderChunkSchematicVbo;setChunkRenderData(Lfi/dy/masa/litematica/render/schematic/CompiledChunkSchematic;)V"),
            remap = false, require = 0)
    private void kisdetweaks$clearUploadRetry(List<Object> results, CallbackInfo ci) {
        SchematicBuildRecovery.uploadSucceeded(this);
        SchematicBuildRecovery.notifyMovingMeshUpload(this);
    }
}
