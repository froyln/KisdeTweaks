import net.minecraft.util.math.BlockPos;
import xyz.kisde.kisdetweaks.util.SchematicMeshHandoff;

public class SchematicMeshHandoffTest {
    public static void main(String[] args) {
        SchematicMeshHandoff handoff = new SchematicMeshHandoff();
        BlockPos old = new BlockPos(-16, 64, 0);
        BlockPos destination = new BlockPos(0, 64, 0);
        Object superseded = new Object();
        Object replacement = new Object();
        Object moved = new Object();

        assert !handoff.ready();
        handoff.expect(old);
        handoff.expect(destination);
        handoff.scheduled(old, superseded);
        handoff.scheduled(old, replacement);
        handoff.expect(old);
        handoff.uploaded(old, superseded);
        assert !handoff.ready();
        handoff.uploaded(old, replacement);
        assert !handoff.ready();
        handoff.scheduled(destination, moved);
        handoff.uploaded(destination, moved);
        assert handoff.ready();

        handoff.reset();
        handoff.expect(destination);
        handoff.uploaded(destination, moved);
        assert !handoff.ready();
        handoff.scheduled(destination, replacement);
        handoff.uploaded(old, replacement);
        assert !handoff.ready();
        handoff.uploaded(destination, replacement);
        assert handoff.ready();
    }
}
