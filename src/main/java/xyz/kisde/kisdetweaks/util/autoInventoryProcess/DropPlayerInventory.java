package xyz.kisde.kisdetweaks.util.autoInventoryProcess;

import malilib.config.value.BlackWhiteList;
import malilib.util.restriction.UsageRestriction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.gui.screen.inventory.menu.InventoryMenuScreen;
import net.minecraft.inventory.menu.ActionType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DefaultedList;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.InventoryProfiles;

public class DropPlayerInventory {
    private static final UsageRestriction<Item> itemDropList = new UsageRestriction<>();

    public static void updateItemDropList(BlackWhiteList<Item> list) {
        itemDropList.setListContents(list);
    }
    public static void dropInventory() {
        Minecraft mc = Minecraft.getInstance();
        LocalClientPlayerEntity playerSP = mc.player;

        if (playerSP == null || mc.interactionManager == null || mc.screen instanceof InventoryMenuScreen
                || playerSP.menu != playerSP.playerMenu) {
            return;
        }

        DefaultedList<ItemStack> invList = playerSP.inventory.items;

        //hot bar part, but why its id is 36~45?
        for (int i = 0; i < 9; i++) {
            if (!InventoryProfiles.locked(i) && itemDropList.isAllowed(invList.get(i).getItem()) && !invList.get(i).isEmpty()) {
                mc.interactionManager.clickSlot(playerSP.playerMenu.networkId, i + 36, 1, ActionType.THROW, playerSP);
            }
        }
        //backpack part
        for (int i = 9; i < invList.size(); i++) {
            if (!InventoryProfiles.locked(i) && itemDropList.isAllowed(invList.get(i).getItem()) && !invList.get(i).isEmpty()) {
                mc.interactionManager.clickSlot(playerSP.playerMenu.networkId, i, 1, ActionType.THROW, playerSP);
            }
        }
    }

    private static int tickCounter = 0;
    public static void autoDropInventory(boolean inGame, boolean clock) {
        if (!inGame || !Configs.Generic.AUTO_DROP_INVENTORY.getBooleanValue()) {
            tickCounter = 0;
        } else if (clock && ++tickCounter >= Configs.Generic.AUTO_DROP_INVENTORY_INTERVAL.getIntegerValue()) {
            tickCounter = 0;
            dropInventory();
        }
    }

}
