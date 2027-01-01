package xyz.kisde.kisdetweaks.mixins.Accessors;

import net.minecraft.client.render.vertex.VertexBuffer;
import net.minecraft.client.render.vertex.VertexFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(VertexBuffer.class)
public interface VertexBufferAccessor {
    @Accessor("id")
    int kisdetweaks$getBufferId();

    @Accessor("vertexCount")
    int kisdetweaks$getVertexCount();

    @Accessor("vertexCount")
    void kisdetweaks$setVertexCount(int count);

    @Accessor("format")
    VertexFormat kisdetweaks$getVertexFormat();
}
