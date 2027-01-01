package xyz.kisde.kisdetweaks.mixins.Disables.disableBossBar;

import net.minecraft.client.gui.overlay.BossEventOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(BossEventOverlay.class)
public abstract class MixinGuiBossOverlay {
    @Inject(
            method = "render",
            at = @At("HEAD"),
            cancellable = true
    )
    private void dontRender(CallbackInfo ci) {
        if (DisableToggle.DISABLE_BOSS_BAR.getBooleanValue()) {
            ci.cancel();
        }
    }
}
