package xyz.kisde.kisdetweaks.util;

import java.util.Set;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

public interface SchematicPlacementMotionSource {
    SchematicPlacementMotion kisdetweaks$trackPlacementMotion();

    Object kisdetweaks$completePreviewPlacement();

    boolean kisdetweaks$isColumnPending(ChunkPos column);

    boolean kisdetweaks$isTouchedSection(BlockPos origin);

    interface Origin {
        BlockPos kisdetweaks$origin();
        Set<ChunkPos> kisdetweaks$touchedChunks();
    }
}
