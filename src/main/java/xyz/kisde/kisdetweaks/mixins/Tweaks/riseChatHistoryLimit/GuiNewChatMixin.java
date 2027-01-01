package xyz.kisde.kisdetweaks.mixins.Tweaks.riseChatHistoryLimit;

import net.minecraft.client.gui.chat.ChatGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(ChatGui.class)
public abstract class GuiNewChatMixin {
    @ModifyConstant(
            method = "addMessage(Lnet/minecraft/text/Text;IIZ)V",
            constant = @Constant(intValue = 100)
    )
    private int riseChatLimit(int constant){
        if (TweaksToggle.RISE_CHAT_HISTORY_LIMIT.getBooleanValue()) {
            return 23333;
        }
        return constant;
    }
}
