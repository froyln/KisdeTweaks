package xyz.kisde.kisdetweaks.mixins.Tweaks.nightVision;

import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.entity.living.effect.StatusEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(GameRenderer.class)
public abstract class MixinEntityRenderer {
    // Only rendering sees fake vision; potion consumers must see real effects.
    @Redirect(method = "updateLightMap", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;hasStatusEffect(Lnet/minecraft/entity/living/effect/StatusEffect;)Z"))
    private boolean kisdetweaks$lightmapVision(LocalClientPlayerEntity player, StatusEffect potion) {
        return potion == StatusEffects.NIGHT_VISION && TweaksToggle.FAKE_NIGHT_VISION.getBooleanValue()
                || player.hasStatusEffect(potion);
    }

    @Redirect(method = "setupClearColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/living/LivingEntity;hasStatusEffect(Lnet/minecraft/entity/living/effect/StatusEffect;)Z"))
    private boolean kisdetweaks$fogVision(LivingEntity entity, StatusEffect potion) {
        return potion == StatusEffects.NIGHT_VISION && TweaksToggle.FAKE_NIGHT_VISION.getBooleanValue()
                || entity.hasStatusEffect(potion);
    }

    @Inject(
            method = "getNightVisionScale",
            at = @At("HEAD"),
            cancellable = true
    )
    private void alwaysNightVision(LivingEntity entitylivingbaseIn, float partialTicks, CallbackInfoReturnable<Float> cir) {
        if (TweaksToggle.FAKE_NIGHT_VISION.getBooleanValue()) {
            cir.setReturnValue(1F);
        }
    }
}
