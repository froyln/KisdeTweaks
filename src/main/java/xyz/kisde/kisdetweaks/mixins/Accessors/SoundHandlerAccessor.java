package xyz.kisde.kisdetweaks.mixins.Accessors;

import net.minecraft.client.sound.system.SoundEngine;
import net.minecraft.client.sound.system.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SoundManager.class)
public interface SoundHandlerAccessor {
    @Accessor("engine")
    SoundEngine getsSndManager();
}
