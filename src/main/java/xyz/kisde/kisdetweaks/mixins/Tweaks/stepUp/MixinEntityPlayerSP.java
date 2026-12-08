package xyz.kisde.kisdetweaks.mixins.Tweaks.stepUp;

import net.minecraft.client.entity.EntityPlayerSP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(EntityPlayerSP.class)
public abstract class MixinEntityPlayerSP {
    @Shadow public abstract boolean isSneaking();
    @Unique private static final float kisdetweaks$raisedStep = 1.125F;
    @Unique private float kisdetweaks$previousStep;
    @Unique private boolean kisdetweaks$ownsStep;

    @Inject(
            method = "onUpdate",
            at = @At("HEAD")
    )
    private void stepUp(CallbackInfo ci) {
        EntityPlayerSP player = (EntityPlayerSP) (Object) this;
        if (TweaksToggle.STEP_UP.getBooleanValue() && !isSneaking()) {
            if (!kisdetweaks$ownsStep || player.stepHeight != kisdetweaks$raisedStep) {
                kisdetweaks$previousStep = player.stepHeight;
            }
            player.stepHeight = kisdetweaks$raisedStep;
            kisdetweaks$ownsStep = true;
        } else if (kisdetweaks$ownsStep) {
            if (player.stepHeight == kisdetweaks$raisedStep) player.stepHeight = kisdetweaks$previousStep;
            kisdetweaks$ownsStep = false;
        }
    }
}
