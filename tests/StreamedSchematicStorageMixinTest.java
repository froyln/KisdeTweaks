import java.io.BufferedInputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.FileInputStream;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.util.List;
import java.util.stream.Collectors;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;
import java.util.zip.GZIPInputStream;
import net.minecraft.launchwrapper.Launch;

public class StreamedSchematicStorageMixinTest {
    public static void main(String[] args) throws Exception {
        LitematicaRenderMixinTest.main(new String[0]);
        ClassLoader loader = Launch.classLoader;
        Class<?> budgetType = loader.loadClass("xyz.kisde.kisdetweaks.util.SchematicNbtBudget");
        boolean compact = args.length == 1 || !"dense".equals(args[1]);
        Class<?> settings = loader.loadClass("xyz.kisde.kisdetweaks.config.Configs$Optimizations");
        Object setting = settings.getField("LITEMATICA_COMPACT_STORAGE").get(null);
        setting.getClass().getMethod("setBooleanValue", boolean.class).invoke(setting, compact);
        long limit = (compact ? 6L : 24L) * 1024 * 1024;
        Object budget = budgetType.getConstructor(long.class, boolean.class).newInstance(limit, compact);
        Method read = loader.loadClass("gi").getMethod("a", DataInput.class, loader.loadClass("gh"));
        com.sun.management.ThreadMXBean allocations = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long thread = Thread.currentThread().getId();
        List<MemoryPoolMXBean> pools = ManagementFactory.getMemoryPoolMXBeans().stream()
                .filter(pool -> pool.getType() == MemoryType.HEAP).collect(Collectors.toList());
        List<GarbageCollectorMXBean> collectors = ManagementFactory.getGarbageCollectorMXBeans();
        System.gc();
        pools.forEach(MemoryPoolMXBean::resetPeakUsage);
        long baselineHeap = pools.stream().mapToLong(pool -> pool.getUsage().getUsed()).sum();
        long collectionsBefore = collectors.stream().mapToLong(GarbageCollectorMXBean::getCollectionCount).sum();
        long beforeDecode = allocations.getThreadAllocatedBytes(thread);
        Object root;
        try (DataInputStream data = new DataInputStream(new BufferedInputStream(
                new GZIPInputStream(new FileInputStream(args[0]))))) {
            root = read.invoke(null, data, budget);
        }
        long afterDecode = allocations.getThreadAllocatedBytes(thread);
        long peakHeap = pools.stream().mapToLong(pool -> pool.getPeakUsage().getUsed()).sum();
        long collectionsAfter = collectors.stream().mapToLong(GarbageCollectorMXBean::getCollectionCount).sum();
        if (collectionsBefore == collectionsAfter) {
            System.out.printf("Decode JVM peak heap increase without GC: %,d bytes%n", peakHeap - baselineHeap);
        } else {
            System.out.println("GC interrupted the peak heap comparison");
        }
        if (beforeDecode >= 0 && afterDecode >= beforeDecode) {
            System.out.printf("Decode thread allocated %,d bytes%n", afterDecode - beforeDecode);
        }
        Class<?> compound = loader.loadClass("fy");
        Method getCompound = compound.getMethod("p", String.class);
        Object region = getCompound.invoke(getCompound.invoke(root, "Regions"), "sparse");
        Object blockStates = compound.getMethod("c", String.class).invoke(region, "BlockStates");
        Field array = loader.loadClass("gf").getDeclaredField("b");
        array.setAccessible(true);
        long[] marker = (long[]) array.get(blockStates);
        assert marker.length == (compact ? 0 : 1048576);

        Class<?> bitArray = loader.loadClass("fi.dy.masa.litematica.schematic.container.LitematicaBitArray");
        Object data = bitArray.getConstructor(int.class, long.class, long[].class)
                .newInstance(2, 33554432L, marker);
        Method getAt = bitArray.getMethod("getAt", long.class);
        Method backing = bitArray.getMethod("getBackingLongArray");
        long coordinate = 496 + 512L * (248 + 248 * 256);
        assert (Integer) getAt.invoke(data, coordinate) == 1;
        assert (Integer) getAt.invoke(data, coordinate + 1) == 0;
        long payload = marker.length * (long) Long.BYTES;
        if (compact) {
            Field sparseField = bitArray.getDeclaredField("kisdetweaks$sparseWords");
            sparseField.setAccessible(true);
            Object sparse = sparseField.get(data);
            Field pagesField = sparse.getClass().getDeclaredField("pages");
            pagesField.setAccessible(true);
            for (long[] page : (long[][]) pagesField.get(sparse)) {
                if (page != null) payload += page.length * (long) Long.BYTES;
            }
            assert payload > 0 && payload < 1048576;
        }
        long remaining = (Long) budgetType.getMethod("remainingBytes").invoke(budget);
        System.out.printf("Compact Storage %s: retained packed payload %,d bytes, NBT budget charged %,d bytes%n",
                compact ? "on" : "off", payload, limit - remaining);
        if (!compact) return;
        checkOversizedImport(loader, settings);
        checkSave(loader, data, backing, read, budgetType, coordinate);
        checkCopy(loader, bitArray, data, coordinate);
        long[] materialized = (long[]) backing.invoke(data);
        assert materialized.length == 1048576;
        assert (Integer) getAt.invoke(data, coordinate) == 1;
        System.out.println("Streamed schematic passed decode, bit-array transfer and dense materialization checks");
    }

    private static void checkOversizedImport(ClassLoader loader, Class<?> settings) throws Exception {
        Object limit = settings.getField("LITEMATICA_LOAD_MEMORY_LIMIT").get(null);
        limit.getClass().getMethod("setBooleanValue", boolean.class).invoke(limit, true);
        Class<?> output = loader.loadClass("fi.dy.masa.malilib.overlay.message.MessageOutput");
        Object overlay = output.getField("MESSAGE_OVERLAY").get(null);
        Field dispatcher = output.getDeclaredField("stringMessageDispatcher");
        dispatcher.setAccessible(true);
        Object original = dispatcher.get(overlay);
        java.util.concurrent.atomic.AtomicReference<String> message = new java.util.concurrent.atomic.AtomicReference<>();
        Path file = Files.createTempFile("kisdetweaks-oversized-import", ".schem");
        try {
            dispatcher.set(overlay, (java.util.function.BiConsumer<String, Object>) (text, context) -> message.set(text));
            Class<?> type = loader.loadClass("fi.dy.masa.litematica.schematic.SchematicType");
            Method read = type.getMethod("tryCreateSchematicFrom", Path.class);
            writeOversizedTag(file, 7, Integer.MAX_VALUE);
            assert read.invoke(null, file) == null;
            assert message.getAndSet(null) != null;

            Runtime heap = Runtime.getRuntime();
            Class<?> budget = loader.loadClass("xyz.kisde.kisdetweaks.util.SchematicNbtBudget");
            long available = (Long) budget.getMethod("availableBytes", long.class, long.class, long.class)
                    .invoke(null, heap.maxMemory(), heap.totalMemory(), heap.freeMemory());
            int listLength = Math.toIntExact(available / 6);
            assert listLength > 0;
            writeOversizedTag(file, 9, listLength);
            assert read.invoke(null, file) == null;
            assert message.getAndSet(null) != null : "The list capacity guard must dispatch the budget warning";

            try (java.io.DataOutputStream data = new java.io.DataOutputStream(
                    new java.util.zip.GZIPOutputStream(Files.newOutputStream(file)))) {
                data.writeByte(10);
                data.writeUTF("");
                for (String dimension : new String[]{"Width", "Height", "Length"}) {
                    data.writeByte(3);
                    data.writeUTF(dimension);
                    data.writeInt(8192);
                }
                data.writeByte(10);
                data.writeUTF("Palette");
                data.writeByte(3);
                data.writeUTF("minecraft:air");
                data.writeInt(0);
                data.writeByte(0);
                data.writeByte(7);
                data.writeUTF("BlockData");
                data.writeInt(1);
                data.writeByte(0);
                data.writeByte(0);
            }
            assert read.invoke(null, file) == null;
            assert message.get() != null : "The conversion guard must dispatch the budget warning";
        } finally {
            dispatcher.set(overlay, original);
            Files.deleteIfExists(file);
        }
        System.out.println("Oversized import rejected through Litematica's file loader");
    }

    private static void writeOversizedTag(Path file, int tag, int length) throws Exception {
        try (java.io.DataOutputStream data = new java.io.DataOutputStream(
                new java.util.zip.GZIPOutputStream(Files.newOutputStream(file)))) {
            data.writeByte(10);
            data.writeUTF("");
            data.writeByte(tag);
            data.writeUTF("BlockData");
            if (tag == 9) data.writeByte(1);
            data.writeInt(length);
        }
    }

    private static void checkCopy(ClassLoader loader, Class<?> bitArray, Object source, long coordinate)
            throws Exception {
        loader.loadClass("ni").getMethod("c").invoke(null);
        Class<?> sizeType = loader.loadClass("fq");
        Class<?> container = loader.loadClass("fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainerFull");
        Object size = sizeType.getConstructor(int.class, int.class, int.class).newInstance(512, 256, 256);
        long[] marker = (long[]) bitArray.getMethod("kisdetweaks$copySparseBacking").invoke(source);
        Object original = container.getMethod("createContainer", int.class, long[].class, sizeType)
                .invoke(null, 2, marker, size);
        Object copy = container.getMethod("copy").invoke(original);
        Field storage = container.getDeclaredField("storage");
        storage.setAccessible(true);
        Object originalStorage = storage.get(original);
        Object copiedStorage = storage.get(copy);
        Field dense = bitArray.getDeclaredField("longArray");
        dense.setAccessible(true);
        assert dense.get(originalStorage) == null && dense.get(copiedStorage) == null;
        Method getAt = bitArray.getMethod("getAt", long.class);
        bitArray.getMethod("setAt", long.class, int.class).invoke(copiedStorage, coordinate, 0);
        assert (Integer) getAt.invoke(copiedStorage, coordinate) == 0;
        assert (Integer) getAt.invoke(originalStorage, coordinate) == 1;
        checkGrowth(loader, container, bitArray, original, storage, dense, coordinate);
        Object smallSize = sizeType.getConstructor(int.class, int.class, int.class).newInstance(2, 2, 2);
        Object denseOriginal = container.getMethod("createContainer", int.class, long[].class, sizeType)
                .invoke(null, 2, new long[]{5L}, smallSize);
        Object denseCopy = container.getMethod("copy").invoke(denseOriginal);
        long[] denseSourceWords = (long[]) dense.get(storage.get(denseOriginal));
        long[] denseCopyWords = (long[]) dense.get(storage.get(denseCopy));
        assert denseSourceWords != denseCopyWords && denseSourceWords[0] == denseCopyWords[0];
        System.out.println("Native schematic copy preserved sparse storage and independent block edits");
    }

    private static void checkGrowth(ClassLoader loader, Class<?> container, Class<?> bitArray, Object original,
                                    Field storage, Field dense, long coordinate) throws Exception {
        Object compact = loader.loadClass("xyz.kisde.kisdetweaks.config.Configs$Optimizations")
                .getField("LITEMATICA_COMPACT_STORAGE").get(null);
        Method setOption = compact.getClass().getMethod("setBooleanValue", boolean.class);
        setOption.invoke(compact, true);
        try {
            Class<?> paletteType = loader.loadClass(
                    "fi.dy.masa.litematica.schematic.container.ILitematicaBlockStatePalette");
            Class<?> stateType = loader.loadClass("awt");
            Method idFor = paletteType.getMethod("idFor", stateType);
            Method defaultState = loader.loadClass("aow").getMethod("t");
            Class<?> blocks = loader.loadClass("aox");
            Object palette = container.getMethod("getPalette").invoke(original);
            idFor.invoke(palette, defaultState.invoke(blocks.getField("a").get(null)));
            assert (Integer) idFor.invoke(palette, defaultState.invoke(blocks.getField("b").get(null))) == 1;
            Field freedIds = container.getDeclaredField("checkForFreedIds");
            freedIds.setAccessible(true);
            freedIds.setBoolean(original, false);
            long[] counts = (long[]) bitArray.getMethod("getValueCounts").invoke(storage.get(original));
            assert counts[1] > 0 && counts[0] + counts[1] == 33554432L;
            container.getMethod("onResize", int.class, stateType, paletteType)
                    .invoke(original, 3, defaultState.invoke(blocks.getField("w").get(null)), palette);
            Object grown = storage.get(original);
            assert dense.get(grown) == null;
            assert (Integer) bitArray.getMethod("getAt", long.class).invoke(grown, coordinate) == 1;
            long[] grownCounts = (long[]) bitArray.getMethod("getValueCounts").invoke(grown);
            assert grownCounts[0] == counts[0] && grownCounts[1] == counts[1];
            System.out.println("Native palette growth retained paged backing and palette IDs");
        } finally {
            setOption.invoke(compact, false);
        }
    }

    private static void checkSave(ClassLoader loader, Object data, Method backing, Method read, Class<?> budgetType,
                                  long coordinate) throws Exception {
        Class<?> saver = loader.loadClass("xyz.kisde.kisdetweaks.util.StreamedSchematicSave");
        Method save = saver.getMethod("write", Path.class, boolean.class, Supplier.class);
        Class<?> compound = loader.loadClass("fy");
        Class<?> longTag = loader.loadClass("gf");
        Method put = compound.getMethod("a", String.class, loader.loadClass("gn"));
        Supplier<Object> supplier = () -> {
            try {
                long[] marker = (long[]) backing.invoke(data);
                if (marker.length != 0) throw new AssertionError("Save materialized sparse backing");
                Object tag = compound.newInstance();
                put.invoke(tag, "BlockStates", longTag.getConstructor(long[].class).newInstance(marker));
                return tag;
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        };
        Path output = Files.createTempFile("streamed-schematic-test-", ".litematic");
        try {
            save.invoke(null, output, true, supplier);
            byte[] before = Files.readAllBytes(output);
            try {
                save.invoke(null, output, false, supplier);
                throw new AssertionError("Unrequested overwrite");
            } catch (java.lang.reflect.InvocationTargetException e) {
                assert e.getCause() instanceof java.nio.file.FileAlreadyExistsException;
            }
            assert java.util.Arrays.equals(before, Files.readAllBytes(output));
            try {
                save.invoke(null, output, true, (Supplier<Object>) () -> {
                    throw new IllegalStateException("fixture serialization error");
                });
                throw new AssertionError("Expected serialization failure");
            } catch (java.lang.reflect.InvocationTargetException e) {
                assert e.getCause() instanceof IllegalStateException;
            }
            assert java.util.Arrays.equals(before, Files.readAllBytes(output));
            assert !(Boolean) saver.getMethod("active").invoke(null);
            Object denseBudget = budgetType.getConstructor(long.class).newInstance(16L * 1024 * 1024);
            Object root;
            try (DataInputStream input = new DataInputStream(new GZIPInputStream(Files.newInputStream(output)))) {
                root = read.invoke(null, input, denseBudget);
            }
            Object savedArray = compound.getMethod("c", String.class).invoke(root, "BlockStates");
            Field field = longTag.getDeclaredField("b");
            field.setAccessible(true);
            long[] words = (long[]) field.get(savedArray);
            assert words.length == 1048576;
            assert (words[(int) (coordinate / 32)] >>> (coordinate % 32 * 2) & 3) == 1;
        } finally {
            Files.deleteIfExists(output);
        }
    }
}
