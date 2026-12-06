package xyz.kisde.kisdetweaks.mixins.Optimizations;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import xyz.kisde.kisdetweaks.util.StreamedSchematicStorage;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainerFull", remap = false)
public abstract class MixinLitematicaSparseCopy {
    @Unique private static final ThreadLocal<long[]> kisdetweaks$copyMarker = new ThreadLocal<>();
    @Unique private static final ThreadLocal<StreamedSchematicStorage.Consumer> kisdetweaks$repackSource =
            new ThreadLocal<>();
    @Redirect(method = "copy()Lfi/dy/masa/litematica/schematic/container/LitematicaBlockStateContainerFull;",
            at = @At(value = "INVOKE",
                    target = "Lfi/dy/masa/litematica/schematic/container/LitematicaBitArray;getBackingLongArray()[J"),
            remap = false, require = 1)
    private long[] kisdetweaks$copyBacking(@Coerce Object source) {
        kisdetweaks$copyMarker.remove();
        if (source instanceof StreamedSchematicStorage.Consumer) {
            StreamedSchematicStorage.Consumer storage = (StreamedSchematicStorage.Consumer) source;
            long[] marker = storage.kisdetweaks$copySparseBacking();
            if (marker != null) {
                kisdetweaks$copyMarker.set(marker);
                return marker;
            }
            return storage.getBackingLongArray();
        }
        try {
            return (long[]) source.getClass().getMethod("getBackingLongArray").invoke(source);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot copy Litematica storage", e);
        }
    }

    @ModifyArg(method = "copy()Lfi/dy/masa/litematica/schematic/container/LitematicaBlockStateContainerFull;",
            at = @At(value = "INVOKE",
                    target = "Lfi/dy/masa/litematica/schematic/container/LitematicaBlockStateContainerFull;<init>(Lfq;I[J)V"),
            index = 2, remap = false, require = 1)
    private long[] kisdetweaks$preserveCopiedPages(long[] words) {
        long[] marker = kisdetweaks$copyMarker.get();
        if (marker == null) return words;
        kisdetweaks$copyMarker.remove();
        // The array clone drops marker identity. The pages have already been copied.
        return marker;
    }

    @Redirect(method = "onResize", at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/litematica/schematic/container/LitematicaBitArray;size()J"),
            remap = false, require = 1)
    private long kisdetweaks$repackIterations(@Coerce Object storage) {
        kisdetweaks$repackSource.remove();
        if (storage instanceof StreamedSchematicStorage.Consumer) {
            StreamedSchematicStorage.Consumer source = (StreamedSchematicStorage.Consumer) storage;
            long size = source.size();
            if (size > 0 && source.kisdetweaks$hasSparseBacking()) {
                kisdetweaks$repackSource.set(source);
                return 1;
            }
            return size;
        }
        try {
            return (Long) storage.getClass().getMethod("size").invoke(storage);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read Litematica storage size", e);
        }
    }

    @Redirect(method = "onResize", at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/litematica/schematic/container/LitematicaBitArray;setAt(JI)V"),
            remap = false, require = 1)
    private void kisdetweaks$repackPaletteIds(@Coerce Object storage, long index, int value) {
        if (storage instanceof StreamedSchematicStorage.Consumer) {
            StreamedSchematicStorage.Consumer destination = (StreamedSchematicStorage.Consumer) storage;
            StreamedSchematicStorage.Consumer source = index == 0 ? kisdetweaks$repackSource.get() : null;
            if (source != null) {
                // The destination is fresh. Copy populated entries once and leave its empty pages alone.
                kisdetweaks$repackSource.remove();
                source.kisdetweaks$repackInto(destination);
            } else {
                destination.setAt(index, value);
            }
            return;
        }
        try {
            storage.getClass().getMethod("setAt", long.class, int.class).invoke(storage, index, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot set Litematica palette ID", e);
        }
    }
}
