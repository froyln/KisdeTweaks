package xyz.kisde.kisdetweaks.util;

import java.util.Collections;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

/** Tracks a renderer snapshot while Litematica moves the authoritative placement. */
public final class SchematicPlacementMotion {
    private Move active;
    private long generation;

    public Move move(Object placement, BlockPos oldOrigin, BlockPos newOrigin, long now) {
        if (oldOrigin.equals(newOrigin)) return active;
        if (active != null && (active.placement != placement || !active.destination.equals(oldOrigin))) {
            invalidate();
            return null;
        }

        BlockPos snapshotOrigin = active == null ? oldOrigin.toImmutable() : active.snapshotOrigin;
        active = new Move(++generation, placement, snapshotOrigin, newOrigin.toImmutable(), now);
        return active;
    }

    public Move pending() {
        return active;
    }

    public boolean finish(long completedGeneration) {
        if (active == null || active.generation != completedGeneration) return false;
        invalidate();
        return true;
    }

    public void invalidate() {
        generation++;
        active = null;
    }

    public static boolean hasExclusiveColumns(Set<ChunkPos> source, Set<ChunkPos> destination,
                                             Set<ChunkPos> otherPlacements) {
        return !source.isEmpty() && !destination.isEmpty()
                && Collections.disjoint(source, otherPlacements)
                && Collections.disjoint(destination, otherPlacements);
    }

    public static final class Move {
        public final long generation;
        public final Object placement;
        public final BlockPos snapshotOrigin;
        public final BlockPos destination;
        private final long lastMoveNanos;

        private Move(long generation, Object placement, BlockPos snapshotOrigin, BlockPos destination, long lastMoveNanos) {
            this.generation = generation;
            this.placement = placement;
            this.snapshotOrigin = snapshotOrigin;
            this.destination = destination;
            this.lastMoveNanos = lastMoveNanos;
        }

        public double offsetX() {
            return (double) destination.getX() - snapshotOrigin.getX();
        }

        public double offsetY() {
            return (double) destination.getY() - snapshotOrigin.getY();
        }

        public double offsetZ() {
            return (double) destination.getZ() - snapshotOrigin.getZ();
        }

        public boolean isSettled(long now, long delayNanos) {
            return now - lastMoveNanos >= delayNanos;
        }
    }
}
