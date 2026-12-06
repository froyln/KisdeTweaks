package xyz.kisde.kisdetweaks.util;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SchematicWorkerLifecycle {
    private static final ThreadLocal<SchematicWorkerLifecycle> CURRENT = new ThreadLocal<>();
    private final Set<Thread> trackedWorkers = new HashSet<>();
    private int active;
    private boolean retired;

    public interface Dispatcher {
        boolean kisdetweaks$hasWorkers();
        boolean kisdetweaks$tryRetire();
    }

    public synchronized boolean canDrain(List<Thread> workers) {
        return trackedWorkers.containsAll(workers);
    }

    public synchronized void trackWorker() {
        trackedWorkers.add(Thread.currentThread());
    }

    public synchronized void claim() throws InterruptedException {
        // A worker can take the last task just before the render thread observes an empty queue.
        if (retired) throw new InterruptedException();
        active++;
        CURRENT.set(this);
    }

    public static void releaseCurrent() {
        SchematicWorkerLifecycle lifecycle = CURRENT.get();
        if (lifecycle == null) return;
        CURRENT.remove();
        synchronized (lifecycle) {
            lifecycle.active--;
        }
    }

    public synchronized boolean retireIfIdle(List<Thread> workers, java.util.function.BooleanSupplier drained) {
        if (retired || active != 0 || !trackedWorkers.containsAll(workers) || !drained.getAsBoolean()) return false;
        retired = true;
        return true;
    }
}
