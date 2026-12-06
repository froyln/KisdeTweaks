package xyz.kisde.kisdetweaks.util;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;

public final class SchematicNbtBudget extends NBTSizeTracker {
    private static final long MIB = 1024L * 1024L;
    private long remainingBits;
    private final Deque<String> path;

    public SchematicNbtBudget(long bytes) {
        this(bytes, false);
    }

    public SchematicNbtBudget(long bytes, boolean streamSections) {
        super(bytes);
        path = streamSections ? new ArrayDeque<>() : null;
        remainingBits = Math.min(bytes, Long.MAX_VALUE / 8) * 8;
    }

    public boolean streamsSections() {
        return path != null;
    }

    public boolean isBlockStates(byte type, String key) {
        return type == 12 && "BlockStates".equals(key) && path.size() == 2
                && "Regions".equals(path.peekFirst());
    }

    public void enter(String key) {
        path.addLast(key);
    }

    public void leave() {
        path.removeLast();
    }

    public long remainingBytes() {
        return remainingBits / 8;
    }

    public static long availableBytes(long maximumHeap, long committedHeap, long freeCommittedHeap) {
        long headroom = maximumHeap - (committedHeap - freeCommittedHeap);
        return Math.max(0L, Math.min(headroom / 2, headroom - 64 * MIB));
    }

    public void checkArrayLength(int length, int elementBits) {
        if (length < 0 || length > remainingBits / elementBits) throw new LimitExceeded();
    }

    public void accountListCapacity(int length) {
        checkArrayLength(length, 32);
        // Guava reserves extra slots. Budget eight bytes per reference, including those slots.
        long capacity = 5L + length + length / 10;
        long bits = capacity * 64;
        if (bits > remainingBits) throw new LimitExceeded();
        read(bits - length * 32L);
    }

    public void checkSpongeConversion(NBTTagCompound tag, boolean pagedBacking) throws IOException {
        if (!tag.hasKey("BlockData", 7) || !tag.hasKey("Palette", 10)) return;
        int width = tag.getInteger("Width");
        int height = tag.getInteger("Height");
        int length = tag.getInteger("Length");
        if (width <= 0 || height <= 0 || length <= 0) return;

        byte[] encoded = tag.getByteArray("BlockData");
        long plane = (long) width * height;
        // Each declared block needs at least one byte in the Sponge varint stream.
        if (plane > encoded.length / length) throw new LimitExceeded();
        long blocks = plane * length;
        int paletteSize = tag.getCompoundTag("Palette").getKeySet().size();
        if (paletteSize == 0) throw new LimitExceeded();
        int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(paletteSize - 1));
        long packedBytes = ((blocks * bits + 63) / 64) * Long.BYTES;
        long countBytes = (1L << bits) * Long.BYTES;
        if ((pagedBacking ? 2 * packedBytes : packedBytes) + countBytes > remainingBytes()) throw new LimitExceeded();

        int cursor = 0;
        for (long block = 0; block < blocks; block++) {
            long id = 0;
            int shift = 0;
            int next;
            do {
                if (cursor == encoded.length || shift == 35) throw new IOException("Invalid Sponge block data");
                next = encoded[cursor++] & 255;
                id |= (long) (next & 127) << shift;
                shift += 7;
            } while ((next & 128) != 0);
            if (id >= paletteSize) throw new IOException("Sponge block ID outside palette: " + id);
        }
    }

    public void checkSchematicaConversion(NBTTagCompound tag) throws IOException {
        if (!tag.hasKey("Blocks", 7) || !tag.hasKey("Data", 7)) return;
        int width = tag.getShort("Width");
        int height = tag.getShort("Height");
        int length = tag.getShort("Length");
        if (width <= 0 || height <= 0 || length <= 0) return;

        long volume = (long) width * height * length;
        if (volume > Integer.MAX_VALUE) throw new LimitExceeded();
        if (tag.getByteArray("Blocks").length != volume || tag.getByteArray("Data").length != volume) {
            throw new IOException("Schematica block arrays do not match the declared dimensions");
        }
        boolean extended = tag.hasKey("AddBlocks", 7);
        if (extended && tag.getByteArray("AddBlocks").length != (volume + 1) / 2) {
            throw new IOException("Schematica AddBlocks array does not match the declared dimensions");
        }
        // Palette growth can temporarily retain both old and new packed arrays.
        int bits = extended ? 16 : 12;
        long packedBytes = ((volume * bits + 63) / 64) * Long.BYTES;
        if (2 * packedBytes > remainingBytes()) throw new LimitExceeded();
    }

    @Override
    public void read(long bits) {
        if (bits < 0 || bits > remainingBits) throw new LimitExceeded();
        remainingBits -= bits;
    }

    public static final class LimitExceeded extends RuntimeException {}
}
