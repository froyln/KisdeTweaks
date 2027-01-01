package xyz.kisde.kisdetweaks.util;

import malilib.gui.BaseScreen;
import malilib.input.ActionResult;
import malilib.input.KeyAction;
import malilib.input.KeyBind;
import malilib.input.callback.HotkeyCallback;
import net.minecraft.client.gui.screen.Screen;

public final class MenuHotkeyGuard {
    private static final ThreadLocal<Boolean> IN_CALLBACK = new ThreadLocal<>();

    private MenuHotkeyGuard() {}

    public static ActionResult runCallback(HotkeyCallback callback, KeyAction action, KeyBind key) {
        if (Boolean.TRUE.equals(IN_CALLBACK.get())) {
            return callback.onKeyAction(action, key);
        }

        IN_CALLBACK.set(true);
        try {
            return callback.onKeyAction(action, key);
        } finally {
            IN_CALLBACK.remove();
        }
    }

    public static boolean shouldBlock(Screen current, Screen next) {
        return current instanceof BaseScreen && next instanceof BaseScreen
                && Boolean.TRUE.equals(IN_CALLBACK.get())
                && next != ((BaseScreen) current).getParent();
    }
}
