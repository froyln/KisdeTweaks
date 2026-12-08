package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;
import net.minecraft.client.renderer.chunk.RenderChunk;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.DeferredSchematicRebuilds;
import xyz.kisde.kisdetweaks.util.SchematicBuildRecovery;
import xyz.kisde.kisdetweaks.util.SchematicBuildStats;
import xyz.kisde.kisdetweaks.util.SchematicWorkerLifecycle;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.render.schematic.ChunkRenderDispatcherLitematica", remap = false)
public abstract class MixinLitematicaRenderDispatcher implements SchematicWorkerLifecycle.Dispatcher {
    @Shadow(remap = false) @Final private List<Thread> listWorkerThreads;
    @Shadow(remap = false) @Final private PriorityBlockingQueue<?> queueChunkUpdates;

    @Shadow(remap = false) @Final private Queue<?> queueChunkUploads;
    @Shadow(remap = false) @Final private BlockingQueue<?> queueFreeRenderBuilders;
    @Shadow(remap = false) @Final private int countRenderBuilders;
    @Unique private boolean kisdetweaks$draining;
    @Unique private int kisdetweaks$automaticWorkerLimit;
    @Unique private final SchematicWorkerLifecycle kisdetweaks$lifecycle = new SchematicWorkerLifecycle();

    @Override
    public boolean kisdetweaks$hasWorkers() {
        return !listWorkerThreads.isEmpty();
    }

    @Override
    public boolean kisdetweaks$tryRetire() {
        int desired = kisdetweaks$workerLimit(kisdetweaks$automaticWorkerLimit);
        if (desired <= kisdetweaks$workerStartThreshold(1)) desired = 0;
        kisdetweaks$draining = kisdetweaks$automaticWorkerLimit > 0 && desired != listWorkerThreads.size()
                && kisdetweaks$lifecycle.canDrain(listWorkerThreads);
        if (!kisdetweaks$draining) return false;
        return kisdetweaks$lifecycle.retireIfIdle(listWorkerThreads, () -> {
            synchronized (queueChunkUploads) {
                return queueChunkUpdates.isEmpty() && queueChunkUploads.isEmpty()
                        && queueFreeRenderBuilders.size() == countRenderBuilders;
            }
        });
    }

    @Redirect(method = "getNextChunkUpdate", at = @At(value = "INVOKE",
            target = "Ljava/util/concurrent/PriorityBlockingQueue;take()Ljava/lang/Object;"),
            remap = false, require = 0, allow = 1)
    private Object kisdetweaks$claimWorkerTask(PriorityBlockingQueue<?> queue) throws InterruptedException {
        kisdetweaks$lifecycle.trackWorker();
        Object task = queue.take();
        kisdetweaks$lifecycle.claim();
        return task;
    }

    @Redirect(method = "<init>()V", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(II)I", ordinal = 1),
            remap = false, require = 0, allow = 1)
    private int kisdetweaks$limitWorkers(int minimum, int calculated) {
        kisdetweaks$automaticWorkerLimit = Math.max(minimum, calculated);
        return kisdetweaks$workerLimit(kisdetweaks$automaticWorkerLimit);
    }

    @Unique
    private int kisdetweaks$workerLimit(int automatic) {
        int limit = Configs.Optimizations.buildThreads();
        if (limit == 0) return automatic;
        // Litematica represents its render-thread-only mode with a worker count of one.
        return limit < 0 ? 1 : Math.min(automatic, limit);
    }

    @ModifyConstant(method = "<init>()V", constant = @Constant(intValue = 1), slice = @Slice(
            from = @At(value = "FIELD", target = "Lfi/dy/masa/litematica/render/schematic/ChunkRenderDispatcherLitematica;countRenderBuilders:I", opcode = Opcodes.PUTFIELD),
            to = @At(value = "CONSTANT", args = "stringValue=Creating {} render threads")),
            remap = false, require = 0, allow = 1)
    private int kisdetweaks$workerStartThreshold(int original) {
        int workers = Configs.Optimizations.buildThreads();
        return workers > 0 || workers == 0 && Configs.Optimizations.wantsBackgroundRebuilds() ? 0 : original;
    }

    @Inject(method = "updateChunkLater", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void kisdetweaks$boundRebuildBacklog(@Coerce RenderChunk chunk, CallbackInfoReturnable<Boolean> cir) {
        if (!kisdetweaks$draining && SchematicBuildRecovery.requiresClientRetry(chunk)) {
            cir.setReturnValue(DeferredSchematicRebuilds.buildImmediately(this, chunk));
            return;
        }
        int workers = Configs.Optimizations.buildThreads();
        boolean bounded = workers > 0 || workers == 0
                && (Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_QUEUED_NEAR_REBUILDS)
                || !listWorkerThreads.isEmpty() && Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_SMOOTH_MOVING));
        if (kisdetweaks$draining || bounded && queueChunkUpdates.size() >= Math.max(16, listWorkerThreads.size() * 4)) {
            // The terrain update loop keeps rejected chunks dirty and retries them next frame.
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "updateTransparencyLater", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void kisdetweaks$pauseTransparencyWhileDraining(CallbackInfoReturnable<Boolean> cir) {
        if (kisdetweaks$draining) cir.setReturnValue(false);
    }

    @Inject(method = "getDebugInfo", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void kisdetweaks$showStats(CallbackInfoReturnable<String> cir) {
        if (Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_RENDER_STATS)) {
            cir.setReturnValue(cir.getReturnValue() + " | KisdeTweaks T:" + listWorkerThreads.size()
                    + " Q:" + queueChunkUpdates.size() + SchematicBuildStats.sample(System.nanoTime()));
        }
    }
}
