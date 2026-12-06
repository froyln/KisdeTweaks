package xyz.kisde.kisdetweaks.util;

import java.util.Locale;

public final class SchematicBuildStats {
    private static final long SECOND = 1000000000L;
    private static long windowStart = System.nanoTime();
    private static long resetTime = windowStart;
    private static long builds;
    private static long workerBuilds;
    private static long skipped;
    private static long workerNanos;
    private static long mainNanos;
    private static String latest = "";

    private SchematicBuildStats() {}

    public static synchronized void record(long started, long finished, boolean renderThread, boolean emptySkip) {
        if (started - resetTime < 0) return;
        long elapsed = finished - started;
        builds++;
        if (emptySkip) skipped++;
        if (renderThread) {
            mainNanos += elapsed;
        } else {
            workerBuilds++;
            workerNanos += elapsed;
        }
    }

    public static synchronized void reset(long now) {
        resetTime = now;
        latest = "";
        clearWindow(now);
    }

    public static synchronized String sample(long now) {
        long elapsed = now - windowStart;
        if (elapsed >= SECOND) {
            latest = String.format(Locale.ROOT, " B/s:%.1f avg:%.1fms main:%.1fms/s skip:%.0f%%",
                    builds * (double) SECOND / elapsed,
                    workerBuilds == 0 ? 0.0 : workerNanos / (workerBuilds * 1000000.0),
                    mainNanos * 1000.0 / elapsed, builds == 0 ? 0.0 : skipped * 100.0 / builds);
            clearWindow(now);
        }
        return latest;
    }

    private static void clearWindow(long now) {
        windowStart = now;
        builds = 0;
        skipped = 0;
        workerBuilds = 0;
        workerNanos = 0;
        mainNanos = 0;
    }
}
