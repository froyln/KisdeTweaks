package xyz.kisde.kisdetweaks.mixins.Tweaks.autoRespawn;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.PlayerCombatS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class MixinNetHandlerPlayClient {
    @Shadow private Minecraft minecraft;

    @Inject(
            method = "handlePlayerCombat",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;openScreen(Lnet/minecraft/client/gui/screen/Screen;)V"
            ),
            cancellable = true
    )
    private void autoRespawn(PlayerCombatS2CPacket packetIn, CallbackInfo ci) {
        if (TweaksToggle.AUTO_RESPAWN.getBooleanValue()) {
            this.minecraft.player.respawn();
            ci.cancel();
        }
    }
}
