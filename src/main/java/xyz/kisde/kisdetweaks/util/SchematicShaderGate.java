package xyz.kisde.kisdetweaks.util;

import java.lang.reflect.Field;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;

public final class SchematicShaderGate {
    public enum State {
        OFF, ACTIVE, UNKNOWN
    }

    private static final String[] SHADER_CLASSES = {"net.optifine.shaders.Shaders", "shadersmod.client.Shaders"};

    private final ClassLoader loader;
    private Field activeFlag;
    private boolean resolved;
    private boolean failed;

    public SchematicShaderGate(ClassLoader loader) {
        this.loader = loader;
    }

    public State state() {
        if (failed) return State.UNKNOWN;
        try {
            if (!resolved) {
                resolved = true;
                Throwable unavailable = null;
                for (String candidate : SHADER_CLASSES) {
                    try {
                        Class<?> shaders = Class.forName(candidate, false, loader);
                        activeFlag = shaders.getField("shaderPackLoaded");
                        break;
                    } catch (ClassNotFoundException ignored) {
                        // This shader implementation is absent.
                    } catch (NoSuchFieldException | LinkageError | RuntimeException e) {
                        unavailable = e;
                    }
                }
                if (activeFlag == null && unavailable != null) {
                    failed = true;
                    LiteModKisdeTweaks.LOGGER.warn("Could not inspect the legacy shader state", unavailable);
                    return State.UNKNOWN;
                }
            }
            return activeFlag != null && activeFlag.getBoolean(null) ? State.ACTIVE : State.OFF;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            failed = true;
            LiteModKisdeTweaks.LOGGER.warn("Could not inspect the legacy shader state", e);
            return State.UNKNOWN;
        }
    }
}
