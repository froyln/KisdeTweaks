package xyz.kisde.kisdetweaks.mixins.Accessors;

import malilib.render.buffer.VanillaWrappingVertexBuilder;
import net.minecraft.client.render.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = VanillaWrappingVertexBuilder.class, remap = false)
public interface VertexBuilderAccessor {
    @Accessor(value = "buffer", remap = false)
    BufferBuilder kisdetweaks$getBuffer();

    @Accessor(value = "started", remap = false)
    void kisdetweaks$setStarted(boolean started);
}
