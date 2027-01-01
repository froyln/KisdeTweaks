package xyz.kisde.kisdetweaks.mixins.Tweaks.alwaysRenderBarrierModel;

import net.minecraft.block.BarrierBlock;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.client.render.block.RenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(BarrierBlock.class)
public abstract class MixinBlockBarrier extends Block {
    protected MixinBlockBarrier(Material materialIn) {
        super(materialIn);
    }

    @Inject(
            method = "getRenderType",
            at = @At("HEAD"),
            cancellable = true
    )
    private void renderBarrierModel(BlockState state, CallbackInfoReturnable<RenderType> cir) {
        if (TweaksToggle.ALWAYS_RENDER_BARRIER_MODEL.getBooleanValue()) {
            cir.setReturnValue(RenderType.MODEL);
        }
    }

    @Override
    public BlockLayer getRenderLayer() {
        return BlockLayer.TRANSLUCENT;
    }

    @Override
    public boolean shouldRenderFace(BlockState blockState, WorldView blockAccess, BlockPos pos, Direction side) {
        return (blockAccess.getBlockState(pos.offset(side)).getBlock() instanceof BarrierBlock) || super.shouldRenderFace(blockState, blockAccess, pos, side);
    }
}
