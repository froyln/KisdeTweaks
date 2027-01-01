package xyz.kisde.kisdetweaks.mixins.Tweaks.copySeedToClipboard;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.ChatMessageS2CPacket;
import net.minecraft.text.TranslatableText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class MixinNetHandlerPlayClient {
    @Inject(method = "handleChatMessage", at = @At("TAIL"))
    private void copySeed(ChatMessageS2CPacket packet, CallbackInfo ci) {
        if (!TweaksToggle.COPY_SEED_TO_CLIPBOARD.getBooleanValue()
                || !(packet.getMessage() instanceof TranslatableText)) return;

        TranslatableText message = (TranslatableText) packet.getMessage();
        Object[] arguments = message.getArgs();
        // Server-side seed args are serialized to JSON as strings, so a Number check only works in singleplayer.
        if ("commands.seed.success".equals(message.getKey()) && arguments.length > 0
                && (arguments[0] instanceof Number || arguments[0] instanceof String)) {
            Screen.setClipboard(arguments[0].toString());
        }
    }
}
