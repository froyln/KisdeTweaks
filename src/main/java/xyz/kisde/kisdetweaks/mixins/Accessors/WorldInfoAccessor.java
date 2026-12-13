package xyz.kisde.kisdetweaks.mixins.Accessors;

import net.minecraft.world.storage.WorldInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WorldInfo.class)
public interface WorldInfoAccessor {
    @Accessor("worldTime") long kisdetweaks$getStoredTime();
}
