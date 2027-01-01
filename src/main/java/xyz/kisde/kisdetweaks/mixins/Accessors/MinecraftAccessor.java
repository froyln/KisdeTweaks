package xyz.kisde.kisdetweaks.mixins.Accessors;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Accessor("camera")
    Entity kisdetweaks$getRenderViewEntity();

    @Accessor("camera")
    void kisdetweaks$setRenderViewEntity(Entity entity);

    @Invoker
    void invokeDoAttack();

    @Invoker
    void invokeDoUse();
}
