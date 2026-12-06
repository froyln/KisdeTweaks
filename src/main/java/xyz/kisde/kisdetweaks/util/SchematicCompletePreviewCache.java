package xyz.kisde.kisdetweaks.util;

import fi.dy.masa.malilib.overlay.message.MessageDispatcher;
import fi.dy.masa.malilib.config.option.BooleanAndDoubleConfig;
import fi.dy.masa.malilib.util.position.LayerRange;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Collections;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import java.util.Set;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;
import xyz.kisde.kisdetweaks.config.Configs.Optimizations;

public final class SchematicCompletePreviewCache {
    static final long BYTE_BUDGET = 24L * 1024 * 1024;
    private static final int MAX_CACHED_SECTIONS = 384;
    private static final int OFFSCREEN_RADIUS = 8;
    private static final long FRAME_BUDGET_NANOS = 1500000L;
    private static final Map<BlockPos, CachedSection> SECTIONS = new LinkedHashMap<>();
    private static final Set<BlockPos> VISIBLE = new LinkedHashSet<>();
    private static Method findManager;
    private static Method findLayerRange;
    private static SchematicPreviewRange bounds;
    private static BooleanAndDoubleConfig translucentSetting;
    private static boolean translucent;
    private static Object placement;
    private static World world;
    private static Set<BlockPos> candidates = Collections.emptySet();
    private static ChunkPos candidateCenter;
    private static CompleteSchematicSection build;
    private static BlockPos buildingOrigin;
    private static long bytesUsed;
    private static BlockPos rejectedOrigin;
    private static boolean failed;
    private static boolean scratchUnavailable;
    private static SchematicPreviewWorld scratch;
    private static boolean buildUsesScratch;

    private SchematicCompletePreviewCache() {}

    public static SchematicPreviewRange currentRange() {
        try {
            if (findLayerRange == null) {
                findLayerRange = Class.forName("fi.dy.masa.litematica.data.DataManager").getMethod("getRenderLayerRange");
            }
            return SchematicPreviewRange.snapshot((LayerRange) findLayerRange.invoke(null));
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    public static void advance(World schematic, List<RenderChunk> visible,
                               CompleteSchematicSection.ModelRenderer renderer, SchematicPreviewRange range) {
        if (!Optimizations.isEnabled(Optimizations.LITEMATICA_COMPLETE_MOVING_COPY)
                || SchematicMotionPreview.move() != null || failed || schematic == null || SchematicRenderMemory.isLow()) {
            if (placement != null) clear();
            return;
        }

        try {
            if (findManager == null) {
                Class<?> owner = Class.forName("fi.dy.masa.litematica.data.DataManager");
                findManager = owner.getMethod("getSchematicPlacementManager");
            }
            Object manager = findManager.invoke(null);
            Object selected = manager instanceof SchematicPlacementMotionSource && range != null
                    ? ((SchematicPlacementMotionSource) manager).kisdetweaks$completePreviewPlacement() : null;
            if (selected == null) {
                clear();
                return;
            }
            if (translucentSetting == null) {
                Class<?> visuals = Class.forName("fi.dy.masa.litematica.config.Configs$Visuals");
                translucentSetting = (BooleanAndDoubleConfig) visuals.getField("TRANSLUCENT_SCHEMATIC_RENDERING").get(null);
            }
            boolean currentTranslucent = translucentSetting.getBooleanValue();
            if (schematic != world || placement != selected || !range.sameBounds(bounds)
                    || translucent != currentTranslucent) {
                clear();
                translucent = currentTranslucent;
                placement = selected;
                world = schematic;
                bounds = range;
            }

            SchematicPlacementMotionSource source = (SchematicPlacementMotionSource) manager;
            SchematicPlacementMotionSource.Origin selectedOrigin = (SchematicPlacementMotionSource.Origin) selected;
            Set<ChunkPos> columns = selectedOrigin.getTouchedChunks();
            Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
            BlockPos viewOrigin = camera == null ? selectedOrigin.getOrigin()
                    : new BlockPos(camera.posX, camera.posY, camera.posZ);
            ChunkPos cameraColumn = new ChunkPos(viewOrigin);
            if (!cameraColumn.equals(candidateCenter)) {
                candidateCenter = cameraColumn;
                candidates = nearbySections(cameraColumn, columns, source::kisdetweaks$isTouchedSection);
            }
            VISIBLE.clear();
            for (RenderChunk chunk : visible) {
                BlockPos origin = chunk.getPosition();
                if (range.intersectsSection(origin) && columns.contains(new ChunkPos(origin))
                        && source.kisdetweaks$isTouchedSection(origin)) {
                    VISIBLE.add(origin.toImmutable());
                }
            }
            Predicate<BlockPos> liveReady = origin -> schematic.isBlockLoaded(origin, false)
                    && !source.kisdetweaks$isColumnPending(new ChunkPos(origin));
            Predicate<BlockPos> eligible = origin -> range.intersectsSection(origin)
                    && (!scratchUnavailable || liveReady.test(origin));
            long deadline = System.nanoTime() + FRAME_BUDGET_NANOS;
            for (int completed = 0; completed < 4 && System.nanoTime() < deadline; completed++) {
                if (build == null || !VISIBLE.contains(buildingOrigin)
                        || !buildUsesScratch && !liveReady.test(buildingOrigin)) {
                    BlockPos firstVisible = nearestUnbuilt(VISIBLE, SECTIONS.keySet(), viewOrigin, liveReady);
                    if (firstVisible == null && !scratchUnavailable) {
                        firstVisible = nearestUnbuilt(VISIBLE, SECTIONS.keySet(), viewOrigin, eligible);
                    }
                    BlockPos next = firstVisible != null ? firstVisible
                            : nearestUnbuilt(candidates, SECTIONS.keySet(), viewOrigin, eligible);
                    if (next != null && (SECTIONS.size() >= MAX_CACHED_SECTIONS || next.equals(rejectedOrigin))) {
                        if (!evictOffscreen(firstVisible == null)) return;
                        rejectedOrigin = null;
                    }
                    if (build != null && (!buildingOrigin.equals(next)
                            || !buildUsesScratch && !liveReady.test(buildingOrigin))) build = null;
                    buildingOrigin = next;
                    if (build == null && buildingOrigin != null) {
                        World modelWorld = schematic;
                        if (!liveReady.test(buildingOrigin)) {
                            try {
                                ChunkPos column = new ChunkPos(buildingOrigin);
                                if (scratch == null || !scratch.isCenteredAt(column)) {
                                    scratch = new SchematicPreviewWorld((WorldClient) schematic, selected, columns, column);
                                }
                                modelWorld = scratch.advance();
                                if (modelWorld == null) return;
                            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                                disableScratch(e);
                                return;
                            }
                        }
                        buildUsesScratch = modelWorld != schematic;
                        build = new CompleteSchematicSection(buildingOrigin, modelWorld, range::includes, renderer,
                                BYTE_BUDGET - bytesUsed, translucent);
                    }
                }
                if (build == null || System.nanoTime() >= deadline) return;
                try {
                    if (!build.advance(deadline) || System.nanoTime() >= deadline) return;
                } catch (RuntimeException | LinkageError e) {
                    if (!buildUsesScratch) throw e;
                    disableScratch(e);
                    return;
                }
                BlockPos fallback = selectedOrigin.getOrigin();
                List<SchematicMovingMesh.Part> parts = build.upload(
                        camera == null ? fallback.getX() : camera.posX,
                        camera == null ? fallback.getY() : camera.posY,
                        camera == null ? fallback.getZ() : camera.posZ);
                if (parts == null) {
                    rejectedOrigin = buildingOrigin;
                    build = null;
                    return;
                }
                long bytes = build.vertexBytes();
                bytesUsed += bytes;
                SECTIONS.put(buildingOrigin, new CachedSection(parts, bytes));
                rejectedOrigin = null;
                build = null;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            clear();
            failed = true;
            LiteModKisdeTweaks.LOGGER.warn("Disabling the complete schematic movement preview for this session", e);
            MessageDispatcher.error("kisdetweaks.message.litematica_complete_preview_failed");
        }
    }

    private static void disableScratch(Throwable failure) {
        scratch = null;
        scratchUnavailable = true;
        build = null;
        buildingOrigin = null;
        buildUsesScratch = false;
        LiteModKisdeTweaks.LOGGER.warn("Cannot prepare unloaded schematic preview columns", failure);
    }

    public static SchematicMovingMesh take(Object moving) {
        if (placement != moving || VISIBLE.isEmpty() || !SECTIONS.keySet().containsAll(VISIBLE)
                || translucentSetting.getBooleanValue() != translucent || SchematicRenderMemory.isLow()) return null;
        List<SchematicMovingMesh.Part> parts = new ArrayList<>();
        for (CachedSection section : SECTIONS.values()) parts.addAll(section.parts);
        SECTIONS.clear();
        clear();
        return parts.isEmpty() ? null : SchematicMovingMesh.own(parts);
    }

    public static void invalidate(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        if (placement == null) return;
        Iterator<Map.Entry<BlockPos, CachedSection>> entries = SECTIONS.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<BlockPos, CachedSection> entry = entries.next();
            if (!intersects(entry.getKey(), minX, minY, minZ, maxX, maxY, maxZ)) continue;
            CachedSection section = entry.getValue();
            section.close();
            bytesUsed -= section.bytes;
            entries.remove();
        }
        if (intersects(buildingOrigin, minX, minY, minZ, maxX, maxY, maxZ)) {
            build = null;
            buildingOrigin = null;
        }
        if (intersects(rejectedOrigin, minX, minY, minZ, maxX, maxY, maxZ)) rejectedOrigin = null;
    }

    private static boolean intersects(BlockPos origin, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        return origin != null
                && origin.getX() <= maxX && origin.getX() + 15L >= minX
                && origin.getY() <= maxY && origin.getY() + 15L >= minY
                && origin.getZ() <= maxZ && origin.getZ() + 15L >= minZ;
    }

    public static void clear() {
        SECTIONS.values().forEach(CachedSection::close);
        SECTIONS.clear();
        VISIBLE.clear();
        build = null;
        buildingOrigin = null;
        scratch = null;
        buildUsesScratch = false;
        world = null;
        bounds = null;
        candidates = Collections.emptySet();
        candidateCenter = null;
        placement = null;
        rejectedOrigin = null;
        bytesUsed = 0;
    }

    private static boolean evictOffscreen(boolean preserveNearby) {
        Iterator<Map.Entry<BlockPos, CachedSection>> entries = SECTIONS.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<BlockPos, CachedSection> entry = entries.next();
            if (VISIBLE.contains(entry.getKey()) || preserveNearby && candidates.contains(entry.getKey())) continue;
            CachedSection section = entry.getValue();
            section.close();
            bytesUsed -= section.bytes;
            entries.remove();
            return true;
        }
        return false;
    }

    private static final class CachedSection {
        private final List<SchematicMovingMesh.Part> parts;
        private final long bytes;

        private CachedSection(List<SchematicMovingMesh.Part> parts, long bytes) {
            this.parts = parts;
            this.bytes = bytes;
        }

        private void close() {
            parts.forEach(part -> part.buffer.deleteGlBuffers());
        }
    }

    static Set<BlockPos> nearbySections(ChunkPos center, Set<ChunkPos> columns, Predicate<BlockPos> touched) {
        Set<BlockPos> sections = new LinkedHashSet<>();
        for (int x = center.x - OFFSCREEN_RADIUS; x <= center.x + OFFSCREEN_RADIUS; x++) {
            for (int z = center.z - OFFSCREEN_RADIUS; z <= center.z + OFFSCREEN_RADIUS; z++) {
                if (!columns.contains(new ChunkPos(x, z))) continue;
                for (int y = 0; y < 256; y += 16) {
                    BlockPos origin = new BlockPos(x << 4, y, z << 4);
                    if (touched.test(origin)) sections.add(origin);
                }
            }
        }
        return sections;
    }

    public static BlockPos nearestUnbuilt(Set<BlockPos> candidates, Set<BlockPos> completed,
                                          BlockPos camera, Predicate<BlockPos> loaded) {
        double nearestDistance = Double.POSITIVE_INFINITY;
        BlockPos nearest = null;
        for (BlockPos origin : candidates) {
            if (completed.contains(origin)) continue;
            double distance = origin.distanceSq(camera);
            if (distance < nearestDistance && loaded.test(origin)) {
                nearestDistance = distance;
                nearest = origin;
            }
        }
        return nearest;
    }
}
