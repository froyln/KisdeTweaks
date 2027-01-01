package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.io.DataOutput;
import java.io.IOException;
import net.minecraft.nbt.NbtLongArray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.SparseSchematicWords;
import xyz.kisde.kisdetweaks.util.StreamedSchematicSave;
import xyz.kisde.kisdetweaks.util.StreamedSchematicStorage;

@Mixin(NbtLongArray.class)
public abstract class MixinStreamedLongArrayWrite implements StreamedSchematicStorage.Writer {
    @Shadow private long[] value;

    @Inject(method = "write", at = @At("HEAD"), cancellable = true, require = 1)
    private void kisdetweaks$writePackedPages(DataOutput output, CallbackInfo ci) throws IOException {
        if (!StreamedSchematicSave.active()) return;
        SparseSchematicWords words = StreamedSchematicStorage.lookup(value);
        if (words != null) {
            words.write(output);
            ci.cancel();
        }
    }
}
