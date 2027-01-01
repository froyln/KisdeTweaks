package xyz.kisde.kisdetweaks.mixins.Tweaks.entityCulling;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.entity.ItemFrameRenderer;
import net.minecraft.entity.decoration.ItemFrameEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(ItemFrameRenderer.class)
public abstract class MixinRenderItemFrame {
    @Inject(
            method = "render(Lnet/minecraft/entity/decoration/ItemFrameEntity;DDDFF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void cullItemFrame(ItemFrameEntity entity, double x, double y, double z, float entityYaw, float partialTicks, CallbackInfo ci) {
        if (TweaksToggle.ENTITY_CULLING.getBooleanValue() && !Minecraft.getInstance().player.canSee(entity)) {
            ci.cancel();
        }
    }
}
