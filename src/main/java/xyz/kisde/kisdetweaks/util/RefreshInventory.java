package xyz.kisde.kisdetweaks.util;

import malilib.overlay.message.MessageUtils;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.inventory.menu.ActionType;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.InventoryMenuClickSlotC2SPacket;
import xyz.kisde.kisdetweaks.config.Configs;

public class RefreshInventory {
    public static void refreshInv() {
        refresh();
        MessageUtils.printCustomActionbarMessage("kisdetweaks.message.refresh_inventory");
    }

    public static void silentRefreshInv() {
        refresh();
    }

    private static int autoRefreshInventoryCounter;
    public static void autoRefreshInv(boolean inGame, boolean clock) {
        if (!inGame || !Configs.Generic.AUTO_REFRESH_INVENTORY.getBooleanValue()) {
            autoRefreshInventoryCounter = 0;
        } else if (clock && ++autoRefreshInventoryCounter >= Configs.Generic.AUTO_REFRESH_INVENTORY_INTERVAL.getIntegerValue()) {
            autoRefreshInventoryCounter = 0;
            RefreshInventory.silentRefreshInv();
        }
    }

    private static void refresh() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalClientPlayerEntity playerSP = minecraft.player;
        ClientPlayNetworkHandler client = minecraft.getNetworkHandler();

        if (client != null && playerSP != null) {
            ItemStack itemStack = new ItemStack(Blocks.BARRIER);
            itemStack.getOrCreateNbt("resync").putDouble("resync", Double.NaN);
            client.sendPacket(new InventoryMenuClickSlotC2SPacket(
                    playerSP.playerMenu.networkId,
                    -999,
                    2,
                    ActionType.QUICK_MOVE,
                    itemStack,
                    playerSP.playerMenu.nextInteractionId(playerSP.inventory)
            ));
        }
    }
}
