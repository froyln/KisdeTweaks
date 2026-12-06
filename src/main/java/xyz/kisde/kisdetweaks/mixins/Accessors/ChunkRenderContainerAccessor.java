package xyz.kisde.kisdetweaks.mixins.Accessors;

import java.util.List;
import net.minecraft.client.renderer.ChunkRenderContainer;
import net.minecraft.client.renderer.chunk.RenderChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkRenderContainer.class)
public interface ChunkRenderContainerAccessor {
    @Accessor("initialized") boolean kisdetweaks$isInitialized();
    @Accessor("viewEntityX") double kisdetweaks$getCameraX();
    @Accessor("viewEntityY") double kisdetweaks$getCameraY();
    @Accessor("viewEntityZ") double kisdetweaks$getCameraZ();
    @Accessor("renderChunks") List<RenderChunk> kisdetweaks$getRenderChunks();
}
