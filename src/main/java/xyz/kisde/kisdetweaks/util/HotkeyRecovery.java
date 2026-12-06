package xyz.kisde.kisdetweaks.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntUnaryOperator;

/** Reconcile only confirmed releases, never time spent holding a key. */
public final class HotkeyRecovery {
    public static final HotkeyRecovery INSTANCE = new HotkeyRecovery();
    private boolean active = true;

    public boolean poll(boolean windowActive) {
        boolean reset = active != windowActive;
        active = windowActive;
        return reset;
    }

    public static void reconcile(List<Integer> pressed, IntUnaryOperator state, IntConsumer release) {
        for (int key : new ArrayList<>(pressed)) {
            if (state.applyAsInt(key) == 0 && pressed.remove(Integer.valueOf(key))) {
                release.accept(key);
            }
        }
    }
}
