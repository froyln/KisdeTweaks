package xyz.kisde.kisdetweaks.mixins.Fixes;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.SPacketCloseWindow;
import net.minecraft.network.play.server.SPacketConfirmTransaction;
import net.minecraft.network.play.server.SPacketWindowItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.InventoryManager;
import xyz.kisde.kisdetweaks.util.ItemScrollerMassCrafting;

@Mixin(NetHandlerPlayClient.class)
public abstract class MixinInventoryTransactions {
    @Inject(method="handleConfirmTransaction",at=@At("RETURN"))
    private void kisdetweaks$reject(SPacketConfirmTransaction packet, CallbackInfo ci) {
        if(!packet.wasAccepted()) {
            InventoryManager.rejected(packet.getWindowId());
            ItemScrollerMassCrafting.onTransactionRejected(packet.getWindowId());
        }
    }

    @Inject(method="handleWindowItems",at=@At("RETURN"))
    private void kisdetweaks$windowItems(SPacketWindowItems packet, CallbackInfo ci) {
        ItemScrollerMassCrafting.onWindowItems(packet.getWindowId());
    }

    @Inject(method="handleCloseWindow",at=@At("RETURN"))
    private void kisdetweaks$closeWindow(SPacketCloseWindow packet, CallbackInfo ci) {
        ItemScrollerMassCrafting.clearResyncState();
    }
}
