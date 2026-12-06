package xyz.kisde.kisdetweaks.mixins.Optimizations;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.RenderChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.SchematicBuildStats;
import xyz.kisde.kisdetweaks.util.SchematicMotionPreview;
import xyz.kisde.kisdetweaks.util.SchematicSectionView;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.render.schematic.RenderChunkSchematicVbo", remap = false)
public abstract class MixinLitematicaChunkTiming {
    @Shadow(remap = false) private boolean overlayEnabled;
    @Shadow(remap = false) private boolean overlayTypeExtra;
    @Unique private static final ThreadLocal<long[]> kisdetweaks$timing = ThreadLocal.withInitial(() -> new long[2]);

    @Inject(method = "rebuildChunk", at = @At("HEAD"), remap = false, require = 0)
    private void kisdetweaks$startBuildTimer(CallbackInfo ci) {
        long[] timing = kisdetweaks$timing.get();
        timing[0] = Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_RENDER_STATS) ? System.nanoTime() : 0;
        timing[1] = 0;
    }

    @Redirect(method = "rebuildChunk", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lfi/dy/masa/litematica/render/schematic/ChunkCacheSchematic;isEmpty()Z"),
            remap = false, require = 0, allow = 1)
    private boolean kisdetweaks$skipEmptySection(@Coerce Object clientView) {
        // This call is reached only after the schematic section returns empty.
        boolean skip = Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_SKIP_EMPTY_SECTIONS)
                && (!overlayEnabled || !overlayTypeExtra);
        skip = skip || ((SchematicSectionView) clientView).isEmpty();
        if (skip && kisdetweaks$timing.get()[0] != 0) {
            kisdetweaks$timing.get()[1] = 1;
        }
        return skip;
    }

    @Inject(method = "rebuildChunk", at = @At("RETURN"), remap = false, require = 0)
    private void kisdetweaks$finishBuildTimer(CallbackInfo ci) {
        if (!Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_RENDER_STATS)) return;
        long[] timing = kisdetweaks$timing.get();
        if (timing[0] == 0) return;
        SchematicBuildStats.record(timing[0], System.nanoTime(),
                Minecraft.getMinecraft().isCallingFromMinecraftThread(), timing[1] != 0);
        timing[0] = 0;
    }

    @Inject(method = "makeCompileTaskChunkSchematic", at = @At("RETURN"), remap = false, require = 0)
    private void kisdetweaks$trackMovingBuild(CallbackInfoReturnable<Object> cir) {
        Object task = cir.getReturnValue();
        if (task != null) SchematicMotionPreview.scheduled((RenderChunk) (Object) this, task);
    }
}
