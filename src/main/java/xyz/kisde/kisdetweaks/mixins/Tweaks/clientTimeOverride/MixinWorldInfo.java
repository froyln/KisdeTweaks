package xyz.kisde.kisdetweaks.mixins.Tweaks.clientTimeOverride;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.world.storage.WorldInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.config.TweaksToggle;
import xyz.kisde.kisdetweaks.util.StoredWorldTime;

@Mixin(WorldInfo.class)
public abstract class MixinWorldInfo implements StoredWorldTime {
    @Shadow private long worldTime;

    @Override
    public long kisdetweaks$getStoredTime() {
        return this.worldTime;
    }

    @Inject(
            method = "getWorldTime",
            at = @At("HEAD"),
            cancellable = true
    )
    private void clientTimeOverride(CallbackInfoReturnable<Long> cir) {
        if (!TweaksToggle.CLIENT_TIME_OVERRIDE.getBooleanValue()) return;
        Minecraft mc = Minecraft.getMinecraft();
        WorldClient world = mc == null ? null : mc.world;
        if (world != null && world.getWorldInfo() == (Object) this) {
            cir.setReturnValue((long) Configs.Generic.CLIENT_TIME.getIntegerValue());
        }
    }
}
