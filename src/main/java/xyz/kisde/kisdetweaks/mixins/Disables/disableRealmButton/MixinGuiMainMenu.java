package xyz.kisde.kisdetweaks.mixins.Disables.disableRealmButton;

import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(TitleScreen.class)
public abstract class MixinGuiMainMenu {
    @Inject(
            method = "initWidgetsNormal",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screen/TitleScreen;addButton(Lnet/minecraft/client/gui/widget/ButtonWidget;)Lnet/minecraft/client/gui/widget/ButtonWidget;"
            ),
            cancellable = true
    )
    private void noRealmButt(int p_73969_1_, int p_73969_2_, CallbackInfo ci) {
        if (DisableToggle.DISABLE_REALM_BUTTON.getBooleanValue()) {
            ci.cancel();
        }
    }
}
