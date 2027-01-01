package xyz.kisde.kisdetweaks.mixins.Disables.disableWitherSound;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(ClientWorld.class)
public abstract class WorldClientMixin {
    @Inject(method = "playSound(DDDLnet/minecraft/sound/SoundEvent;Lnet/minecraft/sound/SoundCategory;FFZ)V", at = @At("HEAD"), cancellable = true)
    private void disableExplosionSound(double x, double y, double z, SoundEvent soundIn, SoundCategory category, float volume, float pitch, boolean distanceDelay, CallbackInfo ci) {
        if (DisableToggle.DISABLE_WITHER_SOUND.getBooleanValue()) {
            if (soundIn == SoundEvents.ENTITY_WITHER_AMBIENT ||
                    soundIn == SoundEvents.ENTITY_WITHER_BREAK_BLOCK ||
                    soundIn == SoundEvents.ENTITY_WITHER_DEATH ||
                    soundIn == SoundEvents.ENTITY_WITHER_HURT ||
                    soundIn == SoundEvents.ENTITY_WITHER_SHOOT ||
                    soundIn == SoundEvents.ENTITY_WITHER_SPAWN) {
                ci.cancel();
            }
        }
    }
}
