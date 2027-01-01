package xyz.kisde.kisdetweaks.mixins.Tweaks.clientTimeOverride;

import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(WorldData.class)
public abstract class MixinWorldInfo {
    @Inject(
            method = "getTimeOfDay",
            at = @At("HEAD"),
            cancellable = true
    )
    private void clientTimeOverride(CallbackInfoReturnable<Long> cir) {
        if (!TweaksToggle.CLIENT_TIME_OVERRIDE.getBooleanValue()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientWorld world = mc == null ? null : mc.world;
        if (world != null && world.getData() == (Object) this) {
            cir.setReturnValue((long) Configs.Generic.CLIENT_TIME.getIntegerValue());
        }
    }
}
