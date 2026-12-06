import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.launchwrapper.Launch;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

public class SchematicVertexSnapshotGlTest {
    public static void main(String[] args) throws Exception {
        LitematicaRenderMixinTest.main(new String[0]);
        Launch.classLoader.addClassLoaderExclusion("org.lwjgl.");
        Display.setDisplayMode(new DisplayMode(64, 64));
        Display.create();
        try {
            Launch.classLoader.loadClass("cii").getField("R").setInt(null, GL15.GL_ARRAY_BUFFER);
            Class<?> format = Launch.classLoader.loadClass("cea");
            Object position = Launch.classLoader.loadClass("cdy").getField("e").get(null);
            Class<?> vertexType = Launch.classLoader.loadClass("cdz");
            Object source = vertexType.getConstructor(format).newInstance(position);
            ByteBuffer input = BufferUtils.createByteBuffer(12);
            input.putFloat(1).putFloat(2).putFloat(3).flip();
            vertexType.getMethod("a", ByteBuffer.class).invoke(source, input);
            Class<?> snapshots = Launch.classLoader.loadClass("xyz.kisde.kisdetweaks.util.SchematicVertexSnapshot");
            java.lang.reflect.Method capture = snapshots.getMethod("capture", List.class, long.class);
            assert capture.invoke(null, Collections.singletonList(source), 11L) == null;
            Object snapshot = capture.invoke(null, Collections.singletonList(source), 12L);
            if (snapshot == null) throw new AssertionError("VBO capture failed");
            Object copy = ((List<?>) snapshots.getMethod("buffers").invoke(snapshot)).get(0);
            int id = (Integer) vertexType.getMethod("kisdetweaks$getBufferId").invoke(copy);
            vertexType.getMethod("c").invoke(source);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, id);
            ByteBuffer result = BufferUtils.createByteBuffer(12);
            GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, 0, result);
            assert result.getFloat(0) == 1 && result.getFloat(4) == 2 && result.getFloat(8) == 3;
            snapshots.getMethod("close").invoke(snapshot);
            assert !GL15.glIsBuffer(id);
            System.out.println("VBO snapshot passed OpenGL copy, lifetime, and budget checks");
            checkBatch(format, vertexType);
            checkBatchCacheEviction(format, vertexType);
            checkMovingOverlay(format, vertexType);
        } finally {
            Display.destroy();
        }
    }

    private static void checkMovingOverlay(Class<?> format, Class<?> vertexType) throws Exception {
        ClassLoader loader = Launch.classLoader;
        String render = "fi.dy.masa.litematica.render.schematic.";
        String util = "xyz.kisde.kisdetweaks.util.";
        Class<?> settings = loader.loadClass("xyz.kisde.kisdetweaks.config.Configs$Optimizations");
        Object outlineCulling = settings.getField("LITEMATICA_REDUCE_DISTANT_OUTLINES").get(null);
        outlineCulling.getClass().getMethod("setBooleanValue", boolean.class).invoke(outlineCulling, false);
        Object positionColor = loader.loadClass("cdy").getField("f").get(null);
        Object buffer = vertexType.getConstructor(format).newInstance(positionColor);
        ByteBuffer quad = BufferUtils.createByteBuffer(64);
        for (float[] point : new float[][]{{0, 0}, {1, 0}, {1, 1}, {0, 1}}) {
            quad.putFloat(point[0]).putFloat(point[1]).putFloat(0).putInt(-1);
        }
        quad.flip();
        vertexType.getMethod("a", ByteBuffer.class).invoke(buffer, quad);
        Object outlineBuffer = vertexType.getConstructor(format).newInstance(positionColor);
        ByteBuffer line = BufferUtils.createByteBuffer(32);
        line.putFloat(0).putFloat(0.5F).putFloat(0).putInt(-1);
        line.putFloat(1).putFloat(0.5F).putFloat(0).putInt(-1).flip();
        vertexType.getMethod("a", ByteBuffer.class).invoke(outlineBuffer, line);
        int outlineId = (Integer) vertexType.getMethod("kisdetweaks$getBufferId").invoke(outlineBuffer);
        Class<?> pos = loader.loadClass("et");
        Object origin = pos.getConstructor(int.class, int.class, int.class).newInstance(0, 0, 0);
        Object destination = pos.getConstructor(int.class, int.class, int.class).newInstance(2, 0, 0);
        Class<?> meshType = loader.loadClass(util + "SchematicMovingMesh");
        java.lang.reflect.Constructor<?> part = loader.loadClass(meshType.getName() + "$Part")
                .getDeclaredConstructor(pos, loader.loadClass("amm"), vertexType, int.class);
        part.setAccessible(true);
        Object mesh = meshType.getMethod("own", List.class).invoke(null,
                Arrays.asList(part.newInstance(origin, null, buffer, GL11.GL_QUADS),
                        part.newInstance(origin, null, outlineBuffer, GL11.GL_LINES)));
        Class<?> preview = loader.loadClass(util + "SchematicMotionPreview");
        Class<?> trackerType = loader.loadClass(util + "SchematicPlacementMotion");
        Object tracker = trackerType.getConstructor().newInstance();
        Object move = trackerType.getMethod("move", Object.class, pos, pos, long.class)
                .invoke(tracker, new Object(), origin, destination, 0L);
        setPreviewField(preview, "mesh", mesh);
        setPreviewField(preview, "move", move);
        setPreviewField(preview, "affectedColumns", Collections.emptySet());
        try {
            Class<?> vbo = loader.loadClass(render + "VboRenderListSchematic");
            Object container = vbo.getConstructor().newInstance();
            vbo.getMethod("a", double.class, double.class, double.class).invoke(container, 0.0, 0.0, 0.0);
            Class<?> overlay = loader.loadClass(render + "RenderChunkSchematicVbo$OverlayRenderType");
            GL11.glViewport(0, 0, 64, 64);
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glLoadIdentity();
            GL11.glOrtho(0, 4, 0, 4, -1, 1);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glLoadIdentity();
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
            GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
            vbo.getMethod("renderBlockOverlays", overlay).invoke(container, overlay.getField("QUAD").get(null));
            ByteBuffer pixels = BufferUtils.createByteBuffer(4);
            GL11.glReadPixels(40, 8, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            assert (pixels.get(0) & 255) == 255 : "Missing translated overlay";
            GL11.glReadPixels(8, 8, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            assert pixels.get(0) == 0 : "Overlay remained at the source";

            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            vbo.getMethod("renderBlockOverlays", overlay).invoke(container, overlay.getField("OUTLINE").get(null));
            ByteBuffer linePixels = BufferUtils.createByteBuffer(12);
            GL11.glReadPixels(40, 7, 1, 3, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, linePixels);
            assert linePixels.get(0) != 0 || linePixels.get(4) != 0 || linePixels.get(8) != 0 : "Missing translated outline";
            GL11.glReadPixels(8, 7, 1, 3, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, linePixels);
            assert linePixels.get(0) == 0 && linePixels.get(4) == 0 && linePixels.get(8) == 0 : "Outline remained at the source";
            GL11.glReadPixels(40, 4, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            assert pixels.get(0) == 0 : "Outline pass drew the filled overlay";

            Class<?> cameraType = loader.loadClass("bxy");
            Object camera = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{cameraType},
                    (proxy, method, args) -> {
                        Object bounds = args[0];
                        assert bounds.getClass().getField("a").getDouble(bounds) == 1 : "Wrong translated minimum X";
                        assert bounds.getClass().getField("d").getDouble(bounds) == 19 : "Wrong translated maximum X";
                        return false;
                    });
            preview.getMethod("setFrustum", cameraType).invoke(null, camera);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            vbo.getMethod("renderBlockOverlays", overlay).invoke(container, overlay.getField("QUAD").get(null));
            GL11.glReadPixels(40, 8, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            assert pixels.get(0) == 0 : "Overlay outside the frustum was drawn";
            assert GL11.glGetError() == GL11.GL_NO_ERROR;
        } finally {
            GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
            GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
            preview.getMethod("resetRenderer").invoke(null);
        }
        assert !GL15.glIsBuffer(outlineId);
        System.out.println("Packaged moving overlays passed OpenGL outline, fill, frustum and release checks");
    }

    private static void setPreviewField(Class<?> preview, String name, Object value) throws Exception {
        java.lang.reflect.Field field = preview.getDeclaredField(name);
        field.setAccessible(true);
        field.set(null, value);
    }

    private static void checkBatch(Class<?> format, Class<?> vertexType) throws Exception {
        Object blockFormat = Launch.classLoader.loadClass("cdy").getField("a").get(null);
        Object first = uploadQuad(format, vertexType, blockFormat, 2.5F, 41);
        Object second = uploadQuad(format, vertexType, blockFormat, 1.5F, 53);
        Class<?> pos = Launch.classLoader.loadClass("et");
        Object anchor = pos.getConstructor(int.class, int.class, int.class).newInstance(-64, 64, 0);
        Object firstOrigin = pos.getConstructor(int.class, int.class, int.class).newInstance(-32, 64, 0);
        Object secondOrigin = pos.getConstructor(int.class, int.class, int.class).newInstance(-16, 80, 16);
        Class<?> batchType = Launch.classLoader.loadClass("xyz.kisde.kisdetweaks.util.SchematicVertexBatch");
        Class<?> sourceType = Launch.classLoader.loadClass(batchType.getName() + "$Source");
        java.lang.reflect.Constructor<?> source = sourceType.getConstructor(vertexType, pos);
        List<?> sources = Arrays.asList(source.newInstance(first, firstOrigin), source.newInstance(second, secondOrigin));
        java.lang.reflect.Method merge = batchType.getMethod("merge", List.class, pos, int.class);
        assert merge.invoke(null, sources, anchor, 223) == null;
        int originalBinding = (Integer) vertexType.getMethod("kisdetweaks$getBufferId").invoke(first);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, originalBinding);
        Object batch = merge.invoke(null, sources, anchor, 224);
        if (batch == null) throw new AssertionError("Batch merge failed");
        assert org.lwjgl.opengl.GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING) == originalBinding;
        assert (Integer) vertexType.getMethod("kisdetweaks$getVertexCount").invoke(batch) == 8;
        int id = (Integer) vertexType.getMethod("kisdetweaks$getBufferId").invoke(batch);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, id);
        ByteBuffer packed = BufferUtils.createByteBuffer(224);
        GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, 0, packed);
        assert packed.getFloat(0) == 34.5F && packed.getFloat(4) == 2.0F && packed.getFloat(8) == 3.0F;
        assert packed.getFloat(112) == 49.5F && packed.getFloat(116) == 18.0F && packed.getFloat(120) == 19.0F;
        assert packed.getInt(12) == 41 && packed.getInt(124) == 53;
        assert packed.getInt(16) == 117 && packed.getInt(20) == 123 && packed.getInt(24) == 987;
        int secondId = (Integer) vertexType.getMethod("kisdetweaks$getBufferId").invoke(second);
        checkBatchPixels(originalBinding, secondId, id);
        for (Object buffer : Arrays.asList(first, second, batch)) vertexType.getMethod("c").invoke(buffer);
        assert !GL15.glIsBuffer(id);
        System.out.println("VBO batch passed coordinate, payload, budget and binding checks");
    }

    private static void checkBatchPixels(int first, int second, int batch) {
        GL11.glViewport(0, 0, 64, 64);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(0, 64, 0, 32, -32, 32);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();
        GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
        GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
        try {
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glPushMatrix();
            GL11.glTranslated(32, 0, 0);
            drawTestBatch(first, 4);
            GL11.glPopMatrix();
            GL11.glPushMatrix();
            GL11.glTranslated(48, 16, 16);
            drawTestBatch(second, 4);
            GL11.glPopMatrix();
            ByteBuffer separate = BufferUtils.createByteBuffer(64 * 64 * 4);
            GL11.glReadPixels(0, 0, 64, 64, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, separate);

            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            drawTestBatch(batch, 8);
            ByteBuffer merged = BufferUtils.createByteBuffer(separate.capacity());
            GL11.glReadPixels(0, 0, 64, 64, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, merged);
            assert separate.get((8 * 64 + 36) * 4) == 41 : "First baseline quad did not draw";
            assert separate.get((40 * 64 + 51) * 4) == 53 : "Second baseline quad did not draw";
            assert separate.equals(merged) : "The batch changed the rendered pixels";
            assert GL11.glGetError() == GL11.GL_NO_ERROR;
        } finally {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
            GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
        }
        System.out.println("VBO batch matched separate draws pixel-for-pixel");
    }

    private static void drawTestBatch(int buffer, int vertices) {
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        GL11.glVertexPointer(3, GL11.GL_FLOAT, 28, 0L);
        GL11.glColorPointer(4, GL11.GL_UNSIGNED_BYTE, 28, 12L);
        GL11.glDrawArrays(GL11.GL_QUADS, 0, vertices);
    }

    @SuppressWarnings("unchecked")
    private static void checkBatchCacheEviction(Class<?> format, Class<?> vertexType) throws Exception {
        ClassLoader loader = Launch.classLoader;
        Class<?> cache = loader.loadClass("xyz.kisde.kisdetweaks.util.SchematicBatchCache");
        Class<?> entry = loader.loadClass(cache.getName() + "$Entry");
        java.lang.reflect.Constructor<?> newEntry = entry.getDeclaredConstructor(vertexType, List.class, int[].class);
        newEntry.setAccessible(true);
        java.lang.reflect.Field cacheField = cache.getDeclaredField("CACHE");
        cacheField.setAccessible(true);
        java.util.Map<Object, Object> layers = (java.util.Map<Object, Object>) cacheField.get(null);
        java.util.Map<Object, Object> entries = new java.util.LinkedHashMap<>();
        Class<?> pos = loader.loadClass("et");
        Object blockFormat = loader.loadClass("cdy").getField("a").get(null);
        Object oldest = uploadQuad(format, vertexType, blockFormat, 0, 0);
        int id = (Integer) vertexType.getMethod("kisdetweaks$getBufferId").invoke(oldest);
        layers.put(loader.loadClass("amm").getEnumConstants()[0], entries);
        try {
            for (int i = 0; i < 12; i++) {
                Object anchor = pos.getConstructor(int.class, int.class, int.class).newInstance(i * 64, 0, 0);
                entries.put(anchor, newEntry.newInstance(i == 0 ? oldest : null, Collections.emptyList(), new int[0]));
            }
            java.lang.reflect.Method evict = cache.getDeclaredMethod("evictInvisible", java.util.Map.class, java.util.Set.class);
            evict.setAccessible(true);
            java.util.Set<Object> visible = new java.util.HashSet<>(entries.keySet());
            assert !(Boolean) evict.invoke(null, entries, visible);
            assert entries.size() == 12 && GL15.glIsBuffer(id);
            if (Runtime.getRuntime().maxMemory() < 48L * 1024 * 1024) {
                cache.getMethod("beginFrame", boolean.class).invoke(null, true);
                assert layers.isEmpty() && !GL15.glIsBuffer(id);
                System.out.println("VBO batch cache released buffers at low heap headroom");
                return;
            }
            visible.remove(entries.keySet().iterator().next());
            assert (Boolean) evict.invoke(null, entries, visible);
            assert entries.size() == 11 && !GL15.glIsBuffer(id);
        } finally {
            cache.getMethod("clear").invoke(null);
        }
        System.out.println("VBO batch cache passed visible-group eviction check");
    }

    private static Object uploadQuad(Class<?> format, Class<?> vertexType, Object blockFormat,
                                     float firstX, int color) throws Exception {
        Object buffer = vertexType.getConstructor(format).newInstance(blockFormat);
        ByteBuffer quad = BufferUtils.createByteBuffer(112);
        for (int[] corner : new int[][]{{0, 0}, {4, 0}, {4, 4}, {0, 4}}) {
            quad.putFloat(firstX + corner[0]).putFloat(2 + corner[1]).putFloat(3)
                    .putInt(color).putInt(117).putInt(123).putInt(987);
        }
        quad.flip();
        vertexType.getMethod("a", ByteBuffer.class).invoke(buffer, quad);
        return buffer;
    }
}
