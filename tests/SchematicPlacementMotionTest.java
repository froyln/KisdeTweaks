import java.util.Collections;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import xyz.kisde.kisdetweaks.util.SchematicPlacementMotion;

public class SchematicPlacementMotionTest {
    public static void main(String[] args) {
        SchematicPlacementMotion motion = new SchematicPlacementMotion();
        Object placement = new Object();
        Object neighbor = new Object();
        BlockPos start = new BlockPos(-17, 64, 15);
        BlockPos firstDestination = new BlockPos(-15, 64, 15);
        BlockPos destination = new BlockPos(1, 65, -1);
        long millis = 1000000;

        SchematicPlacementMotion.Move first = motion.move(placement, start, firstDestination, 10 * millis);
        assert first.offsetX() == 2;
        assert motion.move(placement, firstDestination, firstDestination, 100 * millis) == first;
        assert first.isSettled(260 * millis, 250 * millis);

        SchematicPlacementMotion.Move latest = motion.move(placement, firstDestination, destination, 150 * millis);
        assert latest.offsetX() == 18 && latest.offsetY() == 1 && latest.offsetZ() == -16;
        assert !latest.isSettled(399 * millis, 250 * millis);
        assert latest.isSettled(400 * millis, 250 * millis);
        assert !motion.finish(first.generation);
        assert motion.pending() == latest;

        assert motion.move(neighbor, BlockPos.ORIGIN, destination, 160 * millis) == null;
        assert motion.pending() == null;
        SchematicPlacementMotion.Move restarted = motion.move(placement, destination, start, 500 * millis);
        assert !motion.finish(latest.generation);
        assert motion.finish(restarted.generation);
        assert motion.pending() == null;

        ChunkPos originalColumn = new ChunkPos(-2, 0);
        ChunkPos destinationColumn = new ChunkPos(0, -1);
        assert SchematicPlacementMotion.hasExclusiveColumns(Collections.singleton(originalColumn),
                Collections.singleton(destinationColumn), Collections.singleton(new ChunkPos(4, 4)));
        assert !SchematicPlacementMotion.hasExclusiveColumns(Collections.singleton(originalColumn),
                Collections.singleton(destinationColumn), Collections.singleton(destinationColumn));
        assert !SchematicPlacementMotion.hasExclusiveColumns(Collections.singleton(originalColumn),
                Collections.singleton(destinationColumn), Collections.singleton(originalColumn));
    }
}
