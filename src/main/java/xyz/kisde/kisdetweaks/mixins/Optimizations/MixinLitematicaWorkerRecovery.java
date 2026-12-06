package xyz.kisde.kisdetweaks.mixins.Optimizations;

import com.google.common.collect.ImmutableList;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import java.util.List;
import java.util.concurrent.ExecutionException;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.SchematicBuildRecovery;
import xyz.kisde.kisdetweaks.util.SchematicWorkerLifecycle;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.render.schematic.ChunkRenderWorkerLitematica", remap = false)
public abstract class MixinLitematicaWorkerRecovery {
    @Inject(method = {"processTask", "run"}, at = @At("RETURN"), remap = false, require = 0)
    private void kisdetweaks$releaseWorkerTask(CallbackInfo ci) {
        SchematicWorkerLifecycle.releaseCurrent();
    }

    @Redirect(method = "processTask", at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/litematica/render/schematic/RenderChunkSchematicVbo;rebuildChunk(FFFLfi/dy/masa/litematica/render/schematic/ChunkCompileTaskGeneratorSchematic;)V"),
            remap = false, require = 0)
    private void kisdetweaks$recoverBuild(@Coerce Object chunk, float x, float y, float z, @Coerce Object task) {
        SchematicBuildRecovery.rebuild(chunk, x, y, z, task);
    }

    @Redirect(method = "processTask", at = @At(value = "INVOKE",
            target = "Lcom/google/common/util/concurrent/Futures;allAsList(Ljava/lang/Iterable;)Lcom/google/common/util/concurrent/ListenableFuture;"),
            remap = false, require = 0, allow = 1)
    private ListenableFuture<List<Object>> kisdetweaks$drainUploads(
            Iterable<? extends ListenableFuture<? extends Object>> uploads) {
        if (!SchematicBuildRecovery.enabled()) return Futures.allAsList(uploads);

        // The failure callback returns a shared builder. Wait for sibling uploads before reporting a failure.
        ImmutableList<ListenableFuture<? extends Object>> batch = ImmutableList.copyOf(uploads);
        return Futures.whenAllComplete(batch).call(() -> {
            try {
                return Futures.getDone(Futures.allAsList(batch));
            } catch (ExecutionException e) {
                Throwable failure = e.getCause();
                if (failure instanceof RuntimeException) {
                    throw new SchematicBuildRecovery.DrainedUploadFailure((RuntimeException) failure);
                }
                if (failure instanceof Error) throw (Error) failure;
                if (failure instanceof Exception) throw (Exception) failure;
                throw new IllegalStateException(failure);
            }
        }, MoreExecutors.directExecutor());
    }
}
