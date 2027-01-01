package xyz.kisde.kisdetweaks.mixins.Tweaks.creativeNoClip;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.entity.living.player.PlayerAbilities;
import net.minecraft.entity.living.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(PlayerEntity.class)
public abstract class MixinEntityPlayer {
    @Shadow public abstract boolean isCreative();

    @Shadow public PlayerAbilities abilities;

    // Not a @Redirect, because Carpet Client already redirects the same call and only one of the two would apply
    @ModifyExpressionValue(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/living/player/PlayerEntity;isSpectator()Z"
            )
    )
    private boolean kisdetweaks$noClip(boolean spectator) {
        return spectator || (TweaksToggle.CREATIVE_NO_CLIP.getBooleanValue() && this.isCreative() && this.abilities.flying);
    }
}
