import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.launch.MixinTweaker;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

/** Verifies Tweakeroo Free Camera HUD mixins with LiteLoader's bundled Mixin 0.7 engine. */
public class TweakerooFreeCameraMixinTest {
    private static final String MINECRAFT_ACCESSOR = "xyz/kisde/kisdetweaks/mixins/Accessors/MinecraftAccessor";

    public static void main(String[] args) throws Exception {
        boolean absent = args.length > 0 && "absent".equals(args[0]);
        String[] paths = System.getProperty("java.class.path").split(File.pathSeparator);
        URL[] urls = new URL[paths.length];
        for (int i = 0; i < paths.length; i++) urls[i] = new File(paths[i]).toURI().toURL();
        Launch.classLoader = new LaunchClassLoader(urls);
        Launch.blackboard = new HashMap<>();
        Launch.blackboard.put("TweakClasses", new ArrayList<String>());
        Launch.blackboard.put("Tweaks", new ArrayList<Object>());
        MixinTweaker tweaker = new MixinTweaker();
        tweaker.acceptOptions(java.util.Collections.emptyList(), null, null, "tweakeroo-free-camera-mixin-test");
        Method phase = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        phase.setAccessible(true);
        phase.invoke(null, MixinEnvironment.Phase.DEFAULT);
        MixinEnvironment.getDefaultEnvironment().setSide(MixinEnvironment.Side.CLIENT);
        assert MixinEnvironment.getCurrentEnvironment().getVersion().startsWith("0.7.") : "Use LiteLoader bundled Mixin 0.7";

        if (!absent) {
            if (Launch.classLoader.getClassBytes("fi.dy.masa.tweakeroo.util.CameraEntity") == null) {
                throw new AssertionError("present mode requires Tweakeroo on the classpath");
            }
            Mixins.addConfiguration("mixins.tweakeroo.json");
        } else if (Launch.classLoader.getClassBytes("fi.dy.masa.tweakeroo.util.CameraEntity") != null) {
            throw new AssertionError("absent mode requires a classpath without Tweakeroo");
        }
        Mixins.addConfiguration("mixins.tweakeroo-free-camera-test.json");

        Object transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
        if (transformer == null) {
            java.lang.reflect.Constructor<?> constructor =
                    Class.forName("org.spongepowered.asm.mixin.transformer.MixinTransformer").getDeclaredConstructor();
            constructor.setAccessible(true);
            transformer = constructor.newInstance();
        }
        Method transform = transformer.getClass().getMethod("transformClassBytes", String.class, String.class, byte[].class);

        ClassNode guiIngame = transformClass(transform, transformer, "biq");
        checkGuiIngameOrdering(guiIngame, !absent);

        ClassNode minecraft = transformClass(transform, transformer, "bib");
        checkMinecraftAccessor(minecraft);

        System.out.println("TweakerooFreeCameraMixinTest (" + (absent ? "absent" : "present")
                + ") passed with Mixin " + MixinEnvironment.getCurrentEnvironment().getVersion());
    }

    private static ClassNode transformClass(Method transform, Object transformer, String name) throws Exception {
        byte[] before = Launch.classLoader.getClassBytes(name);
        if (before == null) {
            throw new AssertionError("Missing class bytes for " + name);
        }
        byte[] after = (byte[]) transform.invoke(transformer, name, name, before);
        if (after == null || Arrays.equals(before, after)) {
            throw new AssertionError("Mixins did not transform " + name);
        }
        ClassNode node = new ClassNode();
        new ClassReader(after).accept(node, 0);
        return node;
    }

    private static void checkGuiIngameOrdering(ClassNode guiIngame, boolean expectTweakeroo) {
        MethodNode renderGameOverlay = findMethod(guiIngame, "a", "(F)V");
        if (renderGameOverlay == null) {
            throw new AssertionError("biq missing renderGameOverlay a(F)V");
        }
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode insn = renderGameOverlay.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if ("biq".equals(call.owner)) {
                    calls.add(call.name + call.desc);
                }
            }
        }

        int beginHotbar = findCallIndex(calls, "kisdetweaks$beginHotbarPlayerOverride");
        int renderHotbar = findExactIndex(calls, "a(Lbit;F)V");
        int endHotbar = findCallIndex(calls, "kisdetweaks$endHotbarPlayerOverride");
        int renderAttackIndicator = findExactIndex(calls, "a(FLbit;)V");
        int beginStats = findCallIndex(calls, "kisdetweaks$beginPlayerStatsOverride");
        int renderStats = findExactIndex(calls, "d(Lbit;)V");
        int endStats = findCallIndex(calls, "kisdetweaks$endPlayerStatsOverride");
        int beginMount = findCallIndex(calls, "kisdetweaks$beginMountHealthOverride");
        int renderMount = findExactIndex(calls, "e(Lbit;)V");
        int endMount = findCallIndex(calls, "kisdetweaks$endMountHealthOverride");

        if (!(beginHotbar < renderHotbar
                && renderHotbar < endHotbar
                && endHotbar < renderAttackIndicator
                && renderAttackIndicator < beginStats
                && beginStats < renderStats
                && renderStats < endStats
                && endStats < beginMount
                && beginMount < renderMount
                && renderMount < endMount)) {
            throw new AssertionError("Unexpected renderGameOverlay call order: "
                    + "beginHotbar=" + beginHotbar
                    + ", renderHotbar=" + renderHotbar
                    + ", endHotbar=" + endHotbar
                    + ", renderAttackIndicator=" + renderAttackIndicator
                    + ", beginStats=" + beginStats
                    + ", renderStats=" + renderStats
                    + ", endStats=" + endStats
                    + ", beginMount=" + beginMount
                    + ", renderMount=" + renderMount
                    + ", endMount=" + endMount
                    + "; calls=" + calls);
        }

        if (expectTweakeroo) {
            MethodNode renderHotbarMethod = findMethod(guiIngame, "a", "(Lbit;F)V");
            if (renderHotbarMethod == null) {
                throw new AssertionError("biq missing renderHotbar a(Lbit;F)V");
            }
            boolean foundTweakerooRedirect = false;
            for (AbstractInsnNode insn = renderHotbarMethod.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if (call.name.contains("returnRealPlayer")) {
                        foundTweakerooRedirect = true;
                        break;
                    }
                }
            }
            if (!foundTweakerooRedirect) {
                throw new AssertionError("Expected Tweakeroo returnRealPlayer redirect inside biq.a(Lbit;F)V");
            }
        }
    }

    private static void checkMinecraftAccessor(ClassNode minecraft) {
        if (minecraft.interfaces == null || !minecraft.interfaces.contains(MINECRAFT_ACCESSOR)) {
            throw new AssertionError("bib does not implement " + MINECRAFT_ACCESSOR + "; interfaces=" + minecraft.interfaces);
        }
        checkFieldAccessor(minecraft, "kisdetweaks$getRenderViewEntity", "()Lvg;", Opcodes.GETFIELD);
        checkFieldAccessor(minecraft, "kisdetweaks$setRenderViewEntity", "(Lvg;)V", Opcodes.PUTFIELD);
    }

    private static void checkFieldAccessor(ClassNode minecraft, String name, String desc, int expectedOpcode) {
        MethodNode method = findMethod(minecraft, name, desc);
        if (method == null) {
            throw new AssertionError("bib missing accessor method " + name + desc);
        }
        boolean foundField = false;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof FieldInsnNode) {
                FieldInsnNode field = (FieldInsnNode) insn;
                if (field.getOpcode() == expectedOpcode
                        && "bib".equals(field.owner)
                        && "ad".equals(field.name)
                        && "Lvg;".equals(field.desc)) {
                    foundField = true;
                }
            }
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if ("buq".equals(call.owner) && "a".equals(call.name) && "(Lvg;)V".equals(call.desc)) {
                    throw new AssertionError(name + desc + " must not call buq.a(Lvg;)");
                }
            }
        }
        if (!foundField) {
            throw new AssertionError(name + desc + " did not access bib.ad:Lvg; with opcode " + expectedOpcode);
        }
    }

    private static MethodNode findMethod(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (name.equals(method.name) && desc.equals(method.desc)) {
                return method;
            }
        }
        return null;
    }

    private static int findCallIndex(List<String> calls, String substring) {
        for (int i = 0; i < calls.size(); i++) {
            if (calls.get(i).contains(substring)) {
                return i;
            }
        }
        throw new AssertionError("Missing call containing " + substring + " in " + calls);
    }

    private static int findExactIndex(List<String> calls, String exact) {
        int index = calls.indexOf(exact);
        if (index < 0) {
            throw new AssertionError("Missing call " + exact + " in " + calls);
        }
        return index;
    }
}
