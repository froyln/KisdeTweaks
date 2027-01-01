package xyz.kisde.kisdetweaks.util;

import java.lang.reflect.Field;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.Lock;
import malilib.overlay.message.MessageDispatcher;
import malilib.render.buffer.VertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.world.RenderChunk;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.mixins.Accessors.BufferBuilderAccessor;
import xyz.kisde.kisdetweaks.mixins.Accessors.VertexBuilderAccessor;

public final class SchematicBuildRecovery {
    private static final AtomicBoolean WARNED = new AtomicBoolean();
    private static final AtomicBoolean UPLOAD_WARNED = new AtomicBoolean();
    private static final Set<RenderChunk> CLIENT_RETRIES = Collections.synchronizedSet(
            Collections.newSetFromMap(new WeakHashMap<RenderChunk, Boolean>()));
    private static final Set<RenderChunk> UPLOAD_RETRIES = Collections.synchronizedSet(
            Collections.newSetFromMap(new WeakHashMap<RenderChunk, Boolean>()));
    private static final ClassValue<MethodHandle> REBUILD = new ClassValue<MethodHandle>() {
        @Override
        protected MethodHandle computeValue(Class<?> taskType) {
            try {
                Class<?> chunk = taskType.getMethod("getRenderChunk").getReturnType();
                return MethodHandles.publicLookup().findVirtual(chunk, "rebuildChunk",
                        MethodType.methodType(void.class, float.class, float.class, float.class, taskType))
                        .asType(MethodType.methodType(void.class, Object.class, float.class, float.class,
                                float.class, Object.class));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Unavailable Litematica rebuild method", e);
            }
        }
    };

    private SchematicBuildRecovery() {}

    public static boolean enabled() {
        return Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_QUEUED_NEAR_REBUILDS)
                || Configs.Optimizations.buildThreads() > 0 || SchematicMotionPreview.enabled();
    }

    public static void rebuild(Object chunk, float x, float y, float z, Object task) {
        Class<?> taskType = task.getClass();
        MethodHandle rebuild = REBUILD.get(taskType);
        try {
            rebuild.invokeExact(chunk, x, y, z, task);
        } catch (RuntimeException failure) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.isOnSameThread() || !enabled()) throw failure;

            try {
                recover((RenderChunk) chunk, task, taskType);
            } catch (ReflectiveOperationException | RuntimeException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
                throw failure;
            }
            if (WARNED.compareAndSet(false, true)) {
                LiteModKisdeTweaks.LOGGER.warn("A background schematic build failed. Retrying on the client thread.", failure);
                mc.execute(() -> MessageDispatcher.error("kisdetweaks.message.litematica_rebuild_retry"));
            }
        } catch (Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException("Unexpected exception from Litematica rebuild method", e);
        }
    }

    private static void recover(RenderChunk chunk, Object task, Class<?> taskType) throws ReflectiveOperationException {
        Object cache = taskType.getMethod("getBufferCache").invoke(task);
        resetBuffers(cache, "worldRenderers");
        resetBuffers(cache, "overlayBufferBuilders");

        markForRetry(chunk, task, taskType);
        // The worker releases the reset cache when it observes the task is finished.
    }

    private static boolean markForRetry(RenderChunk chunk, Object task, Class<?> taskType)
            throws ReflectiveOperationException {
        Lock lock = (Lock) taskType.getMethod("getLock").invoke(task);
        lock.lock();
        try {
            if ((Boolean) taskType.getMethod("isFinished").invoke(task)) return false;
            taskType.getMethod("finish").invoke(task);
            CLIENT_RETRIES.add(chunk);
            chunk.setDirty(true);
            return true;
        } finally {
            lock.unlock();
        }
    }

    public static boolean retryDrainedUpload(Object callback, Throwable failure) {
        if (!(failure instanceof DrainedUploadFailure)) return false;
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isOnSameThread()) return false;

        try {
            Object task = uploadTask(callback);
            RenderChunk chunk = uploadChunk(task);
            if (!UPLOAD_RETRIES.add(chunk)) return false;
            try {
                if (!markForRetry(chunk, task, task.getClass())) {
                    UPLOAD_RETRIES.remove(chunk);
                    return true;
                }
            } catch (ReflectiveOperationException | RuntimeException cleanupFailure) {
                UPLOAD_RETRIES.remove(chunk);
                throw cleanupFailure;
            }
            if (UPLOAD_WARNED.compareAndSet(false, true)) {
                LiteModKisdeTweaks.LOGGER.warn("A schematic upload failed. Retrying once on the client thread.", failure);
                MessageDispatcher.error("kisdetweaks.message.litematica_upload_retry");
            }
            return true;
        } catch (ReflectiveOperationException | RuntimeException cleanupFailure) {
            failure.addSuppressed(cleanupFailure);
            return false;
        }
    }

    public static boolean requiresClientRetry(RenderChunk chunk) {
        return CLIENT_RETRIES.contains(chunk);
    }

    public static void uploadSucceeded(Object callback) {
        if (UPLOAD_RETRIES.isEmpty() && CLIENT_RETRIES.isEmpty()) return;
        try {
            Object task = uploadTask(callback);
            Enum<?> type = (Enum<?>) task.getClass().getMethod("getType").invoke(task);
            if ("REBUILD_CHUNK".equals(type.name())) {
                RenderChunk chunk = uploadChunk(task);
                UPLOAD_RETRIES.remove(chunk);
                CLIENT_RETRIES.remove(chunk);
            }
        } catch (ReflectiveOperationException e) {
            LiteModKisdeTweaks.LOGGER.debug("Could not clear schematic upload retry marker", e);
        }
    }

    public static void notifyMovingMeshUpload(Object callback) {
        if (SchematicMotionPreview.move() == null) return;
        try {
            Object task = uploadTask(callback);
            SchematicMotionPreview.uploaded(uploadChunk(task), task);
        } catch (ReflectiveOperationException e) {
            LiteModKisdeTweaks.LOGGER.debug("Could not track schematic preview upload", e);
        }
    }

    private static Object uploadTask(Object callback) throws ReflectiveOperationException {
        Field task = callback.getClass().getDeclaredField("val$generator");
        task.setAccessible(true);
        return task.get(callback);
    }

    private static RenderChunk uploadChunk(Object task) throws ReflectiveOperationException {
        return (RenderChunk) task.getClass().getMethod("getRenderChunk").invoke(task);
    }

    public static final class DrainedUploadFailure extends RuntimeException {
        public DrainedUploadFailure(RuntimeException cause) {
            super(cause);
        }
    }

    private static void resetBuffers(Object cache, String name) throws ReflectiveOperationException {
        Field field = cache.getClass().getDeclaredField(name);
        field.setAccessible(true);
        for (VertexBuilder builder : (VertexBuilder[]) field.get(cache)) {
            VertexBuilderAccessor wrapper = (VertexBuilderAccessor) builder;
            wrapper.kisdetweaks$setStarted(false);
            BufferBuilder buffer = wrapper.kisdetweaks$getBuffer();
            ((BufferBuilderAccessor) buffer).kisdetweaks$setDrawing(false);
            buffer.clear();
            buffer.offset(0.0, 0.0, 0.0);
        }
    }
}
