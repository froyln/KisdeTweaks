package xyz.kisde.kisdetweaks.mixins.Tweaks.perimeterWalHelper;

import net.minecraft.client.ClientPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.TweaksToggle;
import xyz.kisde.kisdetweaks.util.BlockBlackListHelper;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinPlayerControllerMP {
    @Inject(
            method = "startMiningBlock",
            at = @At("HEAD"),
            cancellable = true
    )
    private void cancelClick(BlockPos loc, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (TweaksToggle.PERIMETER_WALL_HELPER.getBooleanValue() && BlockBlackListHelper.checkTopBlockBlackListed(loc)) {
            ((ClientPlayerInteractionManager) (Object) this).stopMiningBlock();
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "tickBlockMining",
            at = @At("HEAD"),
            cancellable = true
    )
    private void cancelDamage(BlockPos posBlock, Direction directionFacing, CallbackInfoReturnable<Boolean> cir) {
        if (TweaksToggle.PERIMETER_WALL_HELPER.getBooleanValue() && BlockBlackListHelper.checkTopBlockBlackListed(posBlock)) {
            ((ClientPlayerInteractionManager) (Object) this).stopMiningBlock();
            cir.setReturnValue(false);
        }
    }
}
