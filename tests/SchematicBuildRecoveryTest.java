import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.locks.ReentrantLock;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.world.RenderChunk;
import malilib.render.buffer.VanillaWrappingVertexBuilder;
import malilib.render.buffer.VertexBuilder;
import sun.misc.Unsafe;
import xyz.kisde.kisdetweaks.mixins.Accessors.BufferBuilderAccessor;
import xyz.kisde.kisdetweaks.mixins.Accessors.VertexBuilderAccessor;
import xyz.kisde.kisdetweaks.util.SchematicBuildRecovery;

public class SchematicBuildRecoveryTest {
    public static class TestBuffer extends BufferBuilder implements BufferBuilderAccessor {
        TestBuffer() { super(128); }
        public void kisdetweaks$setDrawing(boolean drawing) {
            try {
                Field field = BufferBuilder.class.getDeclaredField("building");
                field.setAccessible(true);
                field.setBoolean(this, drawing);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
    }

    public static class TestBuilder extends VanillaWrappingVertexBuilder implements VertexBuilderAccessor {
        TestBuilder() { super(new TestBuffer(), 7, DefaultVertexFormat.POSITION); }
        public BufferBuilder kisdetweaks$getBuffer() { return buffer; }
        public void kisdetweaks$setStarted(boolean started) { this.started = started; }
    }

    public static class Cache {
        private final VertexBuilder[] worldRenderers = {new TestBuilder()};
        private final VertexBuilder[] overlayBufferBuilders = {new TestBuilder()};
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

    private static BufferBuilder buffer(VertexBuilder[] builders) {
        return ((VertexBuilderAccessor) builders[0]).kisdetweaks$getBuffer();
    }

    public static void main(String[] args) throws Exception {
        Field singleton = Unsafe.class.getDeclaredField("theUnsafe");
        singleton.setAccessible(true);
        RenderChunk chunk = (RenderChunk) ((Unsafe) singleton.get(null)).allocateInstance(RenderChunk.class);
        Method recover = SchematicBuildRecovery.class.getDeclaredMethod("recover", RenderChunk.class, Object.class, Class.class);
        recover.setAccessible(true);
        Task failed = new Task();
        buffer(failed.cache.worldRenderers).begin(7, DefaultVertexFormat.POSITION);
        buffer(failed.cache.worldRenderers).vertex(1, 2, 3).nextVertex();
        buffer(failed.cache.overlayBufferBuilders).begin(1, DefaultVertexFormat.POSITION);
        recover.invoke(null, chunk, failed, Task.class);
        assert failed.finished && !failed.lock.isLocked();
        assert chunk.isDirtyFromPlayer();
        assert SchematicBuildRecovery.requiresClientRetry(chunk);
        assert buffer(failed.cache.worldRenderers).getVertexCount() == 0;
        buffer(failed.cache.worldRenderers).begin(7, DefaultVertexFormat.POSITION);
        buffer(failed.cache.overlayBufferBuilders).begin(1, DefaultVertexFormat.POSITION);
        chunk.setNotDirty();
        recover.invoke(null, chunk, failed, Task.class);
        assert !chunk.isDirty();
        failed.chunk = chunk;
        class Uploaded {
            final Task val$generator = failed;
        }
        SchematicBuildRecovery.uploadSucceeded(new Uploaded());
        assert !SchematicBuildRecovery.requiresClientRetry(chunk);
    }
}
