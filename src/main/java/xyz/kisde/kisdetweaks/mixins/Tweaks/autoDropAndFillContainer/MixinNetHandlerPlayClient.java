package xyz.kisde.kisdetweaks.mixins.Tweaks.autoDropAndFillContainer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.inventory.Container;
import net.minecraft.network.play.server.SPacketOpenWindow;
import net.minecraft.network.play.server.SPacketWindowItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.mixins.Accessors.GuiContainerAccessor;
import xyz.kisde.kisdetweaks.util.autoInventoryProcess.DropContainer;
import xyz.kisde.kisdetweaks.util.autoInventoryProcess.FillContainer;

@Mixin(NetHandlerPlayClient.class)
public abstract class MixinNetHandlerPlayClient {
    @Unique private SPacketOpenWindow kisdetweaks$pendingWindow;

    @Inject(method = "handleOpenWindow", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/PacketThreadUtil;checkThreadAndEnqueue(Lnet/minecraft/network/Packet;Lnet/minecraft/network/INetHandler;Lnet/minecraft/util/IThreadListener;)V",
            shift = At.Shift.AFTER))
    private void kisdetweaks$clearPendingWindow(SPacketOpenWindow packet, CallbackInfo ci) {
        kisdetweaks$pendingWindow = null;
    }

    @Inject(
            method = "handleOpenWindow",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/play/server/SPacketOpenWindow;getWindowId()I",
                    ordinal = 4,
                    shift = At.Shift.AFTER
            )
    )
    private void kisdetweaks$queueContainer(SPacketOpenWindow packet, CallbackInfo ci) {
        if (Configs.Generic.AUTO_DROP_CONTAINER.getBooleanValue()
                || Configs.Generic.AUTO_FILL_CONTAINER.getBooleanValue()) {
            kisdetweaks$pendingWindow = packet;
        }
    }

    @Inject(method = "handleWindowItems", at = @At("RETURN"))
    private void kisdetweaks$processContainer(SPacketWindowItems contents, CallbackInfo ci) {
        SPacketOpenWindow pending = kisdetweaks$pendingWindow;
        if (pending == null || pending.getWindowId() != contents.getWindowId()) return;
        kisdetweaks$pendingWindow = null;

        Minecraft mc = Minecraft.getMinecraft();
        Container container = mc.player.openContainer;
        if (container == mc.player.inventoryContainer || container.windowId != pending.getWindowId()
                || !(mc.currentScreen instanceof GuiContainer)
                || ((GuiContainerAccessor) mc.currentScreen).kisdetweaks$getInventorySlots() != container
                || pending.getSlotCount() + 36 != container.inventorySlots.size()
                || contents.getItemStacks().size() != container.inventorySlots.size()
                || !mc.player.inventory.getItemStack().isEmpty()) return;

        if (!DropContainer.drop(pending)) FillContainer.fill(pending);
    }
}
