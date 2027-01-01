package xyz.kisde.kisdetweaks.mixins.Disables.disableBeaconBeam;

import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.client.render.block.entity.BeaconRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(BeaconRenderer.class)
public abstract class MixinTileEntityBeaconRenderer {
    @Inject(
            method = "render(Lnet/minecraft/block/entity/BeaconBlockEntity;DDDFIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void disableBeaconBeam(BeaconBlockEntity te, double x, double y, double z, float partialTicks, int destroyStage, float alpha, CallbackInfo ci) {
        if (DisableToggle.DISABLE_BEACON_BEAM.getBooleanValue()) {
            ci.cancel();
        }
    }
}
