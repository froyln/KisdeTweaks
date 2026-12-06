package xyz.kisde.kisdetweaks.mixins.Fixes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.SPacketConfirmTransaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.InventoryManager;

@Mixin(NetHandlerPlayClient.class)
public abstract class MixinInventoryTransactions {
    @Inject(method="handleConfirmTransaction",at=@At("HEAD"))
    private void kisdetweaks$reject(SPacketConfirmTransaction packet, CallbackInfo ci) {
        if(!packet.wasAccepted()) Minecraft.getMinecraft().addScheduledTask(InventoryManager::rejected);
    }
}
