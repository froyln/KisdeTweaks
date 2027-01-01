package xyz.kisde.kisdetweaks.mixins.Disables.disableCommandblockOutputToConsole;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.Command;
import net.minecraft.server.command.handler.CommandManager;
import net.minecraft.server.command.source.CommandExecutor;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(CommandManager.class)
public abstract class MixinServerCommandManager {
    private static boolean shouldCancel;

    @Inject(
            method = "sendSuccess",
            at = @At("HEAD")
    )
        private void checkSender(CommandSource sender, Command command, int flags, String translationKey, Object[] translationArgs, CallbackInfo ci) {
        if (DisableToggle.DISABLE_COMMANDBLOCK_OUTPUT_TO_CONSOLE.getBooleanValue() && sender instanceof CommandExecutor ) {
            shouldCancel = true;
        }
    }

    @Redirect(
            method = "sendSuccess",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/MinecraftServer;sendMessage(Lnet/minecraft/text/Text;)V"
            )
    )
    private void noCommandBlockSpam(MinecraftServer instance, Text component) {
        if (!shouldCancel) {
            instance.sendMessage(component);
        } else {
            shouldCancel = false;
        }
    }
}
