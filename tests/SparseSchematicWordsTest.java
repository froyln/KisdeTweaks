import java.util.Arrays;
import java.util.Random;
import xyz.kisde.kisdetweaks.util.SparseSchematicWords;

public class SparseSchematicWordsTest {
    public static void main(String[] args) {
        SparseSchematicWords boundary = SparseSchematicWords.empty(1025);
        long bound = 1025L * 64L / 5;
        long crossing = 512L * 64L / 5;
        boundary.set(crossing, 31, bound, 5, 31);
        boundary.set(crossing + 1, 13, bound, 5, 31);
        long[] counts = boundary.valueCounts(bound, 5, 31);
        assert counts[0] == bound - 2 && counts[31] == 1 && counts[13] == 1;
        SparseSchematicWords widened = SparseSchematicWords.empty((int) ((bound * 6 + 63) / 64));
        int[] copied = {0};
        boundary.forEachNonzero(bound, 5, 31, (index, value) -> {
            copied[0]++;
            widened.set(index, value, bound, 6, 63);
        });
        assert copied[0] == 2;
        assert widened.get(crossing, bound, 6, 63) == 31;
        assert widened.get(crossing + 1, bound, 6, 63) == 13;
        assert widened.get(crossing - 1, bound, 6, 63) == 0;

        int bits = 5;
        long mask = (1L << bits) - 1;
        long[] dense = new long[(1 << 20) + 1];
        long size = dense.length * 64L / bits;
        dense[1] = 0xFEDCBA9876543210L;
        dense[512] = -1L;
        dense[dense.length - 1] = 15;
        SparseSchematicWords sparse = SparseSchematicWords.compact(dense);
        assert sparse != null;
        assert Arrays.equals(dense, sparse.expand());

        Random random = new Random(21);
        long pageBoundary = 512L * 64 / bits;
        for (int i = 0; i < 2000; i++) {
            long index = i < 5 ? pageBoundary + i - 2 : random.nextInt((int) size);
            int value = random.nextInt((int) mask + 1);
            assert sparse.get(index, size, bits, mask) == denseGet(dense, index, bits);
            sparse.set(index, value, size, bits, mask);
            for (int bit = 0; bit < bits; bit++) {
                long offset = index * bits + bit;
                int word = (int) (offset >>> 6);
                long bitMask = 1L << offset;
                dense[word] = (dense[word] & ~bitMask) | ((value & (1 << bit)) == 0 ? 0 : bitMask);
            }
            assert sparse.get(index, size, bits, mask) == value;
        }
        assert Arrays.equals(dense, sparse.expand());
        Arrays.fill(dense, -1L);
        assert SparseSchematicWords.compact(dense) == null;
        assert SparseSchematicWords.compact(new long[512]) == null;
    }

    private static int denseGet(long[] dense, long index, int bits) {
        int value = 0;
        for (int bit = 0; bit < bits; bit++) {
            long offset = index * bits + bit;
            int word = (int) (offset >>> 6);
            value |= ((dense[word] >>> offset) & 1L) << bit;
        }
        return value;
    }
}
