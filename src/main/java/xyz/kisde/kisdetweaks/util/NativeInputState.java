package xyz.kisde.kisdetweaks.util;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.NativeLong;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.ptr.DoubleByReference;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.NativeLongByReference;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/** Independent X server snapshots; LWJGL's event cache is not authoritative after a lost release. */
public final class NativeInputState implements AutoCloseable {
    public interface Xlib extends Library {
        Pointer XOpenDisplay(String name);
        int XCloseDisplay(Pointer display);
        int XQueryKeymap(Pointer display, byte[] keys);
        Pointer XGetKeyboardMapping(Pointer display, byte first, int count, IntByReference width);
        int XFree(Pointer memory);
        NativeLong XDefaultRootWindow(Pointer display);
    }
    public interface Xinput extends Library {
        int XIQueryVersion(Pointer display, IntByReference major, IntByReference minor);
        int XIGetClientPointer(Pointer display, NativeLong window, IntByReference device);
        Pointer XIQueryDevice(Pointer display, int device, IntByReference count);
        void XIFreeDeviceInfo(Pointer info);
        int XIQueryPointer(Pointer display, int device, NativeLong window,
                NativeLongByReference root, NativeLongByReference child,
                DoubleByReference rootX, DoubleByReference rootY,
                DoubleByReference windowX, DoubleByReference windowY,
                Buttons buttons, Modifiers modifiers, Modifiers group);
    }
    public static class Device extends Structure {
        public int id;
        public Pointer name;
        public int use, attachment, enabled, classesCount;
        public Pointer classes;
        public Device(Pointer address) { super(address); read(); }
        @Override protected List<String> getFieldOrder() {
            return Arrays.asList("id", "name", "use", "attachment", "enabled", "classesCount", "classes");
        }
    }
    public static class Buttons extends Structure {
        public int length;
        public Pointer mask;
        @Override protected List<String> getFieldOrder() { return Arrays.asList("length", "mask"); }
    }
    public static class Modifiers extends Structure {
        public int base, latched, locked, effective;
        @Override protected List<String> getFieldOrder() { return Arrays.asList("base", "latched", "locked", "effective"); }
    }

    private final Xlib xlib;
    private final Xinput xinput;
    private final Pointer display;
    private final NativeLong rootWindow;
    private final int pointerDevice;
    private final int[][] keyCodes = new int[256][];
    private final boolean[] known = new boolean[256];
    private final boolean[] down = new boolean[256];
    private final byte[] keymap = new byte[32];
    private byte[] mouse = new byte[0];
    private boolean keyboardValid, mouseValid;
    private boolean closed;

    public NativeInputState() throws ReflectiveOperationException {
        // shortcut: native reconciliation is Linux/X11 only; add native backends before claiming other-platform coverage.
        if (!Platform.isLinux()) throw new UnsupportedOperationException("Native input reconciliation requires Linux/X11");
        xlib = Native.loadLibrary("X11", Xlib.class);
        display = xlib.XOpenDisplay(null);
        if (display == null) throw new IllegalStateException("Cannot open X display");
        try {
            rootWindow = xlib.XDefaultRootWindow(display);
            xinput = Native.loadLibrary("Xi", Xinput.class);
            if (xinput.XIQueryVersion(display, new IntByReference(2), new IntByReference(0)) != 0) {
                throw new IllegalStateException("XInput2 is unavailable");
            }
            IntByReference device = new IntByReference();
            if (xinput.XIGetClientPointer(display, new NativeLong(0), device) == 0) {
                IntByReference count = new IntByReference();
                Pointer devices = xinput.XIQueryDevice(display, 1, count);
                if (devices == null) throw new IllegalStateException("Cannot query XInput devices");
                try {
                    int size = new Device(devices).size();
                    for (int i = 0; i < count.getValue(); i++) {
                        Device candidate = new Device(devices.share((long) i * size));
                        if (candidate.use == 1 && candidate.enabled != 0) {
                            device.setValue(candidate.id);
                            break;
                        }
                    }
                } finally {
                    xinput.XIFreeDeviceInfo(devices);
                }
            }
            pointerDevice = device.getValue();
            if (pointerDevice <= 0) throw new IllegalStateException("No XInput master pointer");
            Method translate = Class.forName("org.lwjgl.opengl.LinuxKeycodes")
                    .getDeclaredMethod("mapKeySymToLWJGLKeyCode", long.class);
            translate.setAccessible(true);
            IntByReference width = new IntByReference();
            Pointer mapping = xlib.XGetKeyboardMapping(display, (byte) 8, 248, width);
            if (mapping == null) throw new IllegalStateException("Cannot read X keyboard mapping");
            try {
                for (int code = 8; code < 256; code++) {
                    int[] translated = new int[width.getValue()];
                    for (int column = 0; column < translated.length; column++) {
                        long offset = ((long) (code - 8) * translated.length + column) * NativeLong.SIZE;
                        int key = (Integer) translate.invoke(null, mapping.getNativeLong(offset).longValue());
                        translated[column] = key;
                        if (key > 0 && key < known.length) known[key] = true;
                    }
                    keyCodes[code] = translated;
                }
            } finally {
                xlib.XFree(mapping);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            xlib.XCloseDisplay(display);
            throw e;
        }
    }

    public void poll() {
        keyboardValid = mouseValid = false;
        if (closed) return;
        keyboardValid = xlib.XQueryKeymap(display, keymap) != 0;
        Arrays.fill(down, false);
        if (keyboardValid) {
            for (int code = 8; code < 256; code++) {
                if ((keymap[code / 8] & (1 << (code % 8))) == 0) continue;
                for (int key : keyCodes[code]) {
                    if (key > 0 && key < down.length) down[key] = true;
                }
            }
        }
        Buttons buttons = new Buttons();
        try {
            int ok = xinput.XIQueryPointer(display, pointerDevice, rootWindow,
                    new NativeLongByReference(), new NativeLongByReference(),
                    new DoubleByReference(), new DoubleByReference(), new DoubleByReference(), new DoubleByReference(),
                    buttons, new Modifiers(), new Modifiers());
            if (ok != 0 && buttons.length >= 0 && buttons.length <= 1024) {
                mouse = buttons.length == 0 ? new byte[0] : buttons.mask.getByteArray(0, buttons.length);
                mouseValid = true;
            }
        } finally {
            if (buttons.mask != null) xlib.XFree(buttons.mask);
        }
    }

    /** -1 means unknown; unknown states must never be treated as released. */
    public int state(int key) {
        if (key > 0 && key < known.length) {
            return keyboardValid && known[key] ? (down[key] ? 1 : 0) : -1;
        }
        int index = key + 100;
        if (key >= 0 || index < 0 || !mouseValid) return -1;
        int button;
        switch (index) {
            case 0: button = 1; break;
            case 1: button = 3; break;
            case 2: button = 2; break;
            case 3: button = 8; break;
            case 4: button = 9; break;
            case 5: button = 6; break;
            case 6: button = 7; break;
            default:
                if (index < 9) return -1;
                button = index + 1;
        }
        if (button / 8 >= mouse.length) return -1;
        return (mouse[button / 8] & (1 << (button % 8))) != 0 ? 1 : 0;
    }

    @Override public void close() {
        if (!closed) xlib.XCloseDisplay(display);
        closed = true;
        keyboardValid = mouseValid = false;
    }
}
