package xyz.kisde.kisdetweaks.util;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;

public final class StreamedSchematicSave {
    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();

    private StreamedSchematicSave() {}

    public static boolean active() {
        return Boolean.TRUE.equals(ACTIVE.get());
    }

    public static void write(Path destination, boolean overwrite, Supplier<NBTTagCompound> contents) throws IOException {
        Path path = destination.toAbsolutePath();
        Path temp = Files.createTempFile(path.getParent(), ".kisdetweaks-schematic-", ".tmp");
        Boolean previous = ACTIVE.get();
        try {
            ACTIVE.set(true);
            try (OutputStream stream = Files.newOutputStream(temp)) {
                CompressedStreamTools.writeCompressed(contents.get(), stream);
            }
            if (overwrite) {
                try {
                    Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } else {
                Files.move(temp, path);
            }
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
            Files.deleteIfExists(temp);
        }
    }
}
