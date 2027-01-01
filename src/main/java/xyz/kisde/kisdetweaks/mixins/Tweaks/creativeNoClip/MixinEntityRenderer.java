package xyz.kisde.kisdetweaks.mixins.Tweaks.creativeNoClip;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(GameRenderer.class)
public abstract class MixinEntityRenderer {
    // Not a @Redirect, because Carpet Client already redirects the same call and only one of the two would apply
    @ModifyExpressionValue(
            method = "render(IFJ)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;isSpectator()Z"
            )
    )
    private boolean kisdetweaks$fixSpectator(boolean spectator) {
        LocalClientPlayerEntity player = Minecraft.getInstance().player;
        return spectator || (TweaksToggle.CREATIVE_NO_CLIP.getBooleanValue() && player.isCreative() && player.abilities.flying);
    }
}
