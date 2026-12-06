import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import java.util.function.Predicate;
import xyz.kisde.kisdetweaks.util.SchematicCompletePreviewCache;

public class CompletePreviewSectionOrderTest {
    public static void main(String[] args) throws Exception {
        BlockPos camera = new BlockPos(-16, 80, 0);
        BlockPos nearButUnloaded = new BlockPos(-16, 80, 0);
        BlockPos closestLoaded = new BlockPos(-32, 80, 0);
        BlockPos fartherLoaded = new BlockPos(80, 80, 64);
        Set<BlockPos> origins = new LinkedHashSet<>(Arrays.asList(fartherLoaded, nearButUnloaded, closestLoaded));
        assert SchematicCompletePreviewCache.nearestUnbuilt(origins, Collections.emptySet(), camera,
                position -> position != nearButUnloaded).equals(closestLoaded);
        assert SchematicCompletePreviewCache.nearestUnbuilt(origins, Collections.singleton(closestLoaded), camera,
                position -> position != nearButUnloaded).equals(fartherLoaded);
        assert SchematicCompletePreviewCache.nearestUnbuilt(origins, Collections.emptySet(), camera,
                position -> false) == null;
        checkEviction(closestLoaded, fartherLoaded);

        Method nearby = SchematicCompletePreviewCache.class.getDeclaredMethod(
                "nearbySections", ChunkPos.class, Set.class, Predicate.class);
        nearby.setAccessible(true);
        ChunkPos near = new ChunkPos(-9, 0);
        ChunkPos far = new ChunkPos(-10, 0);
        Set<ChunkPos> columns = new LinkedHashSet<>(Arrays.asList(near, far));
        Object selected = nearby.invoke(null, new ChunkPos(-1, 0), columns,
                (Predicate<BlockPos>) pos -> pos.getY() == 64);
        assert selected.equals(Collections.singleton(new BlockPos(-144, 64, 0)));
    }

    @SuppressWarnings("unchecked")
    private static void checkEviction(BlockPos visible, BlockPos offscreen) throws Exception {
        Class<?> cache = SchematicCompletePreviewCache.class;
        Class<?> section = Class.forName(cache.getName() + "$CachedSection");
        Constructor<?> constructor = section.getDeclaredConstructor(List.class, long.class);
        constructor.setAccessible(true);
        Field sectionsField = cache.getDeclaredField("SECTIONS");
        Field visibleField = cache.getDeclaredField("VISIBLE");
        Field bytesField = cache.getDeclaredField("bytesUsed");
        sectionsField.setAccessible(true);
        visibleField.setAccessible(true);
        bytesField.setAccessible(true);
        Map<BlockPos, Object> sections = (Map<BlockPos, Object>) sectionsField.get(null);
        ((Set<BlockPos>) visibleField.get(null)).add(visible);
        sections.put(visible, constructor.newInstance(Collections.emptyList(), 12L));
        sections.put(offscreen, constructor.newInstance(Collections.emptyList(), 20L));
        bytesField.setLong(null, 32L);
        Field candidates = cache.getDeclaredField("candidates");
        candidates.setAccessible(true);
        candidates.set(null, Collections.singleton(offscreen));
        Method evict = cache.getDeclaredMethod("evictOffscreen", boolean.class);
        evict.setAccessible(true);
        assert !(Boolean) evict.invoke(null, true);
        candidates.set(null, Collections.emptySet());
        assert (Boolean) evict.invoke(null, true);
        assert sections.keySet().equals(Collections.singleton(visible));
        assert bytesField.getLong(null) == 12L;
        assert !(Boolean) evict.invoke(null, false);

        Field placement = cache.getDeclaredField("placement");
        placement.setAccessible(true);
        placement.set(null, new Object());
        sections.put(offscreen, constructor.newInstance(Collections.emptyList(), 20L));
        bytesField.setLong(null, 32L);
        BlockPos edge = visible.add(15, 15, 15);
        SchematicCompletePreviewCache.invalidate(edge.getX(), edge.getY(), edge.getZ(),
                edge.getX(), edge.getY(), edge.getZ());
        assert sections.keySet().equals(Collections.singleton(offscreen));
        assert bytesField.getLong(null) == 20L;
        Method disableScratch = cache.getDeclaredMethod("disableScratch", Throwable.class);
        disableScratch.setAccessible(true);
        disableScratch.invoke(null, new IllegalStateException("Expected staging failure"));
        Field scratchUnavailable = cache.getDeclaredField("scratchUnavailable");
        scratchUnavailable.setAccessible(true);
        assert scratchUnavailable.getBoolean(null);
        assert sections.keySet().equals(Collections.singleton(offscreen));
        assert bytesField.getLong(null) == 20L;
        SchematicCompletePreviewCache.clear();
    }
}
