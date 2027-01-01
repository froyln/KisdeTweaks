package xyz.kisde.kisdetweaks.mixins.Tweaks.quickBlockSwapper;

import net.minecraft.client.ClientPlayerInteractionManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.TweaksToggle;
import xyz.kisde.kisdetweaks.input.MouseInputHandlerImpl;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinPlayerControllerMP {
    @Shadow
    public abstract InteractionResult useBlock(LocalClientPlayerEntity player, ClientWorld worldIn, BlockPos pos, Direction direction, Vec3d vec, InteractionHand hand);

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(
            method = "startMiningBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/network/handler/ClientPlayNetworkHandler;sendPacket(Lnet/minecraft/network/packet/Packet;)V",
                    ordinal = 0,
                    shift = At.Shift.AFTER
            )
    )
    private void tryUse(BlockPos loc, Direction face, CallbackInfoReturnable<Boolean> cir) {
        tryToSwap(loc, face);
    }

    @Inject(
            method = "startMiningBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/network/handler/ClientPlayNetworkHandler;sendPacket(Lnet/minecraft/network/packet/Packet;)V",
                    ordinal = 2,
                    shift = At.Shift.AFTER
            )
    )
    private void tryUse1(BlockPos loc, Direction face, CallbackInfoReturnable<Boolean> cir) {
        tryToSwap(loc, face);
    }

    private void tryToSwap(BlockPos loc, Direction face) {
        if (TweaksToggle.QUICK_BLOCK_SWAP.getBooleanValue()) {
            if (MouseInputHandlerImpl.isRightPressed && MouseInputHandlerImpl.isLeftPressed) {
                this.useBlock(this.minecraft.player, this.minecraft.world, loc, face, this.minecraft.crosshairTarget.facePos, InteractionHand.MAIN_HAND);
                MouseInputHandlerImpl.isRightPressed = false;
                MouseInputHandlerImpl.isLeftPressed = false;
            }
        }
    }
}
