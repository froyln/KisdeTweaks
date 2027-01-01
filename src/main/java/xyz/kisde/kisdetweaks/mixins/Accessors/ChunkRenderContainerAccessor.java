package xyz.kisde.kisdetweaks.mixins.Accessors;

import java.util.List;
import net.minecraft.client.render.world.RenderChunk;
import net.minecraft.client.render.world.RenderChunkList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderChunkList.class)
public interface ChunkRenderContainerAccessor {
    @Accessor("ready") boolean kisdetweaks$isInitialized();
    @Accessor("x") double kisdetweaks$getCameraX();
    @Accessor("y") double kisdetweaks$getCameraY();
    @Accessor("z") double kisdetweaks$getCameraZ();
    @Accessor("chunks") List<RenderChunk> kisdetweaks$getRenderChunks();
}
