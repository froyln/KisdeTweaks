package xyz.kisde.kisdetweaks.mixins.Accessors;

import net.minecraft.world.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WorldData.class)
public interface WorldInfoAccessor {
    @Accessor("timeOfDay") long kisdetweaks$getStoredTime();
}
