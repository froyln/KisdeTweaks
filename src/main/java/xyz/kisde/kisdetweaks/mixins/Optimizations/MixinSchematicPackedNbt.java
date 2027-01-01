package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.io.DataInput;
import java.io.IOException;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.nbt.NbtReadLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.util.SchematicNbtBudget;
import xyz.kisde.kisdetweaks.util.SparseSchematicWords;
import xyz.kisde.kisdetweaks.util.StreamedSchematicStorage;

@Mixin(NbtCompound.class)
public abstract class MixinSchematicPackedNbt {
    @Shadow
    static NbtElement createElement(byte type, String key, DataInput input, int depth, NbtReadLimiter tracker) {
        throw new AssertionError();
    }

    @Redirect(method = "read", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/nbt/NbtCompound;createElement(BLjava/lang/String;Ljava/io/DataInput;ILnet/minecraft/nbt/NbtReadLimiter;)Lnet/minecraft/nbt/NbtElement;"),
            require = 0)
    private NbtElement kisdetweaks$streamSchematicWords(byte type, String key, DataInput input, int depth,
                                                     NbtReadLimiter tracker) throws IOException {
        if (!(tracker instanceof SchematicNbtBudget) || !((SchematicNbtBudget) tracker).streamsSections()) {
            return createElement(type, key, input, depth, tracker);
        }
        SchematicNbtBudget budget = (SchematicNbtBudget) tracker;
        if (budget.isBlockStates(type, key)) {
            int words = input.readInt();
            SparseSchematicWords.Decoded decoded = SparseSchematicWords.read(input, words, budget.remainingBytes());
            budget.read(decoded.retainedBytes * 8);
            return new NbtLongArray(decoded.sparse == null ? decoded.dense : StreamedSchematicStorage.marker(decoded.sparse));
        }
        budget.enter(key);
        try {
            return createElement(type, key, input, depth, tracker);
        } finally {
            budget.leave();
        }
    }
}
