package xyz.kisde.kisdetweaks.mixins.Fixes;

import java.util.List;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import fi.dy.masa.malilib.input.KeyBind;
import fi.dy.masa.malilib.input.KeyBindImpl;
import fi.dy.masa.malilib.input.Keys;
import fi.dy.masa.malilib.registry.Registry;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import org.lwjgl.opengl.Display;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.mixins.Accessors.KeyBindStateAccessor;
import xyz.kisde.kisdetweaks.mixins.Accessors.HotkeyManagerAccessor;
import xyz.kisde.kisdetweaks.util.HotkeyRecovery;
import xyz.kisde.kisdetweaks.util.NativeInputState;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;

@Mixin(value = KeyBindImpl.class, remap = false)
public abstract class MixinKeyBindRecovery {
    @Shadow @Final private static IntArrayList PRESSED_KEYS;
    @Shadow private static int triggeredCount;
    @Unique private static NativeInputState kisdetweaks$nativeInput;
    @Unique private static boolean kisdetweaks$nativeAttempted;
    @Unique private static Field kisdetweaks$mouseEvents;

    @Unique
    private static void kisdetweaks$reconcile() {
        // Preserve queued press/release order, including input left after a consumed hotkey.
        if (Keyboard.getNumKeyboardEvents() != 0) return;
        try {
            if (kisdetweaks$mouseEvents == null) {
                kisdetweaks$mouseEvents = Mouse.class.getDeclaredField("readBuffer");
                kisdetweaks$mouseEvents.setAccessible(true);
            }
            ByteBuffer events = (ByteBuffer) kisdetweaks$mouseEvents.get(null);
            if (events != null && events.hasRemaining()) return;
        } catch (ReflectiveOperationException e) {
            if (!kisdetweaks$nativeAttempted) {
                LiteModKisdeTweaks.LOGGER.warn("Cannot inspect mouse event queue; native reconciliation disabled", e);
                kisdetweaks$nativeAttempted = true;
            }
            return;
        }
        if (!kisdetweaks$nativeAttempted) {
            kisdetweaks$nativeAttempted = true;
            try {
                kisdetweaks$nativeInput = new NativeInputState();
                LiteModKisdeTweaks.LOGGER.info("MaLiLib hotkey recovery: independent X11 keyboard and XInput2 mouse polling enabled");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                LiteModKisdeTweaks.LOGGER.warn("Native input polling unavailable; using event/focus recovery", e);
            }
        }
        if (kisdetweaks$nativeInput != null) {
            try {
                kisdetweaks$nativeInput.poll();
            } catch (RuntimeException | LinkageError e) {
                kisdetweaks$nativeInput.close();
                kisdetweaks$nativeInput = null;
                LiteModKisdeTweaks.LOGGER.warn("Native input polling failed; using event/focus recovery", e);
            }
        }
        // Mixin 0.7 cannot remap an accessor interface captured by a lambda in another target.
        HotkeyRecovery.reconcile(PRESSED_KEYS, key -> {
            int state = kisdetweaks$nativeInput == null ? -1 : kisdetweaks$nativeInput.state(key);
            return state < 0 ? (Keys.isKeyDown(key) ? 1 : 0) : state;
        }, key -> ((HotkeyManagerAccessor) Registry.HOTKEY_MANAGER).kisdetweaks$checkKeyBindsForChanges(key));
        if (PRESSED_KEYS.isEmpty()) triggeredCount = 0;
    }

    @Unique
    private static void kisdetweaks$recover(boolean active) {
        if (!HotkeyRecovery.INSTANCE.poll(active)) return;
        PRESSED_KEYS.clear();
        triggeredCount = 0;
        for (List<KeyBind> keyBinds : ((HotkeyManagerAccessor) Registry.HOTKEY_MANAGER).kisdetweaks$getHotkeyMap().values()) {
            for (KeyBind keyBind : keyBinds) {
                if (keyBind instanceof KeyBindStateAccessor) {
                    ((KeyBindStateAccessor) keyBind).kisdetweaks$setPressed(false);
                }
            }
        }
    }

    @Inject(method = "onKeyInputPre", at = @At("HEAD"), cancellable = true)
    private static void recoverBeforeInput(int keyCode, int scanCode, int modifiers, char character,
                                          boolean pressed, CallbackInfo ci) {
        if (!Configs.Fixes.MALILIB_HOTKEY_RECOVERY.getBooleanValue()) return;
        boolean active = Display.isActive();
        kisdetweaks$recover(active);
        if (!active) {
            ci.cancel();
            return;
        }

    }

    @Inject(method = "reCheckPressedKeys", at = @At("HEAD"), cancellable = true)
    private static void recoverAfterInput(CallbackInfo ci) {
        if (!Configs.Fixes.MALILIB_HOTKEY_RECOVERY.getBooleanValue()) return;
        boolean active = Display.isActive();
        kisdetweaks$recover(active);
        if (active) kisdetweaks$reconcile();
        ci.cancel();
    }
}
