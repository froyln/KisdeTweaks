package xyz.kisde.kisdetweaks.mixins.Tweaks.durabilityViewer;

import net.minecraft.client.gui.GameGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.DurabilityViewer;

@Mixin(GameGui.class)
public abstract class MixinGuiIngame {
    @Inject(method = "render(F)V", at = @At("TAIL"))
    private void kisdetweaks$renderDurability(float partialTicks, CallbackInfo ci) {
        DurabilityViewer.render();
    }
}
