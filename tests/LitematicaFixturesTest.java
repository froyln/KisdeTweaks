import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtLongArray;

public class LitematicaFixturesTest {
    public static void main(String[] args) throws Exception {
        Path directory = Paths.get(args[0]);
        NbtCompound dense = region(directory, "dense", "dense");
        assert palette(dense, 1, 0, 0).equals("minecraft:stone");
        assert palette(dense, 23, 1, 0).equals("minecraft:glass");
        assert palette(dense, 0, 0, 0).equals("minecraft:air");

        NbtCompound sparse = region(directory, "sparse", "sparse");
        assert words(sparse).length == 1048576;
        assert palette(sparse, 496, 248, 248).equals("minecraft:stone");
        assert palette(sparse, 497, 248, 248).equals("minecraft:air");

        NbtCompound moving = region(directory, "moving", "mixed");
        assert moving.getCompound("Position").getInt("x") == -20;
        assert palette(moving, 0, 1, 0).equals("minecraft:chest");
        assert palette(moving, 15, 1, 15).equals("minecraft:glass");
        assert palette(moving, 16, 1, 16).equals("minecraft:leaves");
        assert palette(moving, 23, 1, 23).equals("minecraft:water");
        assert moving.getList("TileEntities", 10).getCompound(0)
                .getString("id").equals("minecraft:chest");

        NbtCompound neighbor = region(directory, "neighbor", "neighbor");
        assert palette(neighbor, 7, 0, 7).equals("minecraft:stone");
    }

    private static NbtCompound region(Path directory, String file, String name) throws Exception {
        try (InputStream input = Files.newInputStream(directory.resolve(file + ".litematic"))) {
            NbtCompound root = NbtIo.readCompressed(input);
            assert root.getInt("Version") == 4;
            assert root.getInt("MinecraftDataVersion") == 1343;
            assert root.getCompound("Metadata").getInt("RegionCount") == 1;
            return root.getCompound("Regions").getCompound(name);
        }
    }

    private static String palette(NbtCompound region, int x, int y, int z) throws Exception {
        NbtCompound size = region.getCompound("Size");
        long index = x + size.getInt("x") * (z + (long) y * size.getInt("z"));
        net.minecraft.nbt.NbtList palette = region.getList("BlockStatePalette", 10);
        int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(palette.size() - 1));
        long[] words = words(region);
        long offset = index * bits;
        int word = (int) (offset / 64);
        int shift = (int) (offset % 64);
        long value = words[word] >>> shift;
        if (shift + bits > 64) value |= words[word + 1] << (64 - shift);
        return palette.getCompound((int) (value & ((1L << bits) - 1))).getString("Name");
    }

    private static long[] words(NbtCompound region) throws Exception {
        Field data = NbtLongArray.class.getDeclaredField("value");
        data.setAccessible(true);
        return (long[]) data.get(region.get("BlockStates"));
    }
}
