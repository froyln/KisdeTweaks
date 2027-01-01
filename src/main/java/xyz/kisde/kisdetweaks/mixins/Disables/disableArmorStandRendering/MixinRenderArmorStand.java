package xyz.kisde.kisdetweaks.mixins.Disables.disableArmorStandRendering;

import net.minecraft.client.render.entity.ArmorStandRenderer;
import net.minecraft.entity.living.ArmorStandEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(ArmorStandRenderer.class)
public abstract class MixinRenderArmorStand {
    @Inject(
            method = "render(Lnet/minecraft/entity/living/ArmorStandEntity;DDDFF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void doNotRender(ArmorStandEntity entity, double x, double y, double z, float entityYaw, float partialTicks, CallbackInfo ci) {
        if (DisableToggle.DISABLE_ARMOR_STAND_RENDERING.getBooleanValue()) {
            ci.cancel();
        }
    }
}
