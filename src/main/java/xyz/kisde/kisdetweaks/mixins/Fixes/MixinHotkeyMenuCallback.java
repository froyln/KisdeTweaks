package xyz.kisde.kisdetweaks.mixins.Fixes;

import malilib.input.ActionResult;
import malilib.input.KeyAction;
import malilib.input.KeyBind;
import malilib.input.KeyBindImpl;
import malilib.input.callback.HotkeyCallback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.util.MenuHotkeyGuard;

@Mixin(value = KeyBindImpl.class, remap = false)
public abstract class MixinHotkeyMenuCallback {
    @Redirect(method = "triggerKeyCallback", at = @At(value = "INVOKE",
            target = "Lmalilib/input/callback/HotkeyCallback;onKeyAction(Lmalilib/input/KeyAction;Lmalilib/input/KeyBind;)Lmalilib/input/ActionResult;"),
            require = 1)
    private ActionResult kisdetweaks$trackMenuHotkey(HotkeyCallback callback, KeyAction action, KeyBind key) {
        return MenuHotkeyGuard.runCallback(callback, action, key);
    }
}
