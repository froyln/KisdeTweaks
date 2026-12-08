import java.lang.reflect.Field;
import java.util.Collections;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import xyz.kisde.kisdetweaks.config.Configs.Optimizations;
import xyz.kisde.kisdetweaks.util.SchematicMotionPreview;
import xyz.kisde.kisdetweaks.util.SchematicMovingMesh;
import xyz.kisde.kisdetweaks.util.SchematicMeshHandoff;
import xyz.kisde.kisdetweaks.util.SchematicPlacementMotion;
import xyz.kisde.kisdetweaks.util.SchematicPreviewRange;

public class SchematicMotionColumnsTest {
    public static void main(String[] args) throws Exception {
        Object placement = new Object();
        BlockPos first = new BlockPos(-16, 64, 0);
        BlockPos intermediate = new BlockPos(0, 64, 0);
        BlockPos destination = new BlockPos(16, 64, 0);
        SchematicPreviewRange range = new SchematicPreviewRange(null, 0, 0);
        SchematicMotionPreview.beginFrame(range);
        SchematicMotionPreview.clear(); // Capture discards the old mesh before installing a new one.
        assert SchematicMotionPreview.includesBlockEntity(first);
        SchematicMotionPreview.resetRenderer();
        assert !SchematicMotionPreview.includesBlockEntity(first);
        SchematicMotionPreview.beginFrame(range);
        Optimizations.ENABLED.setBooleanValue(true);
        Optimizations.LITEMATICA_SMOOTH_MOVING.setBooleanValue(true);
        Optimizations.LITEMATICA_COMPLETE_MOVING_COPY.setBooleanValue(true);
        SchematicMovingMesh complete = SchematicMovingMesh.own(Collections.emptyList());
        assert SchematicMovingMesh.capture(Collections.emptyList(), Collections.emptySet(), 0, complete) == complete;
        assert SchematicMovingMesh.capture(Collections.emptyList(), Collections.emptySet(), 0, null) == null;
        set("mesh", complete);
        set("placement", placement);
        set("affectedColumns", new HashSet<>(Collections.singleton(new ChunkPos(first))));

        SchematicPlacementMotion tracker = new SchematicPlacementMotion();
        SchematicMotionPreview.relocated(tracker.move(placement, first, intermediate, 1),
                Collections.singleton(new ChunkPos(intermediate)), column -> false);
        SchematicMotionPreview.relocated(tracker.move(placement, intermediate, destination, 2),
                Collections.singleton(new ChunkPos(destination)), column -> false);
        assert SchematicMotionPreview.replaces(new ChunkPos(first));
        assert SchematicMotionPreview.replaces(new ChunkPos(intermediate));
        assert SchematicMotionPreview.replaces(new ChunkPos(destination));
        assert !SchematicMotionPreview.replaces(new ChunkPos(2, 0));
        set("completeMesh", true);
        Optimizations.LITEMATICA_COMPLETE_MOVING_COPY.setBooleanValue(false);
        SchematicMotionPreview.beginFrame(range);
        assert SchematicMotionPreview.move() == null;
        assert SchematicMotionPreview.parts().isEmpty();
        assert !SchematicMotionPreview.replaces(new ChunkPos(intermediate));

        tracker.invalidate();
        set("mesh", SchematicMovingMesh.own(Collections.emptyList()));
        set("placement", placement);
        set("affectedColumns", new HashSet<>(Collections.singleton(new ChunkPos(destination))));
        SchematicMotionPreview.relocated(tracker.move(placement, intermediate, destination, 3),
                Collections.singleton(new ChunkPos(destination)), column -> false);
        set("settling", true);
        Field handoffField = SchematicMotionPreview.class.getDeclaredField("HANDOFF");
        handoffField.setAccessible(true);
        SchematicMeshHandoff handoff = (SchematicMeshHandoff) handoffField.get(null);
        Object staleTask = new Object();
        handoff.scheduled(destination, staleTask);

        BlockPos finalDestination = destination.east(16);
        ChunkPos finalColumn = new ChunkPos(finalDestination);
        AtomicBoolean worldPending = new AtomicBoolean(true);
        SchematicMotionPreview.relocated(tracker.move(placement, destination, finalDestination, 4),
                Collections.singleton(finalColumn), column -> column.equals(finalColumn) && worldPending.get());
        set("settling", true);
        assert !SchematicMotionPreview.hasDestinationBlockEntities(new ChunkPos(destination));
        assert !SchematicMotionPreview.hasDestinationBlockEntities(finalColumn);
        assert SchematicMotionPreview.pendingBlockEntityPosition(intermediate, pos -> true).equals(finalDestination);
        assert SchematicMotionPreview.pendingBlockEntityPosition(intermediate.east(16), pos -> true) == null;
        handoff.uploaded(destination, staleTask);
        SchematicMotionPreview.finishFrame(() -> false);
        assert SchematicMotionPreview.move().destination.equals(finalDestination);
        assert SchematicMotionPreview.replaces(new ChunkPos(destination));

        Object replacement = new Object();
        handoff.scheduled(finalDestination, replacement);
        handoff.uploaded(finalDestination, replacement);
        SchematicMotionPreview.finishFrame(() -> false);
        assert SchematicMotionPreview.move() != null;

        worldPending.set(false);
        assert SchematicMotionPreview.hasDestinationBlockEntities(finalColumn);
        assert SchematicMotionPreview.pendingBlockEntityPosition(intermediate, pos -> false).equals(finalDestination);
        assert SchematicMotionPreview.pendingBlockEntityPosition(intermediate, pos -> true) == null;
        assert !SchematicMotionPreview.hasDestinationBlockEntities(new ChunkPos(destination));
        SchematicMotionPreview.finishFrame(() -> true);
        assert SchematicMotionPreview.move() != null;
        SchematicMotionPreview.finishFrame(() -> false);
        assert SchematicMotionPreview.move() == null;
        assert SchematicMotionPreview.pendingBlockEntityPosition(intermediate, pos -> false) == null;
    }

    private static void set(String name, Object value) throws Exception {
        Field field = SchematicMotionPreview.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(null, value);
    }
}
