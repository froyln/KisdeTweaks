package xyz.kisde.kisdetweaks.mixins.Disables.disablePlayerSlowDown;

import net.minecraft.client.entity.living.player.Input;
import net.minecraft.client.entity.living.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.config.DisableToggle;

@Mixin(KeyboardInput.class)
public abstract class MixinMovementInputFromOptions extends Input {
    @Redirect(
            method = "tick",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/entity/living/player/KeyboardInput;sneaking:Z",
                    ordinal = 1
            )
    )
    private boolean isSneaking(KeyboardInput instance){
        if (DisableToggle.DISABLE_SNEAK_SLOW_DOWN.getBooleanValue()) {
            return false;
        }
        return this.sneaking;
    }
}
