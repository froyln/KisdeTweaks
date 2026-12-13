package xyz.kisde.kisdetweaks.util;

import net.java.games.input.Controller;
import net.java.games.input.DirectAndRawInputEnvironmentPlugin;
import net.java.games.input.Mouse;
import net.minecraft.client.Minecraft;
import org.lwjgl.LWJGLUtil;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class RawInput {
    public static Minecraft minecraft = Minecraft.getMinecraft();
    private static Thread discoveryThread;
    public static volatile Mouse mouse;
    public static int pollingInterval = 1;
    public static final AtomicInteger dx = new AtomicInteger();
    public static final AtomicInteger dy = new AtomicInteger();


    private static volatile boolean enabled;

    public static void setEnabled(boolean value) {
        enabled = value;
        dx.set(0);
        dy.set(0);
    }

    public static void init() {
        if (LWJGLUtil.getPlatform() == LWJGLUtil.PLATFORM_WINDOWS) startTickMouse();
    }

    public static void startTickMouse() {
        Thread mouseTickThread = new Thread(() -> {
            while (true) {
                Mouse current = mouse;
                if (current != null) {
                    if (!current.poll()) {
                        dx.set(0);
                        dy.set(0);
                        mouse = null;
                    } else if (enabled && minecraft.currentScreen == null) {
                        dx.addAndGet((int) current.getX().getPollData());
                        dy.addAndGet((int) current.getY().getPollData());
                    }
                }

                try {
                    Thread.sleep(pollingInterval);
                } catch (InterruptedException e) {
                    LiteModKisdeTweaks.LOGGER.error(e.getStackTrace());
                }
            }
        });

        mouseTickThread.setName("mouseTickThread");
        mouseTickThread.setDaemon(true);
        mouseTickThread.start();
    }

    public static synchronized void getMouse() {
        if (LWJGLUtil.getPlatform() != LWJGLUtil.PLATFORM_WINDOWS || mouse != null
                || (discoveryThread != null && discoveryThread.isAlive())) return;

        discoveryThread = new Thread(() -> {
            DirectAndRawInputEnvironmentPlugin directEnv = new DirectAndRawInputEnvironmentPlugin();
            List<Mouse> mice = new ArrayList<>();
            for (Controller controller : directEnv.getControllers()) {
                if (controller instanceof Mouse) mice.add((Mouse) controller);
            }

            while (!mice.isEmpty()) {
                for (Mouse candidate : mice) {
                    if (candidate.poll() && (Math.abs(candidate.getX().getPollData()) > 0.1f
                            || Math.abs(candidate.getY().getPollData()) > 0.1f)) {
                        mouse = candidate;
                        return;
                    }
                }
                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }, "getMouseThread");
        discoveryThread.setDaemon(true);
        discoveryThread.start();
    }

    // todo: add Action to get mouse when mouse re-connected
}
