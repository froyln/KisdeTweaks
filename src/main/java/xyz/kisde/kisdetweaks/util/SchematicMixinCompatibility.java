package xyz.kisde.kisdetweaks.util;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import malilib.overlay.message.MessageDispatcher;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;

public final class SchematicMixinCompatibility implements IMixinConfigPlugin {
    private static final String LITEMATICA = "litematica.";
    private static final String RENDER = "Llitematica/render/schematic/";
    private static final String CHUNK = RENDER + "RenderChunkSchematicVbo;";
    private static final String TASK = RENDER + "ChunkCompileTaskGeneratorSchematic;";
    private static final String PLACEMENT = "Llitematica/schematic/placement/SchematicPlacement;";
    private static volatile boolean reportMismatch;
    private Boolean supported;

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        if (!target.startsWith(LITEMATICA)) return true;
        if (supported == null) supported = checkInstalledLayout();
        return supported;
    }

    private static boolean checkInstalledLayout() {
        try {
            ClassNode dispatcher = read("render.schematic.ChunkRenderDispatcherLitematica");
            if (dispatcher == null && !FabricLoader.getInstance().isModLoaded("litematica")) return false;
            if (hasFields(dispatcher, "listWorkerThreads:Ljava/util/List;", "queueChunkUploads:Ljava/util/Queue;",
                    "queueChunkUpdates:Ljava/util/concurrent/PriorityBlockingQueue;",
                    "queueFreeRenderBuilders:Ljava/util/concurrent/BlockingQueue;", "countRenderBuilders:I")
                    && hasMethods(dispatcher, "getNextChunkUpdate()" + TASK, "stopWorkerThreads()V",
                    "updateChunkNow(" + CHUNK + ")Z", "updateChunkLater(" + CHUNK + ")Z")
                    && hasMethods(read("render.schematic.ChunkRenderWorkerLitematica"),
                    "run()V", "processTask(" + TASK + ")V")
                    && hasMethods(read("render.schematic.RenderChunkSchematicVbo"),
                    "getChunkRenderData()" + RENDER + "CompiledChunkSchematic;", "rebuildChunk(FFF" + TASK + ")V")
                    && hasMethods(read("schematic.placement.SchematicPlacementManager"), "processQueuedChunks()Z",
                    "setOrigin(" + PLACEMENT + "Lnet/minecraft/util/math/BlockPos;)V")) {
                return true;
            }
        } catch (IOException | RuntimeException e) {
            LiteModKisdeTweaks.LOGGER.warn("Could not inspect Litematica's renderer layout", e);
        }
        reportMismatch = true;
        LiteModKisdeTweaks.LOGGER.warn("Litematica optimization Mixins skipped because the installed layout is unsupported");
        return false;
    }

    private static ClassNode read(String relativeName) throws IOException {
        try {
            return MixinService.getService().getBytecodeProvider().getClassNode(LITEMATICA + relativeName);
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    private static boolean hasMethods(ClassNode node, String... signatures) {
        if (node == null) return false;
        for (String signature : signatures) {
            boolean found = false;
            for (MethodNode method : node.methods) {
                // The name of BlockPos depends on the names the game runs with
                String descriptor = method.desc.replaceAll("Lnet/minecraft/[^;]*;", "Lnet/minecraft/util/math/BlockPos;");
                if (signature.equals(method.name + descriptor)) {
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    private static boolean hasFields(ClassNode node, String... signatures) {
        if (node == null) return false;
        for (String signature : signatures) {
            boolean found = false;
            for (FieldNode field : node.fields) {
                if (signature.equals(field.name + ":" + field.desc)) {
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    public static void reportInGame() {
        if (!reportMismatch) return;
        reportMismatch = false;
        MessageDispatcher.error("kisdetweaks.message.litematica_incompatible");
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public List<String> getMixins() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
