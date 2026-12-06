package xyz.kisde.kisdetweaks.util;

import com.google.common.collect.MapMaker;
import java.util.Map;

/** Transfers short-lived packed-array markers from a native schematic read to its bit array. */
public final class StreamedSchematicStorage {
    private static final Map<long[], SparseSchematicWords> MARKERS = new MapMaker().weakKeys().makeMap();

    private StreamedSchematicStorage() {}

    public interface Consumer {
        long[] getBackingLongArray();
        long[] kisdetweaks$copySparseBacking();
        long size();
        void setAt(long index, int value);
        boolean kisdetweaks$hasSparseBacking();
        void kisdetweaks$repackInto(Consumer destination);
    }
    public interface Writer {}

    public static SparseSchematicWords lookup(long[] marker) {
        return marker == null || marker.length != 0 ? null : MARKERS.get(marker);
    }

    public static long[] marker(SparseSchematicWords words) {
        long[] marker = new long[0];
        MARKERS.put(marker, words);
        return marker;
    }

    public static SparseSchematicWords consume(long[] marker) {
        return marker == null || marker.length != 0 ? null : MARKERS.remove(marker);
    }
}
