package xyz.kisde.kisdetweaks.util;

import com.google.common.collect.ImmutableList;
import malilib.overlay.message.MessageUtils;
import malilib.util.game.wrap.ItemWrap;
import malilib.util.inventory.InventoryUtils;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.inventory.menu.InventoryMenu;
import net.minecraft.network.packet.c2s.play.PlayerHandActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerUseBlockC2SPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.InteractionHand;
import xyz.kisde.kisdetweaks.config.Configs;

public class AntiGhostBlock {
    public static void clearGBLeftWithMsg() {
        if (!tryClearLeftClick()) return;
        MessageUtils.printCustomActionbarMessage("kisdetweaks.message.clear_ghost_block");
    }

    public static void clearGBRightWithMsg() {
        if (!tryClearRightClick()) return;
        MessageUtils.printCustomActionbarMessage("kisdetweaks.message.clear_ghost_block");
    }

    private static int autoClearGhostBlockCounter;

    public static void autoClearGhostBlock(boolean inGame, boolean clock) {
        if (!inGame || !Configs.Generic.AUTO_CLEAR_GHOST_BLOCK.getBooleanValue()) {
            autoClearGhostBlockCounter = 0;
        } else if (clock && ++autoClearGhostBlockCounter >= Configs.Generic.AUTO_CLEAR_GHOST_BLOCK_INTERVAL.getIntegerValue()) {
            autoClearGhostBlockCounter = 0;
            AntiGhostBlock.clearLeftClick();
        }
    }

    public static void clearLeftClick() {
        tryClearLeftClick();
    }

    private static boolean tryClearLeftClick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalClientPlayerEntity playerSP = minecraft.player;
        ClientPlayNetworkHandler client = minecraft.getNetworkHandler();

        if (client == null || playerSP == null) {
            return false;
        }

        BlockPos pos = playerSP.getCommandSourceBlockPos();
        int range = 4;

        for (int i = -range; i <= range; i++) {
            for (int j = -range; j <= range; j++) {
                for (int k = -range; k <= range; k++) {
                    PlayerHandActionC2SPacket packet = new PlayerHandActionC2SPacket(
                            PlayerHandActionC2SPacket.Action.ABORT_DESTROY_BLOCK,
                            new BlockPos(pos.getX() + i, pos.getY() + j, pos.getZ() + k),
                            Direction.UP
                    );
                    client.sendPacket(packet);
                }
            }

        }
        return true;
    }

    public static void clearRightClick() {
        tryClearRightClick();
    }

    private static boolean tryClearRightClick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalClientPlayerEntity playerSP = minecraft.player;
        ClientPlayNetworkHandler client = minecraft.getNetworkHandler();

        if (client == null || playerSP == null || minecraft.interactionManager == null
                || playerSP.menu != playerSP.playerMenu
                || !playerSP.inventory.getCursorItem().isEmpty() || InventoryManager.busy()) {
            return false;
        }

        int swappedSlotMain = -1;
        int swappedSlotOff = -1;
        int hotbarSlot = playerSP.inventory.selectedSlot;
        InventoryMenu container = playerSP.menu;

        // Move away the items in the player's hands
        if (ItemWrap.notEmpty(playerSP.getItemInMainHand())) {
            swappedSlotMain = InventoryUtils.findEmptySlotInPlayerInventory(container, false, false);

            if (swappedSlotMain != -1) {
                InventoryUtils.swapSlots(container, swappedSlotMain, hotbarSlot);
            }
        }

        if (ItemWrap.notEmpty(playerSP.getItemInOffHand())) {
            swappedSlotOff = InventoryUtils.findEmptySlotInPlayerInventory(container, false, false);

            if (swappedSlotOff != -1) {
                InventoryUtils.swapSlots(container, 45, hotbarSlot);
                InventoryUtils.swapSlots(container, swappedSlotOff, hotbarSlot);
            }
        }

        try {
            if (ItemWrap.notEmpty(playerSP.getItemInMainHand()) || ItemWrap.notEmpty(playerSP.getItemInOffHand())) return false;
            boolean sent = false;
            BlockPos playerPos = playerSP.getCommandSourceBlockPos();

            int range = 4;
            for (int i = -range; i <= range; i++) {
                for (int j = -range; j <= range; j++) {
                    for (int k = -range; k <= range; k++) {
                        BlockPos pos = new BlockPos(playerPos.getX() + i, playerPos.getY() + j, playerPos.getZ() + k);
                        Block block = playerSP.getCommandSourceWorld().getBlockState(pos).getBlock();

                        //ik its shitty but it works for now
                        if (block instanceof BlockWithBlockEntity || block instanceof DoorBlock || block instanceof TrapdoorBlock || block instanceof FenceGateBlock || CLICKABLE.contains(block)) {
                            continue;
                        }

                        PlayerUseBlockC2SPacket packet = new PlayerUseBlockC2SPacket(
                                pos,
                                Direction.UP,
                                InteractionHand.OFF_HAND,
                                0,
                                0,
                                0);
                        client.sendPacket(packet);
                        sent = true;
                    }
                }
            }
            return sent;
        } finally {
            // Restore the items the player was holding initially
            if (swappedSlotOff != -1) {
                InventoryUtils.swapSlots(container, swappedSlotOff, hotbarSlot);
                InventoryUtils.swapSlots(container, 45, hotbarSlot);
            }

            if (swappedSlotMain != -1) {
                InventoryUtils.swapSlots(container, swappedSlotMain, hotbarSlot);
            }
        }
    }

    private static final ImmutableList<Block> CLICKABLE = ImmutableList.of(
            Blocks.ANVIL,
            Blocks.BED,
            Blocks.CRAFTING_TABLE,
            Blocks.DRAGON_EGG,
            Blocks.LEVER,
            Blocks.POWERED_COMPARATOR,
            Blocks.POWERED_REPEATER,
            Blocks.STONE_BUTTON,
            Blocks.COMPARATOR,
            Blocks.REPEATER,
            Blocks.WOODEN_BUTTON
    );
}
