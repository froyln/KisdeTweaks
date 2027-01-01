package xyz.kisde.kisdetweaks.mixins.Tweaks.perventDigBlocksBelow;

import net.minecraft.client.ClientPlayerInteractionManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinPlayerControllerMP {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(
            method = "startMiningBlock",
            at = @At("HEAD"),
            cancellable = true
    )
    private void cancelClick(BlockPos loc, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (TweaksToggle.PREVENT_DIG_BLOCKS_BELOW.getBooleanValue() && loc.getY() < minecraft.player.y && !minecraft.player.isSneaking()) {
            ((ClientPlayerInteractionManager) (Object) this).stopMiningBlock();
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "tickBlockMining",
            at = @At("HEAD"),
            cancellable = true
    )
    private void cancelDamage(BlockPos loc, Direction directionFacing, CallbackInfoReturnable<Boolean> cir) {
        if (TweaksToggle.PREVENT_DIG_BLOCKS_BELOW.getBooleanValue() && loc.getY() < minecraft.player.y && !minecraft.player.isSneaking()) {
            ((ClientPlayerInteractionManager) (Object) this).stopMiningBlock();
            cir.setReturnValue(false);
        }
    }
}
