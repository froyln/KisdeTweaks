package xyz.kisde.kisdetweaks.mixins.Tweaks.clientTimeOverride;

import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.config.TweaksToggle;
import xyz.kisde.kisdetweaks.util.ClientTimeHelper;

@Mixin(ClientWorld.class)
public abstract class MixinWorldClient {
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/world/ClientWorld;getTimeOfDay()J"))
    private long kisdetweaks$timeForDaylightCycle(ClientWorld world) {
        if (!TweaksToggle.CLIENT_TIME_OVERRIDE.getBooleanValue()) return world.getTimeOfDay();
        return ClientTimeHelper.getStoredWorldTime(world.getData());
    }
}
