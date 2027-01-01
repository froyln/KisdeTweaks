package xyz.kisde.kisdetweaks.input;

import malilib.input.MouseClickHandler;
import malilib.util.game.wrap.GameUtils;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

public class MouseInputHandlerImpl implements MouseClickHandler {
    public static boolean isLeftPressed;
    public static boolean isRightPressed;

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton, boolean buttonState) {
        if (TweaksToggle.QUICK_BLOCK_SWAP.getBooleanValue()) {
            if (mouseButton == GameUtils.getClient().options.attackKey.getKeyCode() + 100) {
                isLeftPressed = buttonState;
            }

            if (mouseButton == GameUtils.getClient().options.useKey.getKeyCode() + 100) {
                isRightPressed = buttonState;
            }
        }

        return false;
    }
}
