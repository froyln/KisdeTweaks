package xyz.kisde.kisdetweaks.util;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.renderer.chunk.RenderChunk;

public final class DeferredSchematicRebuilds {
    private static final ClassValue<MethodHandle> BUILD_IMMEDIATELY = findBuildMethod("updateChunkNow");
    private static final ClassValue<MethodHandle> QUEUE_BUILD = findBuildMethod("updateChunkLater");

    private DeferredSchematicRebuilds() {}

    private static ClassValue<MethodHandle> findBuildMethod(String method) {
        return new ClassValue<MethodHandle>() {
            @Override
            protected MethodHandle computeValue(Class<?> dispatcher) {
                try {
                    Class<?> chunk = Class.forName("fi.dy.masa.litematica.render.schematic.RenderChunkSchematicVbo",
                            false, dispatcher.getClassLoader());
                    return MethodHandles.publicLookup().findVirtual(dispatcher, method,
                            MethodType.methodType(boolean.class, chunk))
                            .asType(MethodType.methodType(boolean.class, Object.class, RenderChunk.class));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("Cannot resolve Litematica rebuild method " + method, e);
                }
            }
        };
    }

    public static boolean buildImmediately(Object dispatcher, RenderChunk chunk) {
        return submit(BUILD_IMMEDIATELY, dispatcher, chunk);
    }

    public static boolean queueBuild(Object dispatcher, RenderChunk chunk) {
        return submit(QUEUE_BUILD, dispatcher, chunk);
    }

    private static boolean submit(ClassValue<MethodHandle> method, Object dispatcher, RenderChunk chunk) {
        try {
            return (boolean) method.get(dispatcher.getClass()).invokeExact(dispatcher, chunk);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException("Unexpected exception from Litematica rebuild method", e);
        }
    }

    public static Iterator<?> consumeWithin(Iterator<?> pending, long started, long budgetNanos) {
        return new Iterator<Object>() {
            private boolean processed;
            private boolean expired;

            @Override
            public boolean hasNext() {
                if (processed) {
                    pending.remove();
                    processed = false;
                    expired = System.nanoTime() - started >= budgetNanos;
                }
                return !expired && pending.hasNext();
            }

            @Override
            public Object next() {
                Object entry = pending.next();
                processed = true;
                return entry;
            }
        };
    }

    public static <T> Iterator<T> ready(Set<T> pending, Predicate<T> defer) {
        ArrayList<T> ready = new ArrayList<>();
        for (T entry : pending) {
            if (!defer.test(entry)) ready.add(entry);
        }
        Iterator<T> entries = ready.iterator();
        return new Iterator<T>() {
            private T current;

            @Override
            public boolean hasNext() {
                return entries.hasNext();
            }

            @Override
            public T next() {
                current = entries.next();
                return current;
            }

            @Override
            public void remove() {
                entries.remove();
                pending.remove(current);
            }
        };
    }
}
