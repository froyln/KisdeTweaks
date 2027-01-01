package xyz.kisde.kisdetweaks.mixins.Fixes;

import net.minecraft.block.*;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.property.Property;
import net.minecraft.client.ClientPlayerInteractionManager;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.lang.ref.WeakReference;
import malilib.util.position.PositionUtils.HitPart;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.PlacementOrientationProtocol;

@Pseudo
@Mixin(targets = "tweakeroo.tweaks.PlacementTweaks")
public abstract class MixinTweakerooPlacement {
    @Unique private static Integer kisdetweaks$orientation;
    @Unique private static Block kisdetweaks$block;
    @Unique private static boolean kisdetweaks$usingTick;
    @Unique private static WeakReference<ClientWorld> kisdetweaks$world;

    @Inject(method = "onUsingTick", at = @At("HEAD"), remap = false)
    private static void kisdetweaks$beginTick(CallbackInfo ci) {
        kisdetweaks$usingTick = true;
    }

    @Inject(method = "onUsingTick", at = @At("RETURN"), remap = false)
    private static void kisdetweaks$endTick(CallbackInfo ci) {
        kisdetweaks$usingTick = false;
    }

    @Inject(method = "clearClickedBlockInfoUse", at = @At("HEAD"), remap = false)
    private static void kisdetweaks$clearFacing(CallbackInfo ci) {
        kisdetweaks$orientation = null;
        kisdetweaks$block = null;
        kisdetweaks$world = null;
    }

    @Redirect(method = "processRightClickBlockWrapper", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/ClientPlayerInteractionManager;useBlock(Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;Lnet/minecraft/client/world/ClientWorld;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/math/Direction;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", ordinal = 0, remap = true))
    private static InteractionResult kisdetweaks$keepFacing(ClientPlayerInteractionManager controller,
            LocalClientPlayerEntity player, ClientWorld world, BlockPos pos, Direction side, Vec3d hit, InteractionHand hand) {
        if (world != (kisdetweaks$world != null ? kisdetweaks$world.get() : null)) {
            kisdetweaks$orientation = null;
            kisdetweaks$block = null;
            kisdetweaks$world = world != null ? new WeakReference<>(world) : null;
        }
        ItemStack stack = player.getItemInHand(hand);
        Block block = stack.getItem() instanceof BlockItem ? ((BlockItem) stack.getItem()).getBlock()
                : stack.getItem() == Items.REPEATER ? Blocks.REPEATER
                : stack.getItem() == Items.COMPARATOR ? Blocks.COMPARATOR : null;
        if (!Configs.Fixes.FAST_OBSERVER_PLACEMENT_FIX.getBooleanValue() || !kisdetweaks$supported(block)) {
            kisdetweaks$orientation = null;
            kisdetweaks$block = null;
            return controller.useBlock(player, world, pos, side, hit, hand);
        }
        if (block != kisdetweaks$block || !kisdetweaks$usingTick) kisdetweaks$orientation = null;
        kisdetweaks$block = block;
        BlockPos placement = world.getBlockState(pos).getBlock().canBeReplaced(world, pos) ? pos : pos.offset(side);
        int protocol = (int) (hit.x - pos.getX());
        if (protocol < 2 || block instanceof TrapdoorBlock) {
            BlockState state = block.getPlacementState(world, placement, side,
                    (float) (hit.x - pos.getX()), (float) (hit.y - pos.getY()),
                    (float) (hit.z - pos.getZ()), stack.getMetadata(), player);
            Direction facing = null;
            for (Property<?> property : state.properties()) {
                if ("facing".equals(property.getName()) && state.get(property) instanceof Direction) {
                    facing = (Direction) state.get(property);
                    break;
                }
            }
            if (facing == null) return controller.useBlock(player, world, pos, side, hit, hand);
            boolean upper = block instanceof StairsBlock && state.get(StairsBlock.HALF) == StairsBlock.Half.TOP
                    || block instanceof TrapdoorBlock && state.get(TrapdoorBlock.HALF) == TrapdoorBlock.Half.TOP;
            boolean open = block instanceof FenceGateBlock && state.get(FenceGateBlock.OPEN);
            protocol = block instanceof TrapdoorBlock
                    ? PlacementOrientationProtocol.trapdoor(protocol, facing.getId(), upper)
                    : PlacementOrientationProtocol.encode(facing.getId(), upper || open ? 10 : 0);
        }
        if (kisdetweaks$usingTick && kisdetweaks$orientation != null) protocol = kisdetweaks$orientation;
        hit = new Vec3d(pos.getX() + protocol, hit.y, hit.z);
        InteractionResult result = controller.useBlock(player, world, pos, side, hit, hand);
        if (result == InteractionResult.SUCCESS && kisdetweaks$orientation == null) kisdetweaks$orientation = protocol;
        return result;
    }

    @Inject(method = "isFacingValidFor", at = @At("HEAD"), remap = false, cancellable = true, require = 0)
    private static void kisdetweaks$allowComparatorFacing(Direction facing, ItemStack stack,
            CallbackInfoReturnable<Boolean> cir) {
        if (kisdetweaks$fixComparator(stack)) cir.setReturnValue(facing.getAxis().isHorizontal());
    }

    @Redirect(method = "tryPlaceBlock", remap = false, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;getHorizontalFacing()Lnet/minecraft/util/math/Direction;", remap = true))
    private static Direction kisdetweaks$comparatorBaseFacing(LocalClientPlayerEntity player,
            ClientPlayerInteractionManager controller, LocalClientPlayerEntity placingPlayer, ClientWorld world, BlockPos pos,
            Direction side, Direction playerFacing, float yaw, Vec3d hit, InteractionHand hand, HitPart hitPart,
            boolean firstClick) {
        Direction facing = player.getHorizontalFacing();
        return kisdetweaks$fixComparator(placingPlayer.getItemInHand(hand)) ? facing.getOpposite() : facing;
    }

    @Unique
    private static boolean kisdetweaks$fixComparator(ItemStack stack) {
        return Configs.Fixes.TWEAKEROO_COMPARATOR_PLACEMENT_FIX.getBooleanValue() && stack.getItem() == Items.COMPARATOR;
    }

    @Unique
    private static boolean kisdetweaks$supported(Block block) {
        // Only use encodings implemented by Carpet 1.12's alternativeBlockPlacement.
        return block instanceof ObserverBlock || block instanceof PistonBaseBlock
                || block instanceof DispenserBlock || block instanceof GlazedTerracottaBlock
                || block instanceof DiodeBlock || block instanceof TrapdoorBlock
                || block instanceof StairsBlock || block instanceof FenceGateBlock
                || block instanceof PumpkinBlock;
    }
}
