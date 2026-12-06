package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.io.DataInput;
import java.io.IOException;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagLongArray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.util.SchematicNbtBudget;
import xyz.kisde.kisdetweaks.util.SparseSchematicWords;
import xyz.kisde.kisdetweaks.util.StreamedSchematicStorage;

@Mixin(NBTTagCompound.class)
public abstract class MixinSchematicPackedNbt {
    @Shadow
    static NBTBase readNBT(byte type, String key, DataInput input, int depth, NBTSizeTracker tracker) {
        throw new AssertionError();
    }

    @Redirect(method = "read", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/nbt/NBTTagCompound;readNBT(BLjava/lang/String;Ljava/io/DataInput;ILnet/minecraft/nbt/NBTSizeTracker;)Lnet/minecraft/nbt/NBTBase;"),
            require = 0)
    private NBTBase kisdetweaks$streamSchematicWords(byte type, String key, DataInput input, int depth,
                                                     NBTSizeTracker tracker) throws IOException {
        if (!(tracker instanceof SchematicNbtBudget) || !((SchematicNbtBudget) tracker).streamsSections()) {
            return readNBT(type, key, input, depth, tracker);
        }
        SchematicNbtBudget budget = (SchematicNbtBudget) tracker;
        if (budget.isBlockStates(type, key)) {
            int words = input.readInt();
            SparseSchematicWords.Decoded decoded = SparseSchematicWords.read(input, words, budget.remainingBytes());
            budget.read(decoded.retainedBytes * 8);
            return new NBTTagLongArray(decoded.sparse == null ? decoded.dense : StreamedSchematicStorage.marker(decoded.sparse));
        }
        budget.enter(key);
        try {
            return readNBT(type, key, input, depth, tracker);
        } finally {
            budget.leave();
        }
    }
}
