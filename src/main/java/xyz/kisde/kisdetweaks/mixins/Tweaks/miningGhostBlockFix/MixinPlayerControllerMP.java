package xyz.kisde.kisdetweaks.mixins.Tweaks.miningGhostBlockFix;

import net.minecraft.client.ClientPlayerInteractionManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.network.packet.c2s.play.PlayerUseBlockC2SPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinPlayerControllerMP {
    // From CutelessMod by nessie

    @Unique
    float blockHardness;

    @Inject(
            method = "startMiningBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/ClientPlayerInteractionManager;finishMiningBlock(Lnet/minecraft/util/math/BlockPos;)Z",
                    shift = At.Shift.BEFORE
            )
    )
    private void getHardness(BlockPos loc, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (TweaksToggle.MINING_GHOST_BLOCK_FIX.getBooleanValue()) {
            final World world = Minecraft.getInstance().world;
            blockHardness = world.getBlockState(loc).getMiningSpeed(world, loc);
        }
    }

    @Inject(
            method = "startMiningBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/ClientPlayerInteractionManager;finishMiningBlock(Lnet/minecraft/util/math/BlockPos;)Z",
                    shift = At.Shift.AFTER
            )
    )
    private void miningGBFix(BlockPos loc, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (TweaksToggle.MINING_GHOST_BLOCK_FIX.getBooleanValue() && blockHardness > 0F) {
            final ClientPlayNetworkHandler client = Minecraft.getInstance().getNetworkHandler();
            if (client != null) {
                client.sendPacket(new PlayerUseBlockC2SPacket(loc, face, InteractionHand.MAIN_HAND, 0F, 0F, 0F));
            }
        }
    }
}
