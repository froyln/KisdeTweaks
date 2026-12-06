import com.sun.jna.Native;
import com.sun.jna.NativeLong;
import com.sun.jna.Pointer;
import com.sun.jna.Library;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import xyz.kisde.kisdetweaks.util.NativeInputState;
import xyz.kisde.kisdetweaks.util.HotkeyRecovery;

public class NativeInputStateTest {
    public interface TestXlib extends NativeInputState.Xlib {
        byte XKeysymToKeycode(Pointer display, NativeLong symbol);
        int XSync(Pointer display, int discard);
    }
    public interface Xtest extends Library {
        int XTestFakeKeyEvent(Pointer display, int key, int pressed, NativeLong delay);
        int XTestFakeButtonEvent(Pointer display, int button, int pressed, NativeLong delay);
    }
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--probe")) {
            try (NativeInputState state = new NativeInputState()) {
                state.poll();
                assert state.state(56) >= 0;
                assert state.state(-97) >= 0;
                System.out.println("NativeInputState probe passed on current display (read-only)");
            }
            return;
        }
        TestXlib xlib = Native.loadLibrary("X11", TestXlib.class);
        Xtest xtest = Native.loadLibrary("Xtst", Xtest.class);
        Pointer display = xlib.XOpenDisplay(null);
        assert display != null;
        int alt = Byte.toUnsignedInt(xlib.XKeysymToKeycode(display, new NativeLong(0xffe9)));
        int shift = Byte.toUnsignedInt(xlib.XKeysymToKeycode(display, new NativeLong(0xffe1)));
        int letter = Byte.toUnsignedInt(xlib.XKeysymToKeycode(display, new NativeLong('m')));
        try (NativeInputState state = new NativeInputState()) {
            state.poll();
            assert state.state(56) == 0;
            assert state.state(-97) == 0;
            assert state.state(999) == -1;
            assert state.state(-199) == -1;
            xtest.XTestFakeKeyEvent(display, alt, 1, new NativeLong(0));
            xtest.XTestFakeKeyEvent(display, shift, 1, new NativeLong(0));
            xtest.XTestFakeKeyEvent(display, letter, 1, new NativeLong(0));
            xtest.XTestFakeButtonEvent(display, 8, 1, new NativeLong(0));
            xlib.XSync(display, 0);
            for (int i = 0; i < 20; i++) {
                state.poll();
                assert state.state(56) == 1;
                assert state.state(42) == 1;
                assert state.state(50) == 1;
                assert state.state(-97) == 1;
            }
            xtest.XTestFakeKeyEvent(display, alt, 0, new NativeLong(0));
            xtest.XTestFakeButtonEvent(display, 8, 0, new NativeLong(0));
            xlib.XSync(display, 0);
            state.poll();
            assert state.state(56) == 0;
            assert state.state(-97) == 0;
            assert state.state(42) == 1;
            assert state.state(50) == 1;
            // Simulate LWJGL still reporting the released Alt and side button as held.
            List<Integer> cached = new ArrayList<>(Arrays.asList(56, 42, 50, -97));
            List<Integer> releases = new ArrayList<>();
            HotkeyRecovery.reconcile(cached, state::state, releases::add);
            assert cached.equals(Arrays.asList(42, 50));
            assert releases.equals(Arrays.asList(56, -97));
            HotkeyRecovery.reconcile(cached, state::state, releases::add);
            assert releases.size() == 2;
            xtest.XTestFakeKeyEvent(display, shift, 0, new NativeLong(0));
            xtest.XTestFakeKeyEvent(display, letter, 0, new NativeLong(0));
            xlib.XSync(display, 0);
            state.poll();
            HotkeyRecovery.reconcile(cached, state::state, releases::add);
            assert cached.isEmpty();
            state.close();
            assert state.state(56) == -1;
        } finally {
            xtest.XTestFakeKeyEvent(display, alt, 0, new NativeLong(0));
            xtest.XTestFakeKeyEvent(display, shift, 0, new NativeLong(0));
            xtest.XTestFakeKeyEvent(display, letter, 0, new NativeLong(0));
            xtest.XTestFakeButtonEvent(display, 8, 0, new NativeLong(0));
            xlib.XSync(display, 0);
            xlib.XCloseDisplay(display);
        }
        System.out.println("NativeInputStateTest passed: real X11 keyboard/XInput2 mouse releases reconcile stale caches");
    }
}
