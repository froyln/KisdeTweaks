import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction.Axis;
import xyz.kisde.kisdetweaks.util.SchematicPreviewRange;

public class SchematicPreviewRangeTest {
    public static void main(String[] args) {
        SchematicPreviewRange slice = new SchematicPreviewRange(Axis.Y, 64, 66);
        BlockPos source = new BlockPos(-16, 64, 0);
        assert slice.includes(source);
        assert slice.includes(source.up(2));
        assert !slice.includes(source.up(3)) && !slice.includes(source.down());
        assert slice.intersectsSection(source);
        assert !slice.intersectsSection(source.down(16));
        assert !slice.intersectsSection(source.up(16));
        SchematicPreviewRange boundary = new SchematicPreviewRange(Axis.X, -1, 0);
        assert boundary.intersectsSection(source);
        assert boundary.intersectsSection(source.east(16));
        assert !boundary.intersectsSection(source.west(16));
        assert slice.allowsMove(source, source.east(32));
        assert !slice.allowsMove(source, source.up());
        assert slice.sameBounds(new SchematicPreviewRange(Axis.Y, 64, 66));
        assert !slice.sameBounds(new SchematicPreviewRange(Axis.X, 64, 66));
        assert !slice.sameBounds(new SchematicPreviewRange(Axis.Y, 65, 66));
        assert new SchematicPreviewRange(null, 0, 0).allowsMove(source, source.up());
    }
}
