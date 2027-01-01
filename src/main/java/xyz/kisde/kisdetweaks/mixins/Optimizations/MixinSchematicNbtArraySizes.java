package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.io.DataInput;
import net.minecraft.nbt.NbtByteArray;
import net.minecraft.nbt.NbtIntArray;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.nbt.NbtReadLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import xyz.kisde.kisdetweaks.util.SchematicNbtBudget;

@Mixin({NbtByteArray.class, NbtIntArray.class, NbtLongArray.class, NbtList.class})
public abstract class MixinSchematicNbtArraySizes {
    // Check the stored length before allocation so other mods can guard the read itself.
    @Inject(method = "read", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/nbt/NbtReadLimiter;read(J)V"),
            locals = LocalCapture.CAPTURE_FAILHARD, require = 1)
    private void kisdetweaks$checkArrayLength(DataInput input, int depth, NbtReadLimiter tracker,
                                             CallbackInfo ci, int length) {
        if (tracker instanceof SchematicNbtBudget) {
            Object tag = this;
            SchematicNbtBudget budget = (SchematicNbtBudget) tracker;
            if (tag instanceof NbtList) {
                budget.accountListCapacity(length);
            } else {
                int elementBits = tag instanceof NbtLongArray ? 64 : tag instanceof NbtIntArray ? 32 : 8;
                budget.checkArrayLength(length, elementBits);
            }
        }
    }
}
