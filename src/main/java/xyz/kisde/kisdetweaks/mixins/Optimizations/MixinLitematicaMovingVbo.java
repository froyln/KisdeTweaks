package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.VertexBuffer;
import net.minecraft.client.render.world.RenderChunk;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.Configs.Optimizations;
import xyz.kisde.kisdetweaks.util.SchematicRenderMemory;
import xyz.kisde.kisdetweaks.util.SchematicOutlineList;
import xyz.kisde.kisdetweaks.mixins.Accessors.ChunkRenderContainerAccessor;
import xyz.kisde.kisdetweaks.util.SchematicMotionPreview;
import xyz.kisde.kisdetweaks.util.SchematicBatchCache;
import xyz.kisde.kisdetweaks.util.SchematicMovingMesh;
import xyz.kisde.kisdetweaks.util.SchematicPlacementMotion;

@Pseudo
@Mixin(targets = "litematica.render.schematic.VboRenderListSchematic", remap = false)
public abstract class MixinLitematicaMovingVbo {
    @Shadow(remap = false) protected abstract void setupArrayPointersBlocks();
    @Shadow(remap = false) protected abstract void setupArrayPointersOverlay();
    @Shadow(remap = false) protected abstract void renderBlocks(VertexBuffer buffer, RenderChunk chunk);

    @Inject(method = "render", at = @At("HEAD"),
            cancellable = true, require = 0)
    private void kisdetweaks$drawBatchedLayer(BlockLayer layer, CallbackInfo ci) {
        if (!SchematicBatchCache.canDraw(layer) || SchematicMotionPreview.move() != null
                || !((Object) this instanceof ChunkRenderContainerAccessor)) return;
        ChunkRenderContainerAccessor container = (ChunkRenderContainerAccessor) (Object) this;
        List<RenderChunk> chunks = container.kisdetweaks$getRenderChunks();
        if (!container.kisdetweaks$isInitialized() || chunks.size() < 2) return;

        Map<BlockPos, List<RenderChunk>> groups = new LinkedHashMap<>();
        for (RenderChunk chunk : chunks) {
            BlockPos anchor = SchematicBatchCache.anchor(chunk.getOrigin());
            groups.computeIfAbsent(anchor, key -> new ArrayList<>()).add(chunk);
        }
        Map<BlockPos, VertexBuffer> batches = new HashMap<>();
        for (Map.Entry<BlockPos, List<RenderChunk>> entry : groups.entrySet()) {
            VertexBuffer batch = SchematicBatchCache.get(layer, entry.getKey(), entry.getValue(), groups.keySet());
            if (batch != null) batches.put(entry.getKey(), batch);
        }
        if (batches.isEmpty() || !SchematicBatchCache.canDraw(layer)) return;

        Set<BlockPos> drawn = new HashSet<>();
        try {
            for (RenderChunk chunk : chunks) {
                BlockPos anchor = SchematicBatchCache.anchor(chunk.getOrigin());
                VertexBuffer batch = batches.get(anchor);
                if (batch == null) {
                    renderBlocks(chunk.getBuffer(layer.ordinal()), chunk);
                } else if (drawn.add(anchor)) {
                    kisdetweaks$drawBuffer(batch, anchor.getX() - container.kisdetweaks$getCameraX(),
                            anchor.getY() - container.kisdetweaks$getCameraY(),
                            anchor.getZ() - container.kisdetweaks$getCameraZ());
                }
            }
        } finally {
            chunks.get(0).getBuffer(layer.ordinal()).unbind();
            GlStateManager.clearColor();
            chunks.clear();
        }
        ci.cancel();
    }

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void kisdetweaks$hideLiveMovingMesh(BlockLayer layer, CallbackInfo ci) {
        if (SchematicMotionPreview.parts().isEmpty() || !((Object) this instanceof ChunkRenderContainerAccessor)) return;
        ChunkRenderContainerAccessor container = (ChunkRenderContainerAccessor) (Object) this;
        if (!container.kisdetweaks$isInitialized()) return;
        container.kisdetweaks$getRenderChunks().removeIf(chunk ->
                SchematicMotionPreview.replaces(new ChunkPos(chunk.getOrigin())));
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void kisdetweaks$drawMovingMesh(BlockLayer layer, CallbackInfo ci) {
        SchematicPlacementMotion.Move move = SchematicMotionPreview.move();
        if (move == null || !((Object) this instanceof ChunkRenderContainerAccessor)) return;
        ChunkRenderContainerAccessor container = (ChunkRenderContainerAccessor) (Object) this;
        if (!container.kisdetweaks$isInitialized()) return;
        List<SchematicMovingMesh.Part> parts = SchematicMotionPreview.parts();
        double x = move.offsetX() - container.kisdetweaks$getCameraX();
        double y = move.offsetY() - container.kisdetweaks$getCameraY();
        double z = move.offsetZ() - container.kisdetweaks$getCameraZ();
        if (layer == BlockLayer.TRANSLUCENT) {
            List<SchematicMovingMesh.Part> sorted = new ArrayList<>();
            for (SchematicMovingMesh.Part part : parts) {
                if (part.layer == layer && SchematicMotionPreview.isSectionVisible(part.origin, move)) {
                    sorted.add(part);
                }
            }
            kisdetweaks$sortBackToFront(sorted, x, y, z);
            parts = sorted;
        }
        try {
            for (SchematicMovingMesh.Part part : parts) {
                if (part.layer != layer || layer != BlockLayer.TRANSLUCENT
                        && !SchematicMotionPreview.isSectionVisible(part.origin, move)) continue;
                kisdetweaks$drawBuffer(part.buffer, part.origin.getX() + x, part.origin.getY() + y,
                        part.origin.getZ() + z);
            }
        } finally {
            GlStateManager.clearColor();
        }
    }

    @Inject(method = "renderBlockOverlays", at = @At("HEAD"), remap = false, require = 0)
    private void kisdetweaks$hideLiveMovingOverlays(CallbackInfo ci) {
        if (SchematicMotionPreview.move() != null && (Object) this instanceof SchematicOutlineList) {
            ((SchematicOutlineList) (Object) this).kisdetweaks$hideMovingOverlays();
        }
    }

    @Inject(method = "renderBlockOverlays", at = @At("RETURN"), remap = false, require = 0)
    private void kisdetweaks$drawMovingOverlays(@Coerce Enum<?> type, CallbackInfo ci) {
        SchematicPlacementMotion.Move move = SchematicMotionPreview.move();
        if (move == null || !((Object) this instanceof ChunkRenderContainerAccessor)) return;
        ChunkRenderContainerAccessor container = (ChunkRenderContainerAccessor) (Object) this;
        if (!container.kisdetweaks$isInitialized()) return;

        int mode;
        switch (type.name()) {
            case "OUTLINE": mode = GL11.GL_LINES; break;
            case "QUAD": mode = GL11.GL_QUADS; break;
            default: return;
        }
        double x = move.offsetX() - container.kisdetweaks$getCameraX();
        double y = move.offsetY() - container.kisdetweaks$getCameraY();
        double z = move.offsetZ() - container.kisdetweaks$getCameraZ();
        double range = mode == GL11.GL_LINES && Optimizations.isEnabled(Optimizations.LITEMATICA_REDUCE_DISTANT_OUTLINES)
                && !SchematicRenderMemory.isLow()
                ? Minecraft.getInstance().options.viewDistance * 8.0 : Double.POSITIVE_INFINITY;
        double rangeSquared = range * range;
        List<SchematicMovingMesh.Part> parts = new ArrayList<>();
        for (SchematicMovingMesh.Part part : SchematicMotionPreview.parts()) {
            if (part.layer == null && part.mode == mode
                    && SchematicMotionPreview.isSectionVisible(part.origin, move)) parts.add(part);
        }
        if (mode == GL11.GL_QUADS) kisdetweaks$sortBackToFront(parts, x, y, z);
        try {
            for (SchematicMovingMesh.Part part : parts) {
                double dx = part.origin.getX() + x;
                double dy = part.origin.getY() + y;
                double dz = part.origin.getZ() + z;
                double centerX = dx + 8.0;
                double centerY = dy + 8.0;
                double centerZ = dz + 8.0;
                if (centerX * centerX + centerY * centerY + centerZ * centerZ >= rangeSquared) continue;
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translated(dx, dy, dz);
                    part.buffer.bind();
                    setupArrayPointersOverlay();
                    part.buffer.draw(mode);
                } finally {
                    part.buffer.unbind();
                    GlStateManager.popMatrix();
                }
            }
        } finally {
            GlStateManager.clearColor();
        }
    }

    @Unique
    private static void kisdetweaks$sortBackToFront(List<SchematicMovingMesh.Part> parts, double x, double y, double z) {
        parts.sort(Comparator.comparingDouble((SchematicMovingMesh.Part part) ->
                part.origin.squaredDistanceTo(-x - 8.0, -y - 8.0, -z - 8.0)).reversed());
    }

    @Unique
    private void kisdetweaks$drawBuffer(VertexBuffer buffer, double x, double y, double z) {
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translated(x, y, z);
            buffer.bind();
            setupArrayPointersBlocks();
            buffer.draw(GL11.GL_QUADS);
        } finally {
            buffer.unbind();
            GlStateManager.popMatrix();
        }
    }
}
