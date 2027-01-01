package xyz.kisde.kisdetweaks.mixins.Optimizations;

import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import malilib.util.position.ChunkSectionPos;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.SchematicMotionPreview;
import xyz.kisde.kisdetweaks.util.SchematicCompletePreviewCache;
import xyz.kisde.kisdetweaks.util.SchematicPlacementMotion;
import xyz.kisde.kisdetweaks.util.SchematicPlacementMotionSource;

@Pseudo
@Mixin(targets = "litematica.schematic.placement.SchematicPlacementManager", remap = false)
public abstract class MixinLitematicaPlacementMotion implements SchematicPlacementMotionSource {
    @Shadow(remap = false) @Final private Set<Object> allVisibleSchematicPlacements;
    @Shadow(remap = false) public abstract Set<ChunkSectionPos> getAllTouchedSubChunks();
    @Shadow(remap = false) @Final private LongSet chunksToRebuild;
    @Shadow(remap = false) @Final private LongSet chunksToUnload;
    @Unique private SchematicPlacementMotion kisdetweaks$motion;
    @Unique private Object kisdetweaks$translationPlacement;
    @Unique private BlockPos kisdetweaks$translationOrigin;

    @Override
    public SchematicPlacementMotion kisdetweaks$trackPlacementMotion() {
        if (kisdetweaks$motion == null) kisdetweaks$motion = new SchematicPlacementMotion();
        return kisdetweaks$motion;
    }

    @Override
    public Object kisdetweaks$completePreviewPlacement() {
        try {
            Object selected = getClass().getMethod("getSelectedSchematicPlacement").invoke(this);
            if (!(selected instanceof Origin) || !allVisibleSchematicPlacements.contains(selected)) return null;
            Set<ChunkPos> columns = ((Origin) selected).kisdetweaks$touchedChunks();
            if (!SchematicPlacementMotion.hasExclusiveColumns(columns, columns, kisdetweaks$otherColumns(selected))) return null;
            return selected;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read Litematica's selected placement", e);
        }
    }

    @Override
    public boolean kisdetweaks$isColumnPending(ChunkPos column) {
        long key = ChunkPos.toLong(column.x, column.z);
        return chunksToRebuild.contains(key) || chunksToUnload.contains(key);
    }

    @Override
    public boolean kisdetweaks$isTouchedSection(BlockPos origin) {
        return getAllTouchedSubChunks().contains(new ChunkSectionPos(origin.getX() >> 4, origin.getY() >> 4, origin.getZ() >> 4));
    }

    @Inject(method = "setOrigin", at = @At(value = "INVOKE",
            target = "Llitematica/schematic/placement/SchematicPlacementManager;onPrePlacementChange(Llitematica/schematic/placement/SchematicPlacement;)V"),
            remap = false, require = 0)
    private void kisdetweaks$captureOrigin(@Coerce Object placement, BlockPos requested, CallbackInfo ci) {
        if (!SchematicMotionPreview.enabled() || !(placement instanceof Origin)
                || !allVisibleSchematicPlacements.contains(placement)) return;
        if (!SchematicMotionPreview.continues(placement) && kisdetweaks$motion != null) {
            SchematicPlacementMotion.Move pending = kisdetweaks$motion.pending();
            if (SchematicMotionPreview.move() != null && pending != null && pending.placement != placement) {
                kisdetweaks$invalidateMotion();
                return;
            }
            kisdetweaks$motion.invalidate();
        }
        Origin origin = (Origin) placement;
        Set<ChunkPos> source = new HashSet<>(origin.kisdetweaks$touchedChunks());
        if (!SchematicPlacementMotion.hasExclusiveColumns(source, source, kisdetweaks$otherColumns(placement))
                || !SchematicMotionPreview.capture(placement, source, this::kisdetweaks$isColumnPending)) {
            kisdetweaks$invalidateMotion();
            return;
        }
        kisdetweaks$trackPlacementMotion();
        kisdetweaks$translationPlacement = placement;
        kisdetweaks$translationOrigin = origin.kisdetweaks$origin().immutable();
    }

    @Inject(method = "setOrigin", at = @At("RETURN"), remap = false, require = 0)
    private void kisdetweaks$captureTranslation(@Coerce Object placement, BlockPos requested, CallbackInfo ci) {
        if (placement != kisdetweaks$translationPlacement || kisdetweaks$translationOrigin == null) return;
        BlockPos oldOrigin = kisdetweaks$translationOrigin;
        kisdetweaks$translationOrigin = null;
        kisdetweaks$translationPlacement = null;
        Origin origin = (Origin) placement;
        Set<ChunkPos> destination = new HashSet<>(origin.kisdetweaks$touchedChunks());
        if (!SchematicPlacementMotion.hasExclusiveColumns(SchematicMotionPreview.affectedColumns(destination),
                destination, kisdetweaks$otherColumns(placement))) {
            kisdetweaks$invalidateMotion();
            return;
        }
        SchematicMotionPreview.relocated(
                kisdetweaks$motion.move(placement, oldOrigin, origin.kisdetweaks$origin(), System.nanoTime()), destination,
                column -> kisdetweaks$isColumnPending(column));
    }

    @Inject(method = "onPlacementModified", at = @At("HEAD"), remap = false, require = 0)
    private void kisdetweaks$invalidateOnEdit(@Coerce Object placement, CallbackInfo ci) {
        if (placement != kisdetweaks$translationPlacement) {
            kisdetweaks$invalidateMotion();
        }
    }

    @Inject(method = {"clear", "removeVisiblePlacement", "addVisiblePlacement"}, at = @At("HEAD"),
            remap = false, require = 0)
    private void kisdetweaks$invalidateOnPlacementListChange(CallbackInfo ci) {
        kisdetweaks$invalidateMotion();
    }

    @Unique
    private Set<ChunkPos> kisdetweaks$otherColumns(Object moving) {
        Set<ChunkPos> columns = new HashSet<>();
        for (Object placement : allVisibleSchematicPlacements) {
            if (placement != moving && placement instanceof Origin) columns.addAll(((Origin) placement).kisdetweaks$touchedChunks());
        }
        return columns;
    }

    @Unique
    private void kisdetweaks$invalidateMotion() {
        SchematicCompletePreviewCache.clear();
        if (kisdetweaks$motion != null) kisdetweaks$motion.invalidate();
        SchematicMotionPreview.clear();
    }
}
