package xyz.kisde.kisdetweaks.mixins.Tweaks.additionalBlockBreakingCooldown;

import net.minecraft.client.ClientPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.Configs;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinPlayerControllerMP {
    @Shadow
    private int miningCooldown;

    @Inject(
            method = "tickBlockMining",
            at = @At(
                    value = "RETURN",
                    ordinal = 4
            )
    )
    public void addBlockHitDelay(BlockPos iblockstate, Direction block, CallbackInfoReturnable<Boolean> cir) {
        if (Configs.Generic.ADDITIONAL_BLOCK_BREAKING_COOLDOWN.getBooleanValue() && this.miningCooldown == 0) {
            this.miningCooldown = Configs.Generic.ADDITIONAL_DELAY.getIntegerValue();
        }
    }
}
