import xyz.kisde.kisdetweaks.util.SchematicBuildStats;

public class SchematicBuildStatsTest {
    public static void main(String[] args) {
        long second = 1000000000L;
        long start = System.nanoTime() + 2 * second;
        SchematicBuildStats.reset(start);

        SchematicBuildStats.record(start, start + 12000000L, true, true);
        SchematicBuildStats.record(start, start + 8000000L, false, false);
        String stats = SchematicBuildStats.sample(start + second);
        assert stats.equals(" B/s:2.0 avg:8.0ms main:12.0ms/s skip:50%") : stats;

        String idle = SchematicBuildStats.sample(start + 2 * second);
        assert idle.equals(" B/s:0.0 avg:0.0ms main:0.0ms/s skip:0%") : idle;

        long reload = start + 3 * second;
        SchematicBuildStats.reset(reload);
        assert SchematicBuildStats.sample(reload).isEmpty();
        SchematicBuildStats.record(reload - 1000000L, reload + 1000000L, false, true);
        SchematicBuildStats.record(reload, reload + 6000000L, true, false);
        String afterReload = SchematicBuildStats.sample(reload + second);
        assert afterReload.equals(" B/s:1.0 avg:0.0ms main:6.0ms/s skip:0%") : afterReload;
    }
}
