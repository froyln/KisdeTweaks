package xyz.kisde.kisdetweaks.mixins.Tweaks.reducedBossBar;

import net.minecraft.client.gui.overlay.BossEventOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(BossEventOverlay.class)
public abstract class MixinGuiBossOverlay {
    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/Window;getHeight()I"
            ),
            cancellable = true
    )
    private void reduceBossBar(CallbackInfo ci) {
        if (TweaksToggle.REDUCED_BOSS_BAR.getBooleanValue()) {
            ci.cancel();
        }
    }
}
