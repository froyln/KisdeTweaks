package xyz.kisde.kisdetweaks.mixins.Tweaks.creativeNoClip;

import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(GameRenderer.class)
public abstract class MixinEntityRenderer {
    @Redirect(
            method = "render(IFJ)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;isSpectator()Z"
            )
    )
    private boolean fixSpectator(LocalClientPlayerEntity player) {
        return player.isSpectator() || (TweaksToggle.CREATIVE_NO_CLIP.getBooleanValue() && player.isCreative() && player.abilities.flying);
    }
}
