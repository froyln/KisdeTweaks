import java.io.IOException;
import net.minecraft.nbt.NbtCompound;
import xyz.kisde.kisdetweaks.util.SchematicNbtBudget;

public class SchematicNbtBudgetTest {
    public static void main(String[] args) throws IOException {
        long mib = 1024L * 1024L;
        assert SchematicNbtBudget.availableBytes(256 * mib, 128 * mib, 64 * mib) == 96 * mib;
        assert SchematicNbtBudget.availableBytes(256 * mib, 224 * mib, 32 * mib) == 0;

        SchematicNbtBudget budget = new SchematicNbtBudget(16);
        budget.checkArrayLength(2, 64);
        rejects(() -> budget.checkArrayLength(1 << 28, 64));
        rejects(() -> budget.checkArrayLength(-1, 64));
        budget.read(64);
        rejects(() -> budget.checkArrayLength(3, 32));
        budget.checkArrayLength(8, 8);
        budget.read(64);
        rejects(() -> budget.read(1));

        SchematicNbtBudget list = new SchematicNbtBudget(128);
        rejects(() -> list.accountListCapacity(11));
        rejects(() -> list.accountListCapacity(-1));
        list.accountListCapacity(10);
        list.read(10 * 32L);
        assert list.remainingBytes() == 0;

        NbtCompound sponge = new NbtCompound();
        sponge.putInt("Width", 1);
        sponge.putInt("Height", 1);
        sponge.putInt("Length", 1);
        NbtCompound palette = new NbtCompound();
        for (int id = 0; id <= 128; id++) palette.putInt("state" + id, id);
        sponge.put("Palette", palette);
        SchematicNbtBudget conversion = new SchematicNbtBudget(4096);
        sponge.putByteArray("BlockData", new byte[]{(byte) 128, 1});
        conversion.checkSpongeConversion(sponge, false);
        rejectsSpongeData(conversion, sponge, new byte[]{(byte) 128});
        rejectsSpongeData(conversion, sponge, new byte[]{(byte) 129, 1});
        rejectsSpongeData(conversion, sponge, new byte[]{-1, -1, -1, -1, -1, 0});

        NbtCompound legacy = new NbtCompound();
        legacy.putShort("Width", (short) 1);
        legacy.putShort("Height", (short) 1);
        legacy.putShort("Length", (short) 1);
        legacy.putByteArray("Blocks", new byte[1]);
        legacy.putByteArray("Data", new byte[1]);
        legacy.putByteArray("AddBlocks", new byte[1]);
        conversion.checkSchematicaConversion(legacy);
        legacy.putShort("Length", (short) 3);
        try {
            conversion.checkSchematicaConversion(legacy);
            throw new AssertionError("Expected a Schematica dimension mismatch to be rejected");
        } catch (IOException expected) {
        }
    }

    private static void rejectsSpongeData(SchematicNbtBudget budget, NbtCompound tag, byte[] data) {
        tag.putByteArray("BlockData", data);
        try {
            budget.checkSpongeConversion(tag, false);
            throw new AssertionError("Expected malformed Sponge block data to be rejected");
        } catch (IOException expected) {
        }
    }

    private static void rejects(Runnable check) {
        try {
            check.run();
            throw new AssertionError("Expected NBT budget rejection");
        } catch (SchematicNbtBudget.LimitExceeded expected) {
            // The rejected allocation does not consume the budget.
        }
    }
}
