package xyz.kisde.kisdetweaks.util.autoInventoryProcess;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.inventory.menu.ActionType;
import net.minecraft.network.packet.s2c.play.OpenInventoryMenuS2CPacket;
import xyz.kisde.kisdetweaks.config.Configs;

public class DropContainer {
    public static boolean drop(OpenInventoryMenuS2CPacket packetIn) {
        if (Configs.Generic.AUTO_DROP_CONTAINER.getValue()) {
            Minecraft mc = Minecraft.getInstance();
            LocalClientPlayerEntity playerSP = mc.player;

            if (Configs.Generic.AUTO_DROP_CONTAINER_TYPE.getValue() == AutoDropContainerType.SHULKER) {
                if ("minecraft:shulker_box".equalsIgnoreCase(packetIn.getMenuType())) {
                    dropAllContainerItems(packetIn.getMenuId(), packetIn.getSize());
                    playerSP.closeMenu();
                    return true;
                }
            }

            if (Configs.Generic.AUTO_DROP_CONTAINER_TYPE.getValue() == AutoDropContainerType.ALL) {
                dropAllContainerItems(packetIn.getMenuId(), packetIn.getSize());
                playerSP.closeMenu();
                return true;
            }

        }
        return false;
    }

    private static void dropAllContainerItems(int winID, int slotCount) {
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < slotCount; i++) {
            mc.interactionManager.clickSlot(winID, i, 1, ActionType.THROW, mc.player);
        }
    }
}
