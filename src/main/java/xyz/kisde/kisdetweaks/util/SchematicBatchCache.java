package xyz.kisde.kisdetweaks.util;

import fi.dy.masa.malilib.overlay.message.MessageDispatcher;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;

public final class SchematicBatchCache {
    private static final int GROUP_SIZE = 64;
    private static final int GROUP_BYTE_BUDGET = 1024 * 1024;
    private static final int MAX_GROUPS_PER_LAYER = 12;
    private static final Comparator<RenderChunk> SECTION_ORDER =
            Comparator.comparingLong(chunk -> chunk.getPosition().toLong());
    private static final Map<BlockRenderLayer, LinkedHashMap<BlockPos, Entry>> CACHE =
            new EnumMap<>(BlockRenderLayer.class);
    private static boolean canBuild;
    private static boolean active;
    private static boolean failed;

    private SchematicBatchCache() {}

    public static void beginFrame(boolean supported) {
        active = supported && !failed && !SchematicRenderMemory.isLow();
        canBuild = active;
        if (!active) clear();
    }

    public static boolean canDraw(BlockRenderLayer layer) {
        return active && layer != BlockRenderLayer.TRANSLUCENT;
    }

    public static BlockPos anchor(BlockPos position) {
        return new BlockPos(Math.floorDiv(position.getX(), GROUP_SIZE) * GROUP_SIZE,
                Math.floorDiv(position.getY(), GROUP_SIZE) * GROUP_SIZE,
                Math.floorDiv(position.getZ(), GROUP_SIZE) * GROUP_SIZE);
    }

    public static VertexBuffer get(BlockRenderLayer layer, BlockPos anchor, List<RenderChunk> chunks,
                                   Set<BlockPos> visibleGroups) {
        if (!canDraw(layer) || chunks.size() < 2) return null;
        // The renderer supplies a camera-dependent order, which can change without changing any vertices.
        chunks.sort(SECTION_ORDER);
        LinkedHashMap<BlockPos, Entry> layerCache = CACHE.computeIfAbsent(layer,
                key -> new LinkedHashMap<>(16, 0.75F, true));
        Entry cached = layerCache.get(anchor);
        if (cached != null) {
            if (cached.matches(layer, chunks)) return cached.batch;
            layerCache.remove(anchor);
            cached.close();
        }
        if (!canBuild) return null;

        List<SchematicVertexBatch.Source> sources = new ArrayList<>(chunks.size());
        int[] revisions = new int[chunks.size()];
        for (int i = 0; i < chunks.size(); i++) {
            RenderChunk chunk = chunks.get(i);
            VertexBuffer buffer = chunk.getVertexBufferByLayer(layer.ordinal());
            if (!(buffer instanceof SchematicVertexRevision)) return null;
            revisions[i] = ((SchematicVertexRevision) buffer).kisdetweaks$vertexRevision();
            sources.add(new SchematicVertexBatch.Source(buffer, chunk.getPosition()));
        }

        int bytes = SchematicVertexBatch.measure(sources, GROUP_BYTE_BUDGET);
        if (bytes == 0) return null;
        if (layerCache.size() >= MAX_GROUPS_PER_LAYER && !evictInvisible(layerCache, visibleGroups)) return null;
        canBuild = false;
        try {
            VertexBuffer batch = SchematicVertexBatch.mergeValidated(sources, anchor, bytes);
            if (batch != null) layerCache.put(anchor, new Entry(batch, sources, revisions));
            return batch;
        } catch (RuntimeException e) {
            failed = true;
            clear();
            LiteModKisdeTweaks.LOGGER.warn("Disabling schematic VBO batching for this session", e);
            MessageDispatcher.error("kisdetweaks.message.litematica_batch_failed");
            return null;
        }
    }

    private static boolean evictInvisible(Map<BlockPos, Entry> cached, Set<BlockPos> visible) {
        Iterator<Map.Entry<BlockPos, Entry>> entries = cached.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<BlockPos, Entry> entry = entries.next();
            if (visible.contains(entry.getKey())) continue;
            entry.getValue().close();
            entries.remove();
            return true;
        }
        return false;
    }

    public static void clear() {
        active = false;
        for (Map<BlockPos, Entry> layer : CACHE.values()) layer.values().forEach(Entry::close);
        CACHE.clear();
    }

    private static final class Entry {
        private final VertexBuffer batch;
        private final List<SchematicVertexBatch.Source> sources;
        private final int[] revisions;

        private Entry(VertexBuffer batch, List<SchematicVertexBatch.Source> sources, int[] revisions) {
            this.batch = batch;
            this.sources = sources;
            this.revisions = revisions;
        }

        private boolean matches(BlockRenderLayer layer, List<RenderChunk> chunks) {
            if (sources.size() != chunks.size()) return false;
            for (int i = 0; i < chunks.size(); i++) {
                RenderChunk chunk = chunks.get(i);
                SchematicVertexBatch.Source source = sources.get(i);
                VertexBuffer buffer = chunk.getVertexBufferByLayer(layer.ordinal());
                if (buffer != source.buffer || !source.origin.equals(chunk.getPosition())
                        || revisions[i] != ((SchematicVertexRevision) buffer).kisdetweaks$vertexRevision()) return false;
            }
            return true;
        }

        private void close() {
            if (batch != null) batch.deleteGlBuffers();
        }
    }
}
