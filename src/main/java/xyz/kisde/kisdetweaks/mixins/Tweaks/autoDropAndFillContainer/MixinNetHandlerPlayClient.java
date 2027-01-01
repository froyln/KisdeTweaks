package xyz.kisde.kisdetweaks.mixins.Tweaks.autoDropAndFillContainer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.inventory.menu.InventoryMenuScreen;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.inventory.menu.InventoryMenu;
import net.minecraft.network.packet.s2c.play.InventoryMenuContentS2CPacket;
import net.minecraft.network.packet.s2c.play.OpenInventoryMenuS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.mixins.Accessors.GuiContainerAccessor;
import xyz.kisde.kisdetweaks.util.autoInventoryProcess.DropContainer;
import xyz.kisde.kisdetweaks.util.autoInventoryProcess.FillContainer;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class MixinNetHandlerPlayClient {
    @Unique private OpenInventoryMenuS2CPacket kisdetweaks$pendingWindow;

    @Inject(method = "handleOpenInventoryMenu", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/PacketUtils;ensureOnSameThread(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/handler/PacketHandler;Lnet/minecraft/util/BlockableEventLoop;)V",
            shift = At.Shift.AFTER))
    private void kisdetweaks$clearPendingWindow(OpenInventoryMenuS2CPacket packet, CallbackInfo ci) {
        kisdetweaks$pendingWindow = null;
    }

    @Inject(
            method = "handleOpenInventoryMenu",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/packet/s2c/play/OpenInventoryMenuS2CPacket;getMenuId()I",
                    ordinal = 4,
                    shift = At.Shift.AFTER
            )
    )
    private void kisdetweaks$queueContainer(OpenInventoryMenuS2CPacket packet, CallbackInfo ci) {
        if (Configs.Generic.AUTO_DROP_CONTAINER.getBooleanValue()
                || Configs.Generic.AUTO_FILL_CONTAINER.getBooleanValue()) {
            kisdetweaks$pendingWindow = packet;
        }
    }

    @Inject(method = "handleInventoryMenuContent", at = @At("RETURN"))
    private void kisdetweaks$processContainer(InventoryMenuContentS2CPacket contents, CallbackInfo ci) {
        OpenInventoryMenuS2CPacket pending = kisdetweaks$pendingWindow;
        if (pending == null || pending.getMenuId() != contents.getMenuId()) return;
        kisdetweaks$pendingWindow = null;

        Minecraft mc = Minecraft.getInstance();
        InventoryMenu container = mc.player.menu;
        if (container == mc.player.playerMenu || container.networkId != pending.getMenuId()
                || !(mc.screen instanceof InventoryMenuScreen)
                || ((GuiContainerAccessor) mc.screen).kisdetweaks$getInventorySlots() != container
                || pending.getSize() + 36 != container.slots.size()
                || contents.getItems().size() != container.slots.size()
                || !mc.player.inventory.getCursorItem().isEmpty()) return;

        if (!DropContainer.drop(pending)) FillContainer.fill(pending);
    }
}
