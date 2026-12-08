package xyz.kisde.kisdetweaks.util;

import fi.dy.masa.malilib.overlay.message.MessageUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

public class AutoFish {
    private static EntityPlayerSP pendingPlayer;
    private static EnumHand pendingHand;
    private static int recastTicks;

    public static void retractFishingRod(double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null || player.fishEntity == null || mc.playerController == null) return;
        // Allow for sound packet quantization and bobber movement between updates.
        if (player.fishEntity.getDistanceSq(x, y, z) > 1.0D) return;

        EnumHand hand = player.getHeldItemMainhand().getItem() instanceof ItemFishingRod
                ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
        if (!(player.getHeldItem(hand).getItem() instanceof ItemFishingRod)) return;

        if (mc.playerController.processRightClick(player, player.world, hand) == EnumActionResult.SUCCESS) {
            pendingPlayer = player;
            pendingHand = hand;
            recastTicks = 20;
            MessageUtils.printCustomActionbarMessage("kisdetweaks.message.catch_fish");
        }
    }

    public static void autoReUseFishingRod(Minecraft minecraft, boolean inGame, boolean clock) {
        if (pendingPlayer == null) return;

        EntityPlayerSP player = minecraft.player;
        if (!TweaksToggle.AUTO_FISH.getBooleanValue() || player != pendingPlayer
                || minecraft.playerController == null
                || !(player.getHeldItem(pendingHand).getItem() instanceof ItemFishingRod)) {
            pendingPlayer = null;
            return;
        }

        if (!inGame || !clock || --recastTicks > 0) return;
        pendingPlayer = null;
        if (player.fishEntity == null) {
            minecraft.playerController.processRightClick(player, player.world, pendingHand);
        }
    }
}
