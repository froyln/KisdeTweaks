package xyz.kisde.kisdetweaks.util;

import fi.dy.masa.malilib.config.value.LayerMode;
import fi.dy.masa.malilib.util.position.LayerRange;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.BlockPos;

public final class SchematicPreviewRange {
    private final Axis axis;
    private final int min;
    private final int max;

    public SchematicPreviewRange(Axis axis, int min, int max) {
        this.axis = axis;
        this.min = min;
        this.max = max;
    }

    public static SchematicPreviewRange snapshot(LayerRange range) {
        if (range.getLayerMode() == LayerMode.ALL) return new SchematicPreviewRange(null, 0, 0);
        return new SchematicPreviewRange(range.getAxis(), range.getMinLayerBoundary(), range.getMaxLayerBoundary());
    }

    public boolean includes(BlockPos pos) {
        if (axis == null) return true;
        int coordinate = coordinate(pos);
        return coordinate >= min && coordinate <= max;
    }

    public boolean intersectsSection(BlockPos origin) {
        if (axis == null) return true;
        int first = coordinate(origin);
        return first <= max && first + 15L >= min;
    }

    public boolean allowsMove(BlockPos from, BlockPos to) {
        return axis == null || coordinate(from) == coordinate(to);
    }

    public boolean sameBounds(SchematicPreviewRange other) {
        return other != null && axis == other.axis && min == other.min && max == other.max;
    }

    private int coordinate(BlockPos pos) {
        return axis == Axis.X ? pos.getX() : axis == Axis.Y ? pos.getY() : pos.getZ();
    }
}
