package xyz.kisde.kisdetweaks.mixins.Tweaks.alwaysRenderStructureVoidModel;

import net.minecraft.block.Block;
import net.minecraft.block.StructureVoidBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.client.render.block.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(StructureVoidBlock.class)
public abstract class MixinBlockStructureVoid extends Block{

    protected MixinBlockStructureVoid(Material materialIn) {
        super(materialIn);
    }

    //private static final AxisAlignedBB STRUCTURE_VOID_AABB = new AxisAlignedBB(0.3125D, 0.3125D, 0.3125D, 0.6875D, 0.6875D, 0.6875D);

    @Inject(
            method = "getRenderType",
            at = @At("HEAD"),
            cancellable = true
    )
    private void renderStructureVoid(BlockState state, CallbackInfoReturnable<RenderType> cir) {
        if (TweaksToggle.ALWAYS_RENDER_STRUCTURE_VOID_MODEL.getBooleanValue()) {
            cir.setReturnValue(RenderType.MODEL);
        }
    }

    @Override
    public BlockLayer getRenderLayer() {
        return BlockLayer.TRANSLUCENT;
    }
}
