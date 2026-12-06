package xyz.kisde.kisdetweaks.mixins.Optimizations;

import fi.dy.masa.malilib.util.MathUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.SparseSchematicWords;
import xyz.kisde.kisdetweaks.util.StreamedSchematicSave;
import xyz.kisde.kisdetweaks.util.StreamedSchematicStorage;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.schematic.container.LitematicaBitArray", remap = false)
public abstract class MixinLitematicaBitArray implements StreamedSchematicStorage.Consumer {
    @Shadow(remap = false) @Final @Mutable private long[] longArray;
    @Shadow(remap = false) @Final private int bitsPerEntry;
    @Shadow(remap = false) @Final private long maxEntryValue;
    @Shadow(remap = false) @Final private long arraySize;
    @Unique private volatile SparseSchematicWords kisdetweaks$sparseWords;

    @Redirect(method = "<init>(IJ[J)V", at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/malilib/util/MathUtils;roundUp(JJ)J"), remap = false, require = 1)
    private long kisdetweaks$chooseInitialStorage(long packedBits, long alignment) {
        if (Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_COMPACT_STORAGE)) {
            int words = SparseSchematicWords.initialPageWords(packedBits);
            if (words > 0) {
                kisdetweaks$sparseWords = SparseSchematicWords.empty(words);
                return 0;
            }
        }
        return MathUtils.roundUp(packedBits, alignment);
    }

    @Inject(method = "<init>(IJ[J)V", at = @At("RETURN"), remap = false, require = 1)
    private void kisdetweaks$compact(int bits, long size, long[] backing, CallbackInfo ci) {
        if (kisdetweaks$sparseWords == null) {
            kisdetweaks$sparseWords = StreamedSchematicStorage.consume(backing);
        }
        if (kisdetweaks$sparseWords == null
                && Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_COMPACT_STORAGE)) {
            kisdetweaks$sparseWords = SparseSchematicWords.compact(longArray);
        }
        if (kisdetweaks$sparseWords != null) longArray = null;
    }

    @Inject(method = "getAt", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void kisdetweaks$readSparse(long index, CallbackInfoReturnable<Integer> cir) {
        if (kisdetweaks$sparseWords == null) return;
        synchronized (this) {
            if (kisdetweaks$sparseWords != null) {
                cir.setReturnValue(kisdetweaks$sparseWords.get(index, arraySize, bitsPerEntry, maxEntryValue));
            }
        }
    }

    @Inject(method = "setAt", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void kisdetweaks$writeSparse(long index, int value, CallbackInfo ci) {
        if (kisdetweaks$sparseWords == null) return;
        synchronized (this) {
            if (kisdetweaks$sparseWords != null) {
                kisdetweaks$sparseWords.set(index, value, arraySize, bitsPerEntry, maxEntryValue);
                ci.cancel();
            }
        }
    }

    /**
     * @author KisdeTweaks contributors
     * @reason Count palette IDs without visiting unallocated pages.
     */
    @Overwrite(remap = false)
    public long[] getValueCounts() {
        if (kisdetweaks$sparseWords != null) {
            synchronized (this) {
                if (kisdetweaks$sparseWords != null) {
                    return kisdetweaks$sparseWords.valueCounts(arraySize, bitsPerEntry, maxEntryValue);
                }
            }
        }
        long[] counts = new long[(int) maxEntryValue + 1];
        for (long index = 0; index < arraySize; index++) counts[getAt(index)]++;
        return counts;
    }

    @Shadow(remap = false) public abstract int getAt(long index);

    @Override
    public boolean kisdetweaks$hasSparseBacking() {
        return kisdetweaks$sparseWords != null;
    }

    @Override
    public synchronized void kisdetweaks$repackInto(StreamedSchematicStorage.Consumer destination) {
        if (kisdetweaks$sparseWords != null) {
            kisdetweaks$sparseWords.forEachNonzero(arraySize, bitsPerEntry, maxEntryValue, destination::setAt);
        } else {
            for (long index = 0; index < arraySize; index++) destination.setAt(index, getAt(index));
        }
    }

    @Override
    public synchronized long[] kisdetweaks$copySparseBacking() {
        return kisdetweaks$sparseWords == null ? null : StreamedSchematicStorage.marker(kisdetweaks$sparseWords.copy());
    }

    /**
     * @author KisdeTweaks contributors
     * @reason Keep the normal array accessor and support scoped native saves without dense expansion.
     */
    @Overwrite(remap = false)
    public long[] getBackingLongArray() {
        return kisdetweaks$restoreDense();
    }

    @Unique
    private long[] kisdetweaks$restoreDense() {
        if (kisdetweaks$sparseWords != null) {
            synchronized (this) {
                if (kisdetweaks$sparseWords != null) {
                    if (StreamedSchematicSave.active()) {
                        return StreamedSchematicStorage.marker(kisdetweaks$sparseWords.copy());
                    }
                    longArray = kisdetweaks$sparseWords.expand();
                    kisdetweaks$sparseWords = null;
                }
            }
        }
        return longArray;
    }
}
