package xyz.kisde.kisdetweaks.util;

import java.util.Collections;

public class SchematicVertexSnapshotTest {
    public static void main(String[] args) {
        assert SchematicVertexSnapshot.byteSize(64, 28) == 1792;
        assert SchematicVertexSnapshot.byteSize(Integer.MAX_VALUE, 28) == (long) Integer.MAX_VALUE * 28;
        assert SchematicVertexSnapshot.byteSize(0, 28) == 0;
        assert SchematicVertexSnapshot.capture(Collections.emptyList(), 64 * 1024 * 1024) == null;
    }
}
