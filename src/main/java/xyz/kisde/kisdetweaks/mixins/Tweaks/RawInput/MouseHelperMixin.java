package xyz.kisde.kisdetweaks.mixins.Tweaks.RawInput;

import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.TweaksToggle;
import xyz.kisde.kisdetweaks.util.RawInput;

@Mixin(net.minecraft.client.Mouse.class)
public abstract class MouseHelperMixin {
    @Shadow
    public int x;

    @Shadow
    public int y;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void onMouseXYChange(CallbackInfo ci) {
        if (TweaksToggle.RAW_INPUT.getBooleanValue() && RawInput.mouse != null) {
            this.x = RawInput.dx.getAndSet(0);
            this.y = -RawInput.dy.getAndSet(0);
            ci.cancel();
        }
    }

    @Inject(method = "lock", at = @At("HEAD"), cancellable = true)
    private void rawGrabMouseCursor(CallbackInfo ci) {
        if (TweaksToggle.RAW_INPUT.getBooleanValue() && RawInput.mouse != null) {
            Mouse.setGrabbed(true);
            this.x = 0;
            RawInput.dx.set(0);
            this.y = 0;
            RawInput.dy.set(0);
            ci.cancel();
        }
    }
}
