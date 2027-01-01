package xyz.kisde.kisdetweaks.mixins.Tweaks.calc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.LiteralText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.Calculator;
import xyz.kisde.kisdetweaks.config.Configs;

@Mixin(Screen.class)
public abstract class MixinGuiChat {
    @Inject(method = "sendChatMessage(Ljava/lang/String;Z)V", at = @At("HEAD"), cancellable = true)
    private void handleLocalCalc(String message, boolean addToChat, CallbackInfo ci) {
        if (!Configs.Generic.CALCULATOR_ENABLED.getBooleanValue()
                || (!message.equals("/calc") && !message.startsWith("/calc "))) return;
        ci.cancel();
        Minecraft mc = Minecraft.getInstance();
        if (addToChat) {
            mc.gui.getChat().addRecentMessage(message);
        }
        String expression = message.length() > 5 ? message.substring(6).trim() : "";
        if (expression.isEmpty()) {
            mc.gui.getChat().addMessage(new LiteralText("Usage: /calc <expression>"));
            return;
        }
        try {
            String utilityResult = Calculator.command(expression);
            String value = utilityResult == null
                    ? java.math.BigDecimal.valueOf(Calculator.evaluate(expression)).stripTrailingZeros().toPlainString()
                    : utilityResult;
            Screen.setClipboard(value);
            mc.gui.getChat().addMessage(new LiteralText(expression + " = " + value + " (copied)"));
        } catch (IllegalArgumentException e) {
            mc.gui.getChat().addMessage(new LiteralText("Invalid calculation: " + e.getMessage()));
        }
    }
}
