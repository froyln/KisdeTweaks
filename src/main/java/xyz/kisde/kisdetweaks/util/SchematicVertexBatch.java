package xyz.kisde.kisdetweaks.util;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import xyz.kisde.kisdetweaks.mixins.Accessors.VertexBufferAccessor;

/** Combines stock block VBOs in one coordinate space on the render thread. */
public final class SchematicVertexBatch {
    private static final int STRIDE = 28;

    private SchematicVertexBatch() {}

    public static VertexBuffer merge(List<Source> sources, BlockPos anchor, int byteBudget) {
        int total = measure(sources, byteBudget);
        return total == 0 ? null : mergeValidated(sources, anchor, total);
    }

    static int measure(List<Source> sources, int byteBudget) {
        if (sources.size() < 2) return 0;

        int total = 0;
        for (Source source : sources) {
            if (!(source.buffer instanceof VertexBufferAccessor)) return 0;
            VertexBufferAccessor access = (VertexBufferAccessor) source.buffer;
            if (!DefaultVertexFormats.BLOCK.equals(access.kisdetweaks$getVertexFormat())
                    || access.kisdetweaks$getVertexFormat().getSize() != STRIDE
                    || access.kisdetweaks$getVertexCount() % 4 != 0 || access.kisdetweaks$getBufferId() <= 0) return 0;
            long bytes = SchematicVertexSnapshot.byteSize(access.kisdetweaks$getVertexCount(), STRIDE);
            if (bytes == 0 || bytes > byteBudget - total) return 0;
            total += (int) bytes;
        }
        return total;
    }

    static VertexBuffer mergeValidated(List<Source> sources, BlockPos anchor, int total) {
        ByteBuffer merged = BufferUtils.createByteBuffer(total);
        // Java 8 declares these cursor setters on Buffer.
        Buffer cursor = merged;
        int binding = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        VertexBuffer output = null;
        boolean complete = false;
        try {
            for (Source source : sources) {
                VertexBufferAccessor access = (VertexBufferAccessor) source.buffer;
                int bytes = access.kisdetweaks$getVertexCount() * STRIDE;
                int start = cursor.position();
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, access.kisdetweaks$getBufferId());
                if (GL15.glGetBufferParameteri(GL15.GL_ARRAY_BUFFER, GL15.GL_BUFFER_SIZE) < bytes) return null;
                cursor.limit(start + bytes);
                GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, 0, merged);
                translate(merged, start, start + bytes, source.origin, anchor);
                cursor.position(start + bytes);
            }

            cursor.flip();
            output = new VertexBuffer(DefaultVertexFormats.BLOCK);
            VertexBufferAccessor access = (VertexBufferAccessor) output;
            if (access.kisdetweaks$getBufferId() <= 0) return null;
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, access.kisdetweaks$getBufferId());
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, merged, GL15.GL_STATIC_DRAW);
            if (GL15.glGetBufferParameteri(GL15.GL_ARRAY_BUFFER, GL15.GL_BUFFER_SIZE) < total) return null;
            access.kisdetweaks$setVertexCount(total / STRIDE);
            complete = true;
            return output;
        } finally {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, binding);
            if (!complete && output != null) output.deleteGlBuffers();
        }
    }

    static void translate(ByteBuffer buffer, int from, int to, BlockPos origin, BlockPos anchor) {
        float x = (float) ((long) origin.getX() - anchor.getX());
        float y = (float) ((long) origin.getY() - anchor.getY());
        float z = (float) ((long) origin.getZ() - anchor.getZ());
        ByteBuffer vertices = buffer.duplicate().order(ByteOrder.nativeOrder());
        for (int i = from; i < to; i += STRIDE) {
            vertices.putFloat(i, vertices.getFloat(i) + x);
            vertices.putFloat(i + 4, vertices.getFloat(i + 4) + y);
            vertices.putFloat(i + 8, vertices.getFloat(i + 8) + z);
        }
    }

    public static final class Source {
        public final VertexBuffer buffer;
        public final BlockPos origin;

        public Source(VertexBuffer buffer, BlockPos origin) {
            this.buffer = buffer;
            this.origin = origin.toImmutable();
        }
    }
}
