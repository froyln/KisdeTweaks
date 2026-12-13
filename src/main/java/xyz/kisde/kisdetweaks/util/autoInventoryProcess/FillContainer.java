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
import xyz.kisde.kisdetweaks.util.InventoryManager;
import xyz.kisde.kisdetweaks.util.InventoryProfiles;
import xyz.kisde.kisdetweaks.util.RefreshInventory;

import java.util.List;
import java.util.stream.Collectors;

public class FillContainer {
    public static boolean fill(SPacketOpenWindow packetIn) {
        if (Configs.Generic.AUTO_FILL_CONTAINER.getBooleanValue()) {
            Minecraft mc = Minecraft.getMinecraft();
            EntityPlayerSP playerSP = mc.player;

            int winID = packetIn.getWindowId();

            long minLimit = Configs.Generic.AUTO_FILL_CONTAINER_LIMIT.getIntegerValue();
            Slot bestSlot = null;

            Container container = ((GuiContainer)mc.currentScreen).inventorySlots;

            List<Slot> sources = container.inventorySlots.subList(packetIn.getSlotCount(), packetIn.getSlotCount() + 36)
                    .stream().filter(slot -> slot.inventory == playerSP.inventory)
                    .filter(slot -> !InventoryProfiles.locked(InventoryManager.playerIndex(slot)))
                    .collect(Collectors.toList());
            for (Slot slot : sources) {
                if (!slot.getHasStack()) {
                    continue;
                }

                long counter = sources
                        .stream().filter(source -> InventoryUtils.areStacksEqual(slot.getStack(), source.getStack())).count();

                if (counter > minLimit) {
                    minLimit = counter;
                    bestSlot = slot;
                } else if (counter == minLimit && bestSlot != null && !InventoryUtils.areStacksEqual(slot.getStack(), bestSlot.getStack())) {
                    bestSlot = null;
                }
            }

            if (bestSlot != null) {
                int moved = 0;
                for (Slot slot : sources) {
                    if (slot != bestSlot && InventoryUtils.areStacksEqual(slot.getStack(), bestSlot.getStack())) {
                        moved += moveStack(mc, playerSP, winID, slot);
                    }
                }
                //move best slot last
                moved += moveStack(mc, playerSP, winID, bestSlot);
                if (moved > 0) {
                    playerSP.closeScreen();
                    RefreshInventory.silentRefreshInv();
                    MessageUtils.printCustomActionbarMessage("kisdetweaks.message.fill_container", packetIn.getGuiId(), moved);
                    return true;
                }
            }
            playerSP.closeScreen();
            MessageUtils.printCustomActionbarMessage("kisdetweaks.message.fill_container_failed");
            return false;
        }

        return false;
    }

    private static int moveStack(Minecraft mc, EntityPlayerSP player, int windowId, Slot slot) {
        int before = slot.getStack().getCount();
        mc.playerController.windowClick(windowId, slot.slotNumber, 0, ClickType.QUICK_MOVE, player);
        return before - slot.getStack().getCount();
    }

}
