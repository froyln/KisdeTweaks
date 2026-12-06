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
import fi.dy.masa.malilib.util.nbt.NbtUtils;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;
import xyz.kisde.kisdetweaks.config.Configs.Optimizations;
import xyz.kisde.kisdetweaks.util.SchematicNbtBudget;
import xyz.kisde.kisdetweaks.util.StreamedSchematicStorage;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.schematic.SchematicType", remap = false)
public abstract class MixinLitematicaStreamedLoad {
    @Redirect(method = "tryCreateSchematicFrom(Ljava/nio/file/Path;)Lfi/dy/masa/litematica/schematic/ISchematic;",
            at = @At(value = "INVOKE",
                    target = "Lfi/dy/masa/malilib/util/nbt/NbtUtils;readNbtFromFile(Ljava/nio/file/Path;)Lfy;"),
            remap = false, require = 0)
    private static NBTTagCompound kisdetweaks$readNativeSchematic(Path path) {
        return kisdetweaks$readStreamed(path);
    }

    @Redirect(method = "tryCreateSchematicFrom(Ljava/nio/file/Path;)Lfi/dy/masa/litematica/schematic/ISchematic;",
            at = @At(value = "INVOKE",
                    target = "Lfi/dy/masa/malilib/util/nbt/NbtUtils;readNbtFromFile(Ljava/nio/file/Path;)Lnet/minecraft/nbt/NBTTagCompound;"),
            remap = false, require = 0)
    private static NBTTagCompound kisdetweaks$readNativeSchematicDev(Path path) {
        return kisdetweaks$readStreamed(path);
    }

    @Unique
    private static NBTTagCompound kisdetweaks$readStreamed(Path path) {
        String filename = path.getFileName() == null ? "" : path.getFileName().toString().toLowerCase(Locale.ROOT);
        boolean nativeFile = filename.endsWith(".litematic");
        boolean compact = nativeFile && Optimizations.isEnabled(Optimizations.LITEMATICA_COMPACT_STORAGE);
        if (!compact && !Optimizations.isEnabled(Optimizations.LITEMATICA_LOAD_MEMORY_LIMIT)) {
            return NbtUtils.readNbtFromFile(path);
        }

        boolean stream = compact && kisdetweaks$canStream();
        Runtime heap = Runtime.getRuntime();
        long budget = SchematicNbtBudget.availableBytes(heap.maxMemory(), heap.totalMemory(), heap.freeMemory());
        try (BufferedInputStream file = new BufferedInputStream(Files.newInputStream(path));
             DataInputStream data = new DataInputStream(new BufferedInputStream(new GZIPInputStream(file)))) {
            SchematicNbtBudget tracker = new SchematicNbtBudget(budget, stream);
            NBTTagCompound tag = CompressedStreamTools.read((DataInput) data, tracker);
            if (filename.endsWith(".schem")) {
                tracker.checkSpongeConversion(tag, Optimizations.isEnabled(Optimizations.LITEMATICA_COMPACT_STORAGE));
            } else if (filename.endsWith(".schematic")) {
                tracker.checkSchematicaConversion(tag);
            }
            return tag;
        } catch (SchematicNbtBudget.LimitExceeded e) {
            MessageDispatcher.error("kisdetweaks.message.litematica_memory_limit", path.getFileName(), budget / 1048576L);
        } catch (IOException | RuntimeException e) {
            LiteModKisdeTweaks.LOGGER.warn("Failed to read schematic NBT from {}", path, e);
        }
        return null;
    }

    @Unique
    private static boolean kisdetweaks$canStream() {
        try {
            Class<?> bitArray = Class.forName("fi.dy.masa.litematica.schematic.container.LitematicaBitArray", false,
                    StreamedSchematicStorage.class.getClassLoader());
            return StreamedSchematicStorage.Consumer.class.isAssignableFrom(bitArray);
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
