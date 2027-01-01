package xyz.kisde.kisdetweaks.mixins.Tweaks.betterBooks;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.BookEditScreen;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.BookEditor;
import xyz.kisde.kisdetweaks.util.BookEditor.Line;

@Mixin(BookEditScreen.class)
public abstract class MixinGuiScreenBook extends Screen {
    @Shadow @Final private boolean unsigned;
    @Shadow private boolean signing;
    @Shadow private int currentPage;
    @Shadow private NbtList pagesNbt;
    @Shadow private boolean dirty;
    @Shadow private int tickCounter;

    @Unique private final BookEditor kisdetweaks$editor = new BookEditor();
    @Unique private int kisdetweaks$page = -1;

    @Unique private String kisdetweaks$currentPage() {
        return pagesNbt != null && currentPage >= 0 && currentPage < pagesNbt.size()
                ? pagesNbt.getString(currentPage) : "";
    }

    @Unique private boolean kisdetweaks$editing() {
        return Configs.Generic.BETTER_BOOKS_ENABLED.getBooleanValue() && unsigned && !signing;
    }

    @Unique private void kisdetweaks$sync() {
        String text = kisdetweaks$currentPage();
        if (kisdetweaks$page != currentPage || !kisdetweaks$editor.text.equals(text)) {
            kisdetweaks$editor.reset(text);
            kisdetweaks$page = currentPage;
        }
    }

    @Unique private boolean kisdetweaks$allowed(String text) {
        // Preserve vanilla's page limits and its cursor-height allowance.
        return text.length() < 256
                && BookEditor.lines(text, textRenderer::getWidth).size() * textRenderer.fontHeight <= 128
                && textRenderer.splitAndGetHeight(text + "\u00a70_", 118) <= 128;
    }

    @Inject(method = "keyPressed(CI)V", at = @At("HEAD"), cancellable = true)
    private void kisdetweaks$editPage(char typedChar, int keyCode, CallbackInfo ci) {
        if (!Configs.Generic.BETTER_BOOKS_ENABLED.getBooleanValue() || signing) return;
        if (!unsigned) {
            if (Screen.isCopy(keyCode)) {
                Screen.setClipboard(kisdetweaks$currentPage());
                ci.cancel();
            }
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) return;
        kisdetweaks$sync();
        BookEditor editor = kisdetweaks$editor;
        boolean shift = Screen.isShiftDown();
        boolean ctrl = Screen.isControlDown();
        if (Screen.isSelectAll(keyCode)) {
            editor.move(0, false);
            editor.move(editor.text.length(), true);
        } else if (Screen.isCopy(keyCode) || Screen.isCut(keyCode)) {
            Screen.setClipboard(editor.selected());
            if (Screen.isCut(keyCode)) editor.replace("", this::kisdetweaks$allowed);
        } else if (Screen.isPaste(keyCode)) {
            String pasted = Screen.getClipboard().replace("\r\n", "\n").replace('\r', '\n');
            StringBuilder clean = new StringBuilder();
            for (char c : pasted.toCharArray()) {
                if (c == '\n' || SharedConstants.isValidChatChar(c)) clean.append(c);
            }
            if (clean.length() > 0) editor.replace(clean.toString(), this::kisdetweaks$allowed);
        } else if (keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT) {
            editor.horizontal(keyCode == Keyboard.KEY_LEFT ? -1 : 1, shift, ctrl);
        } else if (keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN) {
            editor.vertical(keyCode == Keyboard.KEY_UP ? -1 : 1, shift, textRenderer::getWidth);
        } else if (keyCode == Keyboard.KEY_HOME || keyCode == Keyboard.KEY_END) {
            List<Line> lines = editor.lines(textRenderer::getWidth);
            Line line = lines.get(editor.line(lines));
            editor.move(keyCode == Keyboard.KEY_HOME ? (ctrl ? 0 : line.start)
                    : (ctrl ? editor.text.length() : line.end), shift);
        } else if (keyCode == Keyboard.KEY_BACK || keyCode == Keyboard.KEY_DELETE) {
            editor.delete(keyCode == Keyboard.KEY_BACK ? -1 : 1, ctrl, this::kisdetweaks$allowed);
        } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            editor.replace("\n", this::kisdetweaks$allowed);
        } else if (!ctrl && SharedConstants.isValidChatChar(typedChar)) {
            editor.replace(Character.toString(typedChar), this::kisdetweaks$allowed);
        }
        if (!editor.text.equals(kisdetweaks$currentPage()) && pagesNbt != null
                && currentPage >= 0 && currentPage < pagesNbt.size()) {
            pagesNbt.setElement(currentPage, new NbtString(editor.text));
            dirty = true;
        }
        ci.cancel();
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/TextRenderer;splitAndDraw(Ljava/lang/String;IIII)V"))
    private void kisdetweaks$drawEditor(TextRenderer font, String text, int x, int y, int wrapWidth, int color) {
        if (!kisdetweaks$editing()) {
            font.splitAndDraw(text, x, y, wrapWidth, color);
            return;
        }
        kisdetweaks$sync();
        BookEditor editor = kisdetweaks$editor;
        List<Line> lines = editor.lines(font::getWidth);
        int cursorRow = editor.line(lines);
        for (int row = 0; row < lines.size(); row++) {
            Line line = lines.get(row);
            int top = y + row * font.fontHeight;
            int start = Math.max(line.start, editor.start());
            int end = Math.min(line.end, editor.end());
            if (start < end) {
                int left = x + font.getWidth(editor.text.substring(line.start, start));
                int right = x + font.getWidth(editor.text.substring(line.start, end));
                fill(left, top - 1, right, top + font.fontHeight, 0x806699FF);
            }
            font.draw(editor.text.substring(line.start, line.end), x, top, color);
            if (row == cursorRow && tickCounter / 6 % 2 == 0) {
                int caret = x + font.getWidth(editor.text.substring(line.start, Math.min(editor.cursor, line.end)));
                fill(caret, top - 1, caret + 1, top + font.fontHeight - 1, 0xFF000000);
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void kisdetweaks$placeCaret(int mouseX, int mouseY, int button, CallbackInfo ci) {
        int x = (width - 192) / 2 + 36;
        if (button != 0 || !kisdetweaks$editing() || mouseX < x || mouseX > x + 116
                || mouseY < 34 || mouseY >= 162) return;
        kisdetweaks$sync();
        List<Line> lines = kisdetweaks$editor.lines(textRenderer::getWidth);
        int row = Math.min(lines.size() - 1, (mouseY - 34) / textRenderer.fontHeight);
        kisdetweaks$editor.move(kisdetweaks$editor.atX(lines.get(row), mouseX - x,
                textRenderer::getWidth), Screen.isShiftDown());
        ci.cancel();
    }
}
