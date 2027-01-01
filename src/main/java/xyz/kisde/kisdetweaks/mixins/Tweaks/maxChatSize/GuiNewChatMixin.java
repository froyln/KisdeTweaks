package xyz.kisde.kisdetweaks.mixins.Tweaks.maxChatSize;

import net.minecraft.client.gui.chat.ChatGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import xyz.kisde.kisdetweaks.config.Configs;

@Mixin(ChatGui.class)
public abstract class GuiNewChatMixin {
    @ModifyConstant(
            method = "getHeight(F)I",
            constant = @Constant(floatValue = 160.0F),
            require = 0
    )
    private static float maxChatHeight(float constant) {
        if (Configs.Generic.MAX_CHAT_HEIGHT.isModified()){
            constant = Configs.Generic.MAX_CHAT_HEIGHT.getIntegerValue() - 20;
        }
        return constant;
    }

    @ModifyConstant(
            method = "getWidth(F)I",
            constant = @Constant(floatValue = 280.0F),
            require = 0
    )
    private static float maxChatWidth(float constant) {
        if (Configs.Generic.MAX_CHAT_WIDTH.isModified()){
            constant = Configs.Generic.MAX_CHAT_WIDTH.getIntegerValue() - 40;
        }
        return constant;
    }
}
