package xyz.kisde.kisdetweaks.mixins.Disables.disablePlayerSlowDown;

import net.minecraft.block.SoulSandBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(SoulSandBlock.class)
public abstract class MixinBlockSoulSand {
    @Inject(
            method = "onEntityCollision",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onPlayerWalk(World worldIn, BlockPos pos, BlockState state, Entity entityIn, CallbackInfo ci) {
        if (DisableToggle.DISABLE_SLOW_DOWN.getBooleanValue() && entityIn instanceof LocalClientPlayerEntity) {
            ci.cancel();
        }
    }
}

