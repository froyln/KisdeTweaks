package xyz.kisde.kisdetweaks.mixins.Optimizations;

import fi.dy.masa.malilib.overlay.message.MessageDispatcher;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.SchematicOutlineList;
import xyz.kisde.kisdetweaks.util.SchematicRenderMemory;

@Pseudo
@Mixin(targets = {
        "fi.dy.masa.litematica.render.schematic.RenderListSchematic",
        "fi.dy.masa.litematica.render.schematic.VboRenderListSchematic"
}, remap = false)
public abstract class MixinLitematicaOverlayLists {
    @Unique private static boolean kisdetweaks$outlineFilterFailed;
    @Inject(method = "renderBlockOverlays", at = @At("HEAD"), remap = false, require = 0)
    private void kisdetweaks$filterDistantOutlines(@Coerce Enum<?> overlayType, CallbackInfo ci) {
        if (kisdetweaks$outlineFilterFailed || !Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_REDUCE_DISTANT_OUTLINES)
                || !"OUTLINE".equals(overlayType.name()) || SchematicRenderMemory.isLow()) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) return;
        Entity camera = mc.getRenderViewEntity();
        if (camera == null) return;

        if ((Object) this instanceof SchematicOutlineList) {
            try {
                ((SchematicOutlineList) (Object) this).kisdetweaks$filterOutlines(camera, mc.getRenderPartialTicks(),
                        mc.gameSettings.renderDistanceChunks * 8.0);
            } catch (RuntimeException | LinkageError e) {
                kisdetweaks$outlineFilterFailed = true;
                LiteModKisdeTweaks.LOGGER.warn("Disabling distant outline filtering for this renderer", e);
                MessageDispatcher.error("kisdetweaks.message.litematica_outline_failed");
            }
        }
    }
}
