package xyz.kisde.kisdetweaks.mixins.Accessors;

import net.minecraft.client.render.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BufferBuilder.class)
public interface BufferBuilderAccessor {
    @Accessor("building")
    void kisdetweaks$setDrawing(boolean drawing);
}
