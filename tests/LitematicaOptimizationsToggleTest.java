import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.FrameTimer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import xyz.kisde.kisdetweaks.config.Configs.Optimizations;
import xyz.kisde.kisdetweaks.mixins.Optimizations.MixinLitematicaPlacementQueue;
import xyz.kisde.kisdetweaks.mixins.Optimizations.MixinLitematicaRenderGlobal;
import xyz.kisde.kisdetweaks.mixins.Optimizations.MixinLitematicaRenderDispatcher;

public class LitematicaOptimizationsToggleTest {
    public static void main(String[] args) throws Exception {
        assert Optimizations.ENABLED.getBooleanValue();
        assert Optimizations.LITEMATICA_BATCH_DRAWING.getBooleanValue();
        assert Optimizations.LITEMATICA_COMPLETE_MOVING_COPY.getBooleanValue();
        assert Optimizations.LITEMATICA_COMPACT_STORAGE.getBooleanValue();
        assert Optimizations.LITEMATICA_CATCH_UP_BUDGET.getIntegerValue() == 8;
        Optimizations.LITEMATICA_SMOOTH_MOVING.setBooleanValue(false);
        Optimizations.LITEMATICA_ADAPTIVE_PLACEMENT_BUDGET.setBooleanValue(false);
        Optimizations.LITEMATICA_QUEUED_NEAR_REBUILDS.setBooleanValue(true);
        Optimizations.LITEMATICA_BUILD_THREADS.setIntegerValue(1);
        Optimizations.LITEMATICA_CATCH_UP_BUDGET.setIntegerValue(8);

        Method nearby = MixinLitematicaRenderGlobal.class.getDeclaredMethod(
                "kisdetweaks$queueNearbyRebuilds", double.class);
        nearby.setAccessible(true);
        Object renderer = new MixinLitematicaRenderGlobal() {
            @Override
            public boolean renderBlock(IBlockState state, BlockPos pos, IBlockAccess schematic, BufferBuilder buffer) {
                throw new AssertionError("The toggle test does not render blocks");
            }
        };
        Method budget = MixinLitematicaPlacementQueue.class.getDeclaredMethod("kisdetweaks$placementBudget", long.class);
        budget.setAccessible(true);
        Object placements = new MixinLitematicaPlacementQueue() {};

        assert (Double) nearby.invoke(renderer, 1024.0) == 1024.0;
        Field workers = MixinLitematicaRenderGlobal.class.getDeclaredField("kisdetweaks$hasBackgroundWorkers");
        workers.setAccessible(true);
        workers.setBoolean(renderer, true);
        assert (Double) nearby.invoke(renderer, 1024.0) == 0.0;
        assert (Long) budget.invoke(placements, 45000000L) == 8000000L;
        assert Optimizations.buildThreads() == 1;
        Field rebuildAfterUnload = MixinLitematicaPlacementQueue.class.getDeclaredField("kisdetweaks$rebuildAfterUnload");
        rebuildAfterUnload.setAccessible(true);
        rebuildAfterUnload.setBoolean(placements, true);
        assert (Long) budget.invoke(placements, 45000000L) == Long.MAX_VALUE;
        assert (Long) budget.invoke(placements, 45000000L) == 8000000L;

        Optimizations.ENABLED.setBooleanValue(false);
        assert (Double) nearby.invoke(renderer, 1024.0) == 1024.0;
        assert (Long) budget.invoke(placements, 45000000L) == 45000000L;
        assert Optimizations.buildThreads() == 0;
        assert Optimizations.LITEMATICA_QUEUED_NEAR_REBUILDS.getBooleanValue();
        assert Optimizations.LITEMATICA_BUILD_THREADS.getIntegerValue() == 1;

        Optimizations.ENABLED.setBooleanValue(true);
        assert (Double) nearby.invoke(renderer, 1024.0) == 0.0;
        assert (Long) budget.invoke(placements, 45000000L) == 8000000L;
        assert Optimizations.buildThreads() == 1;

        Method startThreshold = MixinLitematicaRenderDispatcher.class.getDeclaredMethod(
                "kisdetweaks$workerStartThreshold", int.class);
        startThreshold.setAccessible(true);
        Object dispatcher = new MixinLitematicaRenderDispatcher() {};
        Optimizations.LITEMATICA_BUILD_THREADS.setIntegerValue(-1);
        assert (Double) nearby.invoke(renderer, 1024.0) == 1024.0;
        assert (Integer) startThreshold.invoke(dispatcher, 1) == 1;
        Optimizations.LITEMATICA_BUILD_THREADS.setIntegerValue(0);
        assert (Double) nearby.invoke(renderer, 1024.0) == 0.0;
        assert (Integer) startThreshold.invoke(dispatcher, 1) == 0;
        Optimizations.LITEMATICA_QUEUED_NEAR_REBUILDS.setBooleanValue(false);
        assert (Integer) startThreshold.invoke(dispatcher, 1) == 1;

        Method recentFrame = MixinLitematicaPlacementQueue.class.getDeclaredMethod("kisdetweaks$recentFrameCost", FrameTimer.class);
        recentFrame.setAccessible(true);
        FrameTimer timer = new FrameTimer();
        for (int i = 0; i < 239; i++) timer.addFrame(4_000_000L);
        timer.addFrame(30_000_000L);
        timer.addFrame(4_000_000L);
        assert (Long) recentFrame.invoke(null, timer) == 30_000_000L;
        for (int i = 0; i < 3; i++) timer.addFrame(4_000_000L);
        assert (Long) recentFrame.invoke(null, timer) == 4_000_000L;

        Optimizations.LITEMATICA_ADAPTIVE_PLACEMENT_BUDGET.setBooleanValue(true);
        Field started = MixinLitematicaPlacementQueue.class.getDeclaredField("kisdetweaks$adaptiveStarted");
        Field limit = MixinLitematicaPlacementQueue.class.getDeclaredField("kisdetweaks$adaptiveBudget");
        started.setAccessible(true);
        limit.setAccessible(true);
        limit.setLong(placements, 1000000000L);
        started.setLong(placements, System.nanoTime() + 1000000000L);
        assert (Long) budget.invoke(placements, 45000000L) == Long.MAX_VALUE;
        started.setLong(placements, System.nanoTime() - 2000000000L);
        assert (Long) budget.invoke(placements, 45000000L) == 0L;
    }
}
