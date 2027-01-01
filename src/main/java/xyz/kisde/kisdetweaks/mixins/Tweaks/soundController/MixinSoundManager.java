package xyz.kisde.kisdetweaks.mixins.Tweaks.soundController;

import net.minecraft.client.sound.instance.SoundInstance;
import net.minecraft.client.sound.system.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.SoundGains;

@Mixin(SoundEngine.class)
public abstract class MixinSoundManager {
    @Inject(method = "getVolume(Lnet/minecraft/client/sound/instance/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void kisdetweaks$applySoundGain(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        if (!Configs.Generic.SOUND_CONTROLLER_ENABLED.getBooleanValue()) return;
        float gain = SoundGains.get(Configs.Generic.SOUND_GAINS.getValue(), sound.getLocation().toString());
        if (gain != 1F) cir.setReturnValue(cir.getReturnValueF() * gain);
    }
}
