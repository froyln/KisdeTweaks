package xyz.kisde.kisdetweaks.mixins.Tweaks.creativeNoClip;

import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.living.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

/** Pistons and the like do not push a player who flies through blocks. */
@Mixin(Entity.class)
public abstract class MixinEntity {
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void kisdetweaks$noPush(MoverType type, double x, double y, double z, CallbackInfo ci) {
        if (type != MoverType.SELF && TweaksToggle.CREATIVE_NO_CLIP.getBooleanValue() && (Object) this instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity) (Object) this;
            if (player.isCreative() && player.abilities.flying) ci.cancel();
        }
    }
}
