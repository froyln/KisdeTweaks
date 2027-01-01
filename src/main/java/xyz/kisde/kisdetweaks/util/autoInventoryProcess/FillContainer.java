package xyz.kisde.kisdetweaks.util.autoInventoryProcess;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.gui.screen.inventory.menu.InventoryMenuScreen;
import net.minecraft.inventory.menu.ActionType;
import net.minecraft.inventory.menu.InventoryMenu;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.network.packet.s2c.play.OpenInventoryMenuS2CPacket;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.InventoryManager;
import xyz.kisde.kisdetweaks.util.InventoryProfiles;
import xyz.kisde.kisdetweaks.util.RefreshInventory;

import java.util.List;
import java.util.stream.Collectors;
import malilib.overlay.message.MessageUtils;
import malilib.util.inventory.InventoryUtils;

public class FillContainer {
    public static boolean fill(OpenInventoryMenuS2CPacket packetIn) {
        if (Configs.Generic.AUTO_FILL_CONTAINER.getBooleanValue()) {
            Minecraft mc = Minecraft.getInstance();
            LocalClientPlayerEntity playerSP = mc.player;

            int winID = packetIn.getMenuId();

            long minLimit = Configs.Generic.AUTO_FILL_CONTAINER_LIMIT.getIntegerValue();
            InventorySlot bestSlot = null;

            InventoryMenu container = ((InventoryMenuScreen)mc.screen).menu;

            List<InventorySlot> sources = container.slots.subList(packetIn.getSize(), packetIn.getSize() + 36)
                    .stream().filter(slot -> slot.inventory == playerSP.inventory)
                    .filter(slot -> !InventoryProfiles.locked(InventoryManager.playerIndex(slot)))
                    .collect(Collectors.toList());
            for (InventorySlot slot : sources) {
                if (!slot.hasItem()) {
                    continue;
                }

                long counter = sources
                        .stream().filter(source -> InventoryUtils.areStacksEqual(slot.getItem(), source.getItem())).count();

                if (counter > minLimit) {
                    minLimit = counter;
                    bestSlot = slot;
                } else if (counter == minLimit && bestSlot != null && !InventoryUtils.areStacksEqual(slot.getItem(), bestSlot.getItem())) {
                    bestSlot = null;
                }
            }

            if (bestSlot != null) {
                int moved = 0;
                for (InventorySlot slot : sources) {
                    if (slot != bestSlot && InventoryUtils.areStacksEqual(slot.getItem(), bestSlot.getItem())) {
                        moved += moveStack(mc, playerSP, winID, slot);
                    }
                }
                //move best slot last
                moved += moveStack(mc, playerSP, winID, bestSlot);
                if (moved > 0) {
                    playerSP.closeMenu();
                    RefreshInventory.silentRefreshInv();
                    MessageUtils.printCustomActionbarMessage("kisdetweaks.message.fill_container", packetIn.getMenuType(), moved);
                    return true;
                }
            }
            playerSP.closeMenu();
            MessageUtils.printCustomActionbarMessage("kisdetweaks.message.fill_container_failed");
            return false;
        }

        return false;
    }

    private static int moveStack(Minecraft mc, LocalClientPlayerEntity player, int windowId, InventorySlot slot) {
        int before = slot.getItem().getSize();
        mc.interactionManager.clickSlot(windowId, slot.index, 0, ActionType.QUICK_MOVE, player);
        return before - slot.getItem().getSize();
    }

}
