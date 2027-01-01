package xyz.kisde.kisdetweaks.mixins.Tweaks.pickMoreBlocks;

import net.minecraft.block.BlockWithBlockEntity;
import net.minecraft.block.MobSpawnerBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(MobSpawnerBlock.class)
public abstract class MixinBlockMobSpawner extends BlockWithBlockEntity {
    protected MixinBlockMobSpawner(Material materialIn) {
        super(materialIn);
    }

    @Inject(
            method = "getPickItem",
            at = @At("HEAD"),
            cancellable = true
    )
    private void pickItem(World worldIn, BlockPos pos, BlockState state, CallbackInfoReturnable<ItemStack> cir) {
        if (TweaksToggle.PICK_MORE_BLOCKS.getBooleanValue()) {
            cir.setReturnValue(super.getPickItem(worldIn, pos, state));
        }
    }
}
