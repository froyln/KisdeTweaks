package xyz.kisde.kisdetweaks.util.autoInventoryProcess;

import fi.dy.masa.malilib.overlay.message.MessageUtils;
import fi.dy.masa.malilib.util.inventory.InventoryUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.network.play.server.SPacketOpenWindow;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.RefreshInventory;

public class FillContainer {
    public static boolean fill(SPacketOpenWindow packetIn) {
        if (Configs.Generic.AUTO_FILL_CONTAINER.getBooleanValue()) {
            Minecraft mc = Minecraft.getMinecraft();
            EntityPlayerSP playerSP = mc.player;

            int winID = packetIn.getWindowId();

            long minLimit = Configs.Generic.AUTO_FILL_CONTAINER_LIMIT.getIntegerValue();
            Slot bestSlot = null;

            Container container = ((GuiContainer)mc.currentScreen).inventorySlots;

            for (int i = packetIn.getSlotCount(); i < packetIn.getSlotCount() + 36; i++) {
                Slot slot = container.getSlot(i);
                if (!slot.getHasStack()) {
                    continue;
                }

                long counter = container.inventorySlots.subList(packetIn.getSlotCount(), packetIn.getSlotCount() + 36)
                        .stream().filter(source -> InventoryUtils.areStacksEqual(slot.getStack(), source.getStack())).count();

                if (counter > minLimit) {
                    minLimit = counter;
                    bestSlot = slot;
                } else if (counter == minLimit && bestSlot != null && !InventoryUtils.areStacksEqual(slot.getStack(), bestSlot.getStack())) {
                    bestSlot = null;
                }
            }

            if (bestSlot !=null && !playerSP.inventory.mainInventory.isEmpty()) {
                int success = 1;
                for (int i = packetIn.getSlotCount(); i < packetIn.getSlotCount() + 36; i++) {
                    Slot slot = container.getSlot(i);
                    if (slot != bestSlot && InventoryUtils.areStacksEqual(slot.getStack(), bestSlot.getStack())) {
                        mc.playerController.windowClick(winID, slot.slotNumber, 0, ClickType.QUICK_MOVE, playerSP);
                        success++;
                    }
                }
                //move best slot last
                mc.playerController.windowClick(winID, bestSlot.slotNumber, 0, ClickType.QUICK_MOVE, playerSP);

                playerSP.closeScreen();
                RefreshInventory.silentRefreshInv();
                MessageUtils.printCustomActionbarMessage("kisdetweaks.message.fill_container", packetIn.getGuiId(), success);
                return true;
            }
            playerSP.closeScreen();
            MessageUtils.printCustomActionbarMessage("kisdetweaks.message.fill_container_failed");
            return false;
        }

        return false;
    }

}
