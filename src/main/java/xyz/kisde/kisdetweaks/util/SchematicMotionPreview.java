package xyz.kisde.kisdetweaks.util;

import fi.dy.masa.malilib.overlay.message.MessageDispatcher;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;
import xyz.kisde.kisdetweaks.config.Configs.Optimizations;

public final class SchematicMotionPreview {
    private static final long HANDOFF_TIMEOUT_NANOS = 2000000000L;
    private static final SchematicMeshHandoff HANDOFF = new SchematicMeshHandoff();
    private static final long BYTE_BUDGET = 32L * 1024 * 1024;
    private static List<RenderChunk> visible = Collections.emptyList();
    private static WorldClient sourceWorld;
    private static List<TileEntity> blockEntities = Collections.emptyList();
    private static SchematicMovingMesh mesh;
    private static boolean completeMesh;
    private static Object placement;
    private static Set<ChunkPos> affectedColumns;
    private static Set<ChunkPos> destinationColumns;
    private static volatile SchematicPlacementMotion.Move move;
    private static Predicate<ChunkPos> worldWorkPending;
    private static long settleStarted;
    private static volatile boolean settling;
    private static boolean captureFailed;
    private static SchematicPreviewRange range;
    private static ICamera frustum;

    private SchematicMotionPreview() {}

    public static boolean enabled() {
        return Optimizations.isEnabled(Optimizations.LITEMATICA_SMOOTH_MOVING);
    }

    public static void publish(WorldClient world, List<RenderChunk> visibleChunks) {
        sourceWorld = world;
        visible = visibleChunks;
    }

    public static void beginFrame(SchematicPreviewRange currentRange) {
        if (currentRange == null || !currentRange.sameBounds(range)) {
            resetRenderer();
            range = currentRange;
        }
        expire();
        long now = System.nanoTime();
        if (move != null && !settling && move.isSettled(now,
                Optimizations.LITEMATICA_MOVE_DELAY.getIntegerValue() * 1000000L)) {
            settleStarted = now;
            settling = true;
        }
    }

    public static void setFrustum(ICamera current) {
        frustum = current;
    }

    public static boolean isSectionVisible(BlockPos origin, SchematicPlacementMotion.Move translation) {
        if (frustum == null) return true;
        double x = origin.getX() + translation.offsetX();
        double y = origin.getY() + translation.offsetY();
        double z = origin.getZ() + translation.offsetZ();
        return frustum.isBoundingBoxInFrustum(new AxisAlignedBB(x - 1, y - 1, z - 1, x + 17, y + 17, z + 17));
    }

    public static boolean defers(RenderChunk chunk) {
        if (move == null) return false;
        ChunkPos column = new ChunkPos(chunk.getPosition());
        return replaces(column) && (!settling || worldWorkPending != null && worldWorkPending.test(column));
    }

    public static boolean queuesImmediate(RenderChunk chunk) {
        return move != null && replaces(new ChunkPos(chunk.getPosition()));
    }

    public static void expect(RenderChunk chunk) {
        HANDOFF.expect(chunk.getPosition());
    }

    public static void scheduled(RenderChunk chunk, Object task) {
        if (settling && queuesImmediate(chunk)) HANDOFF.scheduled(chunk.getPosition(), task);
    }

    public static void uploaded(RenderChunk chunk, Object task) {
        if (settling) HANDOFF.uploaded(chunk.getPosition(), task);
    }

    public static void finishFrame(BooleanSupplier hasPendingRenderChunks) {
        if (!settling || !HANDOFF.ready() || worldWorkPending == null) return;
        if (affectedColumns.stream().noneMatch(worldWorkPending) && !hasPendingRenderChunks.getAsBoolean()) clear();
    }

    public static boolean continues(Object moving) {
        expire();
        return mesh != null && placement == moving;
    }

    public static boolean capture(Object moving, Set<ChunkPos> columns, Predicate<ChunkPos> pending) {
        if (!enabled() || captureFailed || visible.isEmpty() || range == null) return false;
        expire();
        if (mesh != null && moving == placement) return true;
        clear();
        try {
            mesh = Optimizations.isEnabled(Optimizations.LITEMATICA_COMPLETE_MOVING_COPY)
                    ? SchematicCompletePreviewCache.take(moving) : null;
            SchematicCompletePreviewCache.clear();
            if (mesh != null) {
                SchematicMovingMesh combined = SchematicMovingMesh.capture(visible, columns,
                        BYTE_BUDGET - SchematicCompletePreviewCache.BYTE_BUDGET, mesh);
                if (combined != null) {
                    mesh = combined;
                    completeMesh = true;
                } else {
                    clear();
                }
            }
            if (mesh == null) mesh = SchematicMovingMesh.capture(visible, columns, BYTE_BUDGET, null);
            if (mesh == null) return false;
            placement = moving;
            affectedColumns = new HashSet<>(columns);
            blockEntities = captureBlockEntities(columns, pending);
            return true;
        } catch (RuntimeException e) {
            clear();
            captureFailed = true;
            LiteModKisdeTweaks.LOGGER.warn("Disabling the schematic movement preview for this session", e);
            MessageDispatcher.error("kisdetweaks.message.litematica_motion_preview_failed");
            return false;
        }
    }

    private static List<TileEntity> captureBlockEntities(Set<ChunkPos> columns, Predicate<ChunkPos> pending) {
        if (sourceWorld == null || SchematicRenderMemory.isLow()) return Collections.emptyList();
        List<TileEntity> sources = new ArrayList<>();
        Set<BlockPos> sections = new HashSet<>();
        for (RenderChunk section : visible) {
            BlockPos origin = section.getPosition();
            ChunkPos column = new ChunkPos(origin);
            if (!columns.contains(column) || pending.test(column) || !range.intersectsSection(origin)
                    || !sourceWorld.isBlockLoaded(origin, false) || !sections.add(origin.toImmutable())) continue;
            for (TileEntity tile : sourceWorld.getChunk(origin).getTileEntityMap().values()) {
                BlockPos pos = tile.getPos();
                if (pos.getY() >> 4 == origin.getY() >> 4 && range.includes(pos) && !tile.isInvalid()
                        && TileEntityRendererDispatcher.instance.getRenderer(tile) != null) {
                    // shortcut: cap synchronous snapshot work, stage incrementally if larger previews need it.
                    if (sources.size() == 256) return Collections.emptyList();
                    sources.add(tile);
                }
            }
        }
        if (sources.isEmpty()) return Collections.emptyList();
        try {
            WorldClient snapshot = SchematicPreviewWorld.create(sourceWorld);
            List<TileEntity> copies = new ArrayList<>(sources.size());
            Set<ChunkPos> loaded = new HashSet<>();
            for (TileEntity tile : sources) {
                BlockPos pos = tile.getPos();
                ChunkPos column = new ChunkPos(pos);
                if (loaded.add(column)) snapshot.getChunkProvider().loadChunk(column.x, column.z);
                snapshot.getChunk(pos).setBlockState(pos, sourceWorld.getBlockState(pos));
                TileEntity copy = TileEntity.create(snapshot, tile.writeToNBT(new NBTTagCompound()));
                if (copy != null) {
                    snapshot.setTileEntity(pos, copy);
                    copies.add(copy);
                }
            }
            return copies;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LiteModKisdeTweaks.LOGGER.warn("Unable to snapshot schematic block entities", e);
            return Collections.emptyList();
        }
    }

    public static Set<ChunkPos> affectedColumns(Set<ChunkPos> fallback) {
        return mesh == null ? fallback : affectedColumns;
    }

    public static void relocated(SchematicPlacementMotion.Move latest, Set<ChunkPos> columns,
                                 Predicate<ChunkPos> pendingWorldWork) {
        if (mesh == null) return;
        if (latest == null || latest.placement != placement
                || range == null || !range.allowsMove(latest.snapshotOrigin, latest.destination)) {
            clear();
            return;
        }
        settling = false;
        HANDOFF.reset();
        affectedColumns.addAll(columns);
        if (affectedColumns.size() > 4096) {
            clear();
            return;
        }
        destinationColumns = new HashSet<>(columns);
        worldWorkPending = pendingWorldWork;
        move = latest;
    }

    public static List<SchematicMovingMesh.Part> parts() {
        return move == null ? Collections.emptyList() : mesh.parts;
    }

    public static SchematicPlacementMotion.Move move() {
        return move;
    }

    public static boolean replaces(ChunkPos column) {
        return move != null && affectedColumns.contains(column);
    }

    public static boolean hasDestinationBlockEntities(ChunkPos column) {
        return move != null && destinationColumns.contains(column)
                && (worldWorkPending == null || !worldWorkPending.test(column));
    }

    public static List<TileEntity> blockEntities() {
        return blockEntities;
    }

    public static void discardBlockEntities() {
        blockEntities = Collections.emptyList();
    }

    public static BlockPos pendingBlockEntityPosition(BlockPos source, Predicate<BlockPos> loaded) {
        SchematicPlacementMotion.Move current = move;
        if (current == null) return null;
        BlockPos destination = source.add(current.offsetX(), current.offsetY(), current.offsetZ());
        ChunkPos column = new ChunkPos(destination);
        if (!destinationColumns.contains(column) || !includesBlockEntity(destination)) return null;
        return hasDestinationBlockEntities(column) && loaded.test(destination) ? null : destination;
    }

    public static boolean includesBlockEntity(BlockPos position) {
        return range != null && range.includes(position);
    }

    public static boolean showsMatchingBlockEntities() {
        return completeMesh;
    }

    public static void resetRenderer() {
        SchematicCompletePreviewCache.clear();
        visible = Collections.emptyList();
        sourceWorld = null;
        range = null;
        frustum = null;
        clear();
    }

    public static void clear() {
        settling = false;
        move = null;
        HANDOFF.reset();
        if (mesh != null) mesh.close();
        mesh = null;
        blockEntities = Collections.emptyList();
        completeMesh = false;
        worldWorkPending = null;
        placement = null;
        sourceWorld = null;
        range = null;
        frustum = null;
        affectedColumns = null;
        destinationColumns = null;
    }

    private static void expire() {
        boolean completeUnavailable = completeMesh
                && (!Optimizations.isEnabled(Optimizations.LITEMATICA_COMPLETE_MOVING_COPY)
                    || SchematicRenderMemory.isLow());
        if (!enabled() || completeUnavailable
                || settling && System.nanoTime() - settleStarted >= HANDOFF_TIMEOUT_NANOS) clear();
    }
}
