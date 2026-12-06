import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import xyz.kisde.kisdetweaks.util.HotkeyRecovery;

public class HotkeyRecoveryTest {
    public static void main(String[] args) {
        HotkeyRecovery recovery = new HotkeyRecovery();
        assert !recovery.poll(true);
        assert recovery.poll(false);
        assert !recovery.poll(false);
        assert recovery.poll(true);
        assert !recovery.poll(true);
        for (int i = 0; i < 10000; i++) assert !recovery.poll(true);

        List<Integer> pressed = new ArrayList<>(Arrays.asList(56, 50, -97, 999));
        List<Integer> released = new ArrayList<>();
        // Alt and mouse-back releases were lost; M is really held; an unknown key must be preserved.
        HotkeyRecovery.reconcile(pressed, key -> key == 50 ? 1 : key == 999 ? -1 : 0, released::add);
        assert pressed.equals(Arrays.asList(50, 999));
        assert released.equals(Arrays.asList(56, -97));
        HotkeyRecovery.reconcile(pressed, key -> key == 50 ? 1 : -1, released::add);
        assert released.size() == 2; // A delayed real release must not generate another transition.
        for (int i = 0; i < 10000; i++) HotkeyRecovery.reconcile(pressed, key -> 1, released::add);
        assert pressed.equals(Arrays.asList(50, 999)); // Real long holds do not expire.
        HotkeyRecovery.reconcile(pressed, key -> key == 50 ? 0 : -1, released::add);
        assert pressed.equals(Arrays.asList(999));
        assert released.equals(Arrays.asList(56, -97, 50));
        // Release callbacks can modify the live list safely.
        pressed.clear();
        pressed.addAll(Arrays.asList(29, 42));
        HotkeyRecovery.reconcile(pressed, key -> 0, key -> pressed.clear());
        assert pressed.isEmpty();
        System.out.println("HotkeyRecoveryTest passed");
    }
}
