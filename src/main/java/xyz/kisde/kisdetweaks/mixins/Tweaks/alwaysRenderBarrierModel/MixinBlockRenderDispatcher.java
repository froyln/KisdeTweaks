package xyz.kisde.kisdetweaks.mixins.Tweaks.alwaysRenderBarrierModel;

import net.minecraft.block.BarrierBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.block.BlockRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import xyz.kisde.kisdetweaks.block.BlockFakeBarrier;
import xyz.kisde.kisdetweaks.block.FakeBlocks;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(BlockRenderDispatcher.class)
public abstract class MixinBlockRenderDispatcher {
    @ModifyArg(
            method = "getModel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/block/BlockModelShaper;getModel(Lnet/minecraft/block/state/BlockState;)Lnet/minecraft/client/resource/model/BakedModel;"
            )
    )
    private BlockState overrideStructureVoid(BlockState state) {
        if (TweaksToggle.ALWAYS_RENDER_BARRIER_MODEL.getBooleanValue() && state.getBlock() instanceof BarrierBlock) {
            return FakeBlocks.FAKE_BARRIER.defaultState();
        }
        return state;
    }
}
