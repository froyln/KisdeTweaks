package xyz.kisde.kisdetweaks.util;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

/** Matches mesh uploads to the tasks scheduled for the current preview generation. */
public final class SchematicMeshHandoff {
    private final Map<BlockPos, Object> pending = new HashMap<>();
    private boolean uploaded;

    public synchronized void expect(BlockPos position) {
        pending.putIfAbsent(position.toImmutable(), null);
    }

    public synchronized void scheduled(BlockPos position, Object task) {
        pending.put(position.toImmutable(), task);
    }

    public synchronized void uploaded(BlockPos position, Object task) {
        if (task != null && pending.get(position) == task) {
            pending.remove(position);
            uploaded = true;
        }
    }

    public synchronized boolean ready() {
        return uploaded && pending.isEmpty();
    }

    public synchronized void reset() {
        pending.clear();
        uploaded = false;
    }
}
