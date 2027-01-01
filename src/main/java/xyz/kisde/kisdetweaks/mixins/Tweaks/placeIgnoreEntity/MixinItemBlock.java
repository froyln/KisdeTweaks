package xyz.kisde.kisdetweaks.mixins.Tweaks.placeIgnoreEntity;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.PortalBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.LiteralText;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.TweaksToggle;
import xyz.kisde.kisdetweaks.config.Configs;

@Mixin(BlockItem.class)
public abstract class MixinItemBlock{

    @Shadow @Final protected Block block;

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void preventPortalSidePlacement(PlayerEntity player, World world, BlockPos clickedPos, InteractionHand hand,
                                            Direction side, float hitX, float hitY, float hitZ,
                                            CallbackInfoReturnable<InteractionResult> cir) {
        if (!Configs.Generic.PORTAL_PLACEMENT_SAFETY.getBooleanValue()) return;

        BlockPos placePos = world.getBlockState(clickedPos).getMaterial().isReplaceable()
                ? clickedPos : clickedPos.offset(side);
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = placePos.offset(direction);
            if (!world.isChunkLoaded(neighbor, false)) continue;
            if (world.getBlockState(neighbor).getBlock() != Blocks.NETHER_PORTAL) continue;

            Direction.Axis portalAxis = world.getBlockState(neighbor).get(PortalBlock.AXIS);
            if (direction.getAxis() == Direction.Axis.Y || direction.getAxis() == portalAxis) {
                cir.setReturnValue(InteractionResult.FAIL);
                if (player == Minecraft.getInstance().player) {
                    player.sendMessage(new LiteralText("Block placement beside a nether portal is disabled"));
                }
                return;
            }
        }
    }

    @Inject(
            method = "onPlace",
            at = @At("RETURN"),
            cancellable = true
    )
    private void skipCollision(World worldIn, BlockPos pos, Direction side, PlayerEntity player, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (TweaksToggle.PLACE_IGNORE_ENTITY.getBooleanValue() && player.isCreative()) {
            cir.setReturnValue(worldIn.canPlace(this.block, pos, true, side, player));
        }
    }

    @ModifyArg(
            method = "useOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;canPlace(Lnet/minecraft/block/Block;Lnet/minecraft/util/math/BlockPos;ZLnet/minecraft/util/math/Direction;Lnet/minecraft/entity/Entity;)Z"
            )
    )
    private boolean skipCollisionCheck(boolean bl) {
        LocalClientPlayerEntity sp = Minecraft.getInstance().player;
        return TweaksToggle.PLACE_IGNORE_ENTITY.getBooleanValue() && sp.isCreative();
    }

}
