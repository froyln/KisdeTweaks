import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.launch.MixinTweaker;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

/** Verifies Item Scroller and transaction mixins with LiteLoader's bundled Mixin 0.7 engine. */
public class ItemScrollerMixinTest {
    public static void main(String[] args) throws Exception {
        boolean absent = args.length > 0 && "absent".equals(args[0]);
        String[] paths = System.getProperty("java.class.path").split(File.pathSeparator);
        URL[] urls = new URL[paths.length];
        for (int i = 0; i < paths.length; i++) urls[i] = new File(paths[i]).toURI().toURL();
        Launch.classLoader = new LaunchClassLoader(urls);
        Launch.blackboard = new HashMap<>();
        Launch.blackboard.put("TweakClasses", new java.util.ArrayList<String>());
        Launch.blackboard.put("Tweaks", new java.util.ArrayList<Object>());
        MixinTweaker tweaker = new MixinTweaker();
        tweaker.acceptOptions(java.util.Collections.emptyList(), null, null, "itemscroller-mixin-test");
        Method phase = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        phase.setAccessible(true);
        phase.invoke(null, MixinEnvironment.Phase.DEFAULT);
        MixinEnvironment.getDefaultEnvironment().setSide(MixinEnvironment.Side.CLIENT);
        assert MixinEnvironment.getCurrentEnvironment().getVersion().startsWith("0.7.") : "Use LiteLoader bundled Mixin 0.7";
        Mixins.addConfiguration("mixins.itemscroller-test.json");
        Object transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
        if (transformer == null) {
            java.lang.reflect.Constructor<?> constructor = Class.forName("org.spongepowered.asm.mixin.transformer.MixinTransformer").getDeclaredConstructor();
            constructor.setAccessible(true);
            transformer = constructor.newInstance();
        }
        Method transform = transformer.getClass().getMethod("transformClassBytes", String.class, String.class, byte[].class);

        if (!absent) {
            checkMethods(transform, transformer, "fi.dy.masa.itemscroller.input.KeybindCallbacks",
                    "kisdetweaks$safeMassCraft");
            checkMethods(transform, transformer, "fi.dy.masa.itemscroller.util.InventoryUtils",
                    "kisdetweaks$fixTryClearCursor",
                    "kisdetweaks$safeTryMoveItemsToCraftingGridSlots",
                    "kisdetweaks$safeDropStacksWhileHasItem",
                    "kisdetweaks$safeCraftAsManyItemsAsPossible",
                    "kisdetweaks$safeHandleRecipeRightClick",
                    "kisdetweaks$inventoryRecipeLength",
                    "kisdetweaks$inventoryRecipeItems",
                    "kisdetweaks$keepMatchingIngredients");
            checkInterface(transform, transformer, "fi.dy.masa.itemscroller.recipes.CraftingRecipe",
                    "xyz/kisde/kisdetweaks/util/StoredCraftingRecipe");
        } else if (Launch.classLoader.getClassBytes("fi.dy.masa.itemscroller.util.InventoryUtils") != null) {
            throw new AssertionError("absent mode requires a classpath without Item Scroller");
        }

        checkMethods(transform, transformer, "brz",
                "kisdetweaks$reject",
                "kisdetweaks$windowItems",
                "kisdetweaks$closeWindow");
        checkInterface(transform, transformer, "bmg",
                "xyz/kisde/kisdetweaks/mixins/Accessors/GuiContainerAccessor");

        System.out.println("ItemScrollerMixinTest (" + (absent ? "absent" : "present")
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

    private static void checkMethods(Method transform, Object transformer, String name, String... expected) throws Exception {
        ClassNode node = transformClass(transform, transformer, name);
        Set<String> found = new HashSet<>();
        for (MethodNode method : node.methods) {
            found.add(method.name);
        }
        for (String expectedName : expected) {
            boolean matched = false;
            for (String methodName : found) {
                if (methodName.contains(expectedName)) {
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                throw new AssertionError(name + " missing injected method " + expectedName + "; found " + found);
            }
        }
    }

    private static void checkInterface(Method transform, Object transformer, String name, String expectedIface) throws Exception {
        ClassNode node = transformClass(transform, transformer, name);
        if (node.interfaces == null || !node.interfaces.contains(expectedIface)) {
            throw new AssertionError(name + " does not implement " + expectedIface + "; interfaces=" + node.interfaces);
        }
    }
}
