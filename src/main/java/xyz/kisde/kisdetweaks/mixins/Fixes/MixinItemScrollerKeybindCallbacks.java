package xyz.kisde.kisdetweaks.mixins.Fixes;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.ItemScrollerMassCrafting;

@Pseudo
@Mixin(targets = "fi.dy.masa.itemscroller.input.KeybindCallbacks", remap = false)
public abstract class MixinItemScrollerKeybindCallbacks {
    @Inject(method = "onTick", require = 0, cancellable = true,
            at = @At(value = "INVOKE",
                    target = "Lfi/dy/masa/itemscroller/util/InventoryUtils;tryClearCursor(Lnet/minecraft/client/gui/screen/inventory/menu/InventoryMenuScreen;Lnet/minecraft/client/Minecraft;)V",
                    ordinal = 0))
    private void kisdetweaks$safeMassCraft(CallbackInfo ci) {
        if (Configs.Fixes.ITEM_SCROLLER_MASS_CRAFTING_FIX.getBooleanValue()
                && ItemScrollerMassCrafting.runMassCraftTick(Minecraft.getInstance())) {
            ci.cancel();
        }
    }
}
