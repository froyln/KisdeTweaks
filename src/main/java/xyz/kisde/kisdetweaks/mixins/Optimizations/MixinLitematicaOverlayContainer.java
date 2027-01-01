package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.util.List;
import net.minecraft.client.render.world.RenderChunk;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import xyz.kisde.kisdetweaks.util.SchematicOutlineList;
import xyz.kisde.kisdetweaks.util.SchematicMotionPreview;

@Pseudo
@Mixin(targets = "litematica.render.schematic.ChunkRenderContainerSchematic", remap = false)
public abstract class MixinLitematicaOverlayContainer implements SchematicOutlineList {
    @Shadow(remap = false) protected List<RenderChunk> overlayRenderChunks;

    @Override
    public void kisdetweaks$hideMovingOverlays() {
        overlayRenderChunks.removeIf(chunk -> SchematicMotionPreview.replaces(new ChunkPos(chunk.getOrigin())));
    }

    @Override
    public void kisdetweaks$filterOutlines(Entity camera, float partialTicks, double range) {
        double cameraX = camera.prevX + (camera.x - camera.prevX) * partialTicks;
        double cameraY = camera.prevY + (camera.y - camera.prevY) * partialTicks;
        double cameraZ = camera.prevZ + (camera.z - camera.prevZ) * partialTicks;
        double rangeSquared = range * range;
        overlayRenderChunks.removeIf(chunk -> {
            BlockPos pos = chunk.getOrigin();
            double dx = pos.getX() + 8.0 - cameraX;
            double dy = pos.getY() + 8.0 - cameraY;
            double dz = pos.getZ() + 8.0 - cameraZ;
            return dx * dx + dy * dy + dz * dz >= rangeSquared;
        });
    }
}
