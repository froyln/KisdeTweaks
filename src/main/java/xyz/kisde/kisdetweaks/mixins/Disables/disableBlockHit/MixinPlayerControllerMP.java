package xyz.kisde.kisdetweaks.mixins.Disables.disableBlockHit;

import net.minecraft.client.ClientPlayerInteractionManager;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.DisableToggle;
import xyz.kisde.kisdetweaks.util.BlockBlackListHelper;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinPlayerControllerMP {
    @Inject(
            method = "startMiningBlock",
            at = @At("HEAD"),
            cancellable = true
    )
    private void cancelClick(BlockPos loc, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (DisableToggle.DISABLE_BLOCK_HIT.getBooleanValue() && BlockBlackListHelper.checkBlackListed(loc)) {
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
        if (DisableToggle.DISABLE_BLOCK_HIT.getBooleanValue() && BlockBlackListHelper.checkBlackListed(posBlock)) {
            ((ClientPlayerInteractionManager) (Object) this).stopMiningBlock();
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "useBlock",
            at = @At("HEAD"),
            cancellable = true
    )
    private void cancelRightClick(LocalClientPlayerEntity player, ClientWorld worldIn, BlockPos pos, Direction direction, Vec3d vec, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (DisableToggle.DISABLE_BLOCK_HIT.getBooleanValue() && BlockBlackListHelper.checkBlackListed(pos)) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}
