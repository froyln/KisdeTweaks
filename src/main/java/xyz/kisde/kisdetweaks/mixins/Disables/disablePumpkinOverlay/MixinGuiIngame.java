package xyz.kisde.kisdetweaks.mixins.Disables.disablePumpkinOverlay;

import net.minecraft.client.gui.GameGui;
import net.minecraft.client.render.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(GameGui.class)
public abstract class MixinGuiIngame {
    @Inject(
            method = "renderPumpkinOverlay",
            at = @At("HEAD"),
            cancellable = true
    )
    private void noPumpkinOverlay(Window scaledRes, CallbackInfo ci) {
        if (DisableToggle.DISABLE_PUMPKIN_OVERLAY.getBooleanValue()) {
            ci.cancel();
        }
    }
}
