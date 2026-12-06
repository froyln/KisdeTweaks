import net.optifine.shaders.Shaders;
import xyz.kisde.kisdetweaks.util.SchematicShaderGate;

public class SchematicShaderGateTest {
    public static void main(String[] args) {
        ClassLoader parent = SchematicShaderGateTest.class.getClassLoader();
        SchematicShaderGate gate = new SchematicShaderGate(parent);
        assert gate.state() == SchematicShaderGate.State.OFF;
        Shaders.shaderPackLoaded = true;
        assert gate.state() == SchematicShaderGate.State.ACTIVE;
        Shaders.shaderPackLoaded = false;
        assert gate.state() == SchematicShaderGate.State.OFF;

        ClassLoader vanilla = new ClassLoader(parent) {
            @Override
            public Class<?> loadClass(String name) throws ClassNotFoundException {
                if (name.endsWith(".Shaders")) throw new ClassNotFoundException(name);
                return super.loadClass(name);
            }
        };
        assert new SchematicShaderGate(vanilla).state() == SchematicShaderGate.State.OFF;

        ClassLoader broken = new ClassLoader(parent) {
            @Override
            public Class<?> loadClass(String name) throws ClassNotFoundException {
                if (name.endsWith(".Shaders")) throw new NoClassDefFoundError("fixture shader dependency");
                return super.loadClass(name);
            }
        };
        SchematicShaderGate fallback = new SchematicShaderGate(broken);
        assert fallback.state() == SchematicShaderGate.State.UNKNOWN;
        assert fallback.state() == SchematicShaderGate.State.UNKNOWN;
    }
}
