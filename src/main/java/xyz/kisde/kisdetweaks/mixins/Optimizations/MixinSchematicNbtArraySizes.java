package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.io.DataInput;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagByteArray;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagLongArray;
import net.minecraft.nbt.NBTTagList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import xyz.kisde.kisdetweaks.util.SchematicNbtBudget;

@Mixin({NBTTagByteArray.class, NBTTagIntArray.class, NBTTagLongArray.class, NBTTagList.class})
public abstract class MixinSchematicNbtArraySizes {
    // Check the stored length before allocation so other mods can guard the read itself.
    @Inject(method = "read", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/nbt/NBTSizeTracker;read(J)V"),
            locals = LocalCapture.CAPTURE_FAILHARD, require = 1)
    private void kisdetweaks$checkArrayLength(DataInput input, int depth, NBTSizeTracker tracker,
                                             CallbackInfo ci, int length) {
        if (tracker instanceof SchematicNbtBudget) {
            Object tag = this;
            SchematicNbtBudget budget = (SchematicNbtBudget) tracker;
            if (tag instanceof NBTTagList) {
                budget.accountListCapacity(length);
            } else {
                int elementBits = tag instanceof NBTTagLongArray ? 64 : tag instanceof NBTTagIntArray ? 32 : 8;
                budget.checkArrayLength(length, elementBits);
            }
        }
    }
}
