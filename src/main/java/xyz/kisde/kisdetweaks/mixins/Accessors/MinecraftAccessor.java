package xyz.kisde.kisdetweaks.mixins.Accessors;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Accessor("renderViewEntity")
    Entity kisdetweaks$getRenderViewEntity();

    @Accessor("renderViewEntity")
    void kisdetweaks$setRenderViewEntity(Entity entity);

    @Invoker
    void invokeClickMouse();

    @Invoker
    void invokeRightClickMouse();
}
