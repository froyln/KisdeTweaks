import fi.dy.masa.tweakeroo.util.CameraEntity;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import xyz.kisde.kisdetweaks.mixins.Accessors.MinecraftAccessor;
import xyz.kisde.kisdetweaks.util.TweakerooFreeCameraHud;

public class TweakerooFreeCameraHudTest {
    public static void main(String[] args) {
        testCameraEntitySwapAndRestore();
        testCameraEntitySubclassSwapAndRestore();
        testFixDisabledNoOp();
        testNormalGameplayNoOp();
        testNonCameraSpectatedEntityNoOp();
        testNullSafety();
        testExternalChangeDoesNotRestoreStaleCamera();
        testSequentialHudPhasesRestoreBetweenCalls();
        System.out.println("TweakerooFreeCameraHudTest passed (8 scenarios)");
    }

    private static void testCameraEntitySwapAndRestore() {
        Entity player = new DummyEntity();
        Entity camera = new CameraEntity();
        FakeMinecraftAccessor accessor = new FakeMinecraftAccessor(camera);

        Entity saved = TweakerooFreeCameraHud.beginHudPlayerOverride(true, accessor, player);
        assertSame("saved entity should be camera", camera, saved);
        assertSame("renderViewEntity should swap to player", player, accessor.kisdetweaks$getRenderViewEntity());

        TweakerooFreeCameraHud.endHudPlayerOverride(accessor, player, saved);
        assertSame("renderViewEntity should restore camera", camera, accessor.kisdetweaks$getRenderViewEntity());
    }

    private static void testCameraEntitySubclassSwapAndRestore() {
        Entity player = new DummyEntity();
        Entity cameraSubclass = new CameraEntity() { };
        FakeMinecraftAccessor accessor = new FakeMinecraftAccessor(cameraSubclass);

        assertTrue("subclass should be recognized as CameraEntity",
                TweakerooFreeCameraHud.isTweakerooCameraEntity(cameraSubclass));
        Entity saved = TweakerooFreeCameraHud.beginHudPlayerOverride(true, accessor, player);
        assertSame("saved entity should be camera subclass", cameraSubclass, saved);
        assertSame("renderViewEntity should swap to player", player, accessor.kisdetweaks$getRenderViewEntity());

        TweakerooFreeCameraHud.endHudPlayerOverride(accessor, player, saved);
        assertSame("renderViewEntity should restore camera subclass", cameraSubclass,
                accessor.kisdetweaks$getRenderViewEntity());
    }

    private static void testFixDisabledNoOp() {
        Entity player = new DummyEntity();
        Entity camera = new CameraEntity();
        FakeMinecraftAccessor accessor = new FakeMinecraftAccessor(camera);

        assertTrue("shouldUseRealPlayer must be false when disabled",
                !TweakerooFreeCameraHud.shouldUseRealPlayer(false, camera, player));
        Entity saved = TweakerooFreeCameraHud.beginHudPlayerOverride(false, accessor, player);
        assertSame("saved entity should be null when disabled", null, saved);
        assertSame("renderViewEntity should stay camera", camera, accessor.kisdetweaks$getRenderViewEntity());
    }

    private static void testNormalGameplayNoOp() {
        Entity player = new DummyEntity();
        FakeMinecraftAccessor accessor = new FakeMinecraftAccessor(player);

        Entity saved = TweakerooFreeCameraHud.beginHudPlayerOverride(true, accessor, player);
        assertSame("saved entity should be null in normal gameplay", null, saved);
        assertSame("renderViewEntity should stay player", player, accessor.kisdetweaks$getRenderViewEntity());
    }

    private static void testNonCameraSpectatedEntityNoOp() {
        Entity player = new DummyEntity();
        Entity spectated = new DummyEntity();
        FakeMinecraftAccessor accessor = new FakeMinecraftAccessor(spectated);

        assertTrue("plain entity must not match CameraEntity",
                !TweakerooFreeCameraHud.isTweakerooCameraEntity(spectated));
        Entity saved = TweakerooFreeCameraHud.beginHudPlayerOverride(true, accessor, player);
        assertSame("saved entity should be null for non-camera entity", null, saved);
        assertSame("renderViewEntity should stay spectated entity", spectated,
                accessor.kisdetweaks$getRenderViewEntity());
    }

    private static void testNullSafety() {
        Entity player = new DummyEntity();
        Entity camera = new CameraEntity();
        FakeMinecraftAccessor nullView = new FakeMinecraftAccessor(null);
        FakeMinecraftAccessor cameraView = new FakeMinecraftAccessor(camera);

        assertTrue("null entity must not match CameraEntity", !TweakerooFreeCameraHud.isTweakerooCameraEntity(null));
        assertSame("null accessor returns null", null, TweakerooFreeCameraHud.beginHudPlayerOverride(true, null, player));
        assertSame("null player returns null", null, TweakerooFreeCameraHud.beginHudPlayerOverride(true, cameraView, null));
        assertSame("null renderViewEntity returns null", null, TweakerooFreeCameraHud.beginHudPlayerOverride(true, nullView, player));
        assertSame("null Minecraft returns null", null, TweakerooFreeCameraHud.beginHudPlayerOverride(null));

        TweakerooFreeCameraHud.endHudPlayerOverride(null, player, camera);
        TweakerooFreeCameraHud.endHudPlayerOverride(cameraView, null, camera);
        TweakerooFreeCameraHud.endHudPlayerOverride(cameraView, player, null);
        TweakerooFreeCameraHud.endHudPlayerOverride(null, camera);
        TweakerooFreeCameraHud.endHudPlayerOverride(null, null);
        assertSame("camera unchanged after null end calls", camera, cameraView.kisdetweaks$getRenderViewEntity());
    }

    private static void testExternalChangeDoesNotRestoreStaleCamera() {
        Entity player = new DummyEntity();
        Entity camera = new CameraEntity();
        Entity replacement = new DummyEntity();
        FakeMinecraftAccessor accessor = new FakeMinecraftAccessor(camera);

        Entity saved = TweakerooFreeCameraHud.beginHudPlayerOverride(true, accessor, player);
        assertSame("swapped to player", player, accessor.kisdetweaks$getRenderViewEntity());

        accessor.kisdetweaks$setRenderViewEntity(replacement);
        TweakerooFreeCameraHud.endHudPlayerOverride(accessor, player, saved);
        assertSame("must not overwrite externally changed renderViewEntity", replacement,
                accessor.kisdetweaks$getRenderViewEntity());
    }

    private static void testSequentialHudPhasesRestoreBetweenCalls() {
        Entity player = new DummyEntity();
        Entity camera = new CameraEntity();
        FakeMinecraftAccessor accessor = new FakeMinecraftAccessor(camera);

        for (int phase = 0; phase < 3; phase++) {
            assertSame("phase " + phase + " should start on camera", camera, accessor.kisdetweaks$getRenderViewEntity());
            Entity saved = TweakerooFreeCameraHud.beginHudPlayerOverride(true, accessor, player);
            assertSame("phase " + phase + " should run on player", player, accessor.kisdetweaks$getRenderViewEntity());
            TweakerooFreeCameraHud.endHudPlayerOverride(accessor, player, saved);
            assertSame("phase " + phase + " should restore camera", camera, accessor.kisdetweaks$getRenderViewEntity());
        }
    }

    private static void assertSame(String message, Object expected, Object actual) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected=" + expected + " actual=" + actual);
        }
    }

    private static void assertTrue(String message, boolean condition) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class DummyEntity extends Entity {
        DummyEntity() {
            super(null);
        }

        @Override
        protected void entityInit() { }

        @Override
        protected void readEntityFromNBT(NBTTagCompound compound) { }

        @Override
        protected void writeEntityToNBT(NBTTagCompound compound) { }
    }

    private static final class FakeMinecraftAccessor implements MinecraftAccessor {
        private Entity renderViewEntity;

        FakeMinecraftAccessor(Entity renderViewEntity) {
            this.renderViewEntity = renderViewEntity;
        }

        @Override
        public Entity kisdetweaks$getRenderViewEntity() {
            return this.renderViewEntity;
        }

        @Override
        public void kisdetweaks$setRenderViewEntity(Entity entity) {
            this.renderViewEntity = entity;
        }

        @Override
        public void invokeClickMouse() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void invokeRightClickMouse() {
            throw new UnsupportedOperationException();
        }
    }
}
