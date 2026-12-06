package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.io.BufferedInputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import fi.dy.masa.malilib.overlay.message.MessageDispatcher;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.SchematicNbtBudget;

@Pseudo
@Mixin(targets = "fi.dy.masa.malilib.util.nbt.NbtUtils", remap = false)
public abstract class MixinSchematicNbtReader {
    @Inject(method = "readNbtFromFile", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void kisdetweaks$readWithinBudget(Path path, CallbackInfoReturnable<NBTTagCompound> cir) {
        if (!Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_LOAD_MEMORY_LIMIT) || path.getFileName() == null
                || !path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".litematic")) return;

        Runtime heap = Runtime.getRuntime();
        long budget = SchematicNbtBudget.availableBytes(heap.maxMemory(), heap.totalMemory(), heap.freeMemory());
        try (BufferedInputStream file = new BufferedInputStream(Files.newInputStream(path));
             DataInputStream data = new DataInputStream(new BufferedInputStream(new GZIPInputStream(file)))) {
            cir.setReturnValue(CompressedStreamTools.read((DataInput) data, new SchematicNbtBudget(budget)));
        } catch (SchematicNbtBudget.LimitExceeded e) {
            MessageDispatcher.error("kisdetweaks.message.litematica_memory_limit", path.getFileName(), budget / 1048576L);
            cir.setReturnValue(null);
        } catch (IOException | RuntimeException e) {
            LiteModKisdeTweaks.LOGGER.warn("Failed to read schematic NBT from {}", path, e);
            cir.setReturnValue(null);
        }
    }
}
