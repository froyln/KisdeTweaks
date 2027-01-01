package xyz.kisde.kisdetweaks.mixins.Tweaks.newNoteBlock;

import net.minecraft.block.*;
import org.objectweb.asm.Opcodes;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(NoteBlock.class)
public abstract class MixinBlockNote {
    @Inject(
            method = "use",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/block/entity/NoteBlockBlockEntity;tunePitch()V",
                    shift = At.Shift.AFTER)
    )
    private void onRightClicked(World worldIn, BlockPos pos, BlockState state, PlayerEntity playerIn, InteractionHand hand, Direction facing, float hitX, float hitY, float hitZ, CallbackInfoReturnable<Boolean> cir) {
        if (!worldIn.isClient && TweaksToggle.NEW_NOTE_BLOCK.getBooleanValue()) {
            worldIn.onBlockChanged(pos, state.getBlock(), true);
        }
    }

    /*@Inject(
            method = "neighborChanged",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;getTileEntity(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/tileentity/TileEntity;",
                    shift = At.Shift.BY,
                    by = 2
            ),
            locals = LocalCapture.CAPTURE_FAILHARD
    )
    private void onPowered(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos, CallbackInfo ci, boolean flag, TileEntity tileentity) {
        if (!worldIn.isRemote && TweaksToggle.NEW_NOTE_BLOCK.getBooleanValue()) {
            if (tileentity instanceof TileEntityNote) {
                TileEntityNote tileentitynote = (TileEntityNote) tileentity;

                if (tileentitynote.previousRedstoneState != flag) {
                    worldIn.notifyNeighborsRespectDebug(pos, state.getBlock(), true);
                }
            }
        }
    }*/
    @Inject(
            method = "neighborChanged",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/block/entity/NoteBlockBlockEntity;powered:Z",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void notifyPowerChange(BlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos, CallbackInfo ci) {
        if (!worldIn.isClient && TweaksToggle.NEW_NOTE_BLOCK.getBooleanValue()) {
            worldIn.onBlockChanged(pos, state.getBlock(), true);
        }
    }

}
