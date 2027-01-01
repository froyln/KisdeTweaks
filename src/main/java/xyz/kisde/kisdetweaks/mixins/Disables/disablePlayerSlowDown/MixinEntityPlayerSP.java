package xyz.kisde.kisdetweaks.mixins.Disables.disablePlayerSlowDown;

import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(LocalClientPlayerEntity.class)
public abstract class MixinEntityPlayerSP extends LivingEntity {

    @Shadow
    private boolean usingItem;

    public MixinEntityPlayerSP(World worldIn) {
        super(worldIn);
    }

    @Redirect(
            method = "mobTick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;isUsingItem()Z",
                    ordinal = 0
            )
    )
    private boolean isUsingItem(LocalClientPlayerEntity playerSP) {
        if (DisableToggle.DISABLE_SLOW_DOWN.getBooleanValue()) {
            return false;
        }
        return this.usingItem;
    }
}
