package xyz.kisde.kisdetweaks.mixins.Tweaks.pistorder;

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
import xyz.kisde.kisdetweaks.util.PistonPreview;
import xyz.kisde.kisdetweaks.config.Configs;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinPlayerControllerMP {
    @Inject(method = "useBlock(Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;Lnet/minecraft/client/world/ClientWorld;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/math/Direction;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", at = @At("HEAD"), cancellable = true)
    private void kisdetweaks$pistonPreview(LocalClientPlayerEntity player, ClientWorld world, BlockPos pos, Direction side, Vec3d hit, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (Configs.Generic.PISTORDER_ENABLED.getBooleanValue() && hand == InteractionHand.MAIN_HAND
                && PistonPreview.handleRightClick(world, pos, player)) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
