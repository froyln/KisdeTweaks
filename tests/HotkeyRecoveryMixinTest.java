import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.HashMap;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import org.spongepowered.asm.launch.MixinTweaker;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

/** Applies the recovery mixins with LiteLoader's actual bundled Mixin engine, without starting Minecraft. */
public class HotkeyRecoveryMixinTest {
    public static void main(String[] args) throws Exception {
        String[] paths = System.getProperty("java.class.path").split(File.pathSeparator);
        URL[] urls = new URL[paths.length];
        for (int i = 0; i < paths.length; i++) urls[i] = new File(paths[i]).toURI().toURL();
        Launch.classLoader = new LaunchClassLoader(urls);
        Launch.blackboard = new HashMap<>();
        Launch.blackboard.put("TweakClasses", new java.util.ArrayList<String>());
        Launch.blackboard.put("Tweaks", new java.util.ArrayList<Object>());
        MixinTweaker tweaker = new MixinTweaker();
        tweaker.acceptOptions(java.util.Collections.emptyList(), null, null, "recovery-test");
        Method phase = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        phase.setAccessible(true);
        phase.invoke(null, MixinEnvironment.Phase.DEFAULT);
        MixinEnvironment.getDefaultEnvironment().setSide(MixinEnvironment.Side.CLIENT);
        assert MixinEnvironment.getCurrentEnvironment().getVersion().startsWith("0.7.") : "Use LiteLoader bundled Mixin 0.7";
        Mixins.addConfiguration("mixins.hotkey-recovery-test.json");
        Object transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
        if (transformer == null) {
            java.lang.reflect.Constructor<?> constructor = Class.forName("org.spongepowered.asm.mixin.transformer.MixinTransformer").getDeclaredConstructor();
            constructor.setAccessible(true);
            transformer = constructor.newInstance();
        }
        Method transform = transformer.getClass().getMethod("transformClassBytes", String.class, String.class, byte[].class);
        for (String name : new String[] {"fi.dy.masa.malilib.input.KeyBindImpl", "fi.dy.masa.malilib.input.HotkeyManagerImpl"}) {
            byte[] before = Launch.classLoader.getClassBytes(name);
            byte[] after = (byte[]) transform.invoke(transformer, name, name, before);
            assert after != null && !java.util.Arrays.equals(before, after) : "Mixins did not apply to " + name;
            String constants = new String(after, java.nio.charset.StandardCharsets.ISO_8859_1);
            assert constants.contains("kisdetweaks$") : name;
        }
        System.out.println("HotkeyRecoveryMixinTest passed with Mixin " + MixinEnvironment.getCurrentEnvironment().getVersion());
    }
}
