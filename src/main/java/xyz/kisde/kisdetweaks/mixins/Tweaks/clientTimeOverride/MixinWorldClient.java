package xyz.kisde.kisdetweaks.mixins.Tweaks.clientTimeOverride;

import net.minecraft.client.multiplayer.WorldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.config.TweaksToggle;
import xyz.kisde.kisdetweaks.mixins.Accessors.WorldInfoAccessor;

@Mixin(WorldClient.class)
public abstract class MixinWorldClient {
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/WorldClient;getWorldTime()J"))
    private long kisdetweaks$timeForDaylightCycle(WorldClient world) {
        if (!TweaksToggle.CLIENT_TIME_OVERRIDE.getBooleanValue()) return world.getWorldTime();
        return ((WorldInfoAccessor) world.getWorldInfo()).kisdetweaks$getStoredTime();
    }
}
