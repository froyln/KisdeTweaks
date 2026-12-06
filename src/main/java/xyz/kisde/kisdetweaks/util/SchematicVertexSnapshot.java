package xyz.kisde.kisdetweaks.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.client.renderer.vertex.VertexFormat;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GLContext;
import xyz.kisde.kisdetweaks.mixins.Accessors.VertexBufferAccessor;

/** Owns independent copies of schematic VBOs. Use and close it on the render thread. */
public final class SchematicVertexSnapshot implements AutoCloseable {
    private final List<VertexBuffer> buffers;

    private SchematicVertexSnapshot(List<VertexBuffer> buffers) {
        this.buffers = Collections.unmodifiableList(buffers);
    }

    public static SchematicVertexSnapshot capture(List<VertexBuffer> sources, long byteBudget) {
        if (sources.isEmpty() || !GLContext.getCapabilities().OpenGL31) return null;
        long remaining = byteBudget;
        for (VertexBuffer source : sources) {
            if (!(source instanceof VertexBufferAccessor)) return null;
            VertexBufferAccessor access = (VertexBufferAccessor) source;
            long bytes = byteSize(access.kisdetweaks$getVertexCount(), access.kisdetweaks$getVertexFormat().getSize());
            if (bytes == 0 || bytes > remaining || access.kisdetweaks$getBufferId() <= 0) return null;
            remaining -= bytes;
        }

        List<VertexBuffer> copies = new ArrayList<>(sources.size());
        int previousRead = GL11.glGetInteger(GL31.GL_COPY_READ_BUFFER);
        int previousWrite = GL11.glGetInteger(GL31.GL_COPY_WRITE_BUFFER);
        boolean complete = false;
        try {
            for (VertexBuffer source : sources) {
                VertexBufferAccessor access = (VertexBufferAccessor) source;
                VertexFormat format = access.kisdetweaks$getVertexFormat();
                int count = access.kisdetweaks$getVertexCount();
                long bytes = byteSize(count, format.getSize());
                GL15.glBindBuffer(GL31.GL_COPY_READ_BUFFER, access.kisdetweaks$getBufferId());
                if (GL15.glGetBufferParameteri(GL31.GL_COPY_READ_BUFFER, GL15.GL_BUFFER_SIZE) < bytes) return null;

                VertexBuffer copy = new VertexBuffer(format);
                copies.add(copy);
                VertexBufferAccessor copyAccess = (VertexBufferAccessor) copy;
                if (copyAccess.kisdetweaks$getBufferId() <= 0) return null;
                GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, copyAccess.kisdetweaks$getBufferId());
                GL15.glBufferData(GL31.GL_COPY_WRITE_BUFFER, bytes, GL15.GL_STATIC_DRAW);
                if (GL15.glGetBufferParameteri(GL31.GL_COPY_WRITE_BUFFER, GL15.GL_BUFFER_SIZE) < bytes) return null;
                GL31.glCopyBufferSubData(GL31.GL_COPY_READ_BUFFER, GL31.GL_COPY_WRITE_BUFFER, 0L, 0L, bytes);
                copyAccess.kisdetweaks$setVertexCount(count);
            }
            SchematicVertexSnapshot snapshot = new SchematicVertexSnapshot(copies);
            complete = true;
            return snapshot;
        } finally {
            GL15.glBindBuffer(GL31.GL_COPY_READ_BUFFER, previousRead);
            GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, previousWrite);
            if (!complete) copies.forEach(VertexBuffer::deleteGlBuffers);
        }
    }

    static long byteSize(int vertexCount, int stride) {
        return vertexCount > 0 && stride > 0 ? (long) vertexCount * stride : 0L;
    }

    public List<VertexBuffer> buffers() {
        return buffers;
    }

    @Override
    public void close() {
        buffers.forEach(VertexBuffer::deleteGlBuffers);
    }
}
