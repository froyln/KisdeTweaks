package xyz.kisde.kisdetweaks.mixins.Disables.disableBlockBreakingCooldown;

import net.minecraft.client.ClientPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinPLayerControllerMP {
    @Shadow
    private int miningCooldown;

    @Inject(
            method = "tickBlockMining",
            at = @At("HEAD")
    )
    public void removeBlockHitDelay(BlockPos iblockstate, Direction block, CallbackInfoReturnable<Boolean> cir) {
        if (DisableToggle.DISABLE_BLOCK_BREAKING_COOLDOWN.getBooleanValue() && this.miningCooldown > 0) {
            this.miningCooldown = 0;
        }
    }
}
