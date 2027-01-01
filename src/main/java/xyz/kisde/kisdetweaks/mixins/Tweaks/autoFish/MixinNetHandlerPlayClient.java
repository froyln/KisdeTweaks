package xyz.kisde.kisdetweaks.mixins.Tweaks.autoFish;

import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.SoundEventS2CPacket;
import net.minecraft.sound.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.TweaksToggle;
import xyz.kisde.kisdetweaks.util.AutoFish;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class MixinNetHandlerPlayClient {
    @Inject(
            method = "handleSoundEvent",
            at = @At("TAIL")
    )
    private void autoFish(SoundEventS2CPacket packetIn, CallbackInfo ci) {
        if (TweaksToggle.AUTO_FISH.getBooleanValue() && SoundEvents.ENTITY_BOBBER_SPLASH.equals(packetIn.getSound())) {
            AutoFish.retractFishingRod(packetIn.getX(), packetIn.getY(), packetIn.getZ());
        }
    }
}
