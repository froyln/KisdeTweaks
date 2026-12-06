package xyz.kisde.kisdetweaks.util;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.chunk.CompiledChunk;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.lwjgl.opengl.GL11;
import xyz.kisde.kisdetweaks.mixins.Accessors.VertexBufferAccessor;

public final class SchematicMovingMesh implements AutoCloseable {
    public final List<Part> parts;
    private final Runnable release;

    private SchematicMovingMesh(List<Part> parts, Runnable release) {
        this.parts = java.util.Collections.unmodifiableList(parts);
        this.release = release;
    }

    public static SchematicMovingMesh capture(List<RenderChunk> visible, Set<ChunkPos> columns,
                                              long byteBudget, SchematicMovingMesh complete) {
        List<Part> sourceParts = new ArrayList<>();
        List<VertexBuffer> sources = new ArrayList<>();
        try {
            Class<?> overlayType = null;
            for (RenderChunk chunk : visible) {
                if (!columns.contains(new ChunkPos(chunk.getPosition()))) continue;
                CompiledChunk compiled = (CompiledChunk) chunk.getClass().getMethod("getChunkRenderData").invoke(chunk);
                if (compiled == CompiledChunk.DUMMY) continue;
                if (complete == null) {
                    for (BlockRenderLayer layer : BlockRenderLayer.values()) {
                        if (compiled.isLayerEmpty(layer)) continue;
                        VertexBuffer buffer = chunk.getVertexBufferByLayer(layer.ordinal());
                        if (!(buffer instanceof VertexBufferAccessor) || !DefaultVertexFormats.BLOCK.equals(
                                ((VertexBufferAccessor) buffer).kisdetweaks$getVertexFormat())) return null;
                        sourceParts.add(new Part(chunk.getPosition().toImmutable(), layer, buffer));
                        sources.add(buffer);
                    }
                }
                if (!(Boolean) compiled.getClass().getMethod("isOverlayEmpty").invoke(compiled)) {
                    if (overlayType == null) {
                        overlayType = Class.forName("fi.dy.masa.litematica.render.schematic.RenderChunkSchematicVbo$OverlayRenderType",
                                false, chunk.getClass().getClassLoader());
                    }
                    Method isEmpty = compiled.getClass().getMethod("isOverlayTypeEmpty", overlayType);
                    Method getBuffer = chunk.getClass().getMethod("getOverlayVertexBuffer", overlayType);
                    Method getMode = overlayType.getMethod("getGlMode");
                    for (Object type : overlayType.getEnumConstants()) {
                        if ((Boolean) isEmpty.invoke(compiled, type)) continue;
                        VertexBuffer buffer = (VertexBuffer) getBuffer.invoke(chunk, type);
                        if (!(buffer instanceof VertexBufferAccessor) || !DefaultVertexFormats.POSITION_COLOR.equals(
                                ((VertexBufferAccessor) buffer).kisdetweaks$getVertexFormat())) return null;
                        int mode = (Integer) getMode.invoke(type);
                        if (mode != GL11.GL_LINES && mode != GL11.GL_QUADS) return null;
                        sourceParts.add(new Part(chunk.getPosition().toImmutable(), null, buffer, mode));
                        sources.add(buffer);
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read Litematica compiled mesh", e);
        }

        if (sources.isEmpty()) return complete;
        SchematicVertexSnapshot snapshot = SchematicVertexSnapshot.capture(sources, byteBudget);
        if (snapshot == null) return null;
        List<Part> parts = new ArrayList<>();
        if (complete != null) parts.addAll(complete.parts);
        for (int i = 0; i < sourceParts.size(); i++) {
            Part source = sourceParts.get(i);
            parts.add(new Part(source.origin, source.layer, snapshot.buffers().get(i), source.mode));
        }
        return new SchematicMovingMesh(parts, () -> {
            try {
                snapshot.close();
            } finally {
                if (complete != null) complete.close();
            }
        });
    }

    public static SchematicMovingMesh own(List<Part> parts) {
        return new SchematicMovingMesh(parts, () -> parts.forEach(part -> part.buffer.deleteGlBuffers()));
    }

    @Override
    public void close() {
        release.run();
    }

    public static final class Part {
        public final BlockPos origin;
        public final BlockRenderLayer layer;
        public final VertexBuffer buffer;
        public final int mode;

        Part(BlockPos origin, BlockRenderLayer layer, VertexBuffer buffer) {
            this(origin, layer, buffer, GL11.GL_QUADS);
        }

        private Part(BlockPos origin, BlockRenderLayer layer, VertexBuffer buffer, int mode) {
            this.mode = mode;
            this.origin = origin;
            this.layer = layer;
            this.buffer = buffer;
        }
    }
}
