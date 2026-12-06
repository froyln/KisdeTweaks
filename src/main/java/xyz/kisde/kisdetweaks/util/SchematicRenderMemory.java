package xyz.kisde.kisdetweaks.util;

public final class SchematicRenderMemory {
    private static final long MIB = 1024L * 1024L;
    private static boolean paused;

    private SchematicRenderMemory() {}

    public static boolean isLow() {
        Runtime heap = Runtime.getRuntime();
        long available = heap.maxMemory() - (heap.totalMemory() - heap.freeMemory());
        paused = shouldPause(paused, available);
        return paused;
    }

    public static boolean shouldPause(boolean alreadyPaused, long availableBytes) {
        return availableBytes < (alreadyPaused ? 64 : 48) * MIB;
    }
}
