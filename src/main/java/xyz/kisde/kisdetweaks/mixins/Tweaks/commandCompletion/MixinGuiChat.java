package xyz.kisde.kisdetweaks.mixins.Tweaks.commandCompletion;

import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.render.Window;
import net.minecraft.network.packet.c2s.play.CommandSuggestionsC2SPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.HitResult;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.ChatCompletion;

@Mixin(ChatScreen.class)
public abstract class MixinGuiChat {
    @Shadow protected TextFieldWidget chatField;
    @Unique private final ChatCompletion kisdetweaks$completion = new ChatCompletion();

    @Unique
    private void kisdetweaks$refresh() {
        if (!Configs.Generic.COMMAND_COMPLETION_ENABLED.getBooleanValue()) return;
        kisdetweaks$completion.configure(Configs.Generic.COMMAND_COMPLETION_MODE.getValue().mode,
                Configs.Generic.COMMAND_COMPLETION_CASE_SENSITIVE.getBooleanValue(),
                Configs.Generic.COMMAND_COMPLETION_HIDDEN_PREFIX.getValue(),
                Configs.Generic.COMMAND_COMPLETION_NBT.getBooleanValue());
        kisdetweaks$completion.update(chatField.getText(), chatField.getCursor(),
                Configs.Generic.CALCULATOR_ENABLED.getBooleanValue());
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.networkHandler == null) return;
        String query = kisdetweaks$completion.request();
        if (query != null) {
            BlockPos target = mc.crosshairTarget != null && mc.crosshairTarget.type == HitResult.Type.BLOCK
                    ? mc.crosshairTarget.getPos() : null;
            mc.player.networkHandler.sendPacket(new CommandSuggestionsC2SPacket(query, target, false));
        }
    }

    @Inject(method = "accept", at = @At("HEAD"), cancellable = true)
    private void collectCompletions(String[] completions, CallbackInfo ci) {
        if (!Configs.Generic.COMMAND_COMPLETION_ENABLED.getBooleanValue()) return;
        if (!chatField.getText().startsWith("/") && !kisdetweaks$completion.pending()) return;
        kisdetweaks$completion.configure(Configs.Generic.COMMAND_COMPLETION_MODE.getValue().mode,
                Configs.Generic.COMMAND_COMPLETION_CASE_SENSITIVE.getBooleanValue(),
                Configs.Generic.COMMAND_COMPLETION_HIDDEN_PREFIX.getValue(),
                Configs.Generic.COMMAND_COMPLETION_NBT.getBooleanValue());
        kisdetweaks$completion.update(chatField.getText(), chatField.getCursor(),
                Configs.Generic.CALCULATOR_ENABLED.getBooleanValue());
        kisdetweaks$completion.receive(completions, Configs.Generic.CALCULATOR_ENABLED.getBooleanValue());
        kisdetweaks$refresh();
        ci.cancel();
    }

    @Inject(method = "keyPressed(CI)V", at = @At("HEAD"), cancellable = true)
    private void handleSuggestionKeys(char typedChar, int keyCode, CallbackInfo ci) throws IOException {
        if (!Configs.Generic.COMMAND_COMPLETION_ENABLED.getBooleanValue()) {
            if (keyCode == Keyboard.KEY_TAB && Configs.Generic.CALCULATOR_ENABLED.getBooleanValue()
                    && ChatCompletion.isLocalCalculation(chatField.getText())) ci.cancel();
            return;
        }
        kisdetweaks$refresh();
        boolean arrow = keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN;
        if (kisdetweaks$completion.useHistory(arrow)) return;
        if (arrow) {
            if (chatField.getText().startsWith("/")) {
                kisdetweaks$completion.move(keyCode == Keyboard.KEY_UP ? 1 : -1);
            }
            ci.cancel();
            return;
        }
        // Preserve vanilla player-name completion for ordinary chat.
        if (!chatField.getText().startsWith("/")) {
            if (keyCode == Keyboard.KEY_TAB && kisdetweaks$completion.pending()) ci.cancel();
            return;
        }
        boolean shift = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        if (keyCode == Keyboard.KEY_TAB) {
            kisdetweaks$apply(shift);
            ci.cancel();
        }
    }

    @Unique
    private void kisdetweaks$apply(boolean backwards) {
        String text = kisdetweaks$completion.apply(backwards, chatField.getMaxLength());
        if (text != null) {
            chatField.setText(text);
            chatField.setCursor(kisdetweaks$completion.cursor());
        }
    }

    @Inject(method = "keyPressed(CI)V", at = @At("TAIL"))
    private void refreshAfterKey(char typedChar, int keyCode, CallbackInfo ci) {
        kisdetweaks$refresh();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void refreshCompletion(CallbackInfo ci) {
        kisdetweaks$refresh();
    }

    @Inject(method = "render(IIF)V", at = @At("TAIL"))
    private void drawSuggestions(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        if (!Configs.Generic.COMMAND_COMPLETION_ENABLED.getBooleanValue()) return;
        Window resolution = new Window(Minecraft.getInstance());
        int width = resolution.getWidth();
        int bottom = resolution.getHeight() - 14;
        int first = kisdetweaks$completion.firstVisible();
        int rows = Math.min(8, kisdetweaks$completion.suggestions().size() - first);
        for (int row = 0; row < rows; row++) {
            int index = first + row;
            int y = bottom - (row + 1) * 12;
            int color = index == kisdetweaks$completion.selected() ? 0xE0606070 : 0xC0202020;
            ChatScreen.fill(4, y, Math.min(width - 4, 224), y + 12, color);
            Minecraft.getInstance().textRenderer.drawWithShadow(
                    Minecraft.getInstance().textRenderer.trim(
                            kisdetweaks$completion.label(index), Math.min(width - 4, 224) - 12),
                    8, y + 2, 0xFFFFFF);
        }
    }

    @Inject(method = "mouseClicked(III)V", at = @At("HEAD"), cancellable = true)
    private void clickSuggestion(int mouseX, int mouseY, int mouseButton, CallbackInfo ci) throws IOException {
        if (!Configs.Generic.COMMAND_COMPLETION_ENABLED.getBooleanValue() || mouseButton != 0) return;
        Window resolution = new Window(Minecraft.getInstance());
        int bottom = resolution.getHeight() - 14;
        int first = kisdetweaks$completion.firstVisible();
        int rows = Math.min(8, kisdetweaks$completion.suggestions().size() - first);
        if (mouseY >= bottom || mouseY < bottom - rows * 12
                || mouseX < 4 || mouseX >= Math.min(resolution.getWidth() - 4, 224)) return;
        int row = (bottom - 1 - mouseY) / 12;
        kisdetweaks$completion.select(first + row);
        kisdetweaks$apply(false);
        ci.cancel();
    }
}
