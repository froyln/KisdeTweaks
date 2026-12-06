package xyz.kisde.kisdetweaks.util;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.Arrays;
import org.apache.commons.lang3.Validate;

public final class SparseSchematicWords {
    private static final int PAGE_WORDS = 512;
    static final int MIN_STREAMED_WORDS = 1 << 20;
    private static final long ARRAY_OVERHEAD_BYTES = 24;
    private final long[][] pages;
    private final int length;

    private SparseSchematicWords(int length, long[][] pages) {
        this.length = length;
        this.pages = pages;
    }

    public static int initialPageWords(long packedBits) {
        if (packedBits <= 0 || packedBits > (long) Integer.MAX_VALUE * Long.SIZE) return 0;
        long words = (packedBits + Long.SIZE - 1) / Long.SIZE;
        return words >= MIN_STREAMED_WORDS ? (int) words : 0;
    }

    public static SparseSchematicWords empty(int length) {
        int pageCount = (int) ((length + (long) PAGE_WORDS - 1) / PAGE_WORDS);
        return new SparseSchematicWords(length, new long[pageCount][]);
    }

    public static SparseSchematicWords compact(long[] words) {
        if (words.length < MIN_STREAMED_WORDS) return null;
        int pageCount = (int) ((words.length + (long) PAGE_WORDS - 1) / PAGE_WORDS);
        long[][] pages = new long[pageCount][];
        int occupied = 0;
        for (int page = 0; page < pageCount; page++) {
            int start = page * PAGE_WORDS;
            int end = start + Math.min(PAGE_WORDS, words.length - start);
            for (int i = start; i < end; i++) {
                if (words[i] == 0) continue;
                if (++occupied > pageCount / 4) return null;
                pages[page] = Arrays.copyOfRange(words, start, end);
                break;
            }
        }
        return new SparseSchematicWords(words.length, pages);
    }

    public static Decoded read(DataInput input, int length, long allocationBudget) throws IOException {
        if (length < 0 || allocationBudget < 0) throw new SchematicNbtBudget.LimitExceeded();
        long denseBytes = ARRAY_OVERHEAD_BYTES + (long) length * Long.BYTES;
        if (length < MIN_STREAMED_WORDS) {
            if (denseBytes > allocationBudget) throw new SchematicNbtBudget.LimitExceeded();
            return new Decoded(readDense(input, new long[length], 0), null, denseBytes);
        }

        int pageCount = (int) ((length + (long) PAGE_WORDS - 1) / PAGE_WORDS);
        long retained = ARRAY_OVERHEAD_BYTES + (long) pageCount * Long.BYTES;
        if (retained > allocationBudget) throw new SchematicNbtBudget.LimitExceeded();
        long[][] pages = new long[pageCount][];
        int occupied = 0;
        for (int word = 0; word < length; word++) {
            long value = input.readLong();
            if (value == 0L) continue;
            int page = word / PAGE_WORDS;
            if (pages[page] == null) {
                if (++occupied > pageCount / 4 && denseBytes <= allocationBudget - retained) {
                    long[] dense = new SparseSchematicWords(length, pages).expand();
                    dense[word] = value;
                    return new Decoded(readDense(input, dense, word + 1), null, denseBytes);
                }
                int pageWords = Math.min(PAGE_WORDS, length - page * PAGE_WORDS);
                long extra = ARRAY_OVERHEAD_BYTES + (long) pageWords * Long.BYTES;
                if (extra > allocationBudget - retained) throw new SchematicNbtBudget.LimitExceeded();
                pages[page] = new long[pageWords];
                retained += extra;
            }
            pages[page][word % PAGE_WORDS] = value;
        }
        return new Decoded(null, new SparseSchematicWords(length, pages), retained);
    }

    private static long[] readDense(DataInput input, long[] words, int start) throws IOException {
        for (int i = start; i < words.length; i++) words[i] = input.readLong();
        return words;
    }

    public static final class Decoded {
        public final long[] dense;
        public final SparseSchematicWords sparse;
        public final long retainedBytes;

        private Decoded(long[] dense, SparseSchematicWords sparse, long retainedBytes) {
            this.dense = dense;
            this.sparse = sparse;
            this.retainedBytes = retainedBytes;
        }
    }

    public int get(long index, long size, int bits, long mask) {
        Validate.inclusiveBetween(0L, size - 1, index);
        long offset = index * bits;
        int word = (int) (offset >>> 6);
        int shift = (int) offset & 63;
        long value = read(word) >>> shift;
        if (shift + bits > 64) value |= read(word + 1) << (64 - shift);
        return (int) (value & mask);
    }

    public void set(long index, int value, long size, int bits, long mask) {
        Validate.inclusiveBetween(0L, size - 1, index);
        Validate.inclusiveBetween(0L, mask, value);
        long offset = index * bits;
        int word = (int) (offset >>> 6);
        int shift = (int) offset & 63;
        write(word, (read(word) & ~(mask << shift)) | ((long) value << shift));
        if (shift + bits > 64) {
            int firstBits = 64 - shift;
            write(word + 1, (read(word + 1) & ~(mask >>> firstBits)) | ((long) value >>> firstBits));
        }
    }

    public long[] valueCounts(long size, int bits, long mask) {
        long[] counts = new long[(int) mask + 1];
        counts[0] = size;
        forEachNonzero(size, bits, mask, (index, value) -> {
            counts[0]--;
            counts[value]++;
        });
        return counts;
    }

    public void forEachNonzero(long size, int bits, long mask, EntryVisitor action) {
        long visited = 0;
        for (int page = 0; page < pages.length; page++) {
            long[] words = pages[page];
            if (words == null) continue;
            long firstWord = (long) page * PAGE_WORDS;
            long start = Math.max(visited, firstWord * Long.SIZE / bits);
            long end = Math.min(size, ((firstWord + words.length) * Long.SIZE + bits - 1) / bits);
            for (long index = start; index < end; index++) {
                int value = get(index, size, bits, mask);
                if (value != 0) action.accept(index, value);
            }
            visited = end;
        }
    }

    @FunctionalInterface
    public interface EntryVisitor {
        void accept(long index, int value);
    }

    public SparseSchematicWords copy() {
        long[][] copied = pages.clone();
        for (int i = 0; i < copied.length; i++) {
            if (copied[i] != null) copied[i] = copied[i].clone();
        }
        return new SparseSchematicWords(length, copied);
    }

    public void write(DataOutput output) throws IOException {
        output.writeInt(length);
        for (int word = 0; word < length; word++) output.writeLong(read(word));
    }

    public long[] expand() {
        long[] words = new long[length];
        for (int page = 0; page < pages.length; page++) {
            long[] values = pages[page];
            if (values != null) System.arraycopy(values, 0, words, page * PAGE_WORDS, values.length);
        }
        return words;
    }

    private long read(int word) {
        long[] page = pages[word / PAGE_WORDS];
        return page == null ? 0L : page[word % PAGE_WORDS];
    }

    private void write(int word, long value) {
        int index = word / PAGE_WORDS;
        long[] page = pages[index];
        if (page == null) {
            if (value == 0) return;
            page = new long[Math.min(PAGE_WORDS, length - index * PAGE_WORDS)];
            pages[index] = page;
        }
        page[word % PAGE_WORDS] = value;
    }
}
