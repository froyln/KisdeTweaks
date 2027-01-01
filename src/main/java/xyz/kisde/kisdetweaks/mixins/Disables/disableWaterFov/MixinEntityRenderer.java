package xyz.kisde.kisdetweaks.mixins.Disables.disableWaterFov;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(GameRenderer.class)
public abstract class MixinEntityRenderer {
    @Redirect(
            method = "getFov",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/block/state/BlockState;getMaterial()Lnet/minecraft/block/material/Material;"
            )
    )
    private Material getMaterial(BlockState instance) {
        if (DisableToggle.DISABLE_WATER_FOV.getBooleanValue()) {
            return Material.AIR;
        }
        return instance.getMaterial();
    }
}
