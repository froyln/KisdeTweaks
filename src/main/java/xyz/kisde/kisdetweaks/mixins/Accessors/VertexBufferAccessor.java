package xyz.kisde.kisdetweaks.mixins.Accessors;

import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.client.renderer.vertex.VertexFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(VertexBuffer.class)
public interface VertexBufferAccessor {
    @Accessor("glBufferId")
    int kisdetweaks$getBufferId();

    @Accessor("count")
    int kisdetweaks$getVertexCount();

    @Accessor("count")
    void kisdetweaks$setVertexCount(int count);

    @Accessor("vertexFormat")
    VertexFormat kisdetweaks$getVertexFormat();
}
