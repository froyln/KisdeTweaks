import xyz.kisde.kisdetweaks.util.SchematicRenderMemory;

public class SchematicRenderMemoryTest {
    public static void main(String[] args) {
        long mib = 1024L * 1024L;
        assert SchematicRenderMemory.shouldPause(false, 48 * mib - 1);
        assert !SchematicRenderMemory.shouldPause(false, 48 * mib);
        assert SchematicRenderMemory.shouldPause(true, 63 * mib);
        assert !SchematicRenderMemory.shouldPause(true, 64 * mib);
    }
}
