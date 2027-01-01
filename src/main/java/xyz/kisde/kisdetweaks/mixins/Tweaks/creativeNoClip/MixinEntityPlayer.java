package xyz.kisde.kisdetweaks.mixins.Tweaks.creativeNoClip;

import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.living.player.PlayerAbilities;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

@Mixin(PlayerEntity.class)
public abstract class MixinEntityPlayer extends Entity {
    @Shadow public abstract boolean isCreative();

    @Shadow public PlayerAbilities abilities;

    public MixinEntityPlayer(World worldIn) {
        super(worldIn);
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/living/player/PlayerEntity;isSpectator()Z"
            )
    )
    private boolean noClip(PlayerEntity instance) {
        return instance.isSpectator() || (TweaksToggle.CREATIVE_NO_CLIP.getBooleanValue() && instance.isCreative() && instance.abilities.flying);
    }

    @Override
    public void move(MoverType type, double x, double y, double z) {
        if (type == MoverType.SELF || !(TweaksToggle.CREATIVE_NO_CLIP.getBooleanValue() && this.isCreative() && this.abilities.flying)) {
            super.move(type, x, y, z);
        }
    }
}
