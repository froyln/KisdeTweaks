import java.io.DataInputStream;
import java.io.EOFException;
import java.io.InputStream;
import java.util.Random;
import java.util.function.IntToLongFunction;
import xyz.kisde.kisdetweaks.util.SchematicNbtBudget;
import xyz.kisde.kisdetweaks.util.SparseSchematicWords;

public class SparseSchematicStreamTest {
    public static void main(String[] args) throws Exception {
        int count = (1 << 20) + 1;
        IntToLongFunction sparsePattern = i -> i == 511 || i == 512 || i == count - 1 ? -i : 0L;
        SparseSchematicWords.Decoded sparse = SparseSchematicWords.read(stream(count, sparsePattern), count, 65536);
        assert sparse.dense == null && sparse.sparse != null;
        assert sparse.retainedBytes < 65536;
        long[] reopened = sparse.sparse.expand();
        for (int i = 0; i < count; i++) assert reopened[i] == sparsePattern.applyAsLong(i);

        IntToLongFunction densePattern = i -> 0x123456789ABCDE00L + i;
        SparseSchematicWords.Decoded dense = SparseSchematicWords.read(stream(count, densePattern),
                count, 16 * 1024 * 1024);
        assert dense.sparse == null && dense.dense != null;
        assert dense.dense.length == count;
        Random random = new Random(9);
        for (int i = 0; i < 4096; i++) {
            int index = random.nextInt(count);
            assert dense.dense[index] == densePattern.applyAsLong(index);
        }

        try {
            SparseSchematicWords.read(stream(count, densePattern), count, 65536);
            throw new AssertionError("Expected allocation rejection");
        } catch (SchematicNbtBudget.LimitExceeded expected) {
            // Dense input cannot use sparse storage to bypass the allocation budget.
        }
        try {
            SparseSchematicWords.read(stream(3, i -> i), 4, 1024);
            throw new AssertionError("Expected EOF");
        } catch (EOFException expected) {
            // Truncated input must not return a partial array.
        }
    }

    private static DataInputStream stream(int words, IntToLongFunction pattern) {
        return new DataInputStream(new InputStream() {
            private int word;
            private int offset;

            @Override
            public int read() {
                if (word == words) return -1;
                int value = (int) (pattern.applyAsLong(word) >>> (56 - offset * 8)) & 255;
                if (++offset == 8) {
                    offset = 0;
                    word++;
                }
                return value;
            }
        });
    }
}
