package xyz.kisde.kisdetweaks.util;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.VertexBuffer;
import net.minecraft.client.render.world.CompiledChunk;
import net.minecraft.client.render.world.RenderChunk;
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
                if (!columns.contains(new ChunkPos(chunk.getOrigin()))) continue;
                CompiledChunk compiled = (CompiledChunk) chunk.getClass().getMethod("getChunkRenderData").invoke(chunk);
                if (compiled == CompiledChunk.UNCOMPILED) continue;
                if (complete == null) {
                    for (BlockLayer layer : BlockLayer.values()) {
                        if (compiled.hasBlock(layer)) continue;
                        VertexBuffer buffer = chunk.getBuffer(layer.ordinal());
                        if (!(buffer instanceof VertexBufferAccessor) || !DefaultVertexFormat.BLOCK.equals(
                                ((VertexBufferAccessor) buffer).kisdetweaks$getVertexFormat())) return null;
                        sourceParts.add(new Part(chunk.getOrigin().immutable(), layer, buffer));
                        sources.add(buffer);
                    }
                }
                if (!(Boolean) compiled.getClass().getMethod("isOverlayEmpty").invoke(compiled)) {
                    if (overlayType == null) {
                        overlayType = Class.forName("litematica.render.schematic.RenderChunkSchematicVbo$OverlayRenderType",
                                false, chunk.getClass().getClassLoader());
                    }
                    Method isEmpty = compiled.getClass().getMethod("isOverlayTypeEmpty", overlayType);
                    Method getBuffer = chunk.getClass().getMethod("getOverlayVertexBuffer", overlayType);
                    Method getMode = overlayType.getMethod("getGlMode");
                    for (Object type : overlayType.getEnumConstants()) {
                        if ((Boolean) isEmpty.invoke(compiled, type)) continue;
                        VertexBuffer buffer = (VertexBuffer) getBuffer.invoke(chunk, type);
                        if (!(buffer instanceof VertexBufferAccessor) || !DefaultVertexFormat.POSITION_COLOR.equals(
                                ((VertexBufferAccessor) buffer).kisdetweaks$getVertexFormat())) return null;
                        int mode = (Integer) getMode.invoke(type);
                        if (mode != GL11.GL_LINES && mode != GL11.GL_QUADS) return null;
                        sourceParts.add(new Part(chunk.getOrigin().immutable(), null, buffer, mode));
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
        return new SchematicMovingMesh(parts, () -> parts.forEach(part -> part.buffer.delete()));
    }

    @Override
    public void close() {
        release.run();
    }

    public static final class Part {
        public final BlockPos origin;
        public final BlockLayer layer;
        public final VertexBuffer buffer;
        public final int mode;

        Part(BlockPos origin, BlockLayer layer, VertexBuffer buffer) {
            this(origin, layer, buffer, GL11.GL_QUADS);
        }

        private Part(BlockPos origin, BlockLayer layer, VertexBuffer buffer, int mode) {
            this.mode = mode;
            this.origin = origin;
            this.layer = layer;
            this.buffer = buffer;
        }
    }
}
