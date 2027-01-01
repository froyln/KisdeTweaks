package xyz.kisde.kisdetweaks.mixins.Fixes;

import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.CloseInventoryMenuS2CPacket;
import net.minecraft.network.packet.s2c.play.InventoryMenuConfirmS2CPacket;
import net.minecraft.network.packet.s2c.play.InventoryMenuContentS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.InventoryManager;
import xyz.kisde.kisdetweaks.util.ItemScrollerMassCrafting;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class MixinInventoryTransactions {
    @Inject(method="handleInventoryMenuConfirm",at=@At("RETURN"))
    private void kisdetweaks$reject(InventoryMenuConfirmS2CPacket packet, CallbackInfo ci) {
        if(!packet.getAccepted()) {
            InventoryManager.rejected(packet.getMenuId());
            ItemScrollerMassCrafting.onTransactionRejected(packet.getMenuId());
        }
    }

    @Inject(method="handleInventoryMenuContent",at=@At("RETURN"))
    private void kisdetweaks$windowItems(InventoryMenuContentS2CPacket packet, CallbackInfo ci) {
        ItemScrollerMassCrafting.onWindowItems(packet.getMenuId());
    }

    @Inject(method="handleCloseInventoryMenu",at=@At("RETURN"))
    private void kisdetweaks$closeWindow(CloseInventoryMenuS2CPacket packet, CallbackInfo ci) {
        ItemScrollerMassCrafting.clearResyncState();
    }
}
