import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.HashMap;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.launch.MixinTweaker;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

/** Verifies the packaged optimization hooks with the LiteLoader transformer. */
public class LitematicaRenderMixinTest {
    public static void main(String[] args) throws Exception {
        String[] paths = System.getProperty("java.class.path").split(File.pathSeparator);
        URL[] urls = new URL[paths.length];
        for (int i = 0; i < paths.length; i++) urls[i] = new File(paths[i]).toURI().toURL();
        Launch.classLoader = new LaunchClassLoader(urls);
        Launch.blackboard = new HashMap<>();
        Launch.blackboard.put("TweakClasses", new java.util.ArrayList<String>());
        Launch.blackboard.put("Tweaks", new java.util.ArrayList<Object>());
        MixinTweaker tweaker = new MixinTweaker();
        tweaker.acceptOptions(java.util.Collections.emptyList(), null, null, "litematica-render-test");
        Method phase = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        phase.setAccessible(true);
        phase.invoke(null, MixinEnvironment.Phase.DEFAULT);
        MixinEnvironment.getDefaultEnvironment().setSide(MixinEnvironment.Side.CLIENT);
        assert MixinEnvironment.getCurrentEnvironment().getVersion().startsWith("0.7.") : "Use LiteLoader bundled Mixin 0.7";
        boolean kisdeCarpet = Boolean.getBoolean("kisdetweaks.test.kisdeCarpet");
        if (kisdeCarpet) {
            Mixins.addConfiguration("mixins.bulletcarpet.json");
        }
        Mixins.addConfiguration("mixins.kisdetweaks.optimizations.json");
        Object transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
        if (transformer == null) {
            java.lang.reflect.Constructor<?> constructor = Class.forName("org.spongepowered.asm.mixin.transformer.MixinTransformer").getDeclaredConstructor();
            constructor.setAccessible(true);
            transformer = constructor.newInstance();
        }
        Method transform = transformer.getClass().getMethod("transformClassBytes", String.class, String.class, byte[].class);
        String render = "fi.dy.masa.litematica.render.schematic.";
        String placement = "fi.dy.masa.litematica.schematic.placement.";
        String mainRenderer = render + "RenderGlobalSchematic";
        if (args.length == 0) {
            check(transform, transformer, mainRenderer, "queueNearbyRebuilds", "publishMovingMeshSource", "clearMovingMeshSource",
                    "beginMovingMeshFrame", "skipStaleBlockEntity", "drawDestinationBlockEntities", "invalidatePreparedSections", "readWorkerAvailability", "deferImmediateMovingRebuild", "queueSettledMovingRebuild", "skipMovingRebuilds", "finishMovingMeshFrame");
            check(transform, transformer, render + "ChunkRenderDispatcherLitematica",
                    "limitWorkers", "workerStartThreshold", "boundRebuildBacklog", "showStats", "claimWorkerTask", "pauseTransparencyWhileDraining");
            check(transform, transformer, render + "ChunkRenderWorkerLitematica", "recoverBuild", "drainUploads", "releaseWorkerTask");
            check(transform, transformer, render + "ChunkRenderWorkerLitematica$2", "retryUpload", "clearUploadRetry");
            check(transform, transformer, render + "ChunkRenderContainerSchematic");
            check(transform, transformer, render + "RenderListSchematic", "filterDistantOutlines");
            check(transform, transformer, render + "VboRenderListSchematic", "filterDistantOutlines", "hideLiveMovingMesh", "drawMovingMesh", "drawBatchedLayer", "hideLiveMovingOverlays", "drawMovingOverlays");
            check(transform, transformer, "fi.dy.masa.litematica.schematic.SchematicType", "readNativeSchematic");
            check(transform, transformer, "fi.dy.masa.litematica.schematic.LitematicaSchematic", "writeUpstream");
            check(transform, transformer, placement + "SchematicPlacementManager", "placementBudget", "resetAdaptiveClock", "budgetUnload", "retainDeferredUnloads",
                    "captureOrigin", "captureTranslation", "invalidateOnEdit", "invalidateOnPlacementListChange");
            String placementName = placement + "SchematicPlacement";
            byte[] placementBytes = Launch.classLoader.getClassBytes(placementName);
            ClassReader placementClass = new ClassReader((byte[]) transform.invoke(transformer,
                    placementName, placementName, placementBytes));
            if (!java.util.Arrays.asList(placementClass.getInterfaces()).contains(
                    "xyz/kisde/kisdetweaks/util/SchematicPlacementMotionSource$Origin")) {
                throw new AssertionError("Missing live placement origin bridge");
            }
            check(transform, transformer, "fi.dy.masa.litematica.schematic.container.LitematicaBitArray",
                    "compact", "chooseInitialStorage", "readSparse", "writeSparse", "restoreDense");
            check(transform, transformer, "fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainerFull",
                    "copyBacking", "preserveCopiedPages", "repackIterations", "repackPaletteIds");
            check(transform, transformer, render + "RenderChunkSchematicVbo", "startBuildTimer", "finishBuildTimer", "skipEmptySection", "trackMovingBuild");
            String cacheName = render + "ChunkCacheSchematic";
            byte[] cache = Launch.classLoader.getClassBytes(cacheName);
            ClassReader cacheClass = new ClassReader((byte[]) transform.invoke(transformer, cacheName, cacheName, cache));
            if (!java.util.Arrays.asList(cacheClass.getInterfaces()).contains(
                    "xyz/kisde/kisdetweaks/util/SchematicSectionView")) {
                throw new AssertionError("Missing schematic section view");
            }
        } else if (Launch.classLoader.getClassBytes(mainRenderer) != null) {
            throw new AssertionError("The optional-mod check requires a classpath without Litematica");
        }
        check(transform, transformer, "fy", "streamSchematicWords");
        check(transform, transformer, "fi.dy.masa.malilib.util.nbt.NbtUtils", "readWithinBudget");
        for (String array : new String[]{"fw", "gc", "gf"}) {
            if (kisdeCarpet) {
                check(transform, transformer, array, "checkArrayLength", "kisde$boundedArrayLength");
            } else {
                check(transform, transformer, array, "checkArrayLength");
            }
        }
        check(transform, transformer, "ge", "checkArrayLength");
        byte[] buffer = Launch.classLoader.getClassBytes("buk");
        ClassReader bufferClass = new ClassReader((byte[]) transform.invoke(transformer, "buk", "buk", buffer));
        if (!java.util.Arrays.asList(bufferClass.getInterfaces()).contains(
                "xyz/kisde/kisdetweaks/mixins/Accessors/BufferBuilderAccessor")) {
            throw new AssertionError("Missing buffer recovery accessor");
        }
        check(transform, transformer, "cdz", "recordBufferUpload");
        byte[] vertexBuffer = Launch.classLoader.getClassBytes("cdz");
        ClassReader vertexClass = new ClassReader((byte[]) transform.invoke(transformer, "cdz", "cdz", vertexBuffer));
        if (!java.util.Arrays.asList(vertexClass.getInterfaces()).contains(
                "xyz/kisde/kisdetweaks/mixins/Accessors/VertexBufferAccessor")) {
            throw new AssertionError("Missing schematic vertex buffer accessor");
        }
        byte[] renderContainer = Launch.classLoader.getClassBytes("bun");
        ClassReader containerClass = new ClassReader((byte[]) transform.invoke(transformer, "bun", "bun", renderContainer));
        if (!java.util.Arrays.asList(containerClass.getInterfaces()).contains(
                "xyz/kisde/kisdetweaks/mixins/Accessors/ChunkRenderContainerAccessor")) {
            throw new AssertionError("Missing preview camera accessor");
        }
        if (args.length == 0 && Boolean.getBoolean("kisdetweaks.test.singleWorker")) {
            check(transform, transformer, "fi.dy.masa.litematica.schematic.util.SchematicPlacingUtils",
                    "skipScratchEntities");
            checkWorkerStartup(render);
            checkScratchWorldSignatures();
            Class<?> modelRenderer = Launch.classLoader.loadClass(
                    "xyz.kisde.kisdetweaks.util.CompleteSchematicSection$ModelRenderer");
            Class<?> renderer = Class.forName(mainRenderer, false, Launch.classLoader);
            assert modelRenderer.isAssignableFrom(renderer) : "Missing complete preview renderer bridge";
            Class<?> vbo = Class.forName(render + "VboRenderListSchematic", false, Launch.classLoader);
            for (String bridge : new String[]{"util.SchematicOutlineList", "mixins.Accessors.ChunkRenderContainerAccessor"}) {
                Class<?> bridgeType = Launch.classLoader.loadClass("xyz.kisde.kisdetweaks." + bridge);
                assert bridgeType.isAssignableFrom(vbo) : "Missing runtime VBO bridge " + bridge;
            }
            Class<?> settings = Launch.classLoader.loadClass("xyz.kisde.kisdetweaks.config.Configs$Optimizations");
            Object outlineCulling = settings.getField("LITEMATICA_REDUCE_DISTANT_OUTLINES").get(null);
            outlineCulling.getClass().getMethod("setBooleanValue", boolean.class).invoke(outlineCulling, false);
            Object uninitialized = vbo.getConstructor().newInstance();
            Class<?> overlay = Launch.classLoader.loadClass(render + "RenderChunkSchematicVbo$OverlayRenderType");
            Method renderOverlays = vbo.getMethod("renderBlockOverlays", overlay);
            for (Object type : overlay.getEnumConstants()) renderOverlays.invoke(uninitialized, type);
            System.out.println("Packaged VBO bridge and inactive overlay passes passed");
            checkIncompatibleLayout(urls);
        }
        System.out.println("LitematicaRenderMixinTest passed with Mixin " + MixinEnvironment.getCurrentEnvironment().getVersion());
    }

    private static void checkIncompatibleLayout(URL[] urls) throws Exception {
        LaunchClassLoader current = Launch.classLoader;
        String dispatcher = "fi.dy.masa.litematica.render.schematic.ChunkRenderDispatcherLitematica";
        Class<?> plugin = current.loadClass("xyz.kisde.kisdetweaks.util.SchematicMixinCompatibility");
        Method shouldApply = plugin.getMethod("shouldApplyMixin", String.class, String.class);
        Object compatibility = plugin.getConstructor().newInstance();
        try (LaunchClassLoader unknown = new LaunchClassLoader(urls) {
            @Override
            public byte[] getClassBytes(String name) throws java.io.IOException {
                if (!dispatcher.equals(name)) return super.getClassBytes(name);
                org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(0);
                writer.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC,
                        name.replace('.', '/'), null, "java/lang/Object", null);
                String[] fields = {"listWorkerThreads:Ljava/util/List;", "queueChunkUploads:Ljava/util/Queue;",
                        "queueChunkUpdates:Ljava/util/concurrent/PriorityBlockingQueue;",
                        "queueFreeRenderBuilders:Ljava/util/concurrent/BlockingQueue;", "countRenderBuilders:I"};
                for (String field : fields) {
                    String[] signature = field.split(":", 2);
                    writer.visitField(org.objectweb.asm.Opcodes.ACC_PRIVATE, signature[0], signature[1], null, null).visitEnd();
                }
                for (String method : new String[]{"getNextChunkUpdate", "stopWorkerThreads", "updateChunkNow", "updateChunkLater"}) {
                    writer.visitMethod(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_NATIVE,
                            method, "(I)I", null, null).visitEnd();
                }
                writer.visitEnd();
                return writer.toByteArray();
            }
        }) {
            Launch.classLoader = unknown;
            assert !((Boolean) shouldApply.invoke(compatibility, dispatcher, "fixture"));
            assert (Boolean) shouldApply.invoke(compatibility, "net.minecraft.nbt.NBTTagCompound", "fixture");
        } finally {
            Launch.classLoader = current;
        }
        System.out.println("Unsupported layout leaves Litematica targets unpatched");
    }

    private static void checkScratchWorldSignatures() throws Exception {
        ClassLoader loader = Launch.classLoader;
        Class<?> world = loader.loadClass("fi.dy.masa.litematica.world.WorldSchematic");
        java.lang.reflect.Constructor<?> constructor = world.getConstructors()[0];
        Class<?>[] types = constructor.getParameterTypes();
        assert types.length == 5 && types[2] == int.class;
        Class<?> placing = loader.loadClass("fi.dy.masa.litematica.schematic.util.SchematicPlacingUtils");
        Method place = placing.getMethod("placeToWorldWithinChunk",
                loader.loadClass("fi.dy.masa.litematica.schematic.placement.SchematicPlacement"),
                loader.loadClass("amn"), loader.loadClass("amu"),
                loader.loadClass("fi.dy.masa.litematica.util.ReplaceBehavior"), boolean.class);
        assert place.getReturnType() == boolean.class;
    }

    private static void checkWorkerStartup(String render) throws Exception {
        ClassLoader loader = Launch.classLoader;
        Class<?> settings = loader.loadClass("xyz.kisde.kisdetweaks.config.Configs$Optimizations");
        Class<?> dispatcherClass = loader.loadClass(render + "ChunkRenderDispatcherLitematica");
        java.lang.reflect.Field threads = dispatcherClass.getDeclaredField("listWorkerThreads");
        threads.setAccessible(true);
        Object nearby = settings.getField("LITEMATICA_QUEUED_NEAR_REBUILDS").get(null);
        Object count = settings.getField("LITEMATICA_BUILD_THREADS").get(null);
        Method setNearby = nearby.getClass().getMethod("setBooleanValue", boolean.class);
        Method setCount = count.getClass().getMethod("setIntegerValue", int.class);

        Object smooth = settings.getField("LITEMATICA_SMOOTH_MOVING").get(null);
        for (int mode : new int[]{0, 1, 2, -1}) {
            setNearby.invoke(nearby, mode == 1 || mode == -1);
            setNearby.invoke(smooth, mode == 2);
            setCount.invoke(count, Math.min(mode, 0));
            Object dispatcher = dispatcherClass.getConstructor().newInstance();
            try {
                java.util.List<?> workers = (java.util.List<?>) threads.get(dispatcher);
                int expected = mode > 0 ? 1 : 0;
                assert workers.size() == expected : "Expected " + expected + " workers, got " + workers.size();
                if (expected == 1) assert ((Thread) workers.get(0)).isAlive();
                Method retire = dispatcherClass.getMethod("kisdetweaks$tryRetire");
                assert Boolean.FALSE.equals(retire.invoke(dispatcher));
                if (mode == 0) {
                    setNearby.invoke(nearby, true);
                    checkFullQueue(render, dispatcherClass, dispatcher);
                    checkWorkerRetirement(dispatcherClass, dispatcher, retire, nearby, setNearby);
                } else if (mode == 2) {
                    setCount.invoke(count, 1);
                    assert Boolean.FALSE.equals(retire.invoke(dispatcher)) : "The effective count is still one";
                } else if (mode == 1) {
                    setCount.invoke(count, -1);
                    long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
                    boolean retired;
                    do {
                        retired = Boolean.TRUE.equals(retire.invoke(dispatcher));
                        if (!retired) Thread.yield();
                    } while (!retired && System.nanoTime() < deadline);
                    assert retired : "Idle worker did not reach the tracking hook";
                }
            } finally {
                dispatcherClass.getMethod("stopWorkerThreads").invoke(dispatcher);
            }
        }
        System.out.println("Packaged dispatcher worker startup passed");
    }

    @SuppressWarnings("unchecked")
    private static void checkWorkerRetirement(Class<?> dispatcherClass, Object dispatcher, Method retire,
                                              Object nearby, Method setNearby) throws Exception {
        java.lang.reflect.Field lifecycleField = dispatcherClass.getDeclaredField("kisdetweaks$lifecycle");
        lifecycleField.setAccessible(true);
        Object lifecycle = lifecycleField.get(dispatcher);
        Method claim = lifecycle.getClass().getMethod("claim");
        claim.invoke(lifecycle);
        assert Boolean.FALSE.equals(retire.invoke(dispatcher));
        Class<?> chunk = Launch.classLoader.loadClass(
                "fi.dy.masa.litematica.render.schematic.RenderChunkSchematicVbo");
        for (String submission : new String[]{"updateChunkLater", "updateTransparencyLater"}) {
            Method submit = dispatcherClass.getMethod(submission, chunk);
            assert Boolean.FALSE.equals(submit.invoke(dispatcher, new Object[]{null}));
        }
        java.lang.reflect.Field draining = dispatcherClass.getDeclaredField("kisdetweaks$draining");
        draining.setAccessible(true);
        setNearby.invoke(nearby, false);
        assert Boolean.FALSE.equals(retire.invoke(dispatcher)) && !draining.getBoolean(dispatcher);
        setNearby.invoke(nearby, true);
        assert Boolean.FALSE.equals(retire.invoke(dispatcher)) && draining.getBoolean(dispatcher);

        lifecycle.getClass().getMethod("releaseCurrent").invoke(null);
        java.lang.reflect.Field freeBuffers = dispatcherClass.getDeclaredField("queueFreeRenderBuilders");
        freeBuffers.setAccessible(true);
        java.util.Queue<Object> pool = (java.util.Queue<Object>) freeBuffers.get(dispatcher);
        Object borrowed = pool.remove();
        assert Boolean.FALSE.equals(retire.invoke(dispatcher)) : "A pending upload still owns a builder";
        pool.add(borrowed);
        assert Boolean.TRUE.equals(retire.invoke(dispatcher));
        try {
            claim.invoke(lifecycle);
            throw new AssertionError("A late worker entered a retired dispatcher");
        } catch (java.lang.reflect.InvocationTargetException expected) {
            assert expected.getCause() instanceof InterruptedException;
        }
    }

    @SuppressWarnings("unchecked")
    private static void checkFullQueue(String render, Class<?> dispatcherClass, Object dispatcher) throws Exception {
        ClassLoader loader = Launch.classLoader;
        Class<?> chunk = loader.loadClass(render + "RenderChunkSchematicVbo");
        Class<?> task = loader.loadClass(render + "ChunkCompileTaskGeneratorSchematic");
        Class<?> type = loader.loadClass(task.getName() + "$Type");
        java.lang.reflect.Field updates = dispatcherClass.getDeclaredField("queueChunkUpdates");
        updates.setAccessible(true);
        java.util.Queue<Object> queue = (java.util.Queue<Object>) updates.get(dispatcher);
        java.lang.reflect.Constructor<?> newTask = task.getConstructor(chunk, type, double.class);
        Object rebuild = type.getField("REBUILD_CHUNK").get(null);
        try {
            for (int i = 16; i > 0; i--) queue.add(newTask.newInstance(null, rebuild, (double) i));
            Object closest = queue.peek();
            Method submit = dispatcherClass.getMethod("updateChunkLater", chunk);
            // A full queue must reject before the method accesses the chunk.
            assert Boolean.FALSE.equals(submit.invoke(dispatcher, new Object[]{null}));
            assert queue.size() == 16 && queue.peek() == closest;
        } finally {
            queue.clear();
        }
        System.out.println("Packaged dispatcher queue saturation passed");
    }

    private static void check(Method transform, Object transformer, String name, String... hooks) throws Exception {
        byte[] before = Launch.classLoader.getClassBytes(name);
        if (before == null) throw new AssertionError("Missing input class " + name);
        byte[] after = (byte[]) transform.invoke(transformer, name, name, before);
        ClassNode node = new ClassNode();
        new ClassReader(after).accept(node, 0);
        java.util.Set<String> calls = new java.util.HashSet<>();
        for (MethodNode method : node.methods) {
            if (method.name.contains("kisdetweaks$")) continue;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction instanceof MethodInsnNode) calls.add(((MethodInsnNode) instruction).name);
            }
        }
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                String descriptor;
                if (instruction instanceof InvokeDynamicInsnNode) {
                    InvokeDynamicInsnNode bootstrap = (InvokeDynamicInsnNode) instruction;
                    descriptor = bootstrap.desc;
                    for (Object argument : bootstrap.bsmArgs) {
                        if (argument instanceof Handle || argument instanceof Type) {
                            checkMixinReference(name, method.name, argument.toString());
                        }
                    }
                } else if (instruction instanceof MethodInsnNode
                        && "java/lang/invoke/MethodHandle".equals(((MethodInsnNode) instruction).owner)) {
                    descriptor = ((MethodInsnNode) instruction).desc;
                } else {
                    continue;
                }
                checkMixinReference(name, method.name, descriptor);
            }
        }
        for (String hook : hooks) {
            String handler = hook.contains("$") ? hook : "kisdetweaks$" + hook;
            if (calls.stream().noneMatch(call -> call.contains(handler))) {
                throw new AssertionError("Missing " + hook + " in " + name);
            }
        }
    }

    private static void checkMixinReference(String owner, String method, String value) {
        if (value.contains("xyz/kisde/kisdetweaks/mixins/Optimizations/")) {
            throw new AssertionError("Unresolved Mixin type in " + owner + "." + method + ": " + value);
        }
    }

}
