package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;
import fi.dy.masa.malilib.overlay.message.MessageDispatcher;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagLongArray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;
import xyz.kisde.kisdetweaks.config.Configs.Optimizations;
import xyz.kisde.kisdetweaks.util.StreamedSchematicSave;
import xyz.kisde.kisdetweaks.util.StreamedSchematicStorage;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.schematic.LitematicaSchematic", remap = false)
public abstract class MixinLitematicaStreamedSave implements Supplier<NBTTagCompound> {
    @Shadow(remap = false) public abstract NBTTagCompound toTag();

    @Override
    public NBTTagCompound get() {
        return toTag();
    }

    public boolean writeToFile(Path path, boolean overwrite) {
        if (!Optimizations.isEnabled(Optimizations.LITEMATICA_COMPACT_STORAGE)
                || !StreamedSchematicStorage.Writer.class.isAssignableFrom(NBTTagLongArray.class)
                || Files.isSymbolicLink(path)) return kisdetweaks$writeUpstream(path, overwrite);

        if (!overwrite && Files.exists(path)) {
            MessageDispatcher.error("litematica.error.schematic_write_to_file_failed.exists", path.toAbsolutePath().toString());
            return false;
        }
        try {
            StreamedSchematicSave.write(path, overwrite, this);
            return true;
        } catch (IOException | RuntimeException e) {
            LiteModKisdeTweaks.LOGGER.warn("Failed to save streamed schematic to {}", path, e);
            MessageDispatcher.error("litematica.error.schematic_write_to_file_failed.exception", path.toAbsolutePath().toString());
            return false;
        }
    }

    @Unique
    private boolean kisdetweaks$writeUpstream(Path path, boolean overwrite) {
        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            Class<?> owner = lookup.lookupClass();
            return (boolean) lookup.findSpecial(owner.getSuperclass(), "writeToFile",
                    MethodType.methodType(boolean.class, Path.class, boolean.class), owner).invoke((Object) this, path, overwrite);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException("Cannot call Litematica's original save method", e);
        }
    }
}
