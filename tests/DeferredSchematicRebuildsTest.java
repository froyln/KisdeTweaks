import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import xyz.kisde.kisdetweaks.util.DeferredSchematicRebuilds;

public class DeferredSchematicRebuildsTest {
    public static void main(String[] args) {
        Set<Integer> pending = new LinkedHashSet<>(Arrays.asList(1, 2, 3, 4));
        Iterator<Integer> ready = DeferredSchematicRebuilds.ready(pending, chunk -> chunk % 2 != 0);
        assert ready.next() == 2;
        ready.remove();
        assert ready.next() == 4;
        assert !ready.hasNext();
        assert pending.equals(new LinkedHashSet<>(Arrays.asList(1, 3, 4)));

        Iterator<Integer> settled = DeferredSchematicRebuilds.ready(pending, chunk -> false);
        assert settled.next() == 1;
        settled.remove();
        assert settled.next() == 3;
        settled.remove();
        assert settled.next() == 4;
        settled.remove();
        assert pending.isEmpty();

        pending.addAll(Arrays.asList(5, 6, 7));
        Iterator<?> expired = DeferredSchematicRebuilds.consumeWithin(pending.iterator(), System.nanoTime(), 0);
        assert expired.hasNext() && expired.next().equals(5);
        assert !expired.hasNext() && !expired.hasNext();
        assert pending.equals(new LinkedHashSet<>(Arrays.asList(6, 7)));
        Iterator<?> nextTick = DeferredSchematicRebuilds.consumeWithin(pending.iterator(), System.nanoTime(), Long.MAX_VALUE);
        while (nextTick.hasNext()) nextTick.next();
        assert pending.isEmpty();
    }
}
