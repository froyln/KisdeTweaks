import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.locks.ReentrantLock;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import sun.misc.Unsafe;
import xyz.kisde.kisdetweaks.mixins.Accessors.BufferBuilderAccessor;
import xyz.kisde.kisdetweaks.util.SchematicBuildRecovery;

public class SchematicBuildRecoveryTest {
    public static class TestBuffer extends BufferBuilder implements BufferBuilderAccessor {
        TestBuffer() { super(128); }
        public void kisdetweaks$setDrawing(boolean drawing) {
            try {
                Field field = BufferBuilder.class.getDeclaredField("isDrawing");
                field.setAccessible(true);
                field.setBoolean(this, drawing);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
    }

    public static class Cache {
        private final BufferBuilder[] worldRenderers = {new TestBuffer()};
        private final BufferBuilder[] overlayBufferBuilders = {new TestBuffer()};
    }

    public static class Task {
        final Cache cache = new Cache();
        final ReentrantLock lock = new ReentrantLock();
        boolean finished;
        RenderChunk chunk;
        public enum Type { REBUILD_CHUNK }
        public Type getType() { return Type.REBUILD_CHUNK; }
        public RenderChunk getRenderChunk() { return chunk; }
        public Cache getBufferCache() { return cache; }
        public ReentrantLock getLock() { return lock; }
        public boolean isFinished() { return finished; }
        public void finish() {
            assert lock.isHeldByCurrentThread();
            assert !finished;
            finished = true;
        }
    }

    public static void main(String[] args) throws Exception {
        Field singleton = Unsafe.class.getDeclaredField("theUnsafe");
        singleton.setAccessible(true);
        RenderChunk chunk = (RenderChunk) ((Unsafe) singleton.get(null)).allocateInstance(RenderChunk.class);
        Method recover = SchematicBuildRecovery.class.getDeclaredMethod("recover", RenderChunk.class, Object.class, Class.class);
        recover.setAccessible(true);
        Task failed = new Task();
        failed.cache.worldRenderers[0].begin(7, DefaultVertexFormats.POSITION);
        failed.cache.worldRenderers[0].pos(1, 2, 3).endVertex();
        failed.cache.overlayBufferBuilders[0].begin(1, DefaultVertexFormats.POSITION);
        recover.invoke(null, chunk, failed, Task.class);
        assert failed.finished && !failed.lock.isLocked();
        assert chunk.needsImmediateUpdate();
        assert SchematicBuildRecovery.requiresClientRetry(chunk);
        assert failed.cache.worldRenderers[0].getVertexCount() == 0;
        failed.cache.worldRenderers[0].begin(7, DefaultVertexFormats.POSITION);
        failed.cache.overlayBufferBuilders[0].begin(1, DefaultVertexFormats.POSITION);
        chunk.clearNeedsUpdate();
        recover.invoke(null, chunk, failed, Task.class);
        assert !chunk.needsUpdate();
        failed.chunk = chunk;
        class Uploaded {
            final Task val$generator = failed;
        }
        SchematicBuildRecovery.uploadSucceeded(new Uploaded());
        assert !SchematicBuildRecovery.requiresClientRetry(chunk);
    }
}
