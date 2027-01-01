package xyz.kisde.kisdetweaks.mixins.Optimizations;

import it.unimi.dsi.fastutil.longs.LongIterator;
import java.util.HashSet;
import java.util.Set;
import litematica.schematic.placement.SchematicPlacement;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import xyz.kisde.kisdetweaks.util.SchematicPlacementMotionSource;

@Pseudo
@Mixin(targets = "litematica.schematic.placement.SchematicPlacement", remap = false)
public abstract class MixinLitematicaPlacementOrigin implements SchematicPlacementMotionSource.Origin {
    @Override
    public BlockPos kisdetweaks$origin() {
        return ((SchematicPlacement) (Object) this).getPosition();
    }

    @Override
    public Set<ChunkPos> kisdetweaks$touchedChunks() {
        Set<ChunkPos> columns = new HashSet<>();
        LongIterator it = ((SchematicPlacement) (Object) this).getTouchedChunks().iterator();
        while (it.hasNext()) {
            long key = it.nextLong();
            columns.add(new ChunkPos((int) key, (int) (key >> 32)));
        }
        return columns;
    }
}
