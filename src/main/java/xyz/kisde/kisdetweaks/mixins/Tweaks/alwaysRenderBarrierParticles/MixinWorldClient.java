package xyz.kisde.kisdetweaks.mixins.Tweaks.alwaysRenderBarrierParticles;

import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(ClientWorld.class)
public abstract class MixinWorldClient {
    @ModifyArg(
            method = "doRandomDisplayTicks",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/world/ClientWorld;doRandomDisplayTick(IIIILjava/util/Random;ZLnet/minecraft/util/math/BlockPos$Mutable;)V"
            )
    )
    private boolean alwaysRenderBarrier(boolean flag) {
        return TweaksToggle.ALWAYS_RENDER_BARRIER_PARTICLES.getBooleanValue() || flag;
    }
}
