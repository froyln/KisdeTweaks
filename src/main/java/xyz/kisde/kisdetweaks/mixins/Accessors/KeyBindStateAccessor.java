package xyz.kisde.kisdetweaks.mixins.Accessors;

import malilib.input.KeyBindImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = KeyBindImpl.class, remap = false)
public interface KeyBindStateAccessor {
    @Accessor("pressed")
    void kisdetweaks$setPressed(boolean pressed);
}
