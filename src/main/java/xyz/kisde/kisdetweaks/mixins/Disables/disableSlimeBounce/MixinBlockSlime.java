package xyz.kisde.kisdetweaks.mixins.Disables.disableSlimeBounce;

import net.minecraft.block.SlimeBlock;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(SlimeBlock.class)
public abstract class MixinBlockSlime {
    @Inject(
            method = "beforeCollision",
            at = @At("HEAD"),
            cancellable = true
    )
    private void noBounce(World worldIn, Entity entityIn, CallbackInfo ci) {
        if (DisableToggle.DISABLE_SLIME_BOUNCE.getBooleanValue() && entityIn instanceof LocalClientPlayerEntity) {
            entityIn.fallDistance = 0;
            //reset player's motion so player won't bounce when turing this off on slime
            entityIn.velocityY = 0.0D;
            ci.cancel();
        }
    }
}
