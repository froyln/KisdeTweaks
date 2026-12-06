import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.SettableFuture;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import xyz.kisde.kisdetweaks.config.Configs.Optimizations;
import xyz.kisde.kisdetweaks.mixins.Optimizations.MixinLitematicaWorkerRecovery;
import xyz.kisde.kisdetweaks.util.SchematicBuildRecovery.DrainedUploadFailure;

public class LitematicaUploadDrainTest {
    public static void main(String[] args) throws Exception {
        Method drain = MixinLitematicaWorkerRecovery.class.getDeclaredMethod("kisdetweaks$drainUploads", Iterable.class);
        drain.setAccessible(true);
        Object mixin = new MixinLitematicaWorkerRecovery() {};
        Optimizations.LITEMATICA_QUEUED_NEAR_REBUILDS.setBooleanValue(true);
        SettableFuture<Object> first = SettableFuture.create();
        SettableFuture<Object> second = SettableFuture.create();
        ListenableFuture<?> batch = (ListenableFuture<?>) drain.invoke(mixin, Arrays.asList(first, second));
        IllegalStateException failure = new IllegalStateException("test upload failure");
        first.setException(failure);
        assert !batch.isDone();
        second.set(null);
        assert batch.isDone();
        try {
            batch.get();
            throw new AssertionError("Expected upload failure");
        } catch (ExecutionException e) {
            assert e.getCause() instanceof DrainedUploadFailure;
            assert e.getCause().getCause() == failure;
        }

        first = SettableFuture.create();
        second = SettableFuture.create();
        batch = (ListenableFuture<?>) drain.invoke(mixin, Arrays.asList(first, second));
        first.set("first");
        second.set("second");
        assert batch.get().equals(Arrays.asList("first", "second"));

        Optimizations.LITEMATICA_QUEUED_NEAR_REBUILDS.setBooleanValue(false);
        Optimizations.LITEMATICA_SMOOTH_MOVING.setBooleanValue(true);
        first = SettableFuture.create();
        second = SettableFuture.create();
        batch = (ListenableFuture<?>) drain.invoke(mixin, Arrays.asList(first, second));
        first.setException(failure);
        assert !batch.isDone();
        second.set(null);
        assert batch.isDone();

        Optimizations.ENABLED.setBooleanValue(false);
        first = SettableFuture.create();
        second = SettableFuture.create();
        batch = (ListenableFuture<?>) drain.invoke(mixin, Arrays.asList(first, second));
        first.setException(failure);
        assert batch.isDone();
        assert !second.isDone();
    }
}
