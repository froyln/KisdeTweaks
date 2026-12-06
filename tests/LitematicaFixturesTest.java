import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagLongArray;

public class LitematicaFixturesTest {
    public static void main(String[] args) throws Exception {
        Path directory = Paths.get(args[0]);
        NBTTagCompound dense = region(directory, "dense", "dense");
        assert palette(dense, 1, 0, 0).equals("minecraft:stone");
        assert palette(dense, 23, 1, 0).equals("minecraft:glass");
        assert palette(dense, 0, 0, 0).equals("minecraft:air");

        NBTTagCompound sparse = region(directory, "sparse", "sparse");
        assert words(sparse).length == 1048576;
        assert palette(sparse, 496, 248, 248).equals("minecraft:stone");
        assert palette(sparse, 497, 248, 248).equals("minecraft:air");

        NBTTagCompound moving = region(directory, "moving", "mixed");
        assert moving.getCompoundTag("Position").getInteger("x") == -20;
        assert palette(moving, 0, 1, 0).equals("minecraft:chest");
        assert palette(moving, 15, 1, 15).equals("minecraft:glass");
        assert palette(moving, 16, 1, 16).equals("minecraft:leaves");
        assert palette(moving, 23, 1, 23).equals("minecraft:water");
        assert moving.getTagList("TileEntities", 10).getCompoundTagAt(0)
                .getString("id").equals("minecraft:chest");

        NBTTagCompound neighbor = region(directory, "neighbor", "neighbor");
        assert palette(neighbor, 7, 0, 7).equals("minecraft:stone");
    }

    private static NBTTagCompound region(Path directory, String file, String name) throws Exception {
        try (InputStream input = Files.newInputStream(directory.resolve(file + ".litematic"))) {
            NBTTagCompound root = CompressedStreamTools.readCompressed(input);
            assert root.getInteger("Version") == 4;
            assert root.getInteger("MinecraftDataVersion") == 1343;
            assert root.getCompoundTag("Metadata").getInteger("RegionCount") == 1;
            return root.getCompoundTag("Regions").getCompoundTag(name);
        }
    }

    private static String palette(NBTTagCompound region, int x, int y, int z) throws Exception {
        NBTTagCompound size = region.getCompoundTag("Size");
        long index = x + size.getInteger("x") * (z + (long) y * size.getInteger("z"));
        net.minecraft.nbt.NBTTagList palette = region.getTagList("BlockStatePalette", 10);
        int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(palette.tagCount() - 1));
        long[] words = words(region);
        long offset = index * bits;
        int word = (int) (offset / 64);
        int shift = (int) (offset % 64);
        long value = words[word] >>> shift;
        if (shift + bits > 64) value |= words[word + 1] << (64 - shift);
        return palette.getCompoundTagAt((int) (value & ((1L << bits) - 1))).getString("Name");
    }

    private static long[] words(NBTTagCompound region) throws Exception {
        Field data = NBTTagLongArray.class.getDeclaredField("data");
        data.setAccessible(true);
        return (long[]) data.get(region.getTag("BlockStates"));
    }
}
